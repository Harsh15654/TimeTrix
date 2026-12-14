package com.itca.timetable.dto;

public record FacultyDto(Long id, Long departmentId, String departmentName,
                         String employeeCode, String fullName, String email,
                         String designation, int maxWeeklyPeriods, boolean active,
                         String shortCode) {
}
