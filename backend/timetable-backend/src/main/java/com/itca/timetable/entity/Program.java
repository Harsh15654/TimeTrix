package com.itca.timetable.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "programs")
public class Program extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "duration_semesters", nullable = false)
    private int durationSemesters;

    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getDurationSemesters() { return durationSemesters; }
    public void setDurationSemesters(int durationSemesters) {
        this.durationSemesters = durationSemesters;
    }
}