package com.itca.timetable.dto;

import com.itca.timetable.enums.AvailabilityType;
import com.itca.timetable.enums.SessionType;
import java.time.DayOfWeek;

/**
 * One availability rule of a faculty member.
 * GET /faculty/{id}/availability returns only the UNAVAILABLE rows (old contract).
 * GET /faculty/{id}/availability-rules returns all rows, with the extra fields.
 * classId/subjectId/sessionType/batchNo are only filled for FIXED rules.
 */
public record AvailabilityDto(Long timeSlotId, DayOfWeek dayOfWeek,
                              int periodNumber, String reason,
                              AvailabilityType type, Long classId, String classCode,
                              Long subjectId, String subjectCode,
                              SessionType sessionType, Integer batchNo) {
}
