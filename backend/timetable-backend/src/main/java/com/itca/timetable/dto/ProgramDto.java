package com.itca.timetable.dto;

public record ProgramDto(Long id, Long departmentId, String departmentName,
                         String code, String name, int durationSemesters) {
}