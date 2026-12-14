package com.itca.timetable.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of POST /api/classes and PUT /api/classes/{id}. homeClassroomId and section are optional. */
public record ClassRequest(
        @NotNull(message = "Program is required") Long programId,
        @Min(value = 1, message = "Semester must be at least 1")
        @Max(value = 12, message = "Semester must be at most 12") int semester,
        @Size(max = 10, message = "Section must be at most 10 characters") String section,
        @Min(value = 1, message = "Student strength must be at least 1") int studentStrength,
        @Min(value = 1, message = "At least 1 batch is required")
        @Max(value = 6, message = "At most 6 batches are allowed") int batchCount,
        Long homeClassroomId) {
}
