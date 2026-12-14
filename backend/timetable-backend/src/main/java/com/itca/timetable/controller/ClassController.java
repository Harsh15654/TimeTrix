package com.itca.timetable.controller;

import com.itca.timetable.dto.ClassDto;
import com.itca.timetable.dto.ClassRequest;
import com.itca.timetable.dto.SubjectDto;
import com.itca.timetable.dto.SubjectIdsRequest;
import com.itca.timetable.service.CatalogAdminService;
import com.itca.timetable.service.CatalogService;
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
@RequestMapping("/api/classes")
public class ClassController {

    private final CatalogService catalog;
    private final CatalogAdminService admin;

    public ClassController(CatalogService catalog, CatalogAdminService admin) {
        this.catalog = catalog;
        this.admin = admin;
    }

    @GetMapping
    public List<ClassDto> list(@RequestParam(required = false) Long programId) {
        return catalog.classes(programId);
    }

    @GetMapping("/{id}/subjects")
    public List<SubjectDto> subjects(@PathVariable Long id) {
        return catalog.subjectsOfClass(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClassDto create(@Valid @RequestBody ClassRequest request) {
        return admin.createClass(request);
    }

    @PutMapping("/{id}")
    public ClassDto update(@PathVariable Long id, @Valid @RequestBody ClassRequest request) {
        return admin.updateClass(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        admin.deleteClass(id);
    }

    /** Replaces the subjects of the class. */
    @PutMapping("/{id}/subjects")
    public List<SubjectDto> setSubjects(
            @PathVariable Long id, @Valid @RequestBody SubjectIdsRequest request) {
        return admin.setClassSubjects(id, request.subjectIds());
    }
}
