
package com.itca.timetable.service;

import com.itca.timetable.dto.ConflictDto;
import com.itca.timetable.dto.TimetableDtoMapper;
import com.itca.timetable.entity.AcademicClass;
import com.itca.timetable.entity.Classroom;
import com.itca.timetable.entity.Faculty;
import com.itca.timetable.entity.FacultyAvailability;
import com.itca.timetable.entity.FacultySubject;
import com.itca.timetable.entity.Subject;
import com.itca.timetable.entity.TimeSlot;
import com.itca.timetable.entity.TimetableEntry;
import com.itca.timetable.enums.AvailabilityType;
import com.itca.timetable.enums.RoomType;
import com.itca.timetable.enums.SessionType;
import com.itca.timetable.enums.SlotType;
import com.itca.timetable.repository.AcademicClassRepository;
import com.itca.timetable.repository.ClassSubjectRepository;
import com.itca.timetable.repository.ClassroomRepository;
import com.itca.timetable.repository.FacultyAvailabilityRepository;
import com.itca.timetable.repository.FacultyRepository;
import com.itca.timetable.repository.FacultySubjectRepository;
import com.itca.timetable.repository.SubjectRepository;
import com.itca.timetable.repository.TimeSlotRepository;
import com.itca.timetable.repository.TimetableEntryRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * INDEPENDENT referee.
 * It checks timetable entries against all hard constraints.
 */
@Service
public class ConflictDetectionService {

    /** One occupied period. A 2-period practical has two records with the same blockId. */
    public record EntryRecord(
            long classId,
            long subjectId,
            long facultyId,
            long roomId,
            long slotId,
            SessionType sessionType,
            int batchNo,
            int blockId
    ) { }

    private record Reference(
            Map<Long, AcademicClass> classes,
            Map<Long, Subject> subjects,
            Map<Long, Faculty> faculty,
            Map<Long, Classroom> rooms,
            Map<Long, TimeSlot> slots,
            Set<String> eligible,            // faculty|subject, theory (lecture, tutorial)
            Set<String> practicalEligible,   // faculty|subject, practical
            Set<String> unavailable,         // faculty|slot, type UNAVAILABLE only
            List<FixedRule> fixed,
            Map<Long, Set<Long>> classSubjects
    ) { }

    /** A FIXED availability rule. */
    private record FixedRule(long classId, long subjectId, SessionType type,
                             int batchNo, long facultyId, long slotId) { }

    private final AcademicClassRepository classRepository;
    private final SubjectRepository subjectRepository;
    private final FacultyRepository facultyRepository;
    private final ClassroomRepository classroomRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final FacultySubjectRepository facultySubjectRepository;
    private final FacultyAvailabilityRepository availabilityRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final TimetableEntryRepository entryRepository;

    public ConflictDetectionService(
            AcademicClassRepository classRepository,
            SubjectRepository subjectRepository,
            FacultyRepository facultyRepository,
            ClassroomRepository classroomRepository,
            TimeSlotRepository timeSlotRepository,
            FacultySubjectRepository facultySubjectRepository,
            FacultyAvailabilityRepository availabilityRepository,
            ClassSubjectRepository classSubjectRepository,
            TimetableEntryRepository entryRepository
    ) {
        this.classRepository = classRepository;
        this.subjectRepository = subjectRepository;
        this.facultyRepository = facultyRepository;
        this.classroomRepository = classroomRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.facultySubjectRepository = facultySubjectRepository;
        this.availabilityRepository = availabilityRepository;
        this.classSubjectRepository = classSubjectRepository;
        this.entryRepository = entryRepository;
    }

    public static EntryRecord toRecord(TimetableEntry e) {
        return new EntryRecord(
                e.getAcademicClass().getId(),
                e.getSubject().getId(),
                e.getFaculty().getId(),
                e.getClassroom().getId(),
                e.getTimeSlot().getId(),
                e.getSessionType(),
                e.getBatchNo(),
                e.getBlockId()
        );
    }

