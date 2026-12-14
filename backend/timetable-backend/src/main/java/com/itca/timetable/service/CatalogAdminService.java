package com.itca.timetable.service;

import com.itca.timetable.dto.AvailabilityDto;
import com.itca.timetable.dto.AvailabilityRulesRequest;
import com.itca.timetable.dto.DepartmentDto;
import com.itca.timetable.dto.DepartmentRequest;
import com.itca.timetable.dto.FacultySubjectDto;
import com.itca.timetable.dto.FacultySubjectEligibilityRequest;
import com.itca.timetable.dto.ClassRequest;
import com.itca.timetable.dto.ClassDto;
import com.itca.timetable.dto.ClassroomDto;
import com.itca.timetable.dto.ClassroomRequest;
import com.itca.timetable.dto.DtoMapper;
import com.itca.timetable.dto.FacultyDto;
import com.itca.timetable.dto.FacultyRequest;
import com.itca.timetable.dto.ProgramDto;
import com.itca.timetable.dto.ProgramRequest;
import com.itca.timetable.dto.SubjectDto;
import com.itca.timetable.dto.SubjectRequest;
import com.itca.timetable.dto.TimeSlotDto;
import com.itca.timetable.dto.TimeSlotRequest;
import com.itca.timetable.entity.AcademicClass;
import com.itca.timetable.entity.ClassSubject;
import com.itca.timetable.entity.Classroom;
import com.itca.timetable.entity.Department;
import com.itca.timetable.entity.Faculty;
import com.itca.timetable.entity.FacultyAvailability;
import com.itca.timetable.entity.FacultySubject;
import com.itca.timetable.entity.Program;
import com.itca.timetable.entity.Subject;
import com.itca.timetable.entity.TimeSlot;
import com.itca.timetable.enums.AvailabilityType;
import com.itca.timetable.enums.RoomType;
import com.itca.timetable.enums.SessionType;
import com.itca.timetable.enums.SlotType;
import com.itca.timetable.exception.BusinessRuleException;
import com.itca.timetable.exception.ConflictException;
import com.itca.timetable.exception.ResourceNotFoundException;
import com.itca.timetable.repository.AcademicClassRepository;
import com.itca.timetable.repository.ClassSubjectRepository;
import com.itca.timetable.repository.ClassTimetableRepository;
import com.itca.timetable.repository.ClassroomRepository;
import com.itca.timetable.repository.DepartmentRepository;
import com.itca.timetable.repository.FacultyAvailabilityRepository;
import com.itca.timetable.repository.FacultyRepository;
import com.itca.timetable.repository.FacultySubjectRepository;
import com.itca.timetable.repository.ProgramRepository;
import com.itca.timetable.repository.SubjectRepository;
import com.itca.timetable.repository.TimeSlotRepository;
import com.itca.timetable.repository.TeachingAssignmentRepository;
import com.itca.timetable.repository.TimetableEntryRepository;
import com.itca.timetable.dto.TeachingAssignmentDto;
import com.itca.timetable.dto.TeachingAssignmentRequest;
import com.itca.timetable.dto.TimetableDtoMapper;
import com.itca.timetable.entity.TeachingAssignment;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Write side of the master data (programs, classes, subjects, classrooms,
 * time slots, faculty and their assignments). The read side stays in
 * CatalogService.
 *
 * Rules:
 *  - Codes are trimmed and must stay unique.
 *  - Something that is used by a generated timetable (live or archived) is
 *    never deleted, because that would destroy timetable history. The caller
 *    gets a 409 with a clear message (faculty/rooms can be marked
 *    inactive/unavailable instead).
 *  - Identity-changing edits of a time slot or a room that a timetable
 *    depends on are refused.
 */
@Service
@Transactional
public class CatalogAdminService {

    private final DepartmentRepository departmentRepository;
    private final ProgramRepository programRepository;
    private final AcademicClassRepository classRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final SubjectRepository subjectRepository;
    private final ClassroomRepository classroomRepository;
    private final TimeSlotRepository timeSlotRepository;

    @Value("${itca.timetable.active-slot-config:SAMPLE_2026}")
    private String activeSlotConfig;
    private final FacultyRepository facultyRepository;
    private final FacultySubjectRepository facultySubjectRepository;
    private final FacultyAvailabilityRepository availabilityRepository;
    private final TimetableEntryRepository entryRepository;
    private final ClassTimetableRepository classTimetableRepository;
    private final TeachingAssignmentRepository teachingAssignmentRepository;

    public CatalogAdminService(
            DepartmentRepository departmentRepository,
            ProgramRepository programRepository,
            AcademicClassRepository classRepository,
            ClassSubjectRepository classSubjectRepository,
            SubjectRepository subjectRepository,
            ClassroomRepository classroomRepository,
            TimeSlotRepository timeSlotRepository,
            FacultyRepository facultyRepository,
            FacultySubjectRepository facultySubjectRepository,
            FacultyAvailabilityRepository availabilityRepository,
            TimetableEntryRepository entryRepository,
            ClassTimetableRepository classTimetableRepository,
            TeachingAssignmentRepository teachingAssignmentRepository) {

        this.departmentRepository = departmentRepository;
        this.programRepository = programRepository;
        this.classRepository = classRepository;
        this.classSubjectRepository = classSubjectRepository;
        this.subjectRepository = subjectRepository;
        this.classroomRepository = classroomRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.facultyRepository = facultyRepository;
        this.facultySubjectRepository = facultySubjectRepository;
        this.availabilityRepository = availabilityRepository;
        this.entryRepository = entryRepository;
        this.classTimetableRepository = classTimetableRepository;
        this.teachingAssignmentRepository = teachingAssignmentRepository;
    }

