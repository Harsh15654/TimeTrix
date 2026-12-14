package com.itca.timetable.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "class_subjects",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_class_subject",
                columnNames = {"class_id", "subject_id"}
        )
)
public class ClassSubject extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_id", nullable = false)
    private AcademicClass academicClass;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    public AcademicClass getAcademicClass() { return academicClass; }
    public void setAcademicClass(AcademicClass academicClass) {
        this.academicClass = academicClass;
    }

    public Subject getSubject() { return subject; }
    public void setSubject(Subject subject) { this.subject = subject; }
}