package com.itca.timetable.dto;

import com.itca.timetable.enums.SubjectType;

public record SubjectDto(Long id, Long departmentId, String departmentName,
                         String code, String name,
                         int lectureHours, int tutorialHours, int practicalHours,
                         SubjectType subjectType, boolean requiresLab, boolean schedulable) {
}