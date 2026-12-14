package com.itca.timetable.service;

import com.itca.timetable.config.SolverProperties;
import com.itca.timetable.dto.BlockingSessionDto;
import com.itca.timetable.dto.ConflictDto;
import com.itca.timetable.dto.GenerateRequest;
import com.itca.timetable.dto.GenerationResultDto;
import com.itca.timetable.dto.ReportCodec;
import com.itca.timetable.dto.ReportDto;
import com.itca.timetable.dto.TimetableDtoMapper;
import com.itca.timetable.entity.AcademicClass;
import com.itca.timetable.entity.ClassSubject;
import com.itca.timetable.entity.ClassTimetable;
import com.itca.timetable.entity.Classroom;
import com.itca.timetable.entity.Faculty;
import com.itca.timetable.entity.FacultyAvailability;
import com.itca.timetable.entity.FacultySubject;
import com.itca.timetable.entity.Subject;
import com.itca.timetable.entity.TimetableEntry;
import com.itca.timetable.entity.TimetableGeneration;
import com.itca.timetable.enums.GenerationMode;
import com.itca.timetable.enums.GenerationStatus;
import com.itca.timetable.enums.SlotType;
import com.itca.timetable.exception.BusinessRuleException;
import com.itca.timetable.exception.ConflictException;
import com.itca.timetable.exception.ResourceNotFoundException;
import com.itca.timetable.repository.AcademicClassRepository;
import com.itca.timetable.repository.ClassSubjectRepository;
import com.itca.timetable.repository.ClassTimetableRepository;
import com.itca.timetable.repository.ClassroomRepository;
import com.itca.timetable.repository.FacultyAvailabilityRepository;
import com.itca.timetable.repository.FacultyRepository;
import com.itca.timetable.repository.FacultySubjectRepository;
import com.itca.timetable.repository.SubjectRepository;
import com.itca.timetable.repository.TimeSlotRepository;
import com.itca.timetable.repository.TeachingAssignmentRepository;
import com.itca.timetable.repository.TimetableEntryRepository;
import com.itca.timetable.repository.TimetableGenerationRepository;
import com.itca.timetable.entity.TeachingAssignment;
import com.itca.timetable.service.scheduler.SolverInput;
import com.itca.timetable.service.scheduler.SolverResult;
import com.itca.timetable.service.scheduler.TimetableSolver;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * One scheduling engine for both modes.
 *
 *  INDIVIDUAL    : one class is the solver variable set; every other live
 *                  timetable of the session is a fixed, protected constraint.
 *  WHOLE_COLLEGE : all selected classes are solved together.
 *
 * Safety rules:
 *  - Nothing is written until the solver result passes the independent
 *    ConflictDetectionService (checked against the other live timetables too).
 *  - A failed run only adds a FAILED history row. Live timetables are untouched.
 *  - A class that already has a live timetable is replaced only when
 *    replaceExisting = true. The old one is archived, not deleted.
 *  - Replacing happens in ONE transaction. The database also refuses any
 *    faculty/room/class double booking between live entries (uk_active_*).
 */
@Service
public class TimetableGenerationService {

    private static final Logger log =
            LoggerFactory.getLogger(TimetableGenerationService.class);

    /** Everything decided before the solver starts. */
    private record Plan(
            SolverInput input,
            List<Long> scopeIds,
            List<String> scopeCodes,
            List<ConflictDetectionService.EntryRecord> external
    ) { }

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final TransactionTemplate readTx;
    private final TransactionTemplate writeTx;

    private final SolverProperties solverProperties;
    private final ConflictDetectionService conflictService;
    private final TimeSlotRepository timeSlotRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final AcademicClassRepository classRepository;
    private final FacultyRepository facultyRepository;
    private final FacultySubjectRepository facultySubjectRepository;
    private final FacultyAvailabilityRepository availabilityRepository;
    private final ClassroomRepository classroomRepository;
    private final SubjectRepository subjectRepository;
    private final TimetableGenerationRepository generationRepository;
    private final TimetableEntryRepository entryRepository;
    private final ClassTimetableRepository classTimetableRepository;
    private final TeachingAssignmentRepository teachingAssignmentRepository;
    private final ReadinessService readinessService;

