package com.itca.timetable.service;

import com.itca.timetable.dto.ConflictDto;
import com.itca.timetable.dto.TimetableDtoMapper;
import com.itca.timetable.dto.TimetableEntryDto;
import com.itca.timetable.dto.TimetableEntryEditRequest;
import com.itca.timetable.dto.TimetableEntryEditResultDto;
import com.itca.timetable.entity.Classroom;
import com.itca.timetable.entity.Faculty;
import com.itca.timetable.entity.FacultySubject;
import com.itca.timetable.entity.TimeSlot;
import com.itca.timetable.entity.TimetableEntry;
import com.itca.timetable.enums.RoomType;
import com.itca.timetable.enums.SessionType;
import com.itca.timetable.enums.SlotType;
import com.itca.timetable.exception.BusinessRuleException;
import com.itca.timetable.exception.ResourceNotFoundException;
import com.itca.timetable.repository.ClassroomRepository;
import com.itca.timetable.repository.FacultyRepository;
import com.itca.timetable.repository.FacultySubjectRepository;
import com.itca.timetable.repository.TimeSlotRepository;
import com.itca.timetable.repository.TimetableEntryRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manual timetable editing with independent revalidation.
 *
 * Rules:
 *  - Only live (activeSession != null) entries can be edited.
 *  - Class / subject / sessionType / batch cannot change here
 *    (those are coordinator staffing decisions).
 *  - Faculty must remain eligible for the subject + session type.
 *  - Room type/capacity must remain suitable.
 *  - Time slot must be TEACHING.
 *  - After the proposed change, the independent ConflictDetectionService
 *    must report zero hard conflicts against all other live entries.
 *  - dryRun=true validates without saving.
 */
@Service
public class TimetableEditService {

    private final TimetableEntryRepository entryRepository;
    private final FacultyRepository facultyRepository;
    private final ClassroomRepository classroomRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final FacultySubjectRepository facultySubjectRepository;
    private final ConflictDetectionService conflictService;

    public TimetableEditService(
            TimetableEntryRepository entryRepository,
            FacultyRepository facultyRepository,
            ClassroomRepository classroomRepository,
            TimeSlotRepository timeSlotRepository,
            FacultySubjectRepository facultySubjectRepository,
            ConflictDetectionService conflictService) {
        this.entryRepository = entryRepository;
        this.facultyRepository = facultyRepository;
        this.classroomRepository = classroomRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.facultySubjectRepository = facultySubjectRepository;
        this.conflictService = conflictService;
    }

