package com.itca.timetable.repository;

import com.itca.timetable.entity.FacultyAvailability;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FacultyAvailabilityRepository
        extends JpaRepository<FacultyAvailability, Long> {
    List<FacultyAvailability> findByFacultyId(Long facultyId);
    boolean existsByTimeSlotId(Long timeSlotId);
    void deleteByFacultyId(Long facultyId);
    boolean existsByAcademicClassId(Long classId);
    boolean existsBySubjectId(Long subjectId);
}
