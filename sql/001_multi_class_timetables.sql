
-- Smart ITCA: Multi-class timetable migration
-- Run only after the updated entities have been started once
-- and Hibernate has created the new table/columns.

USE college_timetable;

-- 1. Convert the previous active generation into class-wise active timetables.
INSERT INTO class_timetables
(
    generation_id,
    class_id,
    academic_session,
    status,
    active_session,
    entry_count,
    activated_at
)
SELECT
    e.generation_id,
    e.class_id,
    g.academic_session,
    'ACTIVE',
    g.academic_session,
    COUNT(*),
    g.generated_at
FROM timetable_entries e
         JOIN timetable_generations g
              ON g.id = e.generation_id
WHERE g.active_key = 1
  AND NOT EXISTS (
    SELECT 1
    FROM class_timetables c
    WHERE c.generation_id = e.generation_id
      AND c.class_id = e.class_id
)
GROUP BY
    e.generation_id,
    e.class_id,
    g.academic_session,
    g.generated_at;

-- 2. Convert previous successful generations into archived history.
INSERT INTO class_timetables
(
    generation_id,
    class_id,
    academic_session,
    status,
    active_session,
    entry_count,
    activated_at
)
SELECT
    e.generation_id,
    e.class_id,
    g.academic_session,
    'ARCHIVED',
    NULL,
    COUNT(*),
    g.generated_at
FROM timetable_entries e
         JOIN timetable_generations g
              ON g.id = e.generation_id
WHERE g.status = 'SUCCESS'
  AND (g.active_key IS NULL OR g.active_key <> 1)
  AND NOT EXISTS (
    SELECT 1
    FROM class_timetables c
    WHERE c.generation_id = e.generation_id
      AND c.class_id = e.class_id
)
GROUP BY
    e.generation_id,
    e.class_id,
    g.academic_session,
    g.generated_at;

-- 3. Mark entries of the previous active generation as live.
UPDATE timetable_entries e
    JOIN timetable_generations g
ON g.id = e.generation_id
    SET e.active_session = g.academic_session
WHERE g.active_key = 1;

-- 4. Set defaults for legacy generation records.
UPDATE timetable_generations
SET generation_mode = 'WHOLE_COLLEGE'
WHERE generation_mode IS NULL;

UPDATE timetable_generations
SET scope_note = 'Legacy whole-college generation'
WHERE scope_note IS NULL;

-- 5. Retire the legacy single-active key.
UPDATE timetable_generations
SET active_key = NULL;

-- Verify indexes:
-- SHOW INDEX FROM timetable_entries
-- WHERE Key_name LIKE 'uk_active%';
