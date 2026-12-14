package com.itca.timetable.repository;

import com.itca.timetable.entity.FacultySubject;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FacultySubjectRepository extends JpaRepository<FacultySubject, Long> {
    List<FacultySubject> findByFacultyId(Long facultyId);
    boolean existsBySubjectId(Long subjectId);
    void deleteByFacultyId(Long facultyId);
}