    // ------------------------------------------------------------
    // Departments
    // ------------------------------------------------------------

    public DepartmentDto createDepartment(DepartmentRequest r) {
        String code = r.code().trim();

        if (departmentRepository.existsByCode(code)) {
            throw new ConflictException("Department code '" + code + "' already exists.");
        }

        Department d = new Department();
        d.setCode(code);
        d.setName(r.name().trim());

        return DtoMapper.toDto(departmentRepository.save(d));
    }

    public DepartmentDto updateDepartment(Long id, DepartmentRequest r) {
        Department d = department(id);
        String code = r.code().trim();

        if (departmentRepository.existsByCodeAndIdNot(code, id)) {
            throw new ConflictException("Department code '" + code + "' already exists.");
        }

        d.setCode(code);
        d.setName(r.name().trim());

        return DtoMapper.toDto(departmentRepository.save(d));
    }

    public void deleteDepartment(Long id) {
        department(id);

        if (programRepository.existsByDepartmentId(id)
                || subjectRepository.existsByDepartmentId(id)
                || facultyRepository.existsByDepartmentId(id)) {
            throw new ConflictException(
                    "This department still has programs, subjects or faculty. "
                            + "Move or delete them first.");
        }

        departmentRepository.deleteById(id);
    }

    // ------------------------------------------------------------
    // Programs
    // ------------------------------------------------------------

    public ProgramDto createProgram(ProgramRequest r) {
        String code = r.code().trim();

        if (programRepository.existsByCode(code)) {
            throw new ConflictException("Program code '" + code + "' already exists.");
        }

        Program p = new Program();
        applyProgram(p, r, code);

        return DtoMapper.toDto(programRepository.save(p));
    }

    public ProgramDto updateProgram(Long id, ProgramRequest r) {
        Program p = programRepository.findById(id)
                .orElseThrow(() -> notFound("Program", id));

        String code = r.code().trim();

        if (programRepository.existsByCodeAndIdNot(code, id)) {
            throw new ConflictException("Program code '" + code + "' already exists.");
        }

        applyProgram(p, r, code);

        return DtoMapper.toDto(programRepository.save(p));
    }

    public void deleteProgram(Long id) {
        if (!programRepository.existsById(id)) {
            throw notFound("Program", id);
        }
        if (classRepository.existsByProgramId(id)) {
            throw new ConflictException(
                    "This program still has classes. Delete or move its classes first.");
        }
        programRepository.deleteById(id);
    }

    private void applyProgram(Program p, ProgramRequest r, String code) {
        p.setDepartment(department(r.departmentId()));
        p.setCode(code);
        p.setName(r.name().trim());
        p.setDurationSemesters(r.durationSemesters());
    }

    // ------------------------------------------------------------
    // Classes
    // ------------------------------------------------------------

    public ClassDto createClass(ClassRequest r) {
        AcademicClass c = new AcademicClass();
        applyClass(c, r, null);

        return DtoMapper.toDto(classRepository.save(c));
    }

    public ClassDto updateClass(Long id, ClassRequest r) {
        AcademicClass c = classRepository.findById(id)
                .orElseThrow(() -> notFound("Class", id));

        // A class referenced by live or archived timetable entries keeps its
        // scheduling identity stable. Otherwise old timetable history would
        // appear under a different program/semester/section or capacity.
        if (classTimetableRepository.existsByAcademicClassId(id)
                || entryRepository.existsByAcademicClassId(id)) {
            Long requestedHomeRoomId = r.homeClassroomId();
            Long currentHomeRoomId = c.getHomeClassroom() == null
                    ? null : c.getHomeClassroom().getId();
            boolean schedulingIdentityChanged = !Objects.equals(c.getProgram().getId(), r.programId())
                    || c.getSemester() != r.semester()
                    || !Objects.equals(c.getSection(), r.section() == null ? "" : r.section().trim())
                    || c.getStudentStrength() != r.studentStrength()
                    || c.getBatchCount() != r.batchCount()
                    || !Objects.equals(currentHomeRoomId, requestedHomeRoomId);
            if (schedulingIdentityChanged) {
                throw new ConflictException(
                        "This class is referenced by generated timetable history. "
                                + "Its program, semester, section, strength, batch count "
                                + "and home classroom cannot be changed.");
            }
        }

        applyClass(c, r, id);

        return DtoMapper.toDto(classRepository.save(c));
    }

    public void deleteClass(Long id) {
        if (!classRepository.existsById(id)) {
            throw notFound("Class", id);
        }
        if (classTimetableRepository.existsByAcademicClassId(id)
                || entryRepository.existsByAcademicClassId(id)) {
            throw new ConflictException(
                    "This class has generated timetables (live or history), "
                            + "so it cannot be deleted.");
        }

        if (availabilityRepository.existsByAcademicClassId(id)) {
            throw new ConflictException(
                    "A FIXED faculty slot refers to this class. Remove that rule first.");
        }

        classSubjectRepository.deleteByAcademicClassId(id);
        classRepository.deleteById(id);
    }

