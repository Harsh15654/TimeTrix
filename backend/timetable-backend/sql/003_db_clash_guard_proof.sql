-- Smart ITCA - proves that the DATABASE ITSELF refuses double booking.
-- Each test tries to insert a clashing row. Every INSERT MUST FAIL with
-- ERROR 1062 (Duplicate entry ...). Each test is rolled back, so nothing is stored
-- even if an insert unexpectedly succeeds.
--
-- Needs at least one live entry (the migrated 2026-27 ODD timetables are enough).
-- --force makes mysql continue after the expected errors:
--   Get-Content sql\003_db_clash_guard_proof.sql | mysql --force -u root -p college_timetable
--
-- Expected message of each test names the key that stopped it:
--   Test 1 -> uk_active_faculty_slot
--   Test 2 -> uk_active_room_slot
--   Test 3 -> uk_active_class_batch_slot
-- If a test prints NO error, that guard is missing (see sql\001 for the ALTER TABLE lines).

USE college_timetable;

-- Preflight: these counts must all be >= 1 before interpreting duplicate-key
-- errors as proof. If an INSERT affects zero rows, the test is inconclusive.
SELECT
 (SELECT COUNT(*) FROM timetable_entries WHERE active_session IS NOT NULL) AS active_entries,
 (SELECT COUNT(*) FROM timetable_generations) AS generations_available,
 (SELECT COUNT(*) FROM classes) AS classes_available,
 (SELECT COUNT(*) FROM faculty) AS faculty_available,
 (SELECT COUNT(*) FROM classrooms) AS classrooms_available,
 (SELECT COUNT(*) FROM timetable_entries e WHERE e.active_session IS NOT NULL
    AND EXISTS (SELECT 1 FROM timetable_generations g WHERE g.id <> e.generation_id)
    AND EXISTS (SELECT 1 FROM classes c WHERE c.id <> e.class_id)) AS source_rows_with_alternates;

-- IMPORTANT: inspect the preflight result. source_rows_with_alternates must be
-- >= 1. Run with --force only so expected duplicate-key errors do not stop later tests.

-- ---- Test 1: same FACULTY, same period, in another generation/class/room -------
START TRANSACTION;
INSERT INTO timetable_entries
    (generation_id, class_id, subject_id, faculty_id, classroom_id, time_slot_id,
     session_type, batch_no, block_id, active_session)
SELECT (SELECT g.id FROM timetable_generations g WHERE g.id <> e.generation_id ORDER BY g.id LIMIT 1),
       (SELECT c.id FROM classes c WHERE c.id <> e.class_id ORDER BY c.id LIMIT 1),
       e.subject_id,
       e.faculty_id,
       (SELECT r.id FROM classrooms r WHERE r.id <> e.classroom_id
          AND NOT EXISTS (SELECT 1 FROM timetable_entries x WHERE x.active_session = e.active_session
                            AND x.classroom_id = r.id AND x.time_slot_id = e.time_slot_id)
        ORDER BY r.id LIMIT 1),
       e.time_slot_id, e.session_type, 90, 9999, e.active_session
FROM timetable_entries e WHERE e.active_session IS NOT NULL ORDER BY e.id LIMIT 1;
ROLLBACK;

-- ---- Test 2: same ROOM, same period, with another faculty/class/generation ------
START TRANSACTION;
INSERT INTO timetable_entries
    (generation_id, class_id, subject_id, faculty_id, classroom_id, time_slot_id,
     session_type, batch_no, block_id, active_session)
SELECT (SELECT g.id FROM timetable_generations g WHERE g.id <> e.generation_id ORDER BY g.id LIMIT 1),
       (SELECT c.id FROM classes c WHERE c.id <> e.class_id ORDER BY c.id LIMIT 1),
       e.subject_id,
       (SELECT f.id FROM faculty f WHERE f.id <> e.faculty_id
          AND NOT EXISTS (SELECT 1 FROM timetable_entries x WHERE x.active_session = e.active_session
                            AND x.faculty_id = f.id AND x.time_slot_id = e.time_slot_id)
        ORDER BY f.id LIMIT 1),
       e.classroom_id,
       e.time_slot_id, e.session_type, 90, 9999, e.active_session
FROM timetable_entries e WHERE e.active_session IS NOT NULL ORDER BY e.id LIMIT 1;
ROLLBACK;

-- ---- Test 3: same CLASS + BATCH, same period, with another faculty/room/generation
START TRANSACTION;
INSERT INTO timetable_entries
    (generation_id, class_id, subject_id, faculty_id, classroom_id, time_slot_id,
     session_type, batch_no, block_id, active_session)
SELECT (SELECT g.id FROM timetable_generations g WHERE g.id <> e.generation_id ORDER BY g.id LIMIT 1),
       e.class_id,
       e.subject_id,
       (SELECT f.id FROM faculty f WHERE f.id <> e.faculty_id
          AND NOT EXISTS (SELECT 1 FROM timetable_entries x WHERE x.active_session = e.active_session
                            AND x.faculty_id = f.id AND x.time_slot_id = e.time_slot_id)
        ORDER BY f.id LIMIT 1),
       (SELECT r.id FROM classrooms r WHERE r.id <> e.classroom_id
          AND NOT EXISTS (SELECT 1 FROM timetable_entries x WHERE x.active_session = e.active_session
                            AND x.classroom_id = r.id AND x.time_slot_id = e.time_slot_id)
        ORDER BY r.id LIMIT 1),
       e.time_slot_id, e.session_type, e.batch_no, 9999, e.active_session
FROM timetable_entries e WHERE e.active_session IS NOT NULL ORDER BY e.id LIMIT 1;
ROLLBACK;

-- ---- Check: nothing was stored (must return 0) -----------------------------------
SELECT COUNT(*) AS rows_with_block_id_9999 FROM timetable_entries WHERE block_id = 9999;
