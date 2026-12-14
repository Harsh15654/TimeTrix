package com.itca.timetable.service;

import com.itca.timetable.dto.ClassTimetableDto;
import com.itca.timetable.dto.GenerationDetailDto;
import com.itca.timetable.dto.GenerationSummaryDto;
import com.itca.timetable.dto.ReportCodec;
import com.itca.timetable.dto.TimetableDtoMapper;
import com.itca.timetable.entity.ClassTimetable;
import com.itca.timetable.entity.TimetableGeneration;
import com.itca.timetable.repository.ClassTimetableRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class GenerationAssembler {

    private final ClassTimetableRepository classTimetableRepository;

    public GenerationAssembler(ClassTimetableRepository classTimetableRepository) {
        this.classTimetableRepository = classTimetableRepository;
    }

    public List<GenerationSummaryDto> summaries(
            List<TimetableGeneration> generations) {

        Map<Long, List<ClassTimetable>> byGeneration = groupAll();

        return generations.stream()
                .map(g -> summary(g,
                        byGeneration.getOrDefault(g.getId(), List.of())))
                .toList();
    }

    public GenerationSummaryDto summary(TimetableGeneration g) {
        return summaries(List.of(g)).get(0);
    }

    public GenerationDetailDto detail(TimetableGeneration g) {
        List<ClassTimetable> rows =
                groupAll().getOrDefault(g.getId(), List.of());

        return new GenerationDetailDto(
                g.getId(),
                g.getAcademicSession(),
                g.getStatus(),
                rows.stream().anyMatch(ClassTimetable::isActive),
                g.getGeneratedAt(),
                g.getTotalSessions(),
                g.getScheduledSessions(),
                g.getDurationMs(),
                g.getSolverNodes(),
                ReportCodec.decode(g.getReport()),
                g.getMode(),
                g.getScopeNote(),
                codes(rows, false),
                codes(rows, true)
        );
    }

    public List<ClassTimetableDto> classTimetables() {
        return classTimetableRepository.findAllDetailed().stream()
                .map(c -> new ClassTimetableDto(
                        c.getId(),
                        c.getGeneration().getId(),
                        c.getAcademicClass().getId(),
                        TimetableDtoMapper.classCode(c.getAcademicClass()),
                        c.getAcademicSession(),
                        c.getStatus(),
                        c.isActive(),
                        c.getEntryCount(),
                        c.getGeneration().getMode(),
                        c.getActivatedAt()
                ))
                .toList();
    }

    private GenerationSummaryDto summary(
            TimetableGeneration g,
            List<ClassTimetable> rows) {

        List<String> all = codes(rows, false);
        int active = codes(rows, true).size();

        return new GenerationSummaryDto(
                g.getId(),
                g.getAcademicSession(),
                g.getStatus(),
                active > 0,
                g.getGeneratedAt(),
                g.getTotalSessions(),
                g.getScheduledSessions(),
                g.getDurationMs(),
                g.getMode(),
                all.size(),
                active,
                all
        );
    }

    private Map<Long, List<ClassTimetable>> groupAll() {
        Map<Long, List<ClassTimetable>> map = new HashMap<>();

        for (ClassTimetable c : classTimetableRepository.findAllDetailed()) {
            map.computeIfAbsent(
                    c.getGeneration().getId(),
                    k -> new ArrayList<>()
            ).add(c);
        }

        return map;
    }

    private List<String> codes(
            List<ClassTimetable> rows,
            boolean activeOnly) {

        return rows.stream()
                .filter(c -> !activeOnly || c.isActive())
                .map(c -> TimetableDtoMapper.classCode(c.getAcademicClass()))
                .sorted(Comparator.naturalOrder())
                .toList();
    }
}