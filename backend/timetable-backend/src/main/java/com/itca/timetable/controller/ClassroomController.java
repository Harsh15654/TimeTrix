package com.itca.timetable.controller;

import com.itca.timetable.dto.ClassroomDto;
import com.itca.timetable.dto.ClassroomRequest;
import com.itca.timetable.enums.RoomType;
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
@RequestMapping("/api/classrooms")
public class ClassroomController {

    private final CatalogService catalog;
    private final CatalogAdminService admin;

    public ClassroomController(CatalogService catalog, CatalogAdminService admin) {
        this.catalog = catalog;
        this.admin = admin;
    }

    @GetMapping
    public List<ClassroomDto> list(@RequestParam(required = false) RoomType type) {
        return catalog.classrooms(type);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClassroomDto create(@Valid @RequestBody ClassroomRequest request) {
        return admin.createClassroom(request);
    }

    @PutMapping("/{id}")
    public ClassroomDto update(@PathVariable Long id, @Valid @RequestBody ClassroomRequest request) {
        return admin.updateClassroom(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        admin.deleteClassroom(id);
    }
}