    /**
     * Validate one saved generation.
     * If it still owns live entries, only those are checked, and they are
     * also compared with the live entries of every other class (same session).
     * An archived generation is checked on its own.
     */
    @Transactional(readOnly = true)
    public List<ConflictDto> validateGeneration(Long generationId) {

        List<TimetableEntry> saved =
                entryRepository.findDetailedByGenerationId(generationId);

        List<TimetableEntry> live = saved.stream()
                .filter(e -> e.getActiveSession() != null)
                .toList();

        List<TimetableEntry> checked = live.isEmpty() ? saved : live;

        List<EntryRecord> records =
                checked.stream().map(ConflictDetectionService::toRecord).toList();

        Set<Long> scope = classIdsOf(records);

        List<EntryRecord> external = List.of();

        if (!live.isEmpty() && !scope.isEmpty()) {
            external = entryRepository
                    .findDetailedActiveBySessionExcludingClasses(
                            live.get(0).getActiveSession(), scope)
                    .stream()
                    .map(ConflictDetectionService::toRecord)
                    .toList();
        }

        return validate(records, scope, external);
    }

    /** College-wide check of all LIVE timetables of one academic session. */
    @Transactional(readOnly = true)
    public List<ConflictDto> validateActive(String session) {

        List<EntryRecord> records =
                entryRepository.findDetailedActiveBySession(session)
                        .stream()
                        .map(ConflictDetectionService::toRecord)
                        .toList();

        return validate(records, classIdsOf(records), List.of());
    }

    /** College-wide check of all LIVE timetables, session by session. */
    @Transactional(readOnly = true)
    public List<ConflictDto> validateAllActive() {

        Map<String, List<EntryRecord>> bySession = new LinkedHashMap<>();

        for (TimetableEntry e : entryRepository.findDetailedAllActive()) {
            bySession.computeIfAbsent(e.getActiveSession(), k -> new ArrayList<>())
                    .add(toRecord(e));
        }

        List<ConflictDto> out = new ArrayList<>();

        for (List<EntryRecord> records : bySession.values()) {
            out.addAll(validate(records, classIdsOf(records), List.of()));
        }

        return out;
    }

    private static Set<Long> classIdsOf(List<EntryRecord> records) {
        Set<Long> ids = new HashSet<>();
        records.forEach(r -> ids.add(r.classId()));
        return ids;
    }

    /** Validate entries on their own. Workload is checked for the classes found in them. */
    @Transactional(readOnly = true)
    public List<ConflictDto> validate(List<EntryRecord> entries) {
        return validate(entries, classIdsOf(entries), List.of());
    }

    /**
     * Full validation.
     *
     * @param entries         the NEW entries being checked
     * @param scopeClassIds   classes whose weekly workload must be complete
     * @param externalEntries live entries of OTHER classes; faculty, room and
     *                        faculty weekly load are checked against them too
     *
     * Empty result = valid.
     */
    @Transactional(readOnly = true)
    public List<ConflictDto> validate(
            List<EntryRecord> entries,
            Set<Long> scopeClassIds,
            List<EntryRecord> externalEntries
    ) {

        Reference ref = loadReference();
        List<ConflictDto> out = new ArrayList<>();

        Set<EntryRecord> fresh =
                Collections.newSetFromMap(new IdentityHashMap<>());
        fresh.addAll(entries);

        List<EntryRecord> combined = new ArrayList<>(entries);
        combined.addAll(externalEntries);

        checkEachEntry(entries, ref, out);

        flagDuplicates(
                combined, fresh,
                e -> e.facultyId() + "|" + e.slotId(),
                "FACULTY_DOUBLE_BOOKED",
                "Faculty is booked for",
                ref,
                out
        );

        flagDuplicates(
                combined, fresh,
                e -> e.roomId() + "|" + e.slotId(),
                "ROOM_DOUBLE_BOOKED",
                "Room is booked for",
                ref,
                out
        );

        checkClassOverlaps(entries, ref, out);
        checkPracticalBlocks(entries, ref, out);
        checkWorkload(entries, scopeClassIds, ref, out);
        checkFixedSlots(entries, scopeClassIds, ref, out);
        checkFacultyLoad(combined, fresh, ref, out);

        return out;
    }

    // ------------------------------------------------------------
    // Per-entry rules
    // ------------------------------------------------------------

