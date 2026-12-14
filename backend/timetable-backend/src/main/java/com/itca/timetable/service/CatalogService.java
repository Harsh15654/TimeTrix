
package com.itca.timetable.service;

import com.itca.timetable.dto.AvailabilityDto;
import com.itca.timetable.dto.ClassDto;
import com.itca.timetable.dto.ClassroomDto;
import com.itca.timetable.dto.DepartmentDto;
import com.itca.timetable.dto.DtoMapper;
import com.itca.timetable.dto.FacultyDto;
import com.itca.timetable.dto.FacultySubjectDto;
import com.itca.timetable.dto.ProgramDto;
import com.itca.timetable.dto.SubjectDto;
import com.itca.timetable.dto.TimeSlotDto;

import com.itca.timetable.entity.AcademicClass;
import com.itca.timetable.entity.TimeSlot;

import com.itca.timetable.enums.AvailabilityType;
import com.itca.timetable.enums.RoomType;

import com.itca.timetable.exception.ResourceNotFoundException;

import com.itca.timetable.repository.AcademicClassRepository;
import com.itca.timetable.repository.ClassSubjectRepository;
import com.itca.timetable.repository.ClassroomRepository;
import com.itca.timetable.repository.DepartmentRepository;
import com.itca.timetable.repository.FacultyAvailabilityRepository;
import com.itca.timetable.repository.FacultyRepository;
import com.itca.timetable.repository.FacultySubjectRepository;
import com.itca.timetable.repository.ProgramRepository;
import com.itca.timetable.repository.SubjectRepository;
import com.itca.timetable.repository.TimeSlotRepository;

