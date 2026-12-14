package com.itca.timetable.service;

import com.itca.timetable.dto.DashboardSummaryDto;
import com.itca.timetable.dto.GenerationSummaryDto;
import com.itca.timetable.repository.AcademicClassRepository;
import com.itca.timetable.repository.ClassroomRepository;
import com.itca.timetable.repository.FacultyRepository;
import com.itca.timetable.repository.SubjectRepository;
import com.itca.timetable.repository.TimetableGenerationRepository;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final int RECENT_LIMIT = 5;

    private final FacultyRepository facultyRepository;
    private final AcademicClassRepository classRepository;
    private final SubjectRepository subjectRepository;
    private final ClassroomRepository classroomRepository;
    private final TimetableGenerationRepository generationRepository;
    private final GenerationAssembler assembler;

    public DashboardService(
            FacultyRepository facultyRepository,
            AcademicClassRepository classRepository,
            SubjectRepository subjectRepository,
            ClassroomRepository classroomRepository,
            TimetableGenerationRepository generationRepository,
            GenerationAssembler assembler) {

        this.facultyRepository = facultyRepository;
        this.classRepository = classRepository;
        this.subjectRepository = subjectRepository;
        this.classroomRepository = classroomRepository;
        this.generationRepository = generationRepository;
        this.assembler = assembler;
    }

    public DashboardSummaryDto summary() {

        GenerationSummaryDto active = generationRepository
                .findWithActiveClasses()
                .stream()
                .findFirst()
                .map(assembler::summary)
                .orElse(null);

        List<GenerationSummaryDto> recent = assembler.summaries(
                generationRepository
                        .findAllByOrderByGeneratedAtDesc()
                        .stream()
                        .limit(RECENT_LIMIT)
                        .toList());

        return new DashboardSummaryDto(
                facultyRepository.count(),
                classRepository.count(),
                subjectRepository.count(),
                classroomRepository.count(),
                active,
                recent
        );
    }
}