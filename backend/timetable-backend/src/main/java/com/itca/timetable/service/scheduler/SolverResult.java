
package com.itca.timetable.service.scheduler;

import java.util.List;

public record SolverResult(
        boolean success,
        String reasonCode,
        String message,
        List<Blocking> blockingSessions,
        List<Assignment> assignments,
        int totalSessions,
        int scheduledSessions,
        int totalPeriods,
        long nodes,
        long durationMs) {

    public record Blocking(String sessionKey, String reason) { }

    public record Assignment(Session session, long facultyId, long roomId, List<Long> slotIds) { }
}
