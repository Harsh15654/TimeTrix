
package com.itca.timetable.repository;

import com.itca.timetable.entity.TimeSlot;

import java.time.DayOfWeek;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long> {

    // Get slots for a particular configuration
    List<TimeSlot> findByConfigurationKey(String configurationKey);

    // Get slots for a configuration and day
    List<TimeSlot> findByConfigurationKeyAndDayOfWeek(
            String configurationKey,
            DayOfWeek dayOfWeek
    );

    // Check duplicate day and period within a configuration
    boolean existsByConfigurationKeyAndDayOfWeekAndPeriodNumber(
            String configurationKey,
            DayOfWeek dayOfWeek,
            int periodNumber
    );

    // Check duplicate while excluding the current slot
    boolean existsByConfigurationKeyAndDayOfWeekAndPeriodNumberAndIdNot(
            String configurationKey,
            DayOfWeek dayOfWeek,
            int periodNumber,
            Long id
    );
}
