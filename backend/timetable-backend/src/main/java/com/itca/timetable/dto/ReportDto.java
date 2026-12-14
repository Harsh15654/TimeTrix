
package com.itca.timetable.dto;

import java.util.List;

public record ReportDto(
        String reasonCode,
        String message,
        List<BlockingSessionDto> blockingSessions) {
}
