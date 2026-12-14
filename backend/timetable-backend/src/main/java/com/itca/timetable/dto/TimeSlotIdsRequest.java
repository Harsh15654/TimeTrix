package com.itca.timetable.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Body of PUT /api/faculty/{id}/availability. The listed slots are the UNAVAILABLE ones. */
public record TimeSlotIdsRequest(@NotNull(message = "timeSlotIds is required") List<Long> timeSlotIds) {
}
