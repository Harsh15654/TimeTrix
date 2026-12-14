package com.itca.timetable.dto;

/** Eligibility of a faculty member for one subject. */
public record FacultySubjectDto(Long subjectId, String subjectCode, String subjectName,
                                boolean canTeachTheory, boolean canTeachPractical) {
}
