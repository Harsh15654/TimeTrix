package com.itca.timetable.repository;

import com.itca.timetable.entity.AcademicClass;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AcademicClassRepository extends JpaRepository<AcademicClass, Long> {
    List<AcademicClass> findByProgramId(Long programId);
    boolean existsByProgramId(Long programId);
    boolean existsByHomeClassroomId(Long classroomId);
    boolean existsByProgramIdAndSemesterAndSection(
            Long programId, int semester, String section
    );
    boolean existsByProgramIdAndSemesterAndSectionAndIdNot(
            Long programId, int semester, String section, Long id
    );
}
