-- Smart ITCA - SAFE cleanup for the exact fixture used by test-clash-proof.ps1.
-- The PowerShell script refuses to start if any of these codes already exist.
-- This cleanup deliberately uses exact codes, never a broad ZZ% wildcard.
-- Preview the counts first. Run only after the proof test has finished.

USE college_timetable;

SELECT 'ZZP program' AS what, COUNT(*) AS n FROM programs WHERE code = 'ZZP'
UNION ALL SELECT 'ZZD department', COUNT(*) FROM departments WHERE code = 'ZZD'
UNION ALL SELECT 'ZZF1/ZZF2 faculty', COUNT(*) FROM faculty WHERE employee_code IN ('ZZF1','ZZF2')
UNION ALL SELECT 'ZZT1 subject', COUNT(*) FROM subjects WHERE code = 'ZZT1'
UNION ALL SELECT 'ZZCR1/ZZLAB1 rooms', COUNT(*) FROM classrooms WHERE room_code IN ('ZZCR1','ZZLAB1')
UNION ALL SELECT 'ZZ-TEST generations', COUNT(*) FROM timetable_generations WHERE academic_session = 'ZZ-TEST';

START TRANSACTION;

-- Remove timetable entries tied to this test session or its exact fixture IDs.
DELETE FROM timetable_entries
WHERE id > 0 AND (
    generation_id IN (SELECT id FROM timetable_generations WHERE academic_session = 'ZZ-TEST')
    OR class_id IN (SELECT c.id FROM classes c JOIN programs p ON p.id = c.program_id WHERE p.code = 'ZZP')
    OR faculty_id IN (SELECT id FROM faculty WHERE employee_code IN ('ZZF1','ZZF2'))
);

DELETE FROM class_timetables
WHERE id > 0 AND (
    academic_session = 'ZZ-TEST'
    OR class_id IN (SELECT c.id FROM classes c JOIN programs p ON p.id = c.program_id WHERE p.code = 'ZZP')
);

DELETE FROM timetable_generations WHERE id > 0 AND academic_session = 'ZZ-TEST';

DELETE FROM faculty_availability
WHERE id > 0 AND (
    faculty_id IN (SELECT id FROM faculty WHERE employee_code IN ('ZZF1','ZZF2'))
    OR subject_id IN (SELECT id FROM subjects WHERE code = 'ZZT1')
    OR class_id IN (SELECT c.id FROM classes c JOIN programs p ON p.id = c.program_id WHERE p.code = 'ZZP')
);

DELETE FROM faculty_subjects
WHERE id > 0 AND (
    faculty_id IN (SELECT id FROM faculty WHERE employee_code IN ('ZZF1','ZZF2'))
    OR subject_id IN (SELECT id FROM subjects WHERE code = 'ZZT1')
);

DELETE FROM class_subjects
WHERE id > 0 AND (
    subject_id IN (SELECT id FROM subjects WHERE code IN ('ZZT1','ZZP1'))
    OR class_id IN (SELECT c.id FROM classes c JOIN programs p ON p.id = c.program_id WHERE p.code = 'ZZP')
);

DELETE FROM classes WHERE id > 0 AND program_id IN (SELECT id FROM programs WHERE code = 'ZZP');
DELETE FROM programs WHERE id > 0 AND code = 'ZZP';
DELETE FROM subjects WHERE id > 0 AND code IN ('ZZT1','ZZP1');
DELETE FROM faculty WHERE id > 0 AND employee_code IN ('ZZF1','ZZF2');
DELETE FROM classrooms WHERE id > 0 AND room_code IN ('ZZCR1','ZZLAB1');
DELETE FROM departments WHERE id > 0 AND code = 'ZZD';

COMMIT;

SELECT
 (SELECT COUNT(*) FROM programs WHERE code = 'ZZP') AS zz_programs,
 (SELECT COUNT(*) FROM faculty WHERE employee_code IN ('ZZF1','ZZF2')) AS zz_faculty,
 (SELECT COUNT(*) FROM subjects WHERE code IN ('ZZT1','ZZP1')) AS zz_subjects,
 (SELECT COUNT(*) FROM classrooms WHERE room_code IN ('ZZCR1','ZZLAB1')) AS zz_rooms,
 (SELECT COUNT(*) FROM timetable_generations WHERE academic_session = 'ZZ-TEST') AS zz_generations,
 (SELECT COUNT(*) FROM class_timetables WHERE status = 'ACTIVE') AS active_class_timetables_should_remain_4;
