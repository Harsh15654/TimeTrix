package com.itca.timetable.dto;

public record ClassDto(Long id, Long programId, String programName, String programCode,
                       int semester, String section, int studentStrength, int batchCount,
                       Long homeClassroomId, String homeClassroomCode) {
}