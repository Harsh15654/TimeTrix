package com.itca.timetable.dto;

import java.util.List;

/**
 * Result of a manual edit (or dry-run).
 * applied=false when dryRun or when conflicts were found.
 */
public record TimetableEntryEditResultDto(
        boolean applied,
        boolean dryRun,
        TimetableEntryDto entry,
        List<ConflictDto> conflicts,
        String message
) {
}