    @Transactional
    public TimetableEntryEditResultDto edit(Long entryId, TimetableEntryEditRequest request) {
        TimetableEntry entry = entryRepository.findById(entryId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Timetable entry not found with id: " + entryId));

        if (entry.getActiveSession() == null) {
            throw new BusinessRuleException(
                    "Only live (active) timetable entries can be edited. "
                            + "This entry belongs to an archived generation.");
        }

        // Snapshot original values for potential dry-run rollback of in-memory state
        Faculty originalFaculty = entry.getFaculty();
        Classroom originalRoom = entry.getClassroom();
        TimeSlot originalSlot = entry.getTimeSlot();

        Faculty newFaculty = originalFaculty;
        Classroom newRoom = originalRoom;
        TimeSlot newSlot = originalSlot;

        if (request.facultyId() != null
                && !request.facultyId().equals(originalFaculty.getId())) {
            newFaculty = facultyRepository.findById(request.facultyId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Faculty", request.facultyId()));
            if (!newFaculty.isActive()) {
                throw new BusinessRuleException(
                        "Faculty " + newFaculty.getEmployeeCode() + " is inactive.");
            }
            validateEligibility(newFaculty, entry.getSubject().getId(), entry.getSessionType());
        }

        if (request.classroomId() != null
                && !request.classroomId().equals(originalRoom.getId())) {
            newRoom = classroomRepository.findById(request.classroomId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Classroom", request.classroomId()));
            if (!newRoom.isAvailable()) {
                throw new BusinessRuleException(
                        "Room " + newRoom.getRoomCode() + " is marked unavailable.");
            }
            validateRoom(newRoom, entry);
        }

        if (request.timeSlotId() != null
                && !request.timeSlotId().equals(originalSlot.getId())) {
            newSlot = timeSlotRepository.findById(request.timeSlotId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "TimeSlot", request.timeSlotId()));
            if (newSlot.getSlotType() != SlotType.TEACHING) {
                throw new BusinessRuleException(
                        "Target time slot is not a TEACHING slot (lunch/break cannot be used).");
            }
        }

        // Apply proposed values in memory
        entry.setFaculty(newFaculty);
        entry.setClassroom(newRoom);
        entry.setTimeSlot(newSlot);

        // Build validation set: this entry + all other live entries of the same session
        String session = entry.getActiveSession();
        List<TimetableEntry> allLive = entryRepository.findDetailedAllActive().stream()
                .filter(e -> session.equals(e.getActiveSession()))
                .toList();

        // Replace the edited entry in the list with the in-memory updated one
        List<ConflictDetectionService.EntryRecord> records = allLive.stream()
                .map(e -> e.getId().equals(entryId)
                        ? ConflictDetectionService.toRecord(entry)
                        : ConflictDetectionService.toRecord(e))
                .toList();

        Set<Long> scope = new HashSet<>();
        scope.add(entry.getAcademicClass().getId());

        List<ConflictDto> conflicts = conflictService.validate(records, scope, List.of());

        if (!conflicts.isEmpty()) {
            // Revert in-memory changes (entity is managed; don't persist bad state)
            entry.setFaculty(originalFaculty);
            entry.setClassroom(originalRoom);
            entry.setTimeSlot(originalSlot);

            return new TimetableEntryEditResultDto(
                    false,
                    request.isDryRun(),
                    TimetableDtoMapper.toDto(entry),
                    conflicts,
                    "Edit rejected: " + conflicts.size()
                            + " hard conflict(s). Nothing was saved.");
        }

        if (request.isDryRun()) {
            entry.setFaculty(originalFaculty);
            entry.setClassroom(originalRoom);
            entry.setTimeSlot(originalSlot);

            return new TimetableEntryEditResultDto(
                    false,
                    true,
                    TimetableDtoMapper.toDto(entry),
                    List.of(),
                    "Dry-run OK: the proposed change has zero hard conflicts. "
                            + "Send dryRun=false (or omit) to apply.");
        }

        // Persist
        TimetableEntry saved = entryRepository.save(entry);

        return new TimetableEntryEditResultDto(
                true,
                false,
                TimetableDtoMapper.toDto(saved),
                List.of(),
                "Entry updated and revalidated successfully.");
    }

    private void validateEligibility(Faculty faculty, Long subjectId, SessionType type) {
        FacultySubject fs = facultySubjectRepository.findAll().stream()
                .filter(x -> x.getFaculty().getId().equals(faculty.getId())
                        && x.getSubject().getId().equals(subjectId))
                .findFirst()
                .orElse(null);

        if (fs == null) {
            throw new BusinessRuleException(
                    "Faculty " + faculty.getEmployeeCode()
                            + " is not eligible for this subject.");
        }
        if (type == SessionType.PRACTICAL && !fs.isCanTeachPractical()) {
            throw new BusinessRuleException(
                    "Faculty " + faculty.getEmployeeCode()
                            + " cannot teach PRACTICAL for this subject.");
        }
        if (type != SessionType.PRACTICAL && !fs.isCanTeachTheory()) {
            throw new BusinessRuleException(
                    "Faculty " + faculty.getEmployeeCode()
                            + " cannot teach THEORY for this subject.");
        }
    }

    private void validateRoom(Classroom room, TimetableEntry entry) {
        SessionType type = entry.getSessionType();
        RoomType required = type == SessionType.PRACTICAL ? RoomType.LAB : RoomType.CLASSROOM;

        if (room.getRoomType() != required && room.getRoomType() != RoomType.SEMINAR_HALL) {
            // Allow SEMINAR_HALL as flexible theory space; labs stay strict for practicals
            if (type == SessionType.PRACTICAL && room.getRoomType() != RoomType.LAB) {
                throw new BusinessRuleException(
                        "Practical sessions require a LAB. Room "
                                + room.getRoomCode() + " is " + room.getRoomType() + ".");
            }
        }

        int strength = entry.getAcademicClass().getStudentStrength();
        int batchCount = Math.max(1, entry.getAcademicClass().getBatchCount());
        int needed = entry.getBatchNo() > 0
                ? (strength + batchCount - 1) / batchCount
                : strength;

        if (room.getCapacity() < needed) {
            throw new BusinessRuleException(
                    "Room " + room.getRoomCode() + " capacity (" + room.getCapacity()
                            + ") is less than required (" + needed + ").");
        }
    }
}
