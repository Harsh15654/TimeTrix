package com.itca.timetable.dto;

import com.itca.timetable.enums.GenerationMode;
import com.itca.timetable.enums.GenerationStatus;
import java.util.List;

public record GenerationResultDto(
        Long generationId,
        GenerationStatus status,
        int totalSessions,
        int scheduledSessions,
        int totalPeriods,
        long solverNodes,
        long durationMs,
        String reasonCode,
        String message,
        List<BlockingSessionDto> blockingSessions,
        GenerationMode mode,
        List<String> classCodes) {
}