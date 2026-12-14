package com.itca.timetable.dto;

import com.itca.timetable.entity.AcademicClass;
import com.itca.timetable.entity.Classroom;
import com.itca.timetable.entity.Department;
import com.itca.timetable.entity.Faculty;
import com.itca.timetable.entity.FacultyAvailability;
import com.itca.timetable.entity.Program;
import com.itca.timetable.entity.Subject;
import com.itca.timetable.entity.TeachingAssignment;
import com.itca.timetable.entity.TimeSlot;

public final class DtoMapper {

    private DtoMapper() {
    }

    public static DepartmentDto toDto(Department d) {
        return new DepartmentDto(d.getId(), d.getName(), d.getCode());
    }

    public static ProgramDto toDto(Program p) {
        return new ProgramDto(
                p.getId(),
                p.getDepartment().getId(),
                p.getDepartment().getName(),
                p.getCode(),
                p.getName(),
                p.getDurationSemesters()
        );
    }

    public static ClassDto toDto(AcademicClass c) {
        Classroom home = c.getHomeClassroom();

        return new ClassDto(
                c.getId(),
                c.getProgram().getId(),
                c.getProgram().getName(),
                c.getProgram().getCode(),
                c.getSemester(),
                c.getSection(),
                c.getStudentStrength(),
                c.getBatchCount(),
                home == null ? null : home.getId(),
                home == null ? null : home.getRoomCode()
        );
    }

    public static SubjectDto toDto(Subject s) {
        return new SubjectDto(
                s.getId(),
                s.getDepartment().getId(),
                s.getDepartment().getName(),
                s.getCode(),
                s.getName(),
                s.getLectureHours(),
                s.getTutorialHours(),
                s.getPracticalHours(),
                s.getSubjectType(),
                s.isRequiresLab(),
                s.isSchedulable()
        );
    }

    public static FacultyDto toDto(Faculty f) {
        return new FacultyDto(
                f.getId(),
                f.getDepartment().getId(),
                f.getDepartment().getName(),
                f.getEmployeeCode(),
                f.getFullName(),
                f.getEmail(),
                f.getDesignation(),
                f.getMaxWeeklyPeriods(),
                f.isActive(),
                f.getShortCode()
        );
    }

    public static ClassroomDto toDto(Classroom r) {
        AcademicClass dedicated = r.getDedicatedClass();
        return new ClassroomDto(
                r.getId(),
                r.getRoomCode(),
                r.getName(),
                r.getRoomType(),
                r.getCapacity(),
                r.isAvailable(),
                r.getAllocationPolicy(),
                dedicated == null ? null : dedicated.getId(),
                dedicated == null ? null : TimetableDtoMapper.classCode(dedicated),
                r.isAllowFallback()
        );
    }

    public static TimeSlotDto toDto(TimeSlot t) {
        return new TimeSlotDto(
                t.getId(),
                t.getDayOfWeek(),
                t.getPeriodNumber(),
                t.getStartTime().toString(),
                t.getEndTime().toString(),
                t.getSlotType()
        );
    }

    public static AvailabilityDto toDto(FacultyAvailability a) {
        TimeSlot slot = a.getTimeSlot();

        AcademicClass c = a.getAcademicClass();
        Subject s = a.getSubject();

        return new AvailabilityDto(
                slot.getId(),
                slot.getDayOfWeek(),
                slot.getPeriodNumber(),
                a.getReason(),
                a.getAvailabilityType(),
                c == null ? null : c.getId(),
                c == null ? null : TimetableDtoMapper.classCode(c),
                s == null ? null : s.getId(),
                s == null ? null : s.getCode(),
                a.getSessionType(),
                a.getBatchNo()
        );
    }

    public static TeachingAssignmentDto toDto(TeachingAssignment t) {
        AcademicClass c = t.getAcademicClass();
        Subject s = t.getSubject();
        Faculty f = t.getFaculty();

        return new TeachingAssignmentDto(
                t.getId(),
                c.getId(),
                TimetableDtoMapper.classCode(c),
                s.getId(),
                s.getCode(),
                s.getName(),
                f.getId(),
                f.getEmployeeCode(),
                f.getFullName(),
                t.getSessionType(),
                t.getWeeklyHours(),
                t.getBatchNo(),
                t.getNotes()
        );
    }
}