    private void checkEachEntry(
            List<EntryRecord> entries,
            Reference ref,
            List<ConflictDto> out
    ) {

        for (EntryRecord e : entries) {

            AcademicClass c = ref.classes().get(e.classId());
            Subject s = ref.subjects().get(e.subjectId());
            Faculty f = ref.faculty().get(e.facultyId());
            Classroom r = ref.rooms().get(e.roomId());
            TimeSlot t = ref.slots().get(e.slotId());

            if (c == null || s == null || f == null || r == null || t == null) {
                out.add(make(
                        ref,
                        "INVALID_REFERENCE",
                        "Entry points to a record that does not exist",
                        e
                ));
                continue;
            }

            if (t.getSlotType() != SlotType.TEACHING) {
                out.add(make(
                        ref,
                        "ENTRY_ON_NON_TEACHING_SLOT",
                        s.getCode() + " is placed on a " + t.getSlotType() + " slot",
                        e
                ));
            }

            boolean batchOk = e.sessionType() == SessionType.LECTURE
                    ? e.batchNo() == 0
                    : e.batchNo() >= 1 && e.batchNo() <= c.getBatchCount();

            if (!batchOk) {
                out.add(make(
                        ref,
                        "INVALID_BATCH_NUMBER",
                        "Batch " + e.batchNo()
                                + " is not valid for a " + e.sessionType()
                                + " of " + s.getCode(),
                        e
                ));
            }

            boolean practical = e.sessionType() == SessionType.PRACTICAL;

            Set<String> eligibleSet = practical
                    ? ref.practicalEligible()
                    : ref.eligible();

            if (!eligibleSet.contains(e.facultyId() + "|" + e.subjectId())) {
                out.add(make(
                        ref,
                        "FACULTY_NOT_ELIGIBLE",
                        f.getEmployeeCode() + " is not eligible to teach "
                                + (practical ? "practicals of " : "theory of ")
                                + s.getCode(),
                        e
                ));
            }

            if (ref.unavailable().contains(e.facultyId() + "|" + e.slotId())) {
                out.add(make(
                        ref,
                        "FACULTY_UNAVAILABLE",
                        f.getEmployeeCode() + " is marked unavailable in this slot",
                        e
                ));
            }

            if (!r.isAvailable()) {
                out.add(make(
                        ref,
                        "ROOM_UNAVAILABLE",
                        r.getRoomCode() + " is marked unavailable",
                        e
                ));
            }

            boolean needsLab = e.sessionType() == SessionType.PRACTICAL;
            boolean isLab = r.getRoomType() == RoomType.LAB;

            if (needsLab != isLab) {
                out.add(make(
                        ref,
                        "ROOM_TYPE_MISMATCH",
                        e.sessionType() + " of " + s.getCode()
                                + " cannot be held in " + r.getRoomCode()
                                + " (" + r.getRoomType() + ")",
                        e
                ));
            }

            int needed = e.batchNo() == 0
                    ? c.getStudentStrength()
                    : (c.getStudentStrength()
                    + Math.max(1, c.getBatchCount()) - 1)
                    / Math.max(1, c.getBatchCount());

            if (r.getCapacity() < needed) {
                out.add(make(
                        ref,
                        "ROOM_CAPACITY_EXCEEDED",
                        r.getRoomCode() + " seats " + r.getCapacity()
                                + " but " + needed + " students attend",
                        e
                ));
            }
        }
    }

    // ------------------------------------------------------------
    // Double booking
    // ------------------------------------------------------------

    private void flagDuplicates(
            List<EntryRecord> entries,
            Set<EntryRecord> fresh,
            Function<EntryRecord, String> keyOf,
            String code,
            String what,
            Reference ref,
            List<ConflictDto> out
    ) {

        Map<String, List<EntryRecord>> groups = new LinkedHashMap<>();

        for (EntryRecord e : entries) {
            groups.computeIfAbsent(keyOf.apply(e), k -> new ArrayList<>()).add(e);
        }

        for (List<EntryRecord> g : groups.values()) {

            if (g.size() < 2) {
                continue;
            }

            // Old problems between two already-live timetables are not
            // the fault of the entries being checked now.
            EntryRecord firstFresh = g.stream()
                    .filter(fresh::contains)
                    .findFirst()
                    .orElse(null);

            if (firstFresh == null) {
                continue;
            }

            boolean touchesOtherTimetable =
                    g.stream().anyMatch(e -> !fresh.contains(e));

            out.add(make(
                    ref,
                    code,
                    what + " " + g.size() + " sessions in the same period"
                            + (touchesOtherTimetable
                            ? " (clashes with another active timetable)"
                            : ""),
                    firstFresh
            ));
        }
    }

