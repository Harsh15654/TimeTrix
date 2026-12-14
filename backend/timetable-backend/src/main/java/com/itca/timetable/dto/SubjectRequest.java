package com.itca.timetable.dto;

import com.itca.timetable.enums.SubjectType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of POST /api/subjects and PUT /api/subjects/{id}. requiresLab/schedulable default to false/true. */
public record SubjectRequest(
        @NotBlank(message = "Subject code is required")
        @Size(max = 20, message = "Subject code must be at most 20 characters") String code,
        @NotBlank(message = "Subject name is required")
        @Size(max = 150, message = "Subject name must be at most 150 characters") String name,
        @NotNull(message = "Department is required") Long departmentId,
        @Min(value = 0, message = "Lecture hours cannot be negative")
        @Max(value = 10, message = "Lecture hours must be at most 10") int lectureHours,
        @Min(value = 0, message = "Tutorial hours cannot be negative")
        @Max(value = 10, message = "Tutorial hours must be at most 10") int tutorialHours,
        @Min(value = 0, message = "Practical hours cannot be negative")
        @Max(value = 12, message = "Practical hours must be at most 12") int practicalHours,
        @NotNull(message = "Subject type is required") SubjectType subjectType,
        Boolean requiresLab,
        Boolean schedulable) {

    public boolean requiresLabOrDefault() {
        return Boolean.TRUE.equals(requiresLab);
    }

    public boolean schedulableOrDefault() {
        return schedulable == null || schedulable;
    }
}
