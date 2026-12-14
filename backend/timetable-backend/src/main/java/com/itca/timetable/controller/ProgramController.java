package com.itca.timetable.controller;

import com.itca.timetable.dto.ProgramDto;
import com.itca.timetable.dto.ProgramRequest;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/programs")
public class ProgramController {

    private final CatalogService catalog;
    private final CatalogAdminService admin;

    public ProgramController(CatalogService catalog, CatalogAdminService admin) {
        this.catalog = catalog;
        this.admin = admin;
    }

    @GetMapping
    public List<ProgramDto> list() {
        return catalog.programs();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProgramDto create(@Valid @RequestBody ProgramRequest request) {
        return admin.createProgram(request);
    }

    @PutMapping("/{id}")
    public ProgramDto update(@PathVariable Long id, @Valid @RequestBody ProgramRequest request) {
        return admin.updateProgram(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        admin.deleteProgram(id);
    }
}
