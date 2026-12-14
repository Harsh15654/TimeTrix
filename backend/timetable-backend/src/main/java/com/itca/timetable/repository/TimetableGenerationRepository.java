package com.itca.timetable.repository;

import com.itca.timetable.entity.TimetableGeneration;
import com.itca.timetable.enums.GenerationStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TimetableGenerationRepository
        extends JpaRepository<TimetableGeneration, Long> {

    Optional<TimetableGeneration> findByActiveKey(Integer activeKey);

    boolean existsByStatus(GenerationStatus status);

    List<TimetableGeneration> findAllByOrderByGeneratedAtDesc();

    @Query("""
            select g from TimetableGeneration g
            where exists (
                select 1 from ClassTimetable c
                where c.generation = g and c.activeSession is not null
            )
            order by g.generatedAt desc, g.id desc
            """)
    List<TimetableGeneration> findWithActiveClasses();
}