    @Value("${itca.timetable.active-slot-config:SAMPLE_2026}")
    private String activeSlotConfig;

    public TimetableGenerationService(
            PlatformTransactionManager transactionManager,
            SolverProperties solverProperties,
            ConflictDetectionService conflictService,
            TimeSlotRepository timeSlotRepository,
            ClassSubjectRepository classSubjectRepository,
            AcademicClassRepository classRepository,
            FacultyRepository facultyRepository,
            FacultySubjectRepository facultySubjectRepository,
            FacultyAvailabilityRepository availabilityRepository,
            ClassroomRepository classroomRepository,
            SubjectRepository subjectRepository,
            TimetableGenerationRepository generationRepository,
            TimetableEntryRepository entryRepository,
            ClassTimetableRepository classTimetableRepository,
            TeachingAssignmentRepository teachingAssignmentRepository,
            ReadinessService readinessService
    ) {
        this.readTx = new TransactionTemplate(transactionManager);
        this.readTx.setReadOnly(true);

        this.writeTx = new TransactionTemplate(transactionManager);

        this.solverProperties = solverProperties;
        this.conflictService = conflictService;
        this.timeSlotRepository = timeSlotRepository;
        this.classSubjectRepository = classSubjectRepository;
        this.classRepository = classRepository;
        this.facultyRepository = facultyRepository;
        this.facultySubjectRepository = facultySubjectRepository;
        this.availabilityRepository = availabilityRepository;
        this.classroomRepository = classroomRepository;
        this.subjectRepository = subjectRepository;
        this.generationRepository = generationRepository;
        this.entryRepository = entryRepository;
        this.classTimetableRepository = classTimetableRepository;
        this.teachingAssignmentRepository = teachingAssignmentRepository;
        this.readinessService = readinessService;
    }

    public GenerationResultDto generate(GenerateRequest request) {

        // One generation at a time inside this application instance.
        // The uk_active_* database constraints are the second line of defence.
        if (!running.compareAndSet(false, true)) {
            throw new ConflictException(
                    "A timetable generation is already running. Wait for it to finish."
            );
        }

        try {
            return run(request);
        } finally {
            running.set(false);
        }
    }

    private GenerationResultDto run(GenerateRequest request) {

        String session = request.academicSession().trim();
        GenerationMode mode = request.effectiveMode();

        // Hard gate: do not start the CSP solver when mandatory data is missing.
        var readiness = readinessService.analyze(
                session, mode, request.classIds(), request.programId());
        if (!readiness.ready()) {
            String summary = readiness.errors().stream()
                    .map(e -> e.code() + ": " + e.message())
                    .reduce((a, b) -> a + " | " + b)
                    .orElse("Data is incomplete.");
            throw new BusinessRuleException(
                    "Generation blocked by readiness check ("
                            + readiness.errors().size() + " error(s)). "
                            + summary
                            + " Call GET /api/timetables/readiness for the full report.");
        }

        Plan plan = readTx.execute(status -> plan(session, mode, request));

        SolverResult result = new TimetableSolver(plan.input()).solve();

        if (!result.success()) {
            return saveFailure(
                    session, mode, plan, result,
                    result.reasonCode(),
                    result.message(),
                    result.blockingSessions().stream()
                            .map(b -> new BlockingSessionDto(b.sessionKey(), b.reason()))
                            .toList()
            );
        }

        // Independent validation: new entries + all other live timetables.
        List<ConflictDetectionService.EntryRecord> records = toRecords(result);

        List<ConflictDto> violations = conflictService.validate(
                records, new HashSet<>(plan.scopeIds()), plan.external());

        if (!violations.isEmpty()) {

            log.error("Solver output failed independent validation: {} violation(s)",
                    violations.size());

            List<BlockingSessionDto> blocking = violations.stream()
                    .limit(5)
                    .map(v -> new BlockingSessionDto(v.code(), v.message()))
                    .toList();

            return saveFailure(
                    session, mode, plan, result,
                    "VALIDATION_FAILED",
                    "The generated timetable failed independent validation with "
                            + violations.size()
                            + " violation(s), so it was NOT saved.",
                    blocking
            );
        }

        try {
            return saveSuccess(session, mode, plan, result, records);
        } catch (DataIntegrityViolationException ex) {

            // The transaction was rolled back, so live timetables are unchanged.
            log.warn("Save rejected by a database constraint: {}",
                    ex.getMostSpecificCause().getMessage());

            return saveFailure(
                    session, mode, plan, result,
                    "SAVE_CONFLICT",
                    "The database rejected the timetable because another change "
                            + "booked the same faculty, room or class at the same time. "
                            + "Nothing was saved. Please run the generation again.",
                    List.of()
            );
        }
    }

