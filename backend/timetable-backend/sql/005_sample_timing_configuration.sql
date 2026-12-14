-- 005_sample_timing_configuration.sql
-- One-time migration. Back up college_timetable before running.
-- Legacy slot rows and timetable-entry foreign keys remain unchanged.

USE college_timetable;

-- 1. Tag all current rows as LEGACY. Existing rows receive this default.
ALTER TABLE time_slots
    ADD COLUMN configuration_key VARCHAR(30) NOT NULL DEFAULT 'LEGACY';

-- 2. Permit the same day/period in separate configurations.
-- The current entity declares this index name as uk_slot_day_period.
ALTER TABLE time_slots
    DROP INDEX uk_slot_day_period;

ALTER TABLE time_slots
    ADD CONSTRAINT uk_slot_config_day_period
    UNIQUE (configuration_key, day_of_week, period_number);

-- 3. Insert the sample configuration.
-- Mon-Fri: 8 teaching periods + lunch. Saturday: 4 teaching periods + lunch.
-- Total = 50 rows. Sunday intentionally has no slots.
INSERT INTO time_slots (
    configuration_key, day_of_week, period_number,
    start_time, end_time, slot_type
) VALUES
    ('SAMPLE_2026', 'MONDAY', 1, '09:10:00', '10:00:00', 'TEACHING'),
    ('SAMPLE_2026', 'MONDAY', 2, '10:00:00', '10:50:00', 'TEACHING'),
    ('SAMPLE_2026', 'MONDAY', 3, '10:50:00', '11:40:00', 'TEACHING'),
    ('SAMPLE_2026', 'MONDAY', 4, '11:40:00', '12:30:00', 'TEACHING'),
    ('SAMPLE_2026', 'MONDAY', 5, '12:30:00', '14:00:00', 'LUNCH'),
    ('SAMPLE_2026', 'MONDAY', 6, '14:00:00', '14:45:00', 'TEACHING'),
    ('SAMPLE_2026', 'MONDAY', 7, '14:45:00', '15:30:00', 'TEACHING'),
    ('SAMPLE_2026', 'MONDAY', 8, '15:30:00', '16:15:00', 'TEACHING'),
    ('SAMPLE_2026', 'MONDAY', 9, '16:15:00', '17:00:00', 'TEACHING'),
    ('SAMPLE_2026', 'TUESDAY', 1, '09:10:00', '10:00:00', 'TEACHING'),
    ('SAMPLE_2026', 'TUESDAY', 2, '10:00:00', '10:50:00', 'TEACHING'),
    ('SAMPLE_2026', 'TUESDAY', 3, '10:50:00', '11:40:00', 'TEACHING'),
    ('SAMPLE_2026', 'TUESDAY', 4, '11:40:00', '12:30:00', 'TEACHING'),
    ('SAMPLE_2026', 'TUESDAY', 5, '12:30:00', '14:00:00', 'LUNCH'),
    ('SAMPLE_2026', 'TUESDAY', 6, '14:00:00', '14:45:00', 'TEACHING'),
    ('SAMPLE_2026', 'TUESDAY', 7, '14:45:00', '15:30:00', 'TEACHING'),
    ('SAMPLE_2026', 'TUESDAY', 8, '15:30:00', '16:15:00', 'TEACHING'),
    ('SAMPLE_2026', 'TUESDAY', 9, '16:15:00', '17:00:00', 'TEACHING'),
    ('SAMPLE_2026', 'WEDNESDAY', 1, '09:10:00', '10:00:00', 'TEACHING'),
    ('SAMPLE_2026', 'WEDNESDAY', 2, '10:00:00', '10:50:00', 'TEACHING'),
    ('SAMPLE_2026', 'WEDNESDAY', 3, '10:50:00', '11:40:00', 'TEACHING'),
    ('SAMPLE_2026', 'WEDNESDAY', 4, '11:40:00', '12:30:00', 'TEACHING'),
    ('SAMPLE_2026', 'WEDNESDAY', 5, '12:30:00', '14:00:00', 'LUNCH'),
    ('SAMPLE_2026', 'WEDNESDAY', 6, '14:00:00', '14:45:00', 'TEACHING'),
    ('SAMPLE_2026', 'WEDNESDAY', 7, '14:45:00', '15:30:00', 'TEACHING'),
    ('SAMPLE_2026', 'WEDNESDAY', 8, '15:30:00', '16:15:00', 'TEACHING'),
    ('SAMPLE_2026', 'WEDNESDAY', 9, '16:15:00', '17:00:00', 'TEACHING'),
    ('SAMPLE_2026', 'THURSDAY', 1, '09:10:00', '10:00:00', 'TEACHING'),
    ('SAMPLE_2026', 'THURSDAY', 2, '10:00:00', '10:50:00', 'TEACHING'),
    ('SAMPLE_2026', 'THURSDAY', 3, '10:50:00', '11:40:00', 'TEACHING'),
    ('SAMPLE_2026', 'THURSDAY', 4, '11:40:00', '12:30:00', 'TEACHING'),
    ('SAMPLE_2026', 'THURSDAY', 5, '12:30:00', '14:00:00', 'LUNCH'),
    ('SAMPLE_2026', 'THURSDAY', 6, '14:00:00', '14:45:00', 'TEACHING'),
    ('SAMPLE_2026', 'THURSDAY', 7, '14:45:00', '15:30:00', 'TEACHING'),
    ('SAMPLE_2026', 'THURSDAY', 8, '15:30:00', '16:15:00', 'TEACHING'),
    ('SAMPLE_2026', 'THURSDAY', 9, '16:15:00', '17:00:00', 'TEACHING'),
    ('SAMPLE_2026', 'FRIDAY', 1, '09:10:00', '10:00:00', 'TEACHING'),
    ('SAMPLE_2026', 'FRIDAY', 2, '10:00:00', '10:50:00', 'TEACHING'),
    ('SAMPLE_2026', 'FRIDAY', 3, '10:50:00', '11:40:00', 'TEACHING'),
    ('SAMPLE_2026', 'FRIDAY', 4, '11:40:00', '12:30:00', 'TEACHING'),
    ('SAMPLE_2026', 'FRIDAY', 5, '12:30:00', '14:00:00', 'LUNCH'),
    ('SAMPLE_2026', 'FRIDAY', 6, '14:00:00', '14:45:00', 'TEACHING'),
    ('SAMPLE_2026', 'FRIDAY', 7, '14:45:00', '15:30:00', 'TEACHING'),
    ('SAMPLE_2026', 'FRIDAY', 8, '15:30:00', '16:15:00', 'TEACHING'),
    ('SAMPLE_2026', 'FRIDAY', 9, '16:15:00', '17:00:00', 'TEACHING'),
    ('SAMPLE_2026', 'SATURDAY', 1, '09:10:00', '10:00:00', 'TEACHING'),
    ('SAMPLE_2026', 'SATURDAY', 2, '10:00:00', '10:50:00', 'TEACHING'),
    ('SAMPLE_2026', 'SATURDAY', 3, '10:50:00', '11:40:00', 'TEACHING'),
    ('SAMPLE_2026', 'SATURDAY', 4, '11:40:00', '12:30:00', 'TEACHING'),
    ('SAMPLE_2026', 'SATURDAY', 5, '12:30:00', '14:00:00', 'LUNCH');

