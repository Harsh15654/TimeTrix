package com.itca.timetable.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "classes",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_class_program_sem_section",
                columnNames = {"program_id", "semester", "section"}
        )
)
public class AcademicClass extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "program_id", nullable = false)
    private Program program;

    @Column(nullable = false)
    private int semester;

    @Column(nullable = false, columnDefinition = "VARCHAR(10) NOT NULL DEFAULT ''")
    private String section = "";

    @Column(name = "student_strength", nullable = false)
    private int studentStrength;

    @Column(name = "batch_count", nullable = false)
    private int batchCount = 3;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "home_classroom_id")
    private Classroom homeClassroom;

    public Program getProgram() { return program; }
    public void setProgram(Program program) { this.program = program; }

    public int getSemester() { return semester; }
    public void setSemester(int semester) { this.semester = semester; }

    public String getSection() { return section; }
    public void setSection(String section) {
        this.section = section == null ? "" : section.trim();
    }

    public int getStudentStrength() { return studentStrength; }
    public void setStudentStrength(int studentStrength) {
        this.studentStrength = studentStrength;
    }

    public int getBatchCount() { return batchCount; }
    public void setBatchCount(int batchCount) { this.batchCount = batchCount; }

    public Classroom getHomeClassroom() { return homeClassroom; }
    public void setHomeClassroom(Classroom homeClassroom) {
        this.homeClassroom = homeClassroom;
    }
}