    private void applyClass(AcademicClass c, ClassRequest r, Long selfId) {
        Program program = programRepository.findById(r.programId())
                .orElseThrow(() -> notFound("Program", r.programId()));

        String section = r.section() == null ? "" : r.section().trim();

        boolean duplicate = selfId == null
                ? classRepository.existsByProgramIdAndSemesterAndSection(
                program.getId(), r.semester(), section)
                : classRepository.existsByProgramIdAndSemesterAndSectionAndIdNot(
                program.getId(), r.semester(), section, selfId);

        if (duplicate) {
            throw new ConflictException(
                    "This program already has that semester and section.");
        }

        Classroom home = null;

        if (r.homeClassroomId() != null) {
            home = classroomRepository.findById(r.homeClassroomId())
                    .orElseThrow(() -> notFound("Classroom", r.homeClassroomId()));

            if (home.getRoomType() != RoomType.CLASSROOM) {
                throw new BusinessRuleException(
                        "The home room of a class must be a CLASSROOM, not a lab.");
            }
        }

        c.setProgram(program);
        c.setSemester(r.semester());
        c.setSection(section);
        c.setStudentStrength(r.studentStrength());
        c.setBatchCount(r.batchCount());
        c.setHomeClassroom(home);
    }

    /** Replaces the subjects of a class. Existing links that stay are not touched. */
    public List<SubjectDto> setClassSubjects(Long classId, Collection<Long> subjectIds) {
        AcademicClass c = classRepository.findById(classId)
                .orElseThrow(() -> notFound("Class", classId));

        Map<Long, Subject> wanted = loadSubjects(subjectIds);

        List<ClassSubject> current = classSubjectRepository.findByAcademicClassId(classId);

        List<ClassSubject> remove = current.stream()
                .filter(l -> !wanted.containsKey(l.getSubject().getId()))
                .toList();

        Set<Long> have = current.stream()
                .map(l -> l.getSubject().getId())
                .collect(Collectors.toSet());

        classSubjectRepository.deleteAll(remove);

        List<ClassSubject> add = new ArrayList<>();

        for (Subject s : wanted.values()) {
            if (!have.contains(s.getId())) {
                ClassSubject link = new ClassSubject();
                link.setAcademicClass(c);
                link.setSubject(s);
                add.add(link);
            }
        }

        classSubjectRepository.saveAll(add);

        return classSubjectRepository.findByAcademicClassId(classId).stream()
                .map(l -> DtoMapper.toDto(l.getSubject()))
                .sorted(Comparator.comparing(SubjectDto::code))
                .toList();
    }

    // ------------------------------------------------------------
    // Subjects
    // ------------------------------------------------------------

    public SubjectDto createSubject(SubjectRequest r) {
        String code = r.code().trim();

        if (subjectRepository.existsByCode(code)) {
            throw new ConflictException("Subject code '" + code + "' already exists.");
        }

        Subject s = new Subject();
        applySubject(s, r, code);

        return DtoMapper.toDto(subjectRepository.save(s));
    }

    public SubjectDto updateSubject(Long id, SubjectRequest r) {
        Subject s = subjectRepository.findById(id)
                .orElseThrow(() -> notFound("Subject", id));

        String code = r.code().trim();

        if (subjectRepository.existsByCodeAndIdNot(code, id)) {
            throw new ConflictException("Subject code '" + code + "' already exists.");
        }

        applySubject(s, r, code);

        return DtoMapper.toDto(subjectRepository.save(s));
    }

    public void deleteSubject(Long id) {
        if (!subjectRepository.existsById(id)) {
            throw notFound("Subject", id);
        }
        if (entryRepository.existsBySubjectId(id)) {
            throw new ConflictException(
                    "This subject is used in generated timetables (live or history), "
                            + "so it cannot be deleted. Untick 'Include in timetable "
                            + "generation' instead.");
        }
        if (availabilityRepository.existsBySubjectId(id)) {
            throw new ConflictException(
                    "A FIXED faculty slot refers to this subject. Remove that rule first.");
        }
        if (classSubjectRepository.existsBySubjectId(id)) {
            throw new ConflictException(
                    "This subject is still assigned to a class. Remove it from the class first.");
        }
        if (facultySubjectRepository.existsBySubjectId(id)) {
            throw new ConflictException(
                    "This subject is still assigned to a faculty member. Remove it there first.");
        }
        subjectRepository.deleteById(id);
    }

    private void applySubject(Subject s, SubjectRequest r, String code) {
        // Practicals always occupy 2 consecutive periods (database CHECK as well).
        if (r.practicalHours() % 2 != 0) {
            throw new BusinessRuleException(
                    "Practical hours must be an even number (each practical block is 2 periods).");
        }

        s.setDepartment(department(r.departmentId()));
        s.setCode(code);
        s.setName(r.name().trim());
        s.setLectureHours(r.lectureHours());
        s.setTutorialHours(r.tutorialHours());
        s.setPracticalHours(r.practicalHours());
        s.setSubjectType(r.subjectType());
        s.setRequiresLab(r.requiresLabOrDefault());
        s.setSchedulable(r.schedulableOrDefault());
    }

    // ------------------------------------------------------------
    // Classrooms and labs
    // ------------------------------------------------------------

    public ClassroomDto createClassroom(ClassroomRequest r) {
        String code = r.roomCode().trim();

        if (classroomRepository.existsByRoomCode(code)) {
            throw new ConflictException("Room code '" + code + "' already exists.");
        }

        Classroom room = new Classroom();
        applyClassroom(room, r, code);

        return DtoMapper.toDto(classroomRepository.save(room));
    }

