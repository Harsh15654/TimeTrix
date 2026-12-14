package com.itca.timetable.entity;

import jakarta.persistence.*;

/**
 * Faculty is eligible for a subject. The two flags say for which kind of
 * session: theory (lectures and tutorials) and/or practical (lab).
 * Both default to TRUE, also for rows that existed before the flags.
 */
@Entity
@Table(name = "faculty_subjects",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_faculty_subject",
                columnNames = {"faculty_id", "subject_id"}
        )
)
public class FacultySubject extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "faculty_id", nullable = false)
    private Faculty faculty;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "can_teach_theory", nullable = false,
            columnDefinition = "TINYINT(1) NOT NULL DEFAULT 1")
    private boolean canTeachTheory = true;

    @Column(name = "can_teach_practical", nullable = false,
            columnDefinition = "TINYINT(1) NOT NULL DEFAULT 1")
    private boolean canTeachPractical = true;

    public Faculty getFaculty() { return faculty; }
    public void setFaculty(Faculty faculty) { this.faculty = faculty; }

    public Subject getSubject() { return subject; }
    public void setSubject(Subject subject) { this.subject = subject; }

    public boolean isCanTeachTheory() { return canTeachTheory; }
    public void setCanTeachTheory(boolean canTeachTheory) { this.canTeachTheory = canTeachTheory; }

    public boolean isCanTeachPractical() { return canTeachPractical; }
    public void setCanTeachPractical(boolean canTeachPractical) {
        this.canTeachPractical = canTeachPractical;
    }
}
