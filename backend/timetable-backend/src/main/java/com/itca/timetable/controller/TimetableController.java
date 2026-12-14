package com.itca.timetable.controller;

import com.itca.timetable.dto.ClassTimetableDto;
import com.itca.timetable.dto.ConflictDto;
import com.itca.timetable.dto.GenerateRequest;
import com.itca.timetable.dto.GenerationDetailDto;
import com.itca.timetable.dto.GenerationResultDto;
import com.itca.timetable.dto.GenerationSummaryDto;
import com.itca.timetable.dto.ReadinessReportDto;
import com.itca.timetable.dto.TimetableEntryDto;
import com.itca.timetable.enums.GenerationMode;
import com.itca.timetable.enums.GenerationStatus;
import com.itca.timetable.service.ExcelExportService;
import com.itca.timetable.service.ReadinessService;
import com.itca.timetable.service.TimetableGenerationService;
import com.itca.timetable.service.TimetableEditService;
import com.itca.timetable.service.TimetableQueryService;
import com.itca.timetable.dto.TimetableEntryEditRequest;
import com.itca.timetable.dto.TimetableEntryEditResultDto;
import org.springframework.web.bind.annotation.PutMapping;

import jakarta.validation.Valid;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/timetables")
public class TimetableController {

    private final TimetableGenerationService generationService;
    private final TimetableQueryService queryService;
    private final ExcelExportService excelExportService;
    private final ReadinessService readinessService;
    private final TimetableEditService editService;

    public TimetableController(
            TimetableGenerationService generationService,
            TimetableQueryService queryService,
            ExcelExportService excelExportService,
            ReadinessService readinessService,
            TimetableEditService editService) {
        this.generationService = generationService;
        this.queryService = queryService;
        this.excelExportService = excelExportService;
        this.readinessService = readinessService;
        this.editService = editService;
    }

    /**
     * Body: { academicSession, mode?, classIds?, replaceExisting? }
     * 201 = saved and live, 422 = generation failed (report in body),
     * 409 = a class already has a live timetable (and replaceExisting is false)
     *       or another generation is running.
     */
    @PostMapping("/generate")
    public ResponseEntity<GenerationResultDto> generate(
            @Valid @RequestBody GenerateRequest request) {

        GenerationResultDto result = generationService.generate(request);

        HttpStatus status = result.status() == GenerationStatus.SUCCESS
                ? HttpStatus.CREATED
                : HttpStatus.valueOf(422);

        return ResponseEntity.status(status).body(result);
    }

    /**
     * Pre-generation readiness check.
     * Query params: academicSession (required), mode?, classIds? (comma-separated).
     * Returns ready=true only when there are zero ERROR issues.
     */
    @GetMapping("/readiness")
    public ReadinessReportDto readiness(
            @RequestParam String academicSession,
            @RequestParam(required = false) GenerationMode mode,
            @RequestParam(required = false) List<Long> classIds,
            @RequestParam(required = false) Long programId) {
        return readinessService.analyze(academicSession, mode, classIds, programId);
    }

    @GetMapping
    public List<GenerationSummaryDto> list() {
        return queryService.list();
    }

    /** Latest generation that still has a live class timetable. */
    @GetMapping("/active")
    public GenerationDetailDto active() {
        return queryService.active();
    }

    /** All class timetables (live and archived), optionally of one session. */
    @GetMapping("/class-timetables")
    public List<ClassTimetableDto> classTimetables(
            @RequestParam(required = false) String session) {
        return queryService.classTimetables(session);
    }

    /** College-wide conflict check on all live timetables. */
    @GetMapping("/conflicts/active")
    public List<ConflictDto> activeConflicts(
            @RequestParam(required = false) String session) {
        return queryService.activeConflicts(session);
    }

    @GetMapping("/{id}")
    public GenerationDetailDto detail(@PathVariable Long id) {
        return queryService.detail(id);
    }

    @GetMapping("/{id}/conflicts")
    public List<ConflictDto> conflicts(@PathVariable Long id) {
        return queryService.conflicts(id);
    }

    @GetMapping("/{id}/export/excel")
    public ResponseEntity<byte[]> exportExcel(@PathVariable Long id) {

        byte[] file = excelExportService.export(id);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"timetable-" + id + ".xlsx\""
                )
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                ))
                .body(file);
    }

    @GetMapping("/class/{id}")
    public List<TimetableEntryDto> byClass(
            @PathVariable Long id,
            @RequestParam(required = false) Long generationId) {
        return queryService.byClass(id, generationId);
    }

    @GetMapping("/faculty/{id}")
    public List<TimetableEntryDto> byFaculty(
            @PathVariable Long id,
            @RequestParam(required = false) Long generationId,
            @RequestParam(required = false) String session) {
        return queryService.byFaculty(id, generationId, session);
    }

    @GetMapping("/room/{id}")
    public List<TimetableEntryDto> byRoom(
            @PathVariable Long id,
            @RequestParam(required = false) Long generationId,
            @RequestParam(required = false) String session) {
        return queryService.byRoom(id, generationId, session);
    }

    @GetMapping("/day/{day}")
    public List<TimetableEntryDto> byDay(
            @PathVariable String day,
            @RequestParam(required = false) Long generationId,
            @RequestParam(required = false) String session) {
        return queryService.byDay(day, generationId, session);
    }

    /**
     * Manual edit of a live timetable entry with independent revalidation.
     * Body: { facultyId?, classroomId?, timeSlotId?, dryRun? }
     * dryRun=true validates only. Conflicts => nothing saved.
     */
    @PutMapping("/entries/{entryId}")
    public TimetableEntryEditResultDto editEntry(
            @PathVariable Long entryId,
            @Valid @RequestBody TimetableEntryEditRequest request) {
        return editService.edit(entryId, request);
    }
}