    public ClassroomDto updateClassroom(Long id, ClassroomRequest r) {
        Classroom room = classroomRepository.findById(id)
                .orElseThrow(() -> notFound("Classroom", id));

        String code = r.roomCode().trim();

        if (classroomRepository.existsByRoomCodeAndIdNot(code, id)) {
            throw new ConflictException("Room code '" + code + "' already exists.");
        }

        if (room.getRoomType() != r.roomType() && entryRepository.existsByClassroomId(id)) {
            throw new ConflictException(
                    "This room is used in generated timetables, so its type "
                            + "(classroom/lab) cannot be changed.");
        }

        applyClassroom(room, r, code);

        return DtoMapper.toDto(classroomRepository.save(room));
    }

    public void deleteClassroom(Long id) {
        if (!classroomRepository.existsById(id)) {
            throw notFound("Classroom", id);
        }
        if (entryRepository.existsByClassroomId(id)) {
            throw new ConflictException(
                    "This room is used in generated timetables (live or history), "
                            + "so it cannot be deleted. Mark it unavailable instead.");
        }
        if (classRepository.existsByHomeClassroomId(id)) {
            throw new ConflictException(
                    "This room is the home room of a class. Change that class first.");
        }
        classroomRepository.deleteById(id);
    }

    private void applyClassroom(Classroom room, ClassroomRequest r, String code) {
        room.setRoomCode(code);
        room.setName(r.name().trim());
        room.setRoomType(r.roomType());
        room.setCapacity(r.capacity());
        room.setAvailable(r.availableOrDefault());
        room.setAllocationPolicy(r.policyOrDefault());
        room.setAllowFallback(r.allowFallbackOrDefault());

        if (r.dedicatedClassId() != null) {
            AcademicClass owner = classRepository.findById(r.dedicatedClassId())
                    .orElseThrow(() -> notFound("Class", r.dedicatedClassId()));
            room.setDedicatedClass(owner);
            if (r.policyOrDefault() == com.itca.timetable.enums.RoomAllocationPolicy.SHARED) {
                // Dedicated class only makes sense with DEDICATED or HOME_PREFERRED
                room.setAllocationPolicy(com.itca.timetable.enums.RoomAllocationPolicy.DEDICATED);
            }
        } else {
            room.setDedicatedClass(null);
        }
    }

    // ------------------------------------------------------------
    // Time slots
    // ------------------------------------------------------------

    public TimeSlotDto createTimeSlot(TimeSlotRequest r) {
        checkTimes(r);

        if (timeSlotRepository.existsByConfigurationKeyAndDayOfWeekAndPeriodNumber(
                activeSlotConfig, r.dayOfWeek(), r.periodNumber())) {
            throw new ConflictException(
                    "That day already has this period number in the active configuration.");
        }

        TimeSlot t = new TimeSlot();
        t.setConfigurationKey(activeSlotConfig);
        applyTimeSlot(t, r);

        return DtoMapper.toDto(timeSlotRepository.save(t));
    }

    public TimeSlotDto updateTimeSlot(Long id, TimeSlotRequest r) {
        TimeSlot t = timeSlotRepository.findById(id)
                .orElseThrow(() -> notFound("Time slot", id));

        if (!activeSlotConfig.equals(t.getConfigurationKey())) {
            throw new ConflictException(
                    "Only slots in the active configuration can be updated.");
        }

        checkTimes(r);

        if (timeSlotRepository.existsByConfigurationKeyAndDayOfWeekAndPeriodNumberAndIdNot(
                activeSlotConfig, r.dayOfWeek(), r.periodNumber(), id)) {
            throw new ConflictException(
                    "That day already has this period number in the active configuration.");
        }

        boolean identityChanged = t.getDayOfWeek() != r.dayOfWeek()
                || t.getPeriodNumber() != r.periodNumber()
                || t.getSlotType() != r.slotType();

        if (identityChanged && (entryRepository.existsByTimeSlotId(id)
                || availabilityRepository.existsByTimeSlotId(id))) {
            throw new ConflictException(
                    "This slot is referenced by a timetable or faculty availability rule. "
                            + "Its day, period number and type cannot be changed.");
        }

        applyTimeSlot(t, r);
        return DtoMapper.toDto(timeSlotRepository.save(t));
    }

    public void deleteTimeSlot(Long id) {
        TimeSlot t = timeSlotRepository.findById(id)
                .orElseThrow(() -> notFound("Time slot", id));

        if (!activeSlotConfig.equals(t.getConfigurationKey())) {
            throw new ConflictException(
                    "Only slots in the active configuration can be deleted.");
        }

        if (entryRepository.existsByTimeSlotId(id)) {
            throw new ConflictException(
                    "This slot is used in generated timetables (live or history), "
                            + "so it cannot be deleted.");
        }
        if (availabilityRepository.existsByTimeSlotId(id)) {
            throw new ConflictException(
                    "A faculty availability rule uses this slot. Remove that rule first.");
        }
        timeSlotRepository.deleteById(id);
    }

    private void checkTimes(TimeSlotRequest r) {
        if (!r.endTime().isAfter(r.startTime())) {
            throw new BusinessRuleException("End time must be after start time.");
        }
    }

    private void applyTimeSlot(TimeSlot t, TimeSlotRequest r) {
        t.setDayOfWeek(r.dayOfWeek());
        t.setPeriodNumber(r.periodNumber());
        t.setStartTime(r.startTime());
        t.setEndTime(r.endTime());
        t.setSlotType(r.slotType());
    }

    // ------------------------------------------------------------
    // Faculty
    // ------------------------------------------------------------

