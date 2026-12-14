package com.itca.timetable.dto;

import com.itca.timetable.enums.SlotType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.DayOfWeek;
import java.time.LocalTime;

/** Body of POST /api/time-slots and PUT /api/time-slots/{id}. Times are HH:mm. */
public record TimeSlotRequest(
        @NotNull(message = "Day is required") DayOfWeek dayOfWeek,
        @Min(value = 1, message = "Period number must be at least 1")
        @Max(value = 12, message = "Period number must be at most 12") int periodNumber,
        @NotNull(message = "Start time is required") LocalTime startTime,
        @NotNull(message = "End time is required") LocalTime endTime,
        @NotNull(message = "Slot type is required") SlotType slotType) {
}
