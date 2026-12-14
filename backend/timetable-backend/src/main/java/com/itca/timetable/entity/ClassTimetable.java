
package com.itca.timetable.entity;

import com.itca.timetable.enums.ClassTimetableStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "class_timetables",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_class_timetable_active",
                        columnNames = {"class_id", "active_session"}
                )
        }
)
public class ClassTimetable extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "generation_id", nullable = false)
    private TimetableGeneration generation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_id", nullable = false)
    private AcademicClass academicClass;

    @Column(name = "academic_session", nullable = false, length = 20)
    private String academicSession;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private ClassTimetableStatus status;

    @Column(name = "active_session", length = 20)
    private String activeSession;

    @Column(name = "entry_count", nullable = false)
    private int entryCount;

    @Column(name = "activated_at", nullable = false)
    private LocalDateTime activatedAt;

    protected ClassTimetable() {
    }

    public ClassTimetable(
            TimetableGeneration generation,
            AcademicClass academicClass,
            String academicSession,
            int entryCount
    ) {
        this.generation = generation;
        this.academicClass = academicClass;
        this.academicSession = academicSession;
        this.entryCount = entryCount;
        this.status = ClassTimetableStatus.ACTIVE;
        this.activeSession = academicSession;
        this.activatedAt = LocalDateTime.now();
    }

    public void archive() {
        this.status = ClassTimetableStatus.ARCHIVED;
        this.activeSession = null;
    }

    public boolean isActive() {
        return activeSession != null;
    }

    public TimetableGeneration getGeneration() {
        return generation;
    }

    public AcademicClass getAcademicClass() {
        return academicClass;
    }

    public String getAcademicSession() {
        return academicSession;
    }

    public ClassTimetableStatus getStatus() {
        return status;
    }

    public String getActiveSession() {
        return activeSession;
    }

    public int getEntryCount() {
        return entryCount;
    }

    public LocalDateTime getActivatedAt() {
        return activatedAt;
    }
}
