package com.itca.timetable.repository;

import com.itca.timetable.entity.ClassSubject;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassSubjectRepository extends JpaRepository<ClassSubject, Long> {
    List<ClassSubject> findByAcademicClassId(Long classId);
    boolean existsBySubjectId(Long subjectId);
    void deleteByAcademicClassId(Long classId);
}