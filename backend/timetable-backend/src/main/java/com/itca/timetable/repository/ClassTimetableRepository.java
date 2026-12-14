package com.itca.timetable.repository;

import com.itca.timetable.entity.ClassTimetable;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClassTimetableRepository
        extends JpaRepository<ClassTimetable, Long> {

    @Query("""
            select c from ClassTimetable c
            join fetch c.academicClass a
            join fetch a.program
            join fetch c.generation
            order by c.activatedAt desc, c.id desc
            """)
    List<ClassTimetable> findAllDetailed();

    @Query("""
            select c from ClassTimetable c
            join fetch c.academicClass a
            join fetch a.program
            join fetch c.generation
            where c.activeSession = :session
              and a.id in :classIds
            """)
    List<ClassTimetable> findActiveBySessionAndClassIds(
            @Param("session") String session,
            @Param("classIds") Collection<Long> classIds);

    @Query("""
            select c from ClassTimetable c
            join fetch c.academicClass a
            join fetch a.program
            join fetch c.generation
            where a.id = :classId and c.activeSession is not null
            order by c.activatedAt desc, c.id desc
            """)
    List<ClassTimetable> findActiveByClassId(
            @Param("classId") Long classId);
    boolean existsByAcademicClassId(Long classId);
}