    /** A whole-class session clashes with anything of that class;
     * batch sessions clash only within the same batch.
     */
    private void checkClassOverlaps(
            List<EntryRecord> entries,
            Reference ref,
            List<ConflictDto> out
    ) {

        Map<String, List<EntryRecord>> groups = new LinkedHashMap<>();

        for (EntryRecord e : entries) {
            groups.computeIfAbsent(
                    e.classId() + "|" + e.slotId(),
                    k -> new ArrayList<>()
            ).add(e);
        }

        for (List<EntryRecord> g : groups.values()) {

            if (g.size() < 2) {
                continue;
            }

            boolean hasWholeClass =
                    g.stream().anyMatch(e -> e.batchNo() == 0);

            if (hasWholeClass) {
                out.add(make(
                        ref,
                        "CLASS_DOUBLE_BOOKED",
                        "A whole-class session overlaps "
                                + (g.size() - 1)
                                + " other session(s) of the same class",
                        g.get(0)
                ));
                continue;
            }

            Map<Integer, Integer> perBatch = new HashMap<>();

            for (EntryRecord e : g) {
                perBatch.merge(e.batchNo(), 1, Integer::sum);
            }

            for (Map.Entry<Integer, Integer> b : perBatch.entrySet()) {
                if (b.getValue() > 1) {
                    out.add(make(
                            ref,
                            "BATCH_DOUBLE_BOOKED",
                            "Batch " + b.getKey() + " has "
                                    + b.getValue()
                                    + " sessions in the same period",
                            g.get(0)
                    ));
                }
            }
        }
    }

    // ------------------------------------------------------------
    // Practical blocks
    // ------------------------------------------------------------

    private void checkPracticalBlocks(
            List<EntryRecord> entries,
            Reference ref,
            List<ConflictDto> out
    ) {

        Map<String, List<EntryRecord>> blocks = new LinkedHashMap<>();

        for (EntryRecord e : entries) {
            if (e.sessionType() == SessionType.PRACTICAL) {
                blocks.computeIfAbsent(
                        e.classId() + "|" + e.blockId(),
                        k -> new ArrayList<>()
                ).add(e);
            }
        }

        for (List<EntryRecord> block : blocks.values()) {

            EntryRecord first = block.get(0);

            if (block.size() != 2) {
                out.add(make(
                        ref,
                        "PRACTICAL_NOT_CONSECUTIVE",
                        "A practical block must have exactly 2 periods but has "
                                + block.size(),
                        first
                ));
                continue;
            }

            EntryRecord second = block.get(1);

            TimeSlot s1 = ref.slots().get(first.slotId());
            TimeSlot s2 = ref.slots().get(second.slotId());

            if (s1 == null || s2 == null) {
                continue;
            }

            final TimeSlot lo =
                    s1.getPeriodNumber() <= s2.getPeriodNumber() ? s1 : s2;

            final TimeSlot hi = lo == s1 ? s2 : s1;

            boolean crossesBreak = ref.slots().values().stream().anyMatch(t ->
                    t.getDayOfWeek() == lo.getDayOfWeek()
                            && t.getPeriodNumber() >= lo.getPeriodNumber()
                            && t.getPeriodNumber() <= hi.getPeriodNumber()
                            && t.getSlotType() != SlotType.TEACHING
            );

            if (lo.getDayOfWeek() != hi.getDayOfWeek()) {
                out.add(make(
                        ref,
                        "PRACTICAL_NOT_CONSECUTIVE",
                        "The two periods of a practical are on different days",
                        first
                ));
                continue;
            }

            if (crossesBreak) {
                out.add(make(
                        ref,
                        "PRACTICAL_CROSSES_BREAK",
                        "A practical block runs across a break or lunch",
                        first
                ));
            } else if (hi.getPeriodNumber() != lo.getPeriodNumber() + 1) {
                out.add(make(
                        ref,
                        "PRACTICAL_NOT_CONSECUTIVE",
                        "The two periods of a practical are not back-to-back",
                        first
                ));
            }

            if (first.facultyId() != second.facultyId()
                    || first.roomId() != second.roomId()) {
                out.add(make(
                        ref,
                        "PRACTICAL_NOT_CONSECUTIVE",
                        "Both periods of a practical must use the same faculty and the same room",
                        first
                ));
            }
        }
    }

    // ------------------------------------------------------------
    // Workload per class
    // ------------------------------------------------------------