    public FacultyDto createFaculty(FacultyRequest r) {
        String code = r.employeeCode().trim();

        if (facultyRepository.existsByEmployeeCode(code)) {
            throw new ConflictException("Employee code '" + code + "' already exists.");
        }

        Faculty f = new Faculty();
        applyFaculty(f, r, code);

        return DtoMapper.toDto(facultyRepository.save(f));
    }

    public FacultyDto updateFaculty(Long id, FacultyRequest r) {
        Faculty f = facultyRepository.findById(id)
                .orElseThrow(() -> notFound("Faculty", id));

        String code = r.employeeCode().trim();

        if (facultyRepository.existsByEmployeeCodeAndIdNot(code, id)) {
            throw new ConflictException("Employee code '" + code + "' already exists.");
        }

        applyFaculty(f, r, code);

        return DtoMapper.toDto(facultyRepository.save(f));
    }

    public void deleteFaculty(Long id) {
        if (!facultyRepository.existsById(id)) {
            throw notFound("Faculty", id);
        }
        if (entryRepository.existsByFacultyId(id)) {
            throw new ConflictException(
                    "This faculty member is used in generated timetables (live or "
                            + "history), so they cannot be deleted. Untick 'Active' instead.");
        }

        facultySubjectRepository.deleteByFacultyId(id);
        availabilityRepository.deleteByFacultyId(id);
        facultyRepository.deleteById(id);
    }

    private void applyFaculty(Faculty f, FacultyRequest r, String code) {
        f.setDepartment(department(r.departmentId()));
        f.setEmployeeCode(code);
        f.setFullName(r.fullName().trim());
        f.setEmail(blankToNull(r.email()));
        f.setDesignation(blankToNull(r.designation()));
        f.setShortCode(blankToNull(r.shortCode()));
        f.setMaxWeeklyPeriods(r.maxWeeklyPeriods());
        f.setActive(r.activeOrDefault());
    }

    /** Replaces the subjects a faculty member is eligible for. Existing links that stay are not touched. */
    public List<SubjectDto> setFacultySubjects(Long facultyId, Collection<Long> subjectIds) {
        Faculty f = facultyRepository.findById(facultyId)
                .orElseThrow(() -> notFound("Faculty", facultyId));

        Map<Long, Subject> wanted = loadSubjects(subjectIds);

        List<FacultySubject> current = facultySubjectRepository.findByFacultyId(facultyId);

        List<FacultySubject> remove = current.stream()
                .filter(l -> !wanted.containsKey(l.getSubject().getId()))
                .toList();

        Set<Long> have = current.stream()
                .map(l -> l.getSubject().getId())
                .collect(Collectors.toSet());

        facultySubjectRepository.deleteAll(remove);

        List<FacultySubject> add = new ArrayList<>();

        for (Subject s : wanted.values()) {
            if (!have.contains(s.getId())) {
                FacultySubject link = new FacultySubject();
                link.setFaculty(f);
                link.setSubject(s);
                add.add(link);
            }
        }

        facultySubjectRepository.saveAll(add);

        return facultySubjectRepository.findByFacultyId(facultyId).stream()
                .map(l -> DtoMapper.toDto(l.getSubject()))
                .sorted(Comparator.comparing(SubjectDto::code))
                .toList();
    }

    /**
     * Replaces the slots where this faculty member is UNAVAILABLE (old contract).
     * PREFERRED and FIXED rules are not touched. A slot that already has a
     * PREFERRED/FIXED rule cannot also be marked unavailable.
     */
    public List<AvailabilityDto> setFacultyUnavailableSlots(
            Long facultyId, Collection<Long> timeSlotIds) {

        Faculty f = facultyRepository.findById(facultyId)
                .orElseThrow(() -> notFound("Faculty", facultyId));

        Set<Long> wanted = new LinkedHashSet<>(
                timeSlotIds == null ? List.of() : timeSlotIds);

        Map<Long, TimeSlot> slots = timeSlotRepository.findAllById(wanted).stream()
                .collect(Collectors.toMap(TimeSlot::getId, Function.identity()));

        for (Long id : wanted) {
            if (!slots.containsKey(id)) {
                throw notFound("Time slot", id);
            }
        }

        List<FacultyAvailability> all = availabilityRepository.findByFacultyId(facultyId);

        List<FacultyAvailability> current = all.stream()
                .filter(a -> a.getAvailabilityType() == AvailabilityType.UNAVAILABLE)
                .toList();

        Set<Long> otherRuleSlots = all.stream()
                .filter(a -> a.getAvailabilityType() != AvailabilityType.UNAVAILABLE)
                .map(a -> a.getTimeSlot().getId())
                .collect(Collectors.toSet());

        for (Long id : wanted) {
            if (otherRuleSlots.contains(id)) {
                throw new ConflictException(
                        "That slot already has a PREFERRED or FIXED rule for this faculty member.");
            }
        }

        List<FacultyAvailability> remove = current.stream()
                .filter(a -> !wanted.contains(a.getTimeSlot().getId()))
                .toList();

        Set<Long> have = current.stream()
                .map(a -> a.getTimeSlot().getId())
                .collect(Collectors.toSet());

        availabilityRepository.deleteAll(remove);

        List<FacultyAvailability> add = new ArrayList<>();

        for (Long id : wanted) {
            if (!have.contains(id)) {
                FacultyAvailability a = new FacultyAvailability();
                a.setFaculty(f);
                a.setTimeSlot(slots.get(id));
                a.setAvailabilityType(AvailabilityType.UNAVAILABLE);
                add.add(a);
            }
        }

        availabilityRepository.saveAll(add);

        return availabilityRepository.findByFacultyId(facultyId).stream()
                .filter(a -> a.getAvailabilityType() == AvailabilityType.UNAVAILABLE)
                .map(DtoMapper::toDto)
                .sorted(Comparator.comparing(AvailabilityDto::dayOfWeek)
                        .thenComparingInt(AvailabilityDto::periodNumber))
                .toList();
    }

