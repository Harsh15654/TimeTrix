package com.itca.timetable.entity;

import com.itca.timetable.enums.SessionType;
import jakarta.persistence.*;

/**
 * Coordinator-controlled teaching assignment.
 *
 * This is the single source of truth for "which faculty teaches which
 * subject for which class, for which session type, and how many weekly
 * periods".
 *
 * The CSP solver must use the faculty recorded here. It must never
 * randomly select another eligible faculty when an assignment exists.
 *
 * batchNo:
 *   0 = whole class (normal for LECTURE; also allowed for TUTORIAL/PRACTICAL
 *       when one faculty covers all batches).
 *   1..N = specific practical / tutorial batch.
 */
@Entity
@Table(
        name = "teaching_assignments",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_ta_class_subject_type_batch",
                columnNames = {"class_id", "subject_id", "session_type", "batch_no"}
        )
)
public class TeachingAssignment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_id", nullable = false)
    private AcademicClass academicClass;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "faculty_id", nullable = false)
    private Faculty faculty;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_type", nullable = false, length = 12)
    private SessionType sessionType;

    /**
     * Number of weekly periods this faculty is responsible for under
     * this assignment. Must be positive. Sum across assignments for the
     * same (class, subject, sessionType) must equal the subject's
     * corresponding L / T / P hours.
     */
    @Column(name = "weekly_hours", nullable = false)
    private int weeklyHours;

    /**
     * 0 = whole class / all batches.
     * 1..batchCount = specific batch.
     */
    @Column(name = "batch_no", nullable = false)
    private int batchNo = 0;

    @Column(length = 200)
    private String notes;

    public AcademicClass getAcademicClass() {
        return academicClass;
    }

    public void setAcademicClass(AcademicClass academicClass) {
        this.academicClass = academicClass;
    }

    public Subject getSubject() {
        return subject;
    }

    public void setSubject(Subject subject) {
        this.subject = subject;
    }

    public Faculty getFaculty() {
        return faculty;
    }

    public void setFaculty(Faculty faculty) {
        this.faculty = faculty;
    }

    public SessionType getSessionType() {
        return sessionType;
    }

    public void setSessionType(SessionType sessionType) {
        this.sessionType = sessionType;
    }

    public int getWeeklyHours() {
        return weeklyHours;
    }

    public void setWeeklyHours(int weeklyHours) {
        this.weeklyHours = weeklyHours;
    }

    public int getBatchNo() {
        return batchNo;
    }

    public void setBatchNo(int batchNo) {
        this.batchNo = batchNo;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