import java.time.DayOfWeek;
import java.util.Comparator;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CatalogService {

    private final DepartmentRepository departmentRepository;
    private final ProgramRepository programRepository;
    private final AcademicClassRepository classRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final SubjectRepository subjectRepository;
    private final FacultyRepository facultyRepository;
    private final FacultySubjectRepository facultySubjectRepository;
    private final FacultyAvailabilityRepository availabilityRepository;
    private final ClassroomRepository classroomRepository;
    private final TimeSlotRepository timeSlotRepository;

    @Value("${itca.timetable.active-slot-config:SAMPLE_2026}")
    private String activeSlotConfig;

    public CatalogService(
            DepartmentRepository departmentRepository,
            ProgramRepository programRepository,
            AcademicClassRepository classRepository,
            ClassSubjectRepository classSubjectRepository,
            SubjectRepository subjectRepository,
            FacultyRepository facultyRepository,
            FacultySubjectRepository facultySubjectRepository,
            FacultyAvailabilityRepository availabilityRepository,
            ClassroomRepository classroomRepository,
            TimeSlotRepository timeSlotRepository) {

        this.departmentRepository = departmentRepository;
        this.programRepository = programRepository;
        this.classRepository = classRepository;
        this.classSubjectRepository = classSubjectRepository;
        this.subjectRepository = subjectRepository;
        this.facultyRepository = facultyRepository;
        this.facultySubjectRepository = facultySubjectRepository;
        this.availabilityRepository = availabilityRepository;
        this.classroomRepository = classroomRepository;
        this.timeSlotRepository = timeSlotRepository;
    }

    public List<DepartmentDto> departments() {
        return departmentRepository.findAll(Sort.by("code"))
                .stream()
                .map(DtoMapper::toDto)
                .toList();
    }

    public List<ProgramDto> programs() {
        return programRepository.findAll(Sort.by("code"))
                .stream()
                .map(DtoMapper::toDto)
                .toList();
    }

    public List<ClassDto> classes(Long programId) {

        List<AcademicClass> rows = programId == null
                ? classRepository.findAll()
                : classRepository.findByProgramId(programId);

        return rows.stream()
                .sorted(Comparator
                        .comparing((AcademicClass c) -> c.getProgram().getCode())
                        .thenComparingInt(AcademicClass::getSemester)
                        .thenComparing(AcademicClass::getSection))
                .map(DtoMapper::toDto)
                .toList();
    }

    public List<SubjectDto> subjectsOfClass(Long classId) {

        if (!classRepository.existsById(classId)) {
            throw new ResourceNotFoundException(
                    "Class not found with id: " + classId);
        }

        return classSubjectRepository.findByAcademicClassId(classId)
                .stream()
                .map(link -> DtoMapper.toDto(link.getSubject()))
                .sorted(Comparator.comparing(SubjectDto::code))
                .toList();
    }

    public List<SubjectDto> subjects() {
        return subjectRepository.findAll(Sort.by("code"))
                .stream()
                .map(DtoMapper::toDto)
                .toList();
    }

    public List<FacultyDto> faculty() {
        return facultyRepository.findAll(Sort.by("employeeCode"))
                .stream()
                .map(DtoMapper::toDto)
                .toList();
    }

    public List<SubjectDto> subjectsOfFaculty(Long facultyId) {

        if (!facultyRepository.existsById(facultyId)) {
            throw new ResourceNotFoundException(
                    "Faculty not found with id: " + facultyId);
        }

        return facultySubjectRepository.findByFacultyId(facultyId)
                .stream()
                .map(link -> DtoMapper.toDto(link.getSubject()))
                .sorted(Comparator.comparing(SubjectDto::code))
                .toList();
    }

    /**
     * Old contract: only the slots where the faculty member is UNAVAILABLE.
     */
    public List<AvailabilityDto> availabilityOfFaculty(Long facultyId) {
        return availabilityRulesOfFaculty(facultyId).stream()
                .filter(a -> a.type() == AvailabilityType.UNAVAILABLE)
                .toList();
    }

    /**
     * All rules (UNAVAILABLE, PREFERRED, FIXED) of a faculty member.
     */
    public List<AvailabilityDto> availabilityRulesOfFaculty(Long facultyId) {

        if (!facultyRepository.existsById(facultyId)) {
            throw new ResourceNotFoundException(
                    "Faculty not found with id: " + facultyId);
        }

        return availabilityRepository.findByFacultyId(facultyId)
                .stream()
                .map(DtoMapper::toDto)
                .sorted(Comparator
                        .comparing(AvailabilityDto::dayOfWeek)
                        .thenComparingInt(AvailabilityDto::periodNumber))
                .toList();
    }

    /**
     * Subjects the faculty member can teach,
     * with theory/practical eligibility flags.
     */
    public List<FacultySubjectDto> subjectEligibilityOfFaculty(Long facultyId) {

        if (!facultyRepository.existsById(facultyId)) {
            throw new ResourceNotFoundException(
                    "Faculty not found with id: " + facultyId);
        }

        return facultySubjectRepository.findByFacultyId(facultyId)
                .stream()
                .map(l -> new FacultySubjectDto(
                        l.getSubject().getId(),
                        l.getSubject().getCode(),
                        l.getSubject().getName(),
                        l.isCanTeachTheory(),
                        l.isCanTeachPractical()))
                .sorted(Comparator.comparing(FacultySubjectDto::subjectCode))
                .toList();
    }

    public List<ClassroomDto> classrooms(RoomType type) {

        return (type == null
                ? classroomRepository.findAll(Sort.by("roomCode"))
                : classroomRepository.findByRoomType(type))
                .stream()
                .sorted(Comparator.comparing(
                        com.itca.timetable.entity.Classroom::getRoomCode))
                .map(DtoMapper::toDto)
                .toList();
    }

    /**
     * Returns time slots only from the active configuration.
     * If day is null, returns all active configuration slots.
     */
    public List<TimeSlotDto> timeSlots(DayOfWeek day) {

        List<TimeSlot> slots = (day == null)
                ? timeSlotRepository.findByConfigurationKey(activeSlotConfig)
                : timeSlotRepository.findByConfigurationKeyAndDayOfWeek(
                activeSlotConfig,
                day
        );

        return slots.stream()
                .sorted(Comparator
                        .comparing(TimeSlot::getDayOfWeek)
                        .thenComparingInt(TimeSlot::getPeriodNumber))
                .map(DtoMapper::toDto)
                .toList();
    }
}