    // ------------------------------------------------------------
    // Planning: scope, protection of live timetables, solver input
    // ------------------------------------------------------------

    private Plan plan(String session, GenerationMode mode, GenerateRequest request) {

        List<AcademicClass> scope = resolveScope(mode, request.classIds(), request.programId());

        List<Long> scopeIds = scope.stream().map(AcademicClass::getId).toList();

        List<String> scopeCodes = scope.stream()
                .map(TimetableDtoMapper::classCode)
                .toList();

        // Protect approved (live) timetables.
        List<ClassTimetable> live =
                classTimetableRepository.findActiveBySessionAndClassIds(session, scopeIds);

        if (!live.isEmpty() && !request.replace()) {

            String names = live.stream()
                    .map(c -> TimetableDtoMapper.classCode(c.getAcademicClass()))
                    .sorted()
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("");

            throw new ConflictException(
                    "These classes already have an active timetable for session "
                            + session + ": " + names
                            + ". Nothing was changed. Send replaceExisting=true to replace them "
                            + "(the old timetable is kept as history)."
            );
        }

        // Other live timetables = resources the solver must not touch.
        List<TimetableEntry> otherEntries =
                entryRepository.findDetailedActiveBySessionExcludingClasses(session, scopeIds);

        List<ConflictDetectionService.EntryRecord> external = otherEntries.stream()
                .map(ConflictDetectionService::toRecord)
                .toList();

        List<SolverInput.ExternalBooking> bookings = otherEntries.stream()
                .map(e -> new SolverInput.ExternalBooking(
                        e.getFaculty().getId(),
                        e.getClassroom().getId(),
                        e.getTimeSlot().getId()))
                .toList();

        SolverInput input = buildInput(scope, bookings);

        return new Plan(input, scopeIds, scopeCodes, external);
    }

    private List<AcademicClass> resolveScope(
            GenerationMode mode, List<Long> classIds, Long programId) {

        boolean selected = classIds != null && !classIds.isEmpty();

        if (mode == GenerationMode.INDIVIDUAL) {
            Set<Long> distinct = selected ? new LinkedHashSet<>(classIds) : Set.of();
            if (distinct.size() != 1) {
                throw new BusinessRuleException(
                        "Individual generation needs exactly one class in classIds.");
            }
        }

        if (mode == GenerationMode.PROGRAM) {
            if (programId == null) {
                throw new BusinessRuleException(
                        "PROGRAM mode requires programId. "
                                + "All classes of that program will be generated together. "
                                + "Other programs' active timetables are protected.");
            }
            List<AcademicClass> byProgram = new ArrayList<>(
                    classRepository.findByProgramId(programId));
            if (byProgram.isEmpty()) {
                throw new BusinessRuleException(
                        "Program " + programId + " has no classes to schedule.");
            }
            // Optional further filter by classIds within the program
            if (selected) {
                Set<Long> wanted = new LinkedHashSet<>(classIds);
                byProgram.removeIf(c -> !wanted.contains(c.getId()));
                if (byProgram.isEmpty()) {
                    throw new BusinessRuleException(
                            "None of the given classIds belong to program " + programId + ".");
                }
            }
            byProgram.sort(Comparator.comparing(TimetableDtoMapper::classCode));
            return byProgram;
        }

        List<AcademicClass> classes;

        if (!selected) {
            classes = new ArrayList<>(classRepository.findAll());
        } else {
            classes = new ArrayList<>();
            for (Long id : new LinkedHashSet<>(classIds)) {
                classes.add(classRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException("Class", id)));
            }
        }

