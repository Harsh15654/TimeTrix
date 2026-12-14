package com.itca.timetable.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "faculty")
public class Faculty extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(name = "employee_code", nullable = false, unique = true, length = 20)
    private String employeeCode;

    /** Initials printed in timetable cells (for example "SM"). Optional. */
    @Column(name = "short_code", length = 10)
    private String shortCode;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(length = 120)
    private String email;

    @Column(length = 60)
    private String designation;

    @Column(name = "max_weekly_periods", nullable = false)
    private int maxWeeklyPeriods = 18;

    @Column(nullable = false)
    private boolean active = true;

    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }

    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }

    public String getShortCode() { return shortCode; }
    public void setShortCode(String shortCode) { this.shortCode = shortCode; }

    /** Short code if set, otherwise the employee code. */
    public String getDisplayCode() {
        return shortCode == null || shortCode.isBlank() ? employeeCode : shortCode;
    }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getDesignation() { return designation; }
    public void setDesignation(String designation) { this.designation = designation; }

    public int getMaxWeeklyPeriods() { return maxWeeklyPeriods; }
    public void setMaxWeeklyPeriods(int maxWeeklyPeriods) {
        this.maxWeeklyPeriods = maxWeeklyPeriods;
    }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
