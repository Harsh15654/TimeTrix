package com.itca.timetable.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Body of PUT /api/faculty/{id}/subjects and PUT /api/classes/{id}/subjects. Empty list clears all. */
public record SubjectIdsRequest(@NotNull(message = "subjectIds is required") List<Long> subjectIds) {
}
