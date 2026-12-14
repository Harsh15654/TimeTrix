package com.itca.timetable.entity;

import com.itca.timetable.enums.AvailabilityType;
import com.itca.timetable.enums.SessionType;
import jakarta.persistence.*;

/**
 * One rule per faculty and time slot.
 *
 * Old rows have no type (NULL) and mean UNAVAILABLE, which is what the
 * getter returns. FIXED rules also say WHICH session must be taught:
 * class + subject + session type + batch (0 for a lecture).
 */
@Entity
@Table(name = "faculty_availability",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_faculty_slot",
                columnNames = {"faculty_id", "time_slot_id"}
        )
)
public class FacultyAvailability extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "faculty_id", nullable = false)
    private Faculty faculty;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "time_slot_id", nullable = false)
    private TimeSlot timeSlot;

    @Column(length = 200)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "availability_type", length = 12)
    private AvailabilityType availabilityType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "class_id")
    private AcademicClass academicClass;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id")
    private Subject subject;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_type", length = 12)
    private SessionType sessionType;

    @Column(name = "batch_no")
    private Integer batchNo;

    public Faculty getFaculty() { return faculty; }
    public void setFaculty(Faculty faculty) { this.faculty = faculty; }

    public TimeSlot getTimeSlot() { return timeSlot; }
    public void setTimeSlot(TimeSlot timeSlot) { this.timeSlot = timeSlot; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public AvailabilityType getAvailabilityType() {
        return availabilityType == null ? AvailabilityType.UNAVAILABLE : availabilityType;
    }
    public void setAvailabilityType(AvailabilityType availabilityType) {
        this.availabilityType = availabilityType;
    }

    public AcademicClass getAcademicClass() { return academicClass; }
    public void setAcademicClass(AcademicClass academicClass) { this.academicClass = academicClass; }

    public Subject getSubject() { return subject; }
    public void setSubject(Subject subject) { this.subject = subject; }

    public SessionType getSessionType() { return sessionType; }
    public void setSessionType(SessionType sessionType) { this.sessionType = sessionType; }

    public Integer getBatchNo() { return batchNo; }
    public void setBatchNo(Integer batchNo) { this.batchNo = batchNo; }
}