    /**
     * Replaces the theory/practical eligibility list of a faculty member.
     * Subjects not listed are removed.
     */
    public List<FacultySubjectDto> setFacultySubjectEligibility(
            Long facultyId, List<FacultySubjectEligibilityRequest.Item> items) {

        Faculty f = facultyRepository.findById(facultyId)
                .orElseThrow(() -> notFound("Faculty", facultyId));

        Map<Long, FacultySubjectEligibilityRequest.Item> wanted = new java.util.LinkedHashMap<>();

        for (FacultySubjectEligibilityRequest.Item item
                : items == null ? List.<FacultySubjectEligibilityRequest.Item>of() : items) {

            if (wanted.put(item.subjectId(), item) != null) {
                throw new BusinessRuleException(
                        "Subject " + item.subjectId() + " is listed more than once.");
            }
            if (!item.theory() && !item.practical()) {
                throw new BusinessRuleException(
                        "Each subject needs theory and/or practical eligibility. "
                                + "To remove a subject, leave it out of the list.");
            }
        }

        Map<Long, Subject> subjects = loadSubjects(wanted.keySet());

        List<FacultySubject> current = facultySubjectRepository.findByFacultyId(facultyId);
        Map<Long, FacultySubject> byId = new java.util.HashMap<>();
        current.forEach(l -> byId.put(l.getSubject().getId(), l));

        facultySubjectRepository.deleteAll(current.stream()
                .filter(l -> !wanted.containsKey(l.getSubject().getId()))
                .toList());

        List<FacultySubject> save = new ArrayList<>();

        for (FacultySubjectEligibilityRequest.Item item : wanted.values()) {
            FacultySubject link = byId.get(item.subjectId());

            if (link == null) {
                link = new FacultySubject();
                link.setFaculty(f);
                link.setSubject(subjects.get(item.subjectId()));
            }

            link.setCanTeachTheory(item.theory());
            link.setCanTeachPractical(item.practical());
            save.add(link);
        }

        facultySubjectRepository.saveAll(save);

        return facultySubjectRepository.findByFacultyId(facultyId).stream()
                .map(l -> new FacultySubjectDto(
                        l.getSubject().getId(),
                        l.getSubject().getCode(),
                        l.getSubject().getName(),
                        l.isCanTeachTheory(),
                        l.isCanTeachPractical()))
                .sorted(Comparator.comparing(FacultySubjectDto::subjectCode))
                .toList();
    }

    /**
     * Replaces ALL availability rules (UNAVAILABLE, PREFERRED, FIXED) of a faculty member.
     * A slot without a rule is available. Existing rows are updated in place.
     */
    public List<AvailabilityDto> setFacultyAvailabilityRules(
            Long facultyId, List<AvailabilityRulesRequest.Rule> rules) {

        Faculty f = facultyRepository.findById(facultyId)
                .orElseThrow(() -> notFound("Faculty", facultyId));

        List<AvailabilityRulesRequest.Rule> wanted =
                rules == null ? List.of() : rules;

        Set<Long> slotIds = new HashSet<>();

        for (AvailabilityRulesRequest.Rule r : wanted) {
            if (!slotIds.add(r.timeSlotId())) {
                throw new BusinessRuleException(
                        "Time slot " + r.timeSlotId() + " has more than one rule. "
                                + "A slot can have only one rule per faculty member.");
            }
        }

        List<TimeSlot> allSlots = timeSlotRepository.findAll();
        Map<Long, TimeSlot> slotById = allSlots.stream()
                .collect(Collectors.toMap(TimeSlot::getId, Function.identity()));

        List<FacultyAvailability> current = availabilityRepository.findByFacultyId(facultyId);
        Map<Long, FacultyAvailability> existing = new java.util.HashMap<>();
        current.forEach(a -> existing.put(a.getTimeSlot().getId(), a));

        // Validate everything first, so nothing is half-saved.
        List<FacultyAvailability> prepared = new ArrayList<>();

        for (AvailabilityRulesRequest.Rule r : wanted) {
            TimeSlot slot = slotById.get(r.timeSlotId());

            if (slot == null) {
                throw notFound("Time slot", r.timeSlotId());
            }

            FacultyAvailability row = existing.get(r.timeSlotId());

            if (row == null) {
                row = new FacultyAvailability();
                row.setFaculty(f);
                row.setTimeSlot(slot);
            }

            row.setAvailabilityType(r.type());
            row.setReason(blankToNull(r.reason()));

            if (r.type() == AvailabilityType.FIXED) {
                applyFixedRule(row, f, slot, r, allSlots);
            } else {
                row.setAcademicClass(null);
                row.setSubject(null);
                row.setSessionType(null);
                row.setBatchNo(null);
            }

            prepared.add(row);
        }

        availabilityRepository.deleteAll(current.stream()
                .filter(a -> !slotIds.contains(a.getTimeSlot().getId()))
                .toList());

        availabilityRepository.saveAll(prepared);

        return availabilityRepository.findByFacultyId(facultyId).stream()
                .map(DtoMapper::toDto)
                .sorted(Comparator.comparing(AvailabilityDto::dayOfWeek)
                        .thenComparingInt(AvailabilityDto::periodNumber))
                .toList();
    }

