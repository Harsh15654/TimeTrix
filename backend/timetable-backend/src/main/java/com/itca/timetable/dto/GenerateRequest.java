package com.itca.timetable.dto;

import com.itca.timetable.enums.GenerationMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Body for POST /api/timetables/generate and readiness.
 *
 * mode:
 *   WHOLE_COLLEGE (default) – classIds optional (empty = all classes)
 *   PROGRAM                 – programId required; all classes of that program
 *   INDIVIDUAL              – classIds must contain exactly one class
 *
 * Other programs' / classes' active timetables are never modified;
 * they become external resource bookings for the solver.
 */
public record GenerateRequest(
        @NotBlank(message = "Academic session is required")
        @Size(max = 20, message = "Academic session must be at most 20 characters")
        String academicSession,
        GenerationMode mode,
        List<Long> classIds,
        Long programId,
        Boolean replaceExisting) {

    public GenerationMode effectiveMode() {
        return mode == null ? GenerationMode.WHOLE_COLLEGE : mode;
    }

    public boolean replace() {
        return Boolean.TRUE.equals(replaceExisting);
    }
}
