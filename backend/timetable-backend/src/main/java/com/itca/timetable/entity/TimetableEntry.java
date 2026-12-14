
package com.itca.timetable.entity;

import com.itca.timetable.enums.SessionType;
import jakarta.persistence.*;

@Entity
@Table(
        name = "timetable_entries",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_entry_room_slot",
                        columnNames = {
                                "generation_id", "classroom_id", "time_slot_id"
                        }
                ),
                @UniqueConstraint(
                        name = "uk_entry_faculty_slot",
                        columnNames = {
                                "generation_id", "faculty_id", "time_slot_id"
                        }
                ),
                @UniqueConstraint(
                        name = "uk_entry_class_batch_slot",
                        columnNames = {
                                "generation_id", "class_id", "batch_no", "time_slot_id"
                        }
                ),
                @UniqueConstraint(
                        name = "uk_active_faculty_slot",
                        columnNames = {
                                "active_session", "faculty_id", "time_slot_id"
                        }
                ),
                @UniqueConstraint(
                        name = "uk_active_room_slot",
                        columnNames = {
                                "active_session", "classroom_id", "time_slot_id"
                        }
                ),
                @UniqueConstraint(
                        name = "uk_active_class_batch_slot",
                        columnNames = {
                                "active_session", "class_id", "batch_no", "time_slot_id"
                        }
                )
        }
)
public class TimetableEntry extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "generation_id", nullable = false)
    private TimetableGeneration generation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_id", nullable = false)
    private AcademicClass academicClass;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "faculty_id", nullable = false)
    private Faculty faculty;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "classroom_id", nullable = false)
    private Classroom classroom;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "time_slot_id", nullable = false)
    private TimeSlot timeSlot;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_type", nullable = false, length = 12)
    private SessionType sessionType;

    @Column(name = "batch_no", nullable = false)
    private int batchNo;

    @Column(name = "block_id", nullable = false)
    private int blockId;

    @Column(name = "active_session", length = 20)
    private String activeSession;

    public TimetableGeneration getGeneration() {
        return generation;
    }

    public void setGeneration(TimetableGeneration generation) {
        this.generation = generation;
    }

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

    public Classroom getClassroom() {
        return classroom;
    }

    public void setClassroom(Classroom classroom) {
        this.classroom = classroom;
    }

    public TimeSlot getTimeSlot() {
        return timeSlot;
    }

    public void setTimeSlot(TimeSlot timeSlot) {
        this.timeSlot = timeSlot;
    }

    public SessionType getSessionType() {
        return sessionType;
    }

    public void setSessionType(SessionType sessionType) {
        this.sessionType = sessionType;
    }

    public int getBatchNo() {
        return batchNo;
    }

    public void setBatchNo(int batchNo) {
        this.batchNo = batchNo;
    }

    public int getBlockId() {
        return blockId;
    }

    public void setBlockId(int blockId) {
        this.blockId = blockId;
    }

    public String getActiveSession() {
        return activeSession;
    }

    public void setActiveSession(String activeSession) {
        this.activeSession = activeSession;
    }
}
