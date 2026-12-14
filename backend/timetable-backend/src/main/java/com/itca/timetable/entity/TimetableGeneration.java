
package com.itca.timetable.entity;

import com.itca.timetable.enums.GenerationMode;
import com.itca.timetable.enums.GenerationStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "timetable_generations")
public class TimetableGeneration extends BaseEntity {

    @Column(name = "academic_session", nullable = false, length = 20)
    private String academicSession;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private GenerationStatus status;

    // Legacy field retained for existing database compatibility.
    // New generation logic must not assign activeKey = 1.
    @Column(name = "active_key", unique = true)
    private Integer activeKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "generation_mode", length = 16)
    private GenerationMode mode;

    @Column(name = "scope_note", length = 500)
    private String scopeNote;

    @Column(name = "generated_at", nullable = false)
    private LocalDateTime generatedAt;

    @Column(name = "total_sessions", nullable = false)
    private int totalSessions;

    @Column(name = "scheduled_sessions", nullable = false)
    private int scheduledSessions;

    @Column(name = "solver_nodes", nullable = false)
    private long solverNodes;

    @Column(name = "duration_ms", nullable = false)
    private long durationMs;

    @Column(columnDefinition = "TEXT")
    private String report;

    @PrePersist
    void onCreate() {
        if (generatedAt == null) {
            generatedAt = LocalDateTime.now();
        }
    }

    public String getAcademicSession() {
        return academicSession;
    }

    public void setAcademicSession(String academicSession) {
        this.academicSession = academicSession;
    }

    public GenerationStatus getStatus() {
        return status;
    }

    public void setStatus(GenerationStatus status) {
        this.status = status;
    }

    public Integer getActiveKey() {
        return activeKey;
    }

    public void setActiveKey(Integer activeKey) {
        this.activeKey = activeKey;
    }

    public GenerationMode getMode() {
        return mode == null
                ? GenerationMode.WHOLE_COLLEGE
                : mode;
    }

    public void setMode(GenerationMode mode) {
        this.mode = mode;
    }

    public String getScopeNote() {
        return scopeNote;
    }

    public void setScopeNote(String scopeNote) {
        if (scopeNote != null && scopeNote.length() > 500) {
            scopeNote = scopeNote.substring(0, 497) + "...";
        }
        this.scopeNote = scopeNote;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(LocalDateTime generatedAt) {
        this.generatedAt = generatedAt;
    }

    public int getTotalSessions() {
        return totalSessions;
    }

    public void setTotalSessions(int totalSessions) {
        this.totalSessions = totalSessions;
    }

    public int getScheduledSessions() {
        return scheduledSessions;
    }

    public void setScheduledSessions(int scheduledSessions) {
        this.scheduledSessions = scheduledSessions;
    }

    public long getSolverNodes() {
        return solverNodes;
    }

    public void setSolverNodes(long solverNodes) {
        this.solverNodes = solverNodes;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(long durationMs) {
        this.durationMs = durationMs;
    }

    public String getReport() {
        return report;
    }

    public void setReport(String report) {
        this.report = report;
    }
}
