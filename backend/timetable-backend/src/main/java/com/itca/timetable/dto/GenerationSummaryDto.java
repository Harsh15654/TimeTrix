package com.itca.timetable.dto;

import com.itca.timetable.enums.GenerationMode;
import com.itca.timetable.enums.GenerationStatus;
import java.time.LocalDateTime;
import java.util.List;

public record GenerationSummaryDto(
        Long id,
        String academicSession,
        GenerationStatus status,
        boolean active,
        LocalDateTime generatedAt,
        int totalSessions,
        int scheduledSessions,
        long durationMs,
        GenerationMode mode,
        int classCount,
        int activeClassCount,
        List<String> classCodes) {
}