    private void applyFixedRule(FacultyAvailability row, Faculty f, TimeSlot slot,
                                AvailabilityRulesRequest.Rule r, List<TimeSlot> allSlots) {

        if (r.classId() == null || r.subjectId() == null || r.sessionType() == null) {
            throw new BusinessRuleException(
                    "A FIXED rule needs classId, subjectId and sessionType.");
        }

        AcademicClass c = classRepository.findById(r.classId())
                .orElseThrow(() -> notFound("Class", r.classId()));

        Subject s = subjectRepository.findById(r.subjectId())
                .orElseThrow(() -> notFound("Subject", r.subjectId()));

        boolean inClass = classSubjectRepository.findByAcademicClassId(c.getId()).stream()
                .anyMatch(l -> l.getSubject().getId().equals(s.getId()));

        if (!inClass) {
            throw new BusinessRuleException(
                    s.getCode() + " is not a subject of that class.");
        }

        boolean practical = r.sessionType() == SessionType.PRACTICAL;

        boolean eligible = facultySubjectRepository.findByFacultyId(f.getId()).stream()
                .anyMatch(l -> l.getSubject().getId().equals(s.getId())
                        && (practical ? l.isCanTeachPractical() : l.isCanTeachTheory()));

        if (!eligible) {
            throw new BusinessRuleException(
                    f.getEmployeeCode() + " is not eligible for "
                            + (practical ? "practicals" : "theory")
                            + " of " + s.getCode() + ". Set the eligibility first.");
        }

        int batch = r.batchNo() == null ? 0 : r.batchNo();

        if (r.sessionType() == SessionType.LECTURE) {
            if (batch != 0) {
                throw new BusinessRuleException("A LECTURE has no batch (use 0 or leave it empty).");
            }
        } else if (batch < 1 || batch > c.getBatchCount()) {
            throw new BusinessRuleException(
                    "Batch must be between 1 and " + c.getBatchCount()
                            + " for a " + r.sessionType() + ".");
        }

        if (slot.getSlotType() != SlotType.TEACHING) {
            throw new BusinessRuleException("A FIXED rule needs a teaching slot, not a break.");
        }

        if (practical) {
            boolean nextOk = allSlots.stream().anyMatch(t ->
                    t.getDayOfWeek() == slot.getDayOfWeek()
                            && t.getPeriodNumber() == slot.getPeriodNumber() + 1
                            && t.getSlotType() == SlotType.TEACHING);

            if (!nextOk) {
                throw new BusinessRuleException(
                        "A practical needs 2 consecutive teaching periods. "
                                + "Choose the first period of such a pair.");
            }
        }

        row.setAcademicClass(c);
        row.setSubject(s);
        row.setSessionType(r.sessionType());
        row.setBatchNo(batch);
    }

    // ------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------