    private void checkWorkload(
            List<EntryRecord> entries,
            Set<Long> scopeClassIds,
            Reference ref,
            List<ConflictDto> out
    ) {

        Map<String, Integer> actual = new HashMap<>();

        for (EntryRecord e : entries) {
            actual.merge(
                    workKey(e.classId(), e.subjectId(), e.sessionType(), e.batchNo()),
                    1,
                    Integer::sum
            );
        }

        for (AcademicClass c : ref.classes().values()) {

            if (!scopeClassIds.contains(c.getId())) {
                continue;
            }

            Set<Long> subjectIds =
                    ref.classSubjects().getOrDefault(c.getId(), Set.of());

            for (Long subjectId : subjectIds) {

                Subject s = ref.subjects().get(subjectId);

                if (s == null || !s.isSchedulable()) {
                    continue;
                }

                compare(
                        actual, c, s,
                        SessionType.LECTURE, 0,
                        s.getLectureHours(), out
                );

                for (int b = 1; b <= c.getBatchCount(); b++) {

                    compare(
                            actual, c, s,
                            SessionType.TUTORIAL, b,
                            s.getTutorialHours(), out
                    );

                    compare(
                            actual, c, s,
                            SessionType.PRACTICAL, b,
                            s.getPracticalHours(), out
                    );
                }
            }
        }

        // Anything left over was never part of any class's workload.
        for (Map.Entry<String, Integer> leftover : actual.entrySet()) {

            if (leftover.getValue() <= 0) {
                continue;
            }

            String[] parts = leftover.getKey().split("\\|");

            AcademicClass c =
                    ref.classes().get(Long.parseLong(parts[0]));

            Subject s =
                    ref.subjects().get(Long.parseLong(parts[1]));

            out.add(new ConflictDto(
                    "WORKLOAD_EXCEEDED",
                    "Unplanned sessions: " + leftover.getValue()
                            + " period(s) of "
                            + (s == null ? parts[1] : s.getCode())
                            + " " + parts[2]
                            + " batch " + parts[3]
                            + " are not in the class workload",
                    c == null ? null : TimetableDtoMapper.classCode(c),
                    null,
                    null,
                    null,
                    null
            ));
        }
    }

    private void compare(
            Map<String, Integer> actual,
            AcademicClass c,
            Subject s,
            SessionType type,
            int batch,
            int expected,
            List<ConflictDto> out
    ) {

        String key = workKey(c.getId(), s.getId(), type, batch);

        Integer found = actual.remove(key);
        int got = found == null ? 0 : found;

        String label = TimetableDtoMapper.classCode(c)
                + " " + s.getCode()
                + " " + type
                + (batch == 0 ? "" : " batch " + batch);

        if (got < expected) {
            out.add(new ConflictDto(
                    "WORKLOAD_INCOMPLETE",
                    label + ": scheduled " + got + " of " + expected + " periods",
                    TimetableDtoMapper.classCode(c),
                    null, null, null, null
            ));
        } else if (got > expected) {
            out.add(new ConflictDto(
                    "WORKLOAD_EXCEEDED",
                    label + ": scheduled " + got
                            + " but only " + expected + " are required",
                    TimetableDtoMapper.classCode(c),
                    null, null, null, null
            ));
        }
    }

    private String workKey(
            long classId,
            long subjectId,
            SessionType type,
            int batch
    ) {
        return classId + "|" + subjectId + "|" + type + "|" + batch;
    }

    // ------------------------------------------------------------
    // Faculty weekly load
    // ------------------------------------------------------------

    private void checkFacultyLoad(
            List<EntryRecord> entries,
            Set<EntryRecord> fresh,
            Reference ref,
            List<ConflictDto> out
    ) {

        Map<Long, Integer> load = new LinkedHashMap<>();
        Set<Long> touchedByFresh = new HashSet<>();

        for (EntryRecord e : entries) {
            load.merge(e.facultyId(), 1, Integer::sum);

            if (fresh.contains(e)) {
                touchedByFresh.add(e.facultyId());
            }
        }

        for (Map.Entry<Long, Integer> l : load.entrySet()) {

            if (!touchedByFresh.contains(l.getKey())) {
                continue;
            }

            Faculty f = ref.faculty().get(l.getKey());

            if (f != null && l.getValue() > f.getMaxWeeklyPeriods()) {
                out.add(new ConflictDto(
                        "FACULTY_OVERLOADED",
                        f.getEmployeeCode()
                                + " has " + l.getValue()
                                + " periods (all active timetables) but the weekly maximum is "
                                + f.getMaxWeeklyPeriods(),
                        null,
                        f.getEmployeeCode(),
                        null,
                        null,
                        null
                ));
            }
        }
    }

    // ------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------

