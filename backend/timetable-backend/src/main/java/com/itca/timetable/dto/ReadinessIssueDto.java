package com.itca.timetable.dto;

/**
 * One problem discovered by the readiness analyzer.
 * severity: ERROR = blocks generation, WARNING = generation can proceed but is risky.
 */
public record ReadinessIssueDto(
        String code,
        String severity,
        String entity,
        String entityKey,
        String message
) {
}
