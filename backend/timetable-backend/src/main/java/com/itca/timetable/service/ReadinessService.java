
package com.itca.timetable.service;

import com.itca.timetable.dto.ReadinessIssueDto;
import com.itca.timetable.dto.ReadinessReportDto;
import com.itca.timetable.dto.TimetableDtoMapper;
import com.itca.timetable.entity.AcademicClass;
import com.itca.timetable.entity.ClassSubject;
import com.itca.timetable.entity.Faculty;
import com.itca.timetable.entity.FacultySubject;
import com.itca.timetable.entity.Subject;
import com.itca.timetable.entity.TeachingAssignment;
import com.itca.timetable.entity.TimeSlot;
import com.itca.timetable.enums.GenerationMode;
import com.itca.timetable.enums.SessionType;
import com.itca.timetable.enums.SlotType;
import com.itca.timetable.exception.BusinessRuleException;
import com.itca.timetable.exception.ResourceNotFoundException;
import com.itca.timetable.repository.AcademicClassRepository;
import com.itca.timetable.repository.ClassSubjectRepository;
import com.itca.timetable.repository.ClassroomRepository;
import com.itca.timetable.repository.FacultyRepository;
import com.itca.timetable.repository.FacultySubjectRepository;
import com.itca.timetable.repository.TeachingAssignmentRepository;
import com.itca.timetable.repository.TimeSlotRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pre-generation readiness analyzer.
 *
 * Checks that coordinator data is complete and consistent before the CSP
 * solver is started. Generation must not begin when any ERROR is present.
 */
@Service
public class ReadinessService {

    private final AcademicClassRepository classRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final TeachingAssignmentRepository teachingAssignmentRepository;
    private final FacultyRepository facultyRepository;
    private final FacultySubjectRepository facultySubjectRepository;
    private final ClassroomRepository classroomRepository;
    private final TimeSlotRepository timeSlotRepository;

    @Value("${itca.timetable.active-slot-config:SAMPLE_2026}")
    private String activeSlotConfig;

    public ReadinessService(
            AcademicClassRepository classRepository,
            ClassSubjectRepository classSubjectRepository,
            TeachingAssignmentRepository teachingAssignmentRepository,
            FacultyRepository facultyRepository,
            FacultySubjectRepository facultySubjectRepository,
            ClassroomRepository classroomRepository,
            TimeSlotRepository timeSlotRepository) {

        this.classRepository = classRepository;
        this.classSubjectRepository = classSubjectRepository;
        this.teachingAssignmentRepository = teachingAssignmentRepository;
        this.facultyRepository = facultyRepository;
        this.facultySubjectRepository = facultySubjectRepository;
        this.classroomRepository = classroomRepository;
        this.timeSlotRepository = timeSlotRepository;
    }

    @Transactional(readOnly = true)
    public ReadinessReportDto analyze(
            String academicSession,
            GenerationMode mode,
            List<Long> classIds) {

        return analyze(academicSession, mode, classIds, null);
    }

