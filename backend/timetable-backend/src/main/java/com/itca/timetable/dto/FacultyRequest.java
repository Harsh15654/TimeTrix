package com.itca.timetable.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of POST /api/faculty and PUT /api/faculty/{id}. active defaults to true. */
public record FacultyRequest(
        @NotBlank(message = "Employee code is required")
        @Size(max = 20, message = "Employee code must be at most 20 characters") String employeeCode,
        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Full name must be at most 100 characters") String fullName,
        @Email(message = "Email is not valid")
        @Size(max = 120, message = "Email must be at most 120 characters") String email,
        @Size(max = 60, message = "Designation must be at most 60 characters") String designation,
        @NotNull(message = "Department is required") Long departmentId,
        @Min(value = 1, message = "Max weekly periods must be at least 1")
        @Max(value = 40, message = "Max weekly periods must be at most 40") int maxWeeklyPeriods,
        Boolean active,
        @Size(max = 10, message = "Short code must be at most 10 characters") String shortCode) {

    public boolean activeOrDefault() {
        return active == null || active;
    }
}
