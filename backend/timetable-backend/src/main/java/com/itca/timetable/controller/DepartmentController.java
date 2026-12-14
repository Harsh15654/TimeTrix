package com.itca.timetable.controller;

import com.itca.timetable.dto.DepartmentDto;
import com.itca.timetable.dto.DepartmentRequest;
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
@RequestMapping("/api/departments")
public class DepartmentController {

    private final CatalogService catalog;
    private final CatalogAdminService admin;

    public DepartmentController(CatalogService catalog, CatalogAdminService admin) {
        this.catalog = catalog;
        this.admin = admin;
    }

    @GetMapping
    public List<DepartmentDto> list() {
        return catalog.departments();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DepartmentDto create(@Valid @RequestBody DepartmentRequest request) {
        return admin.createDepartment(request);
    }

    @PutMapping("/{id}")
    public DepartmentDto update(@PathVariable Long id, @Valid @RequestBody DepartmentRequest request) {
        return admin.updateDepartment(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        admin.deleteDepartment(id);
    }
}
