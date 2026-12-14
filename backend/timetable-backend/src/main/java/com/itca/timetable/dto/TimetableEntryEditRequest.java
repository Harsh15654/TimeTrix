package com.itca.timetable.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Manual edit of a live timetable entry.
 * Only faculty, classroom and/or time slot may change.
 * Class, subject, session type and batch stay fixed (those are staffing decisions).
 *
 * dryRun=true: validate only, do not save.
 */
public record TimetableEntryEditRequest(
        Long facultyId,
        Long classroomId,
        Long timeSlotId,
        Boolean dryRun
) {
    public boolean isDryRun() {
        return Boolean.TRUE.equals(dryRun);
    }
}
