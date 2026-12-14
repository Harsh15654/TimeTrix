package com.itca.timetable.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of POST /api/programs and PUT /api/programs/{id}. */
public record ProgramRequest(
        @NotNull(message = "Department is required") Long departmentId,
        @NotBlank(message = "Program code is required")
        @Size(max = 20, message = "Program code must be at most 20 characters") String code,
        @NotBlank(message = "Program name is required")
        @Size(max = 100, message = "Program name must be at most 100 characters") String name,
        @Min(value = 1, message = "Duration must be at least 1 semester")
        @Max(value = 12, message = "Duration must be at most 12 semesters") int durationSemesters) {
}
