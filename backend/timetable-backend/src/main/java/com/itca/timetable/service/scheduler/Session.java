package com.itca.timetable.service.scheduler;

import com.itca.timetable.enums.RoomType;
import com.itca.timetable.enums.SessionType;

/**
 * One scheduling unit (a single lecture, tutorial slot, or practical block).
 *
 * forcedFacultyId: when non-null the solver must use exactly this faculty.
 * This comes from a coordinator TeachingAssignment. The solver is not allowed
 * to pick another eligible faculty.
 */
public record Session(
        int index,
        String key,
        int classIdx,
        long classId,
        String classCode,
        long subjectId,
        String subjectCode,
        SessionType type,
        int batchNo,
        int blockSize,
        RoomType roomType,
        int requiredCapacity,
        Long homeRoomId,
        int groupIdx,
        int facGroupIdx,
        Long forcedFacultyId) {
}