    @Transactional(readOnly = true)
    public ReadinessReportDto analyze(
            String academicSession,
            GenerationMode mode,
            List<Long> classIds,
            Long programId) {

        if (academicSession == null || academicSession.isBlank()) {
            throw new BusinessRuleException(
                    "Academic session is required for readiness check.");
        }

        GenerationMode effectiveMode =
                mode == null ? GenerationMode.WHOLE_COLLEGE : mode;

        List<AcademicClass> scope =
                resolveScope(effectiveMode, classIds, programId);

        List<ReadinessIssueDto> errors = new ArrayList<>();
        List<ReadinessIssueDto> warnings = new ArrayList<>();

        // 1. Active teaching slots
        List<TimeSlot> teachingSlots = timeSlotRepository.findAll().stream()
                .filter(t -> activeSlotConfig.equals(t.getConfigurationKey())
                        && t.getSlotType() == SlotType.TEACHING)
                .toList();

        if (teachingSlots.isEmpty()) {
            errors.add(issue(
                    "NO_TEACHING_SLOTS",
                    "ERROR",
                    "TimeSlot",
                    activeSlotConfig,
                    "No TEACHING time slots found for configuration '"
                            + activeSlotConfig
                            + "'. Load the active configuration first."
            ));
        }

        // 2. Classroom and lab availability
        long classroomCount = classroomRepository.findAll().stream()
                .filter(r -> r.isAvailable() && r.getRoomType() != null)
                .count();

        if (classroomCount == 0) {
            errors.add(issue(
                    "NO_ROOMS",
                    "ERROR",
                    "Classroom",
                    null,
                    "No available classrooms or labs are defined."
            ));
        }

        // 3. Resolve classes and subject links
        int subjectLinkCount = 0;
        int teachingAssignmentCount = 0;
        int estimatedSessions = 0;

        List<Long> scopeIds = scope.stream()
                .map(AcademicClass::getId)
                .toList();

        Map<Long, List<ClassSubject>> linksByClass =
                classSubjectRepository.findAll().stream()
                        .filter(cs -> scopeIds.contains(
                                cs.getAcademicClass().getId()))
                        .collect(Collectors.groupingBy(
                                cs -> cs.getAcademicClass().getId()));

        // 4. Fetch teaching assignments
        List<TeachingAssignment> allTas =
                teachingAssignmentRepository.findAllByAcademicClassIds(scopeIds);

        teachingAssignmentCount = allTas.size();

        Map<String, Integer> assignedHours = new HashMap<>();
        Map<String, Long> assignedFaculty = new HashMap<>();

        for (TeachingAssignment ta : allTas) {

            String key = taKey(
                    ta.getAcademicClass().getId(),
                    ta.getSubject().getId(),
                    ta.getSessionType(),
                    ta.getBatchNo()
            );

            assignedHours.merge(
                    key,
                    ta.getWeeklyHours(),
                    Integer::sum
            );

            assignedFaculty.put(
                    key,
                    ta.getFaculty().getId()
            );
        }

        // 5. Validate assignments against subject L-T-P configuration.
        // An assignment must not exist for a session type whose required
        // subject hours are zero.

        for (TeachingAssignment ta : allTas) {

            Subject subject = ta.getSubject();

            boolean unexpectedAssignment = !isAssignmentExpected(ta);

            if (unexpectedAssignment) {

                String classCode =
                        TimetableDtoMapper.classCode(ta.getAcademicClass());

                errors.add(issue(
                        "UNEXPECTED_ASSIGNMENT",
                        "ERROR",
                        "TeachingAssignment",
                        classCode
                                + "|" + subject.getCode()
                                + "|" + ta.getSessionType()
                                + "|B" + ta.getBatchNo(),
                        ta.getSessionType()
                                + " assignment exists for subject "
                                + subject.getCode()
                                + ", but its required hours are 0."
                ));
            }
        }

        // 6. Faculty-subject eligibility lookup
        Map<String, FacultySubject> eligibility = new HashMap<>();

        for (FacultySubject fs : facultySubjectRepository.findAll()) {

            eligibility.put(
                    fs.getFaculty().getId()
                            + "|" + fs.getSubject().getId(),
                    fs
            );
        }

        // 7. Validate every class and linked subject
        for (AcademicClass clazz : scope) {

            String classCode = TimetableDtoMapper.classCode(clazz);

            List<ClassSubject> links =
                    linksByClass.getOrDefault(clazz.getId(), List.of());

            if (links.isEmpty()) {

                errors.add(issue(
                        "NO_SUBJECTS",
                        "ERROR",
                        "Class",
                        classCode,
                        "Class has no subjects linked. Add subjects via ClassSubject first."
                ));

                continue;
            }

            subjectLinkCount += links.size();

            if (clazz.getStudentStrength() < 1) {

                errors.add(issue(
                        "INVALID_STRENGTH",
                        "ERROR",
                        "Class",
                        classCode,
                        "Student strength must be at least 1."
                ));
            }

            if (clazz.getBatchCount() < 1) {

                errors.add(issue(
                        "INVALID_BATCH_COUNT",
                        "ERROR",
                        "Class",
                        classCode,
                        "Class batch count must be at least 1."
                ));
            }

            for (ClassSubject link : links) {

                Subject s = link.getSubject();

                if (!s.isSchedulable()) {

                    warnings.add(issue(
                            "SUBJECT_NOT_SCHEDULABLE",
                            "WARNING",
                            "Subject",
                            s.getCode(),
                            "Subject is marked non-schedulable and will be skipped."
                    ));

                    continue;
                }

                // Lecture coverage
                checkCoverage(
                        clazz,
                        s,
                        SessionType.LECTURE,
                        s.getLectureHours(),
                        0,
                        assignedHours,
                        assignedFaculty,
                        eligibility,
                        errors,
                        warnings
                );

                estimatedSessions += Math.max(0, s.getLectureHours());

                // Tutorials and practicals are expanded per batch.
                int batchCount = Math.max(1, clazz.getBatchCount());

                for (int b = 1; b <= batchCount; b++) {

                    // Tutorial coverage
                    checkCoverage(
                            clazz,
                            s,
                            SessionType.TUTORIAL,
                            s.getTutorialHours(),
                            b,
                            assignedHours,
                            assignedFaculty,
                            eligibility,
                            errors,
                            warnings
                    );

                    estimatedSessions +=
                            Math.max(0, s.getTutorialHours());

                    // Practical coverage
                    // One practical block occupies two periods.
                    checkCoverage(
                            clazz,
                            s,
                            SessionType.PRACTICAL,
                            s.getPracticalHours() / 2,
                            b,
                            assignedHours,
                            assignedFaculty,
                            eligibility,
                            errors,
                            warnings
                    );

                    estimatedSessions +=
                            Math.max(0, s.getPracticalHours() / 2);
                }

                // Practical sessions require a laboratory.
                if (s.getPracticalHours() > 0 && !s.isRequiresLab()) {

                    errors.add(issue(
                            "PRACTICAL_NEEDS_LAB",
                            "ERROR",
                            "Subject",
                            s.getCode(),
                            "Subject has practical hours but requiresLab is false."
                    ));
                }

                // Practical hours must be even because each block is
                // a two-period session.
                if (s.getPracticalHours() % 2 != 0) {

                    errors.add(issue(
                            "PRACTICAL_HOURS_ODD",
                            "ERROR",
                            "Subject",
                            s.getCode(),
                            "Practical hours must be even (2-period blocks)."
                    ));
                }
            }
        }

        // 8. Faculty workload feasibility
        Map<Long, Integer> facultyLoad = new HashMap<>();

        for (TeachingAssignment ta : allTas) {

            // Invalid assignments are reported as errors above.
            // Do not include them in faculty workload calculation.
            if (!isAssignmentExpected(ta)) {
                continue;
            }

            facultyLoad.merge(
                    ta.getFaculty().getId(),
                    ta.getWeeklyHours(),
                    Integer::sum
            );
        }

        for (Map.Entry<Long, Integer> entry : facultyLoad.entrySet()) {

            Faculty faculty =
                    facultyRepository.findById(entry.getKey()).orElse(null);

            if (faculty == null) {
                continue;
            }

            if (!faculty.isActive()) {

                errors.add(issue(
                        "FACULTY_INACTIVE",
                        "ERROR",
                        "Faculty",
                        faculty.getEmployeeCode(),
                        "Faculty is inactive but has teaching assignments."
                ));
            }

            if (entry.getValue() > faculty.getMaxWeeklyPeriods()) {

                errors.add(issue(
                        "FACULTY_OVERLOAD",
                        "ERROR",
                        "Faculty",
                        faculty.getEmployeeCode(),
                        "Assigned weekly hours ("
                                + entry.getValue()
                                + ") exceed maxWeeklyPeriods ("
                                + faculty.getMaxWeeklyPeriods()
                                + ")."
                ));

            } else if (entry.getValue()
                    > faculty.getMaxWeeklyPeriods() * 0.9) {

                warnings.add(issue(
                        "FACULTY_NEAR_LIMIT",
                        "WARNING",
                        "Faculty",
                        faculty.getEmployeeCode(),
                        "Assigned hours ("
                                + entry.getValue()
                                + ") are close to the weekly limit ("
                                + faculty.getMaxWeeklyPeriods()
                                + ")."
                ));
            }
        }

        // 9. Final readiness result
        boolean ready = errors.isEmpty();

        return new ReadinessReportDto(
                ready,
                academicSession.trim(),
                effectiveMode.name(),
                scopeIds,
                scope.size(),
                subjectLinkCount,
                teachingAssignmentCount,
                estimatedSessions,
                List.copyOf(errors),
                List.copyOf(warnings)
        );
    }

