package com.itca.timetable.dto;

import com.itca.timetable.enums.ClassTimetableStatus;
import com.itca.timetable.enums.GenerationMode;
import java.time.LocalDateTime;

public record ClassTimetableDto(
        Long id,
        Long generationId,
        Long classId,
        String classCode,
        String academicSession,
        ClassTimetableStatus status,
        boolean active,
        int entryCount,
        GenerationMode mode,
        LocalDateTime activatedAt) {
}