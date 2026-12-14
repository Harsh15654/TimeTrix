package com.itca.timetable.dto;

import com.itca.timetable.enums.SessionType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TeachingAssignmentRequest(
        @NotNull(message = "Class is required") Long classId,
        @NotNull(message = "Subject is required") Long subjectId,
        @NotNull(message = "Faculty is required") Long facultyId,
        @NotNull(message = "Session type is required") SessionType sessionType,
        @Min(value = 1, message = "Weekly hours must be at least 1") int weeklyHours,
        @Min(value = 0, message = "Batch number cannot be negative") int batchNo,
        @Size(max = 200, message = "Notes must be at most 200 characters") String notes
) {
}
