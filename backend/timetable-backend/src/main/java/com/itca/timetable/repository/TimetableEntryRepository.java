package com.itca.timetable.repository;

import com.itca.timetable.entity.TimetableEntry;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TimetableEntryRepository
        extends JpaRepository<TimetableEntry, Long> {

    List<TimetableEntry> findByGenerationId(Long generationId);

    long countByGenerationId(Long generationId);

    boolean existsByFacultyId(Long facultyId);

    boolean existsByClassroomId(Long classroomId);

    boolean existsBySubjectId(Long subjectId);

    boolean existsByAcademicClassId(Long classId);

    @Query("""
            select e from TimetableEntry e
            join fetch e.academicClass c
            join fetch c.program
            join fetch e.subject
            join fetch e.faculty
            join fetch e.classroom
            join fetch e.timeSlot
            where e.generation.id = :generationId
            """)
    List<TimetableEntry> findDetailedByGenerationId(
            @Param("generationId") Long generationId);

    @Query("""
            select e from TimetableEntry e
            join fetch e.academicClass c
            join fetch c.program
            join fetch e.subject
            join fetch e.faculty
            join fetch e.classroom
            join fetch e.timeSlot
            where e.generation.id = :generationId
              and c.id = :classId
            """)
    List<TimetableEntry> findDetailedByGenerationIdAndClassId(
            @Param("generationId") Long generationId,
            @Param("classId") Long classId);

    @Query("""
            select e from TimetableEntry e
            join fetch e.academicClass c
            join fetch c.program
            join fetch e.subject
            join fetch e.faculty
            join fetch e.classroom
            join fetch e.timeSlot
            where e.activeSession is not null
            """)
    List<TimetableEntry> findDetailedAllActive();

    @Query("""
            select e from TimetableEntry e
            join fetch e.academicClass c
            join fetch c.program
            join fetch e.subject
            join fetch e.faculty
            join fetch e.classroom
            join fetch e.timeSlot
            where e.activeSession = :session
            """)
    List<TimetableEntry> findDetailedActiveBySession(
            @Param("session") String session);

    @Query("""
            select e from TimetableEntry e
            join fetch e.academicClass c
            join fetch c.program
            join fetch e.subject
            join fetch e.faculty
            join fetch e.classroom
            join fetch e.timeSlot
            where e.activeSession = :session
              and c.id not in :classIds
            """)
    List<TimetableEntry> findDetailedActiveBySessionExcludingClasses(
            @Param("session") String session,
            @Param("classIds") Collection<Long> classIds);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update TimetableEntry e
            set e.activeSession = null
            where e.activeSession = :session
              and e.academicClass.id in :classIds
            """)
    int deactivate(
            @Param("session") String session,
            @Param("classIds") Collection<Long> classIds);
    boolean existsByTimeSlotId(Long timeSlotId);
}
