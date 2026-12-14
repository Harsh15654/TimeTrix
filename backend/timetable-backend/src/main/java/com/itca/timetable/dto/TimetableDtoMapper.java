package com.itca.timetable.dto;

import com.itca.timetable.entity.AcademicClass;
import com.itca.timetable.entity.TimeSlot;
import com.itca.timetable.entity.TimetableEntry;

public final class TimetableDtoMapper {

    private TimetableDtoMapper() {
    }

    public static String classCode(AcademicClass c) {
        String base = c.getProgram().getCode() + "-S" + c.getSemester();
        String section = c.getSection();

        return section == null || section.isBlank()
                ? base
                : base + "-" + section;
    }

    public static TimetableEntryDto toDto(TimetableEntry e) {
        TimeSlot slot = e.getTimeSlot();

        return new TimetableEntryDto(
                e.getId(),
                slot.getPeriodNumber(),
                slot.getDayOfWeek(),
                slot.getStartTime().toString(),
                slot.getEndTime().toString(),
                e.getAcademicClass().getId(),
                classCode(e.getAcademicClass()),
                e.getSubject().getCode(),
                e.getSessionType(),
                e.getBatchNo(),
                e.getBlockId(),
                e.getFaculty().getEmployeeCode(),
                e.getClassroom().getRoomCode());
    }
}