    /**
     * Checks whether the assignment's session type is required
     * by the subject's current L-T-P configuration.
     */
    private boolean isAssignmentExpected(TeachingAssignment ta) {

        Subject subject = ta.getSubject();

        return switch (ta.getSessionType()) {
            case LECTURE -> subject.getLectureHours() > 0;
            case TUTORIAL -> subject.getTutorialHours() > 0;
            case PRACTICAL -> subject.getPracticalHours() > 0;
        };
    }

    /**
     * Checks assignment coverage and faculty eligibility.
     */
    private void checkCoverage(
            AcademicClass clazz,
            Subject subject,
            SessionType type,
            int requiredHours,
            int batchNo,
            Map<String, Integer> assignedHours,
            Map<String, Long> assignedFaculty,
            Map<String, FacultySubject> eligibility,
            List<ReadinessIssueDto> errors,
            List<ReadinessIssueDto> warnings) {

        if (requiredHours <= 0) {
            return;
        }

        String classCode = TimetableDtoMapper.classCode(clazz);

        String key = taKey(
                clazz.getId(),
                subject.getId(),
                type,
                batchNo
        );

        String keyAll = taKey(
                clazz.getId(),
                subject.getId(),
                type,
                0
        );

        int covered = assignedHours.getOrDefault(key, 0);

        // Batch 0 assignment can also cover specific batches.
        if (batchNo != 0) {
            covered += assignedHours.getOrDefault(keyAll, 0);
        }

        if (covered == 0) {

            errors.add(issue(
                    "MISSING_ASSIGNMENT",
                    "ERROR",
                    "TeachingAssignment",
                    classCode
                            + "|" + subject.getCode()
                            + "|" + type
                            + "|B" + batchNo,
                    "No teaching assignment covers "
                            + requiredHours
                            + " " + type
                            + " hour(s) for this class/subject"
                            + (batchNo > 0
                            ? " (batch " + batchNo + ")"
                            : "")
                            + "."
            ));

            return;
        }

        if (covered < requiredHours) {

            errors.add(issue(
                    "INCOMPLETE_HOURS",
                    "ERROR",
                    "TeachingAssignment",
                    classCode
                            + "|" + subject.getCode()
                            + "|" + type
                            + "|B" + batchNo,
                    "Assigned hours ("
                            + covered
                            + ") are less than required ("
                            + requiredHours
                            + ") for " + type + "."
            ));

        } else if (covered > requiredHours) {

            warnings.add(issue(
                    "OVER_ASSIGNED_HOURS",
                    "WARNING",
                    "TeachingAssignment",
                    classCode
                            + "|" + subject.getCode()
                            + "|" + type
                            + "|B" + batchNo,
                    "Assigned hours ("
                            + covered
                            + ") exceed required ("
                            + requiredHours
                            + ") for " + type + "."
            ));
        }

        // Faculty eligibility validation
        Long facultyId = assignedFaculty.getOrDefault(
                key,
                assignedFaculty.get(keyAll)
        );

        if (facultyId != null) {

            FacultySubject fs =
                    eligibility.get(facultyId + "|" + subject.getId());

            if (fs == null) {

                errors.add(issue(
                        "FACULTY_NOT_ELIGIBLE",
                        "ERROR",
                        "TeachingAssignment",
                        classCode
                                + "|" + subject.getCode()
                                + "|" + type,
                        "Assigned faculty is not eligible for this subject."
                ));

            } else if (type == SessionType.PRACTICAL
                    && !fs.isCanTeachPractical()) {

                errors.add(issue(
                        "FACULTY_NOT_PRACTICAL",
                        "ERROR",
                        "TeachingAssignment",
                        classCode
                                + "|" + subject.getCode()
                                + "|PRACTICAL",
                        "Assigned faculty is not marked canTeachPractical for this subject."
                ));

            } else if (type != SessionType.PRACTICAL
                    && !fs.isCanTeachTheory()) {

                errors.add(issue(
                        "FACULTY_NOT_THEORY",
                        "ERROR",
                        "TeachingAssignment",
                        classCode
                                + "|" + subject.getCode()
                                + "|" + type,
                        "Assigned faculty is not marked canTeachTheory for this subject."
                ));
            }
        }
    }

