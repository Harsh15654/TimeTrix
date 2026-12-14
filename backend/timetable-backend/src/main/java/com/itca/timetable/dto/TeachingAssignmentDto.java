package com.itca.timetable.dto;

import com.itca.timetable.enums.SessionType;

public record TeachingAssignmentDto(
        Long id,
        Long classId,
        String classCode,
        Long subjectId,
        String subjectCode,
        String subjectName,
        Long facultyId,
        String facultyCode,
        String facultyName,
        SessionType sessionType,
        int weeklyHours,
        int batchNo,
        String notes
) {
}