    private ConflictDto make(
            Reference ref,
            String code,
            String message,
            EntryRecord e
    ) {

        AcademicClass c = ref.classes().get(e.classId());
        Faculty f = ref.faculty().get(e.facultyId());
        Classroom r = ref.rooms().get(e.roomId());
        TimeSlot t = ref.slots().get(e.slotId());

        return new ConflictDto(
                code,
                message,
                c == null ? null : TimetableDtoMapper.classCode(c),
                f == null ? null : f.getEmployeeCode(),
                r == null ? null : r.getRoomCode(),
                t == null ? null : t.getDayOfWeek(),
                t == null ? null : t.getPeriodNumber()
        );
    }

    /** Every FIXED rule of a class in scope must appear in the timetable. */
    private void checkFixedSlots(
            List<EntryRecord> entries,
            Set<Long> scopeClassIds,
            Reference ref,
            List<ConflictDto> out
    ) {

        for (FixedRule rule : ref.fixed()) {

            if (!scopeClassIds.contains(rule.classId())) {
                continue;
            }

            boolean honoured = entries.stream().anyMatch(e ->
                    e.classId() == rule.classId()
                            && e.subjectId() == rule.subjectId()
                            && e.sessionType() == rule.type()
                            && e.batchNo() == rule.batchNo()
                            && e.facultyId() == rule.facultyId()
                            && e.slotId() == rule.slotId());

            if (!honoured) {
                Faculty f = ref.faculty().get(rule.facultyId());
                Subject sub = ref.subjects().get(rule.subjectId());

                out.add(make(
                        ref,
                        "FIXED_SLOT_NOT_HONOURED",
                        "Fixed slot not respected: "
                                + (f == null ? "faculty" : f.getEmployeeCode())
                                + " must teach "
                                + rule.type() + " of "
                                + (sub == null ? "subject" : sub.getCode())
                                + " in this slot",
                        new EntryRecord(rule.classId(), rule.subjectId(), rule.facultyId(),
                                0L, rule.slotId(), rule.type(), rule.batchNo(), 0)
                ));
            }
        }
    }

    private Reference loadReference() {

        Map<Long, AcademicClass> classes = new HashMap<>();
        classRepository.findAll()
                .forEach(c -> classes.put(c.getId(), c));

        Map<Long, Subject> subjects = new HashMap<>();
        subjectRepository.findAll()
                .forEach(s -> subjects.put(s.getId(), s));

        Map<Long, Faculty> faculty = new HashMap<>();
        facultyRepository.findAll()
                .forEach(f -> faculty.put(f.getId(), f));

        Map<Long, Classroom> rooms = new HashMap<>();
        classroomRepository.findAll()
                .forEach(r -> rooms.put(r.getId(), r));

        Map<Long, TimeSlot> slots = new HashMap<>();
        timeSlotRepository.findAll()
                .forEach(t -> slots.put(t.getId(), t));

        Set<String> eligible = new HashSet<>();
        Set<String> practicalEligible = new HashSet<>();

        for (FacultySubject l : facultySubjectRepository.findAll()) {
            String key = l.getFaculty().getId() + "|" + l.getSubject().getId();

            if (l.isCanTeachTheory()) {
                eligible.add(key);
            }
            if (l.isCanTeachPractical()) {
                practicalEligible.add(key);
            }
        }

        Set<String> unavailable = new HashSet<>();
        List<FixedRule> fixed = new ArrayList<>();

        for (FacultyAvailability a : availabilityRepository.findAll()) {

            if (a.getAvailabilityType() == AvailabilityType.UNAVAILABLE) {
                unavailable.add(a.getFaculty().getId() + "|" + a.getTimeSlot().getId());

            } else if (a.getAvailabilityType() == AvailabilityType.FIXED
                    && a.getAcademicClass() != null
                    && a.getSubject() != null
                    && a.getSessionType() != null) {

                fixed.add(new FixedRule(
                        a.getAcademicClass().getId(),
                        a.getSubject().getId(),
                        a.getSessionType(),
                        a.getBatchNo() == null ? 0 : a.getBatchNo(),
                        a.getFaculty().getId(),
                        a.getTimeSlot().getId()
                ));
            }
        }

        Map<Long, Set<Long>> classSubjects = new HashMap<>();

        classSubjectRepository.findAll().forEach(l ->
                classSubjects.computeIfAbsent(
                        l.getAcademicClass().getId(),
                        k -> new HashSet<>()
                ).add(l.getSubject().getId())
        );

        return new Reference(
                classes,
                subjects,
                faculty,
                rooms,
                slots,
                eligible,
                practicalEligible,
                unavailable,
                fixed,
                classSubjects
        );
    }
}
