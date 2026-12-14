
package com.itca.timetable.exception;

import java.time.Instant;
import java.util.List;

public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldIssue> details) {

    public record FieldIssue(String field, String message) {
    }
}
