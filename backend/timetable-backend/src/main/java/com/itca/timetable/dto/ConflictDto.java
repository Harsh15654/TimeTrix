
package com.itca.timetable.dto;

import java.time.DayOfWeek;

/** One rule violation found by ConflictDetectionService. */
public record ConflictDto(
        String code,
        String message,
        String classCode,
        String facultyCode,
        String roomCode,
        DayOfWeek dayOfWeek,
        Integer periodNumber) {
}
