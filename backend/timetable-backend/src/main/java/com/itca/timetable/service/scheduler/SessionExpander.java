package com.itca.timetable.service.scheduler;

import com.itca.timetable.enums.RoomType;
import com.itca.timetable.enums.SessionType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class SessionExpander {

    record Expansion(
            List<Session> sessions,
            List<SolverResult.Blocking> invalid) {
    }

    private SessionExpander() {
    }

    static Expansion expand(List<SolverInput.ClassInfo> classes) {
        List<Session> sessions = new ArrayList<>();
        List<SolverResult.Blocking> invalid = new ArrayList<>();
        Map<String, Integer> groups = new HashMap<>();

        for (int classIdx = 0; classIdx < classes.size(); classIdx++) {
            SolverInput.ClassInfo c = classes.get(classIdx);

            if (c.subjects().isEmpty()) {
                continue;
            }

            if (c.strength() < 1 || c.batchCount() < 1) {
                invalid.add(new SolverResult.Blocking(
                        c.code(),
                        "INVALID_WORKLOAD: student strength and batch count must be at least 1"));
                continue;
            }

            int batchSize =
                    (c.strength() + c.batchCount() - 1) / c.batchCount();

            for (SolverInput.SubjectInfo s : c.subjects()) {
                String problem = workloadProblem(s);

                if (problem != null) {
                    invalid.add(new SolverResult.Blocking(
                            c.code() + "|" + s.code(),
                            "INVALID_WORKLOAD: " + problem));
                    continue;
                }

                // Lecture: one teacher per individual lecture.
                // forcedFacultyId is resolved later from TeachingAssignment.
                for (int n = 1; n <= s.lectureHours(); n++) {
                    sessions.add(make(
                            sessions.size(),
                            classIdx,
                            c,
                            s,
                            SessionType.LECTURE,
                            0,
                            n,
                            1,
                            RoomType.CLASSROOM,
                            c.strength(),
                            c.homeRoomId(),
                            groups,
                            null));
                }

                for (int b = 1; b <= c.batchCount(); b++) {

                    // Tutorial: faculty can differ by batch/session.
                    for (int n = 1; n <= s.tutorialHours(); n++) {
                        sessions.add(make(
                                sessions.size(),
                                classIdx,
                                c,
                                s,
                                SessionType.TUTORIAL,
                                b,
                                n,
                                1,
                                RoomType.CLASSROOM,
                                batchSize,
                                c.homeRoomId(),
                                groups,
                                null));
                    }

                    // Practical: one faculty and one lab
                    // for the complete two-period block.
                    for (int n = 1; n <= s.practicalHours() / 2; n++) {
                        sessions.add(make(
                                sessions.size(),
                                classIdx,
                                c,
                                s,
                                SessionType.PRACTICAL,
                                b,
                                n,
                                2,
                                RoomType.LAB,
                                batchSize,
                                null,
                                groups,
                                null));
                    }
                }
            }
        }

        return new Expansion(sessions, invalid);
    }

    private static String workloadProblem(
            SolverInput.SubjectInfo s) {

        if (s.lectureHours() < 0
                || s.tutorialHours() < 0
                || s.practicalHours() < 0) {
            return "hours cannot be negative";
        }

        if (s.practicalHours() % 2 != 0) {
            return "practical hours must be even "
                    + "(a practical is a 2-period block)";
        }

        if (s.practicalHours() > 0 && !s.requiresLab()) {
            return "practical hours need requires_lab = true";
        }

        return null;
    }

    private static Session make(
            int index,
            int classIdx,
            SolverInput.ClassInfo c,
            SolverInput.SubjectInfo s,
            SessionType type,
            int batchNo,
            int n,
            int blockSize,
            RoomType roomType,
            int capacity,
            Long home,
            Map<String, Integer> groups,
            Long forcedFacultyId) {

        String key = c.code()
                + "|" + s.code()
                + "|" + type
                + "|B" + batchNo
                + "|#" + n;

        String groupKey =
                classIdx + "|" + s.id() + "|" + batchNo;

        Integer group = groups.get(groupKey);

        if (group == null) {
            group = groups.size();
            groups.put(groupKey, group);
        }

        return new Session(index, key, classIdx, c.id(), c.code(), s.id(), s.code(),
                type, batchNo, blockSize, roomType, capacity, home, group, index,
                forcedFacultyId);
    }
}