package com.itca.timetable.dto;

import com.itca.timetable.enums.GenerationMode;
import com.itca.timetable.enums.GenerationStatus;
import java.time.LocalDateTime;
import java.util.List;

public record GenerationDetailDto(
        Long id,
        String academicSession,
        GenerationStatus status,
        boolean active,
        LocalDateTime generatedAt,
        int totalSessions,
        int scheduledSessions,
        long durationMs,
        long solverNodes,
        ReportDto report,
        GenerationMode mode,
        String scopeNote,
        List<String> classCodes,
        List<String> activeClassCodes) {
}