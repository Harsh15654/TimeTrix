package com.itca.timetable.dto;

import com.itca.timetable.enums.SlotType;
import java.time.DayOfWeek;

public record TimeSlotDto(Long id, DayOfWeek dayOfWeek, int periodNumber,
                          String startTime, String endTime, SlotType slotType) {
}