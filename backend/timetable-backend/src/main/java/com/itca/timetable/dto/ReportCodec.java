
package com.itca.timetable.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * Stores a failure report as plain text:
 * line 1 = reason code
 * line 2 = message
 * next lines = sessionKey TAB reason
 */
public final class ReportCodec {

    private ReportCodec() {
    }

    public static String encode(ReportDto report) {
        StringBuilder sb = new StringBuilder();

        sb.append(clean(report.reasonCode()))
                .append('\n')
                .append(clean(report.message()));

        for (BlockingSessionDto b : report.blockingSessions()) {
            sb.append('\n')
                    .append(clean(b.sessionKey()))
                    .append('\t')
                    .append(clean(b.reason()));
        }

        return sb.toString();
    }

    public static ReportDto decode(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        String[] lines = text.split("\n", -1);
        String code = lines[0];
        String message = lines.length > 1 ? lines[1] : "";

        List<BlockingSessionDto> blocking = new ArrayList<>();

        for (int i = 2; i < lines.length; i++) {
            String[] parts = lines[i].split("\t", 2);

            if (parts.length == 2) {
                blocking.add(new BlockingSessionDto(parts[0], parts[1]));
            }
        }

        return new ReportDto(code, message, blocking);
    }

    private static String clean(String s) {
        return s == null
                ? ""
                : s.replace('\n', ' ')
                .replace('\r', ' ')
                .replace('\t', ' ');
    }
}
