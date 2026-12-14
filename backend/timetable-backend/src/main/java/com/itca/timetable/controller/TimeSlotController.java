package com.itca.timetable.controller;

import com.itca.timetable.dto.TimeSlotDto;
import com.itca.timetable.dto.TimeSlotRequest;
import com.itca.timetable.service.CatalogAdminService;
import com.itca.timetable.service.CatalogService;
import jakarta.validation.Valid;
import java.time.DayOfWeek;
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
@RequestMapping("/api/time-slots")
public class TimeSlotController {

    private final CatalogService catalog;
    private final CatalogAdminService admin;

    public TimeSlotController(CatalogService catalog, CatalogAdminService admin) {
        this.catalog = catalog;
        this.admin = admin;
    }

    @GetMapping
    public List<TimeSlotDto> list(@RequestParam(required = false) DayOfWeek day) {
        return catalog.timeSlots(day);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TimeSlotDto create(@Valid @RequestBody TimeSlotRequest request) {
        return admin.createTimeSlot(request);
    }

    @PutMapping("/{id}")
    public TimeSlotDto update(@PathVariable Long id, @Valid @RequestBody TimeSlotRequest request) {
        return admin.updateTimeSlot(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        admin.deleteTimeSlot(id);
    }
}
