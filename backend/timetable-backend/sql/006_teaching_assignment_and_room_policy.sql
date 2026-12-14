-- 006_teaching_assignment_and_room_policy.sql
-- Safe to run after Hibernate ddl-auto=update has created base columns,
-- or run manually if you prefer explicit migrations.
-- Nothing is deleted.

USE college_timetable;

-- Teaching assignments (coordinator staffing decisions)
CREATE TABLE IF NOT EXISTS teaching_assignments (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    class_id        BIGINT NOT NULL,
    subject_id      BIGINT NOT NULL,
    faculty_id      BIGINT NOT NULL,
    session_type    VARCHAR(12) NOT NULL,
    weekly_hours    INT NOT NULL,
    batch_no        INT NOT NULL DEFAULT 0,
    notes           VARCHAR(200) NULL,
    CONSTRAINT fk_ta_class   FOREIGN KEY (class_id)   REFERENCES classes(id),
    CONSTRAINT fk_ta_subject FOREIGN KEY (subject_id) REFERENCES subjects(id),
    CONSTRAINT fk_ta_faculty FOREIGN KEY (faculty_id) REFERENCES faculty(id),
    CONSTRAINT uk_ta_class_subject_type_batch
        UNIQUE (class_id, subject_id, session_type, batch_no)
);

-- Classroom allocation policy
-- allocation_policy: DEDICATED | HOME_PREFERRED | SHARED
ALTER TABLE classrooms
    ADD COLUMN IF NOT EXISTS allocation_policy VARCHAR(20) NOT NULL DEFAULT 'SHARED';

ALTER TABLE classrooms
    ADD COLUMN IF NOT EXISTS dedicated_class_id BIGINT NULL;

ALTER TABLE classrooms
    ADD COLUMN IF NOT EXISTS allow_fallback TINYINT(1) NOT NULL DEFAULT 1;

-- Optional FK (ignore error if already present)
-- ALTER TABLE classrooms
--     ADD CONSTRAINT fk_classroom_dedicated_class
--     FOREIGN KEY (dedicated_class_id) REFERENCES classes(id);

-- CHECKS
-- SHOW COLUMNS FROM teaching_assignments;
-- SHOW COLUMNS FROM classrooms LIKE 'allocation%';
-- SHOW COLUMNS FROM classrooms LIKE 'dedicated%';
-- SHOW COLUMNS FROM classrooms LIKE 'allow%';
