package com.itca.timetable.service.scheduler;

import com.itca.timetable.enums.RoomType;
import com.itca.timetable.enums.SessionType;
import java.util.List;
import java.util.Set;

/**
 * Everything the solver needs, as plain data.
 *
 * externalBookings = periods already used by OTHER live timetables of the
 * same academic session (classes that are not being generated now).
 *
 * fixedSlots = FIXED faculty rules: a session of class + subject + type + batch
 * must be taught by this faculty starting in this slot (hard constraint).
 *
 * teachingAssignments = coordinator decisions: which faculty is responsible
 * for which (class, subject, sessionType, batch). When present the solver
 * must use that faculty; it must not pick another eligible faculty.
 */
public record SolverInput(
        List<SlotInfo> slots,
        List<ClassInfo> classes,
        List<FacultyInfo> faculty,
        List<RoomInfo> rooms,
        int timeLimitSeconds,
        long nodeLimit,
        List<ExternalBooking> externalBookings,
        List<FixedSlot> fixedSlots,
        List<TeachingAssignmentInfo> teachingAssignments) {

    public SolverInput {
        externalBookings = externalBookings == null ? List.of() : externalBookings;
        fixedSlots = fixedSlots == null ? List.of() : fixedSlots;
        teachingAssignments = teachingAssignments == null ? List.of() : teachingAssignments;
    }

    /** 8-argument form: no teaching assignments. */
    public SolverInput(List<SlotInfo> slots, List<ClassInfo> classes,
                       List<FacultyInfo> faculty, List<RoomInfo> rooms,
                       int timeLimitSeconds, long nodeLimit,
                       List<ExternalBooking> externalBookings,
                       List<FixedSlot> fixedSlots) {
        this(slots, classes, faculty, rooms, timeLimitSeconds, nodeLimit,
                externalBookings, fixedSlots, List.of());
    }

    /** 7-argument form: no fixed slots, no teaching assignments. */
    public SolverInput(List<SlotInfo> slots, List<ClassInfo> classes,
                       List<FacultyInfo> faculty, List<RoomInfo> rooms,
                       int timeLimitSeconds, long nodeLimit,
                       List<ExternalBooking> externalBookings) {
        this(slots, classes, faculty, rooms, timeLimitSeconds, nodeLimit,
                externalBookings, List.of(), List.of());
    }

    /** 6-argument form: no external bookings, no fixed slots, no teaching assignments. */
    public SolverInput(List<SlotInfo> slots, List<ClassInfo> classes,
                       List<FacultyInfo> faculty, List<RoomInfo> rooms,
                       int timeLimitSeconds, long nodeLimit) {
        this(slots, classes, faculty, rooms, timeLimitSeconds, nodeLimit,
                List.of(), List.of(), List.of());
    }

    public record SlotInfo(long id, int dayIndex, int period, boolean teaching) { }

    public record SubjectInfo(long id, String code, int lectureHours, int tutorialHours,
                              int practicalHours, boolean requiresLab) { }

    public record ClassInfo(long id, String code, int strength, int batchCount,
                            Long homeRoomId, List<SubjectInfo> subjects) { }

    /**
     * eligibleSubjectIds          = subjects taught as THEORY (lectures and tutorials)
     * practicalSubjectIds         = subjects taught as PRACTICAL (lab)
     * unavailableSlotIds          = hard: cannot teach
     * preferredSlotIds            = soft: the solver tries these first
     */
    public record FacultyInfo(long id, String code, int maxWeeklyPeriods, boolean active,
                              Set<Long> eligibleSubjectIds, Set<Long> unavailableSlotIds,
                              Set<Long> practicalSubjectIds, Set<Long> preferredSlotIds) {

        /** Old 6-argument form: the same subjects for theory and practical, no preferences. */
        public FacultyInfo(long id, String code, int maxWeeklyPeriods, boolean active,
                           Set<Long> eligibleSubjectIds, Set<Long> unavailableSlotIds) {
            this(id, code, maxWeeklyPeriods, active, eligibleSubjectIds,
                    unavailableSlotIds, eligibleSubjectIds, Set.of());
        }
    }

    /**
     * allocationPolicy: DEDICATED / HOME_PREFERRED / SHARED
     * dedicatedClassId: owner class when policy is DEDICATED (nullable)
     * allowFallback: whether other rooms may be used when this dedicated room is busy
     */
    public record RoomInfo(
            long id,
            String code,
            RoomType type,
            int capacity,
            boolean available,
            String allocationPolicy,
            Long dedicatedClassId,
            boolean allowFallback) {

        /** Backward-compatible constructor (SHARED, no owner). */
        public RoomInfo(long id, String code, RoomType type, int capacity, boolean available) {
            this(id, code, type, capacity, available, "SHARED", null, true);
        }
    }

    /** One occupied period of another live timetable. */
    public record ExternalBooking(long facultyId, long roomId, long slotId) { }

    /** batchNo is 0 for a lecture. For a practical, slotId is the first period of the block. */
    public record FixedSlot(long classId, long subjectId, SessionType type, int batchNo,
                            long facultyId, long slotId) { }

    /**
     * Coordinator teaching assignment.
     * batchNo = 0 means whole class / all batches for that session type.
     * When batchNo = 0 for TUTORIAL/PRACTICAL the same faculty is forced
     * for every batch of that subject+type.
     */
    public record TeachingAssignmentInfo(
            long classId,
            long subjectId,
            SessionType sessionType,
            int batchNo,
            long facultyId,
            int weeklyHours) { }
}
