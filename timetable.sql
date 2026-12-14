create database college_timetable;
USE college_timetable;

SELECT 'departments' AS table_name, COUNT(*) AS total FROM departments
UNION ALL
SELECT 'programs', COUNT(*) FROM programs
UNION ALL
SELECT 'classes', COUNT(*) FROM classes
UNION ALL
SELECT 'subjects', COUNT(*) FROM subjects
UNION ALL
SELECT 'faculty', COUNT(*) FROM faculty
UNION ALL
SELECT 'classrooms', COUNT(*) FROM classrooms
UNION ALL
SELECT 'time_slots', COUNT(*) FROM time_slots
UNION ALL
SELECT 'class_subjects', COUNT(*) FROM class_subjects
UNION ALL
SELECT 'faculty_subjects', COUNT(*) FROM faculty_subjects
UNION ALL
SELECT 'faculty_availability', COUNT(*) FROM faculty_availability;
SELECT id, status, active_key, total_sessions, scheduled_sessions, solver_nodes
FROM timetable_generations;
SELECT COUNT(*) AS entries
FROM timetable_entries
WHERE generation_id = (SELECT id FROM timetable_generations WHERE active_key = 1);
SELECT f.employee_code, COUNT(*) AS periods, f.max_weekly_periods
FROM timetable_entries e
JOIN faculty f ON f.id = e.faculty_id
WHERE e.generation_id = (SELECT id FROM timetable_generations WHERE active_key = 1)
GROUP BY f.id, f.employee_code, f.max_weekly_periods
ORDER BY f.employee_code;
SELECT id, status, active_key FROM timetable_generations ORDER BY id;
SELECT room_code, available FROM classrooms WHERE room_code LIKE 'LAB%';
UPDATE classrooms SET available = 1 WHERE room_code LIKE 'LAB%';
UPDATE classrooms SET available = 0 WHERE room_code LIKE 'LAB%';