        if (classes.isEmpty()) {
            throw new BusinessRuleException("There are no classes to schedule.");
        }

        classes.sort(Comparator.comparing(TimetableDtoMapper::classCode));
        return classes;
    }

    // ------------------------------------------------------------
    // Saving a successful timetable
    // ------------------------------------------------------------

    private GenerationResultDto saveSuccess(
            String session,
            GenerationMode mode,
            Plan plan,
            SolverResult result,
            List<ConflictDetectionService.EntryRecord> records
    ) {

        Long id = writeTx.execute(status -> {

            // 1. Retire the live timetables of the selected classes.
            List<ClassTimetable> old =
                    classTimetableRepository.findActiveBySessionAndClassIds(
                            session, plan.scopeIds());

            old.forEach(ClassTimetable::archive);
            classTimetableRepository.saveAllAndFlush(old);

            entryRepository.deactivate(session, plan.scopeIds());

            // 2. New generation row.
            TimetableGeneration g = new TimetableGeneration();

            g.setAcademicSession(session);
            g.setStatus(GenerationStatus.SUCCESS);
            g.setActiveKey(null);
            g.setMode(mode);
            g.setScopeNote("Classes: " + String.join(", ", plan.scopeCodes()));
            g.setTotalSessions(result.totalSessions());
            g.setScheduledSessions(result.scheduledSessions());
            g.setSolverNodes(result.nodes());
            g.setDurationMs(result.durationMs());

            g = generationRepository.save(g);

            // 3. New live entries.
            List<TimetableEntry> rows = new ArrayList<>();
            Map<Long, Integer> perClass = new LinkedHashMap<>();

            for (ConflictDetectionService.EntryRecord r : records) {

                TimetableEntry e = new TimetableEntry();

                e.setGeneration(g);
                e.setAcademicClass(classRepository.getReferenceById(r.classId()));
                e.setSubject(subjectRepository.getReferenceById(r.subjectId()));
                e.setFaculty(facultyRepository.getReferenceById(r.facultyId()));
                e.setClassroom(classroomRepository.getReferenceById(r.roomId()));
                e.setTimeSlot(timeSlotRepository.getReferenceById(r.slotId()));

                e.setSessionType(r.sessionType());
                e.setBatchNo(r.batchNo());
                e.setBlockId(r.blockId());
                e.setActiveSession(session);

                rows.add(e);
                perClass.merge(r.classId(), 1, Integer::sum);
            }

            entryRepository.saveAll(rows);

            // 4. One live class timetable per class that received entries.
            List<ClassTimetable> created = new ArrayList<>();

            for (Map.Entry<Long, Integer> c : perClass.entrySet()) {
                created.add(new ClassTimetable(
                        g,
                        classRepository.getReferenceById(c.getKey()),
                        session,
                        c.getValue()));
            }

            classTimetableRepository.saveAll(created);

            return g.getId();
        });

        return new GenerationResultDto(
                id,
                GenerationStatus.SUCCESS,
                result.totalSessions(),
                result.scheduledSessions(),
                result.totalPeriods(),
                result.nodes(),
                result.durationMs(),
                null,
                null,
                List.of(),
                mode,
                plan.scopeCodes()
        );
    }

    // ------------------------------------------------------------
    // Saving a failed generation (history only, nothing becomes live)
    // ------------------------------------------------------------

    private GenerationResultDto saveFailure(
            String session,
            GenerationMode mode,
            Plan plan,
            SolverResult result,
            String code,
            String message,
            List<BlockingSessionDto> blocking
    ) {

        ReportDto report = new ReportDto(code, message, blocking);

        Long id = writeTx.execute(status -> {

            TimetableGeneration g = new TimetableGeneration();

            g.setAcademicSession(session);
            g.setStatus(GenerationStatus.FAILED);
            g.setActiveKey(null);
            g.setMode(mode);
            g.setScopeNote("Classes: " + String.join(", ", plan.scopeCodes()));

            g.setTotalSessions(result.totalSessions());
            g.setScheduledSessions(0);
            g.setSolverNodes(result.nodes());
            g.setDurationMs(result.durationMs());
            g.setReport(ReportCodec.encode(report));

            return generationRepository.save(g).getId();
        });

        return new GenerationResultDto(
                id,
                GenerationStatus.FAILED,
                result.totalSessions(),
                0,
                0,
                result.nodes(),
                result.durationMs(),
                code,
                message,
                blocking,
                mode,
                plan.scopeCodes()
        );
    }

    // ------------------------------------------------------------
    // Solver result -> database entry records
    // ------------------------------------------------------------

    private List<ConflictDetectionService.EntryRecord> toRecords(SolverResult result) {

        List<ConflictDetectionService.EntryRecord> records = new ArrayList<>();

        for (SolverResult.Assignment a : result.assignments()) {

            for (Long slotId : a.slotIds()) {

                records.add(new ConflictDetectionService.EntryRecord(
                        a.session().classId(),
                        a.session().subjectId(),
                        a.facultyId(),
                        a.roomId(),
                        slotId,
                        a.session().type(),
                        a.session().batchNo(),
                        a.session().index() + 1
                ));
            }
        }

        return records;
    }

    // ------------------------------------------------------------
    // Database -> plain solver input (only the selected classes)
    // ------------------------------------------------------------

    private SolverInput buildInput(
            List<AcademicClass> scope,
            List<SolverInput.ExternalBooking> bookings
    ) {

        // Use only one coherent timetable configuration. Mixing LEGACY and
        // SAMPLE_2026 creates duplicate day/period positions in the solver.
        List<SolverInput.SlotInfo> slots =
                timeSlotRepository.findByConfigurationKey(activeSlotConfig).stream()
                        .map(t -> new SolverInput.SlotInfo(
                                t.getId(),
                                t.getDayOfWeek().getValue() - 1,
                                t.getPeriodNumber(),
                                t.getSlotType() == SlotType.TEACHING
                        ))
                        .toList();
        if (slots.isEmpty()) {
            throw new BusinessRuleException(
                    "No time slots found for active configuration '" + activeSlotConfig
                            + "'. Check itca.timetable.active-slot-config and time_slots data.");
        }

        Set<Long> scopeIds = new HashSet<>();
        scope.forEach(c -> scopeIds.add(c.getId()));

        Map<Long, List<SolverInput.SubjectInfo>> subjectsByClass = new HashMap<>();

        for (ClassSubject link : classSubjectRepository.findAll()) {

            Long classId = link.getAcademicClass().getId();

            if (!scopeIds.contains(classId)) {
                continue;
            }

            Subject s = link.getSubject();

            if (!s.isSchedulable()) {
                continue;
            }

            subjectsByClass.computeIfAbsent(classId, k -> new ArrayList<>())
                    .add(new SolverInput.SubjectInfo(
                            s.getId(),
                            s.getCode(),
                            s.getLectureHours(),
                            s.getTutorialHours(),
                            s.getPracticalHours(),
                            s.isRequiresLab()
                    ));
        }

        List<SolverInput.ClassInfo> classes = new ArrayList<>();

        for (AcademicClass c : scope) {

            List<SolverInput.SubjectInfo> subjects =
                    new ArrayList<>(subjectsByClass.getOrDefault(c.getId(), List.of()));

            subjects.sort(Comparator.comparing(SolverInput.SubjectInfo::code));

            Classroom home = c.getHomeClassroom();

            classes.add(new SolverInput.ClassInfo(
                    c.getId(),
                    TimetableDtoMapper.classCode(c),
                    c.getStudentStrength(),
                    c.getBatchCount(),
                    home == null ? null : home.getId(),
                    subjects
            ));
        }

        // Theory (lecture, tutorial) and practical eligibility are kept apart.
        Map<Long, Set<Long>> eligible = new HashMap<>();
        Map<Long, Set<Long>> practicalEligible = new HashMap<>();

        for (FacultySubject l : facultySubjectRepository.findAll()) {
            Long facultyId = l.getFaculty().getId();

            if (l.isCanTeachTheory()) {
                eligible.computeIfAbsent(facultyId, k -> new HashSet<>())
                        .add(l.getSubject().getId());
            }
            if (l.isCanTeachPractical()) {
                practicalEligible.computeIfAbsent(facultyId, k -> new HashSet<>())
                        .add(l.getSubject().getId());
            }
        }

        // UNAVAILABLE = hard, PREFERRED = soft, FIXED = hard (only for the selected classes).
        Map<Long, Set<Long>> unavailable = new HashMap<>();
        Map<Long, Set<Long>> preferred = new HashMap<>();
        List<SolverInput.FixedSlot> fixedSlots = new ArrayList<>();

        for (FacultyAvailability a : availabilityRepository.findAll()) {
            Long facultyId = a.getFaculty().getId();
            Long slotId = a.getTimeSlot().getId();

            switch (a.getAvailabilityType()) {
                case UNAVAILABLE -> unavailable
                        .computeIfAbsent(facultyId, k -> new HashSet<>()).add(slotId);

                case PREFERRED -> preferred
                        .computeIfAbsent(facultyId, k -> new HashSet<>()).add(slotId);

                case FIXED -> {
                    if (a.getAcademicClass() != null
                            && a.getSubject() != null
                            && a.getSessionType() != null
                            && scopeIds.contains(a.getAcademicClass().getId())) {

                        fixedSlots.add(new SolverInput.FixedSlot(
                                a.getAcademicClass().getId(),
                                a.getSubject().getId(),
                                a.getSessionType(),
                                a.getBatchNo() == null ? 0 : a.getBatchNo(),
                                facultyId,
                                slotId));
                    }
                }
            }
        }

        List<Faculty> facultyEntities = new ArrayList<>(facultyRepository.findAll());
        facultyEntities.sort(Comparator.comparing(Faculty::getEmployeeCode));

        List<SolverInput.FacultyInfo> faculty = new ArrayList<>();

        for (Faculty f : facultyEntities) {
            faculty.add(new SolverInput.FacultyInfo(
                    f.getId(),
                    f.getEmployeeCode(),
                    f.getMaxWeeklyPeriods(),
                    f.isActive(),
                    eligible.getOrDefault(f.getId(), Set.of()),
                    unavailable.getOrDefault(f.getId(), Set.of()),
                    practicalEligible.getOrDefault(f.getId(), Set.of()),
                    preferred.getOrDefault(f.getId(), Set.of())
            ));
        }

        List<Classroom> roomEntities = new ArrayList<>(classroomRepository.findAll());
        roomEntities.sort(Comparator.comparing(Classroom::getRoomCode));

        List<SolverInput.RoomInfo> rooms = new ArrayList<>();

        for (Classroom r : roomEntities) {
            Long dedicatedId = r.getDedicatedClass() == null
                    ? null : r.getDedicatedClass().getId();
            rooms.add(new SolverInput.RoomInfo(
                    r.getId(),
                    r.getRoomCode(),
                    r.getRoomType(),
                    r.getCapacity(),
                    r.isAvailable(),
                    r.getAllocationPolicy().name(),
                    dedicatedId,
                    r.isAllowFallback()
            ));
        }

        // Coordinator teaching assignments for the scoped classes.
        List<SolverInput.TeachingAssignmentInfo> teachingAssignments = new ArrayList<>();
        List<TeachingAssignment> tas =
                teachingAssignmentRepository.findAllByAcademicClassIds(
                        new ArrayList<>(scopeIds));
        for (TeachingAssignment ta : tas) {
            teachingAssignments.add(new SolverInput.TeachingAssignmentInfo(
                    ta.getAcademicClass().getId(),
                    ta.getSubject().getId(),
                    ta.getSessionType(),
                    ta.getBatchNo(),
                    ta.getFaculty().getId(),
                    ta.getWeeklyHours()
            ));
        }

        return new SolverInput(
                slots,
                classes,
                faculty,
                rooms,
                solverProperties.timeLimitSeconds(),
                solverProperties.nodeLimit(),
                bookings,
                fixedSlots,
                teachingAssignments
        );
    }
}
