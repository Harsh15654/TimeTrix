
package com.itca.timetable.dto;

import com.itca.timetable.enums.SessionType;
import java.time.DayOfWeek;

public record TimetableEntryDto(
        Long id,
        int periodNumber,
        DayOfWeek dayOfWeek,
        String startTime,
        String endTime,
        Long classId,
        String classCode,
        String subjectCode,
        SessionType sessionType,
        int batchNo,
        int blockId,
        String facultyCode,
        String classroomCode) {
}
