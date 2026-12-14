
package com.itca.timetable.repository;

import com.itca.timetable.entity.TeachingAssignment;
import com.itca.timetable.enums.SessionType;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TeachingAssignmentRepository
        extends JpaRepository<TeachingAssignment, Long> {

    List<TeachingAssignment> findByAcademicClassId(Long classId);

    @Query("""
        SELECT ta
        FROM TeachingAssignment ta
        WHERE ta.academicClass.id IN :classIds
    """)
    List<TeachingAssignment> findAllByAcademicClassIds(
            @Param("classIds") List<Long> classIds);

    List<TeachingAssignment> findByFacultyId(Long facultyId);

    List<TeachingAssignment> findBySubjectId(Long subjectId);

    @Query("""
        SELECT t FROM TeachingAssignment t
        WHERE t.academicClass.id = :classId
          AND t.subject.id = :subjectId
          AND t.sessionType = :sessionType
          AND t.batchNo = :batchNo
        """)
    Optional<TeachingAssignment> findExact(
            @Param("classId") Long classId,
            @Param("subjectId") Long subjectId,
            @Param("sessionType") SessionType sessionType,
            @Param("batchNo") int batchNo);

    boolean existsByAcademicClassIdAndSubjectIdAndSessionTypeAndBatchNo(
            Long classId,
            Long subjectId,
            SessionType sessionType,
            int batchNo);

    void deleteByAcademicClassId(Long classId);

    void deleteByFacultyId(Long facultyId);
}