    private Department department(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> notFound("Department", id));
    }

    /** Loads all requested subjects; an unknown id is a 404. Keeps the request order. */
    private Map<Long, Subject> loadSubjects(Collection<Long> subjectIds) {
        Set<Long> ids = new LinkedHashSet<>(subjectIds == null ? List.of() : subjectIds);

        Map<Long, Subject> found = subjectRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Subject::getId, Function.identity()));

        Map<Long, Subject> ordered = new java.util.LinkedHashMap<>();

        for (Long id : ids) {
            Subject s = found.get(id);

            if (s == null) {
                throw notFound("Subject", id);
            }
            ordered.put(id, s);
        }

        return ordered;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static ResourceNotFoundException notFound(String what, Long id) {
        return new ResourceNotFoundException(what + " not found with id: " + id);
    }

    // ------------------------------------------------------------
    // Teaching Assignments (coordinator-controlled staffing)
    // ------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<TeachingAssignmentDto> listTeachingAssignments(Long classId, Long facultyId) {
        List<TeachingAssignment> list;

        if (classId != null) {
            list = teachingAssignmentRepository.findByAcademicClassId(classId);
        } else if (facultyId != null) {
            list = teachingAssignmentRepository.findByFacultyId(facultyId);
        } else {
            list = teachingAssignmentRepository.findAll();
        }

        return list.stream()
                .sorted(Comparator
                        .comparing((TeachingAssignment t) -> TimetableDtoMapper.classCode(t.getAcademicClass()))
                        .thenComparing(t -> t.getSubject().getCode())
                        .thenComparing(TeachingAssignment::getSessionType)
                        .thenComparingInt(TeachingAssignment::getBatchNo))
                .map(DtoMapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public TeachingAssignmentDto getTeachingAssignment(Long id) {
        TeachingAssignment t = teachingAssignmentRepository.findById(id)
                .orElseThrow(() -> notFound("TeachingAssignment", id));
        return DtoMapper.toDto(t);
    }

    @Transactional
    public TeachingAssignmentDto createTeachingAssignment(TeachingAssignmentRequest r) {
        TeachingAssignment t = new TeachingAssignment();
        applyTeachingAssignment(t, r, true);
        return DtoMapper.toDto(teachingAssignmentRepository.save(t));
    }

    @Transactional
    public TeachingAssignmentDto updateTeachingAssignment(Long id, TeachingAssignmentRequest r) {
        TeachingAssignment t = teachingAssignmentRepository.findById(id)
                .orElseThrow(() -> notFound("TeachingAssignment", id));
        applyTeachingAssignment(t, r, false);
        return DtoMapper.toDto(teachingAssignmentRepository.save(t));
    }

    @Transactional
    public void deleteTeachingAssignment(Long id) {
        TeachingAssignment t = teachingAssignmentRepository.findById(id)
                .orElseThrow(() -> notFound("TeachingAssignment", id));
        teachingAssignmentRepository.delete(t);
    }

    /**
     * Validates and applies a teaching-assignment request.
     * Hard rules:
     *  - Class must offer the subject (ClassSubject exists).
     *  - Faculty must be eligible for the subject + session type.
     *  - Faculty must be active.
     *  - weeklyHours > 0.
     *  - batchNo must be 0 (whole class) or within the class batchCount.
     *  - Unique (class, subject, sessionType, batchNo).
     *  - For LECTURE, batchNo must be 0.
     *  - For PRACTICAL, weeklyHours should be even when the expander still
     *    treats practicals as 2-period blocks (readiness will also check totals).
     */
    private void applyTeachingAssignment(
            TeachingAssignment t, TeachingAssignmentRequest r, boolean isCreate) {

        AcademicClass clazz = classRepository.findById(r.classId())
                .orElseThrow(() -> notFound("Class", r.classId()));

        Subject subject = subjectRepository.findById(r.subjectId())
                .orElseThrow(() -> notFound("Subject", r.subjectId()));

        Faculty faculty = facultyRepository.findById(r.facultyId())
                .orElseThrow(() -> notFound("Faculty", r.facultyId()));

        if (!faculty.isActive()) {
            throw new BusinessRuleException(
                    "Faculty " + faculty.getEmployeeCode() + " is inactive and cannot be assigned.");
        }

        // Class must offer the subject.
        boolean offers = classSubjectRepository.findAll().stream()
                .anyMatch(cs -> cs.getAcademicClass().getId().equals(clazz.getId())
                        && cs.getSubject().getId().equals(subject.getId()));

        if (!offers) {
            throw new BusinessRuleException(
                    "Class " + TimetableDtoMapper.classCode(clazz)
                            + " does not offer subject " + subject.getCode()
                            + ". Add the subject to the class first.");
        }

        // Faculty eligibility for subject + session type.
        FacultySubject eligibility = facultySubjectRepository.findAll().stream()
                .filter(fs -> fs.getFaculty().getId().equals(faculty.getId())
                        && fs.getSubject().getId().equals(subject.getId()))
                .findFirst()
                .orElse(null);

        if (eligibility == null) {
            throw new BusinessRuleException(
                    "Faculty " + faculty.getEmployeeCode()
                            + " is not eligible for subject " + subject.getCode()
                            + ". Set faculty-subject eligibility first.");
        }

        boolean practical = r.sessionType() == SessionType.PRACTICAL;
        if (practical && !eligibility.isCanTeachPractical()) {
            throw new BusinessRuleException(
                    "Faculty " + faculty.getEmployeeCode()
                            + " is not marked as able to teach PRACTICAL for "
                            + subject.getCode() + ".");
        }
        if (!practical && !eligibility.isCanTeachTheory()) {
            throw new BusinessRuleException(
                    "Faculty " + faculty.getEmployeeCode()
                            + " is not marked as able to teach THEORY for "
                            + subject.getCode() + ".");
        }

        if (r.weeklyHours() < 1) {
            throw new BusinessRuleException("Weekly hours must be at least 1.");
        }

        if (r.sessionType() == SessionType.LECTURE && r.batchNo() != 0) {
            throw new BusinessRuleException(
                    "LECTURE assignments must use batchNo = 0 (whole class).");
        }

        if (r.batchNo() < 0 || r.batchNo() > clazz.getBatchCount()) {
            throw new BusinessRuleException(
                    "batchNo must be 0 (all/whole) or between 1 and "
                            + clazz.getBatchCount() + " for this class.");
        }

        if (r.sessionType() == SessionType.PRACTICAL && r.weeklyHours() % 2 != 0) {
            throw new BusinessRuleException(
                    "PRACTICAL weekly hours must be even (practical sessions occupy "
                            + "consecutive 2-period blocks).");
        }

        // Uniqueness (allow updating the same row)
        boolean duplicate = teachingAssignmentRepository
                .existsByAcademicClassIdAndSubjectIdAndSessionTypeAndBatchNo(
                        clazz.getId(), subject.getId(), r.sessionType(), r.batchNo());

        if (duplicate) {
            boolean isSelf = !isCreate
                    && t.getId() != null
                    && teachingAssignmentRepository.findExact(
                                    clazz.getId(), subject.getId(), r.sessionType(), r.batchNo())
                            .map(existing -> existing.getId().equals(t.getId()))
                            .orElse(false);
            if (!isSelf) {
                throw new ConflictException(
                        "A teaching assignment already exists for class "
                                + TimetableDtoMapper.classCode(clazz)
                                + ", subject " + subject.getCode()
                                + ", " + r.sessionType()
                                + ", batch " + r.batchNo() + ".");
            }
        }

        t.setAcademicClass(clazz);
        t.setSubject(subject);
        t.setFaculty(faculty);
        t.setSessionType(r.sessionType());
        t.setWeeklyHours(r.weeklyHours());
        t.setBatchNo(r.batchNo());
        t.setNotes(blankToNull(r.notes()));
    }
}