    /**
     * Resolves classes according to generation mode.
     */
    private List<AcademicClass> resolveScope(
            GenerationMode mode,
            List<Long> classIds,
            Long programId) {

        boolean selected = classIds != null && !classIds.isEmpty();

        if (mode == GenerationMode.INDIVIDUAL) {

            Set<Long> distinct =
                    selected ? new LinkedHashSet<>(classIds) : Set.of();

            if (distinct.size() != 1) {

                throw new BusinessRuleException(
                        "Individual readiness check needs exactly one class in classIds."
                );
            }
        }

        if (mode == GenerationMode.PROGRAM) {

            if (programId == null) {

                throw new BusinessRuleException(
                        "PROGRAM mode requires programId for readiness check."
                );
            }

            List<AcademicClass> byProgram =
                    new ArrayList<>(classRepository.findByProgramId(programId));

            if (byProgram.isEmpty()) {

                throw new BusinessRuleException(
                        "Program " + programId + " has no classes."
                );
            }

            if (selected) {

                Set<Long> wanted = new LinkedHashSet<>(classIds);

                byProgram.removeIf(
                        clazz -> !wanted.contains(clazz.getId())
                );
            }

            if (byProgram.isEmpty()) {

                throw new BusinessRuleException(
                        "No matching classes in program " + programId + "."
                );
            }

            return byProgram;
        }

        List<AcademicClass> classes;

        if (!selected) {

            classes = new ArrayList<>(classRepository.findAll());

        } else {

            classes = new ArrayList<>();

            for (Long id : new LinkedHashSet<>(classIds)) {

                classes.add(
                        classRepository.findById(id)
                                .orElseThrow(
                                        () -> new ResourceNotFoundException(
                                                "Class",
                                                id
                                        )
                                )
                );
            }
        }

        if (classes.isEmpty()) {

            throw new BusinessRuleException(
                    "There are no classes to analyse."
            );
        }

        return classes;
    }

    private static String taKey(
            long classId,
            long subjectId,
            SessionType type,
            int batchNo) {

        return classId
                + "|" + subjectId
                + "|" + type
                + "|" + batchNo;
    }

    private static ReadinessIssueDto issue(
            String code,
            String severity,
            String entity,
            String entityKey,
            String message) {

        return new ReadinessIssueDto(
                code,
                severity,
                entity,
                entityKey,
                message
        );
    }
}
