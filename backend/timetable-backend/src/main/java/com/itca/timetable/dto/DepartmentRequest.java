package com.itca.timetable.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/departments and PUT /api/departments/{id}. */
public record DepartmentRequest(
        @NotBlank(message = "Department code is required")
        @Size(max = 20, message = "Department code must be at most 20 characters") String code,
        @NotBlank(message = "Department name is required")
        @Size(max = 100, message = "Department name must be at most 100 characters") String name) {
}
