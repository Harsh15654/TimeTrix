package com.itca.timetable.controller;

import com.itca.timetable.dto.TeachingAssignmentDto;
import com.itca.timetable.dto.TeachingAssignmentRequest;
import com.itca.timetable.service.CatalogAdminService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teaching-assignments")
public class TeachingAssignmentController {

    private final CatalogAdminService adminService;

    public TeachingAssignmentController(CatalogAdminService adminService) {
        this.adminService = adminService;
    }

    /**
     * List teaching assignments. Optional filters: classId, facultyId.
     */
    @GetMapping
    public List<TeachingAssignmentDto> list(
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) Long facultyId) {
        return adminService.listTeachingAssignments(classId, facultyId);
    }

    @GetMapping("/{id}")
    public TeachingAssignmentDto get(@PathVariable Long id) {
        return adminService.getTeachingAssignment(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeachingAssignmentDto create(@Valid @RequestBody TeachingAssignmentRequest request) {
        return adminService.createTeachingAssignment(request);
    }

    @PutMapping("/{id}")
    public TeachingAssignmentDto update(
            @PathVariable Long id,
            @Valid @RequestBody TeachingAssignmentRequest request) {
        return adminService.updateTeachingAssignment(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        adminService.deleteTeachingAssignment(id);
    }
}
