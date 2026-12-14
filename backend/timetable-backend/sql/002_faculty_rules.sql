-- Smart ITCA - Batch 2B migration: faculty short code, theory/practical
-- eligibility, availability types and fixed slots.
-- Run AFTER the new backend has started once (Hibernate ddl-auto=update adds
-- the new columns). Safe to run twice. Nothing is deleted.

USE college_timetable;

-- 1. Old availability rows mean UNAVAILABLE.
UPDATE faculty_availability
SET availability_type = 'UNAVAILABLE'
WHERE availability_type IS NULL AND id > 0;

-- 2. Existing eligibility rows keep working for theory AND practical.
--    (The columns were created with DEFAULT 1; this only repairs any NULL/0
--    that an older Hibernate run may have left.)
UPDATE faculty_subjects
SET can_teach_theory = 1, can_teach_practical = 1
WHERE id > 0 AND can_teach_theory = 0 AND can_teach_practical = 0;

-- ---------------------------------------------------------------
-- CHECKS (read only)
--   SHOW COLUMNS FROM faculty_subjects LIKE 'can_teach%';     -- Default must be 1
--   SHOW COLUMNS FROM faculty LIKE 'short_code';
--   SELECT availability_type, COUNT(*) FROM faculty_availability GROUP BY availability_type;
--   SELECT COUNT(*) FROM faculty_subjects WHERE can_teach_theory = 0 OR can_teach_practical = 0;
--
-- Optional: set initials for the Excel export, for example
--   UPDATE faculty SET short_code = 'SM' WHERE employee_code = 'FAC01';
-- ---------------------------------------------------------------
