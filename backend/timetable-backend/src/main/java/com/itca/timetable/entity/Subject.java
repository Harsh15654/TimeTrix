package com.itca.timetable.entity;

import com.itca.timetable.enums.SubjectType;
import jakarta.persistence.*;
import org.hibernate.annotations.Check;

@Entity
@Table(name = "subjects")
@Check(constraints = "practical_hours % 2 = 0")
public class Subject extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "lecture_hours", nullable = false)
    private int lectureHours;

    @Column(name = "tutorial_hours", nullable = false)
    private int tutorialHours;

    @Column(name = "practical_hours", nullable = false)
    private int practicalHours;

    @Enumerated(EnumType.STRING)
    @Column(name = "subject_type", nullable = false, length = 20)
    private SubjectType subjectType;

    @Column(name = "requires_lab", nullable = false)
    private boolean requiresLab;

    @Column(nullable = false)
    private boolean schedulable = true;

    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getLectureHours() { return lectureHours; }
    public void setLectureHours(int lectureHours) { this.lectureHours = lectureHours; }

    public int getTutorialHours() { return tutorialHours; }
    public void setTutorialHours(int tutorialHours) { this.tutorialHours = tutorialHours; }

    public int getPracticalHours() { return practicalHours; }
    public void setPracticalHours(int practicalHours) { this.practicalHours = practicalHours; }

    public SubjectType getSubjectType() { return subjectType; }
    public void setSubjectType(SubjectType subjectType) { this.subjectType = subjectType; }

    public boolean isRequiresLab() { return requiresLab; }
    public void setRequiresLab(boolean requiresLab) { this.requiresLab = requiresLab; }

    public boolean isSchedulable() { return schedulable; }
    public void setSchedulable(boolean schedulable) { this.schedulable = schedulable; }
}