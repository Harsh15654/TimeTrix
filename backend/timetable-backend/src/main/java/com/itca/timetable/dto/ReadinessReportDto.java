package com.itca.timetable.dto;

import java.util.List;

/**
 * Pre-generation readiness report.
 * ready = true only when there are zero ERROR-severity issues.
 */
public record ReadinessReportDto(
        boolean ready,
        String academicSession,
        String mode,
        List<Long> classIds,
        int classCount,
        int subjectLinkCount,
        int teachingAssignmentCount,
        int totalRequiredSessionsEstimate,
        List<ReadinessIssueDto> errors,
        List<ReadinessIssueDto> warnings
) {
}
