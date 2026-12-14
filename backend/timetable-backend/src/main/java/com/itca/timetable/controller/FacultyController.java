package com.itca.timetable.controller;

import com.itca.timetable.dto.AvailabilityDto;
import com.itca.timetable.dto.AvailabilityRulesRequest;
import com.itca.timetable.dto.FacultyDto;
import com.itca.timetable.dto.FacultyRequest;
import com.itca.timetable.dto.FacultySubjectDto;
import com.itca.timetable.dto.FacultySubjectEligibilityRequest;
import com.itca.timetable.dto.SubjectDto;
import com.itca.timetable.dto.SubjectIdsRequest;
import com.itca.timetable.dto.TimeSlotIdsRequest;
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
@RequestMapping("/api/faculty")
public class FacultyController {

    private final CatalogService catalog;
    private final CatalogAdminService admin;

    public FacultyController(CatalogService catalog, CatalogAdminService admin) {
        this.catalog = catalog;
        this.admin = admin;
    }

    @GetMapping
    public List<FacultyDto> list() {
        return catalog.faculty();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FacultyDto create(@Valid @RequestBody FacultyRequest request) {
        return admin.createFaculty(request);
    }

    @PutMapping("/{id}")
    public FacultyDto update(@PathVariable Long id, @Valid @RequestBody FacultyRequest request) {
        return admin.updateFaculty(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        admin.deleteFaculty(id);
    }

    @GetMapping("/{id}/subjects")
    public List<SubjectDto> subjects(@PathVariable Long id) {
        return catalog.subjectsOfFaculty(id);
    }

    /** Replaces the subjects this faculty member is eligible for. */
    @PutMapping("/{id}/subjects")
    public List<SubjectDto> setSubjects(
            @PathVariable Long id, @Valid @RequestBody SubjectIdsRequest request) {
        return admin.setFacultySubjects(id, request.subjectIds());
    }

    @GetMapping("/{id}/availability")
    public List<AvailabilityDto> availability(@PathVariable Long id) {
        return catalog.availabilityOfFaculty(id);
    }

    /** Replaces the slots where this faculty member is NOT available. */
    @PutMapping("/{id}/availability")
    public List<AvailabilityDto> setAvailability(
            @PathVariable Long id, @Valid @RequestBody TimeSlotIdsRequest request) {
        return admin.setFacultyUnavailableSlots(id, request.timeSlotIds());
    }

    /** Subjects with theory/practical flags. */
    @GetMapping("/{id}/subject-eligibility")
    public List<FacultySubjectDto> subjectEligibility(@PathVariable Long id) {
        return catalog.subjectEligibilityOfFaculty(id);
    }

    /** Replaces the eligibility list (subject + theory/practical flags). */
    @PutMapping("/{id}/subject-eligibility")
    public List<FacultySubjectDto> setSubjectEligibility(
            @PathVariable Long id,
            @Valid @RequestBody FacultySubjectEligibilityRequest request) {
        return admin.setFacultySubjectEligibility(id, request.items());
    }

    /** All rules: UNAVAILABLE, PREFERRED and FIXED. */
    @GetMapping("/{id}/availability-rules")
    public List<AvailabilityDto> availabilityRules(@PathVariable Long id) {
        return catalog.availabilityRulesOfFaculty(id);
    }

    /** Replaces ALL rules of the faculty member. */
    @PutMapping("/{id}/availability-rules")
    public List<AvailabilityDto> setAvailabilityRules(
            @PathVariable Long id,
            @Valid @RequestBody AvailabilityRulesRequest request) {
        return admin.setFacultyAvailabilityRules(id, request.rules());
    }
}