-- 4. Copy existing faculty availability rules to matching new slots.
-- Keep the original LEGACY rules intact for historical/reference purposes.
INSERT INTO faculty_availability (
    faculty_id, time_slot_id, reason, availability_type,
    class_id, subject_id, session_type, batch_no
)
SELECT
    fa.faculty_id, new_slot.id, fa.reason, fa.availability_type,
    fa.class_id, fa.subject_id, fa.session_type, fa.batch_no
FROM faculty_availability fa
JOIN time_slots old_slot
    ON old_slot.id = fa.time_slot_id
   AND old_slot.configuration_key = 'LEGACY'
JOIN time_slots new_slot
    ON new_slot.configuration_key = 'SAMPLE_2026'
   AND new_slot.day_of_week = old_slot.day_of_week
   AND new_slot.period_number = old_slot.period_number;

-- 5. Verify configuration row counts and availability copies.
SELECT configuration_key, COUNT(*) AS slot_count
FROM time_slots
GROUP BY configuration_key;

SELECT day_of_week, COUNT(*) AS slot_count
FROM time_slots
WHERE configuration_key = 'SAMPLE_2026'
GROUP BY day_of_week
ORDER BY FIELD(day_of_week,
    'MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY');

SELECT COUNT(*) AS sample_configuration_availability_rules
FROM faculty_availability fa
JOIN time_slots ts ON ts.id = fa.time_slot_id
WHERE ts.configuration_key = 'SAMPLE_2026';
