package com.itca.timetable.service;

import com.itca.timetable.dto.ClassTimetableDto;
import com.itca.timetable.dto.ConflictDto;
import com.itca.timetable.dto.GenerationDetailDto;
import com.itca.timetable.dto.GenerationSummaryDto;
import com.itca.timetable.dto.TimetableDtoMapper;
import com.itca.timetable.dto.TimetableEntryDto;
import com.itca.timetable.entity.ClassTimetable;
import com.itca.timetable.entity.TimetableEntry;
import com.itca.timetable.entity.TimetableGeneration;
import com.itca.timetable.enums.GenerationStatus;
import com.itca.timetable.exception.BusinessRuleException;
import com.itca.timetable.exception.ResourceNotFoundException;
import com.itca.timetable.repository.AcademicClassRepository;
import com.itca.timetable.repository.ClassTimetableRepository;
import com.itca.timetable.repository.ClassroomRepository;
import com.itca.timetable.repository.FacultyRepository;
import com.itca.timetable.repository.TimetableEntryRepository;
import com.itca.timetable.repository.TimetableGenerationRepository;

import java.time.DayOfWeek;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TimetableQueryService {

    private final TimetableGenerationRepository generationRepository;
    private final TimetableEntryRepository entryRepository;
    private final ClassTimetableRepository classTimetableRepository;
    private final AcademicClassRepository classRepository;
    private final FacultyRepository facultyRepository;
    private final ClassroomRepository classroomRepository;
    private final ConflictDetectionService conflictService;
    private final GenerationAssembler assembler;

    public TimetableQueryService(
            TimetableGenerationRepository generationRepository,
            TimetableEntryRepository entryRepository,
            ClassTimetableRepository classTimetableRepository,
            AcademicClassRepository classRepository,
            FacultyRepository facultyRepository,
            ClassroomRepository classroomRepository,
            ConflictDetectionService conflictService,
            GenerationAssembler assembler) {

        this.generationRepository = generationRepository;
        this.entryRepository = entryRepository;
        this.classTimetableRepository = classTimetableRepository;
        this.classRepository = classRepository;
        this.facultyRepository = facultyRepository;
        this.classroomRepository = classroomRepository;
        this.conflictService = conflictService;
        this.assembler = assembler;
    }

    public List<GenerationSummaryDto> list() {
        return assembler.summaries(
                generationRepository.findAllByOrderByGeneratedAtDesc());
    }

    public GenerationDetailDto active() {
        return generationRepository.findWithActiveClasses()
                .stream()
                .findFirst()
                .map(assembler::detail)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "No active timetable exists yet. Generate one first."
                        ));
    }

    public List<ClassTimetableDto> classTimetables(String session) {
        return assembler.classTimetables().stream()
                .filter(c -> session == null || session.isBlank()
                        || c.academicSession().equals(session.trim()))
                .toList();
    }

    public GenerationDetailDto detail(Long id) {
        return assembler.detail(find(id));
    }

    public List<ConflictDto> conflicts(Long id) {
        TimetableGeneration generation = find(id);

        if (generation.getStatus() != GenerationStatus.SUCCESS) {
            throw new BusinessRuleException(
                    "Generation " + id + " has status "
                            + generation.getStatus()
                            + ", so there is no saved timetable to check."
            );
        }

        return conflictService.validateGeneration(id);
    }

    public List<ConflictDto> activeConflicts(String session) {
        return session == null || session.isBlank()
                ? conflictService.validateAllActive()
                : conflictService.validateActive(session.trim());
    }

    public List<TimetableEntryDto> byClass(Long classId, Long generationId) {

        if (!classRepository.existsById(classId)) {
            throw new ResourceNotFoundException(
                    "Class not found with ID: " + classId
            );
        }

        Long resolved = generationId;

        if (resolved == null) {
            resolved = classTimetableRepository.findActiveByClassId(classId)
                    .stream()
                    .findFirst()
                    .map(ClassTimetable::getGeneration)
                    .map(TimetableGeneration::getId)
                    .orElse(null);
        } else {
            find(resolved);
        }

        if (resolved == null) {
            return List.of();
        }

        return sorted(entryRepository
                .findDetailedByGenerationIdAndClassId(resolved, classId));
    }

    public List<TimetableEntryDto> byFaculty(
            Long facultyId, Long generationId, String session) {

        if (!facultyRepository.existsById(facultyId)) {
            throw new ResourceNotFoundException(
                    "Faculty not found with ID: " + facultyId
            );
        }

        return entries(generationId, session,
                entry -> entry.getFaculty().getId().equals(facultyId));
    }

    public List<TimetableEntryDto> byRoom(
            Long roomId, Long generationId, String session) {

        if (!classroomRepository.existsById(roomId)) {
            throw new ResourceNotFoundException(
                    "Classroom not found with ID: " + roomId
            );
        }

        return entries(generationId, session,
                entry -> entry.getClassroom().getId().equals(roomId));
    }

    public List<TimetableEntryDto> byDay(
            String day, Long generationId, String session) {

        DayOfWeek parsed;

        try {
            parsed = DayOfWeek.valueOf(day.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new BusinessRuleException(
                    "Unknown day '" + day + "'. Use MONDAY to SATURDAY."
            );
        }

        return entries(generationId, session,
                entry -> entry.getTimeSlot().getDayOfWeek() == parsed);
    }

    private List<TimetableEntryDto> entries(
            Long generationId,
            String session,
            Predicate<TimetableEntry> filter) {

        List<TimetableEntry> source;

        if (generationId != null) {
            find(generationId);
            source = entryRepository.findDetailedByGenerationId(generationId);
        } else if (session != null && !session.isBlank()) {
            source = entryRepository.findDetailedActiveBySession(session.trim());
        } else {
            source = entryRepository.findDetailedAllActive();
        }

        return sorted(source.stream().filter(filter).toList());
    }

    private List<TimetableEntryDto> sorted(List<TimetableEntry> source) {
        return source.stream()
                .sorted(
                        Comparator.comparing(
                                        (TimetableEntry e) -> e.getTimeSlot().getDayOfWeek())
                                .thenComparingInt(e -> e.getTimeSlot().getPeriodNumber())
                                .thenComparing(e -> e.getAcademicClass().getId())
                                .thenComparingInt(TimetableEntry::getBatchNo)
                )
                .map(TimetableDtoMapper::toDto)
                .toList();
    }

    private TimetableGeneration find(Long id) {
        return generationRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Timetable generation not found with ID: " + id
                        ));
    }
}