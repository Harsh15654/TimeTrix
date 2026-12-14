package com.itca.timetable.dto;

import com.itca.timetable.enums.AvailabilityType;
import com.itca.timetable.enums.SessionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Body of PUT /api/faculty/{id}/availability-rules.
 * Replaces ALL rules of the faculty member (every slot not listed is available).
 * classId, subjectId and sessionType are required for FIXED and ignored otherwise.
 * batchNo is 0/omitted for a lecture and 1..batchCount for a tutorial or practical.
 * For a PRACTICAL the slot is the FIRST period of the 2-period block.
 */
public record AvailabilityRulesRequest(
        @NotNull(message = "rules is required") List<@Valid Rule> rules) {

    public record Rule(
            @NotNull(message = "timeSlotId is required") Long timeSlotId,
            @NotNull(message = "type is required") AvailabilityType type,
            Long classId,
            Long subjectId,
            SessionType sessionType,
            Integer batchNo,
            @Size(max = 200, message = "Reason must be at most 200 characters") String reason) {
    }
}
