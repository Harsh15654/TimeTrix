package com.itca.timetable.entity;

import com.itca.timetable.enums.RoomAllocationPolicy;
import com.itca.timetable.enums.RoomType;
import jakarta.persistence.*;

@Entity
@Table(name = "classrooms")
public class Classroom extends BaseEntity {

    @Column(name = "room_code", nullable = false, unique = true, length = 20)
    private String roomCode;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "room_type", nullable = false, length = 20)
    private RoomType roomType;

    @Column(nullable = false)
    private int capacity;

    @Column(nullable = false)
    private boolean available = true;

    /**
     * How this room is allocated. Default SHARED for backward compatibility.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "allocation_policy", nullable = false, length = 20)
    private RoomAllocationPolicy allocationPolicy = RoomAllocationPolicy.SHARED;

    /**
     * When allocationPolicy = DEDICATED, this is the class that owns the room.
     * Null means no owner (treated as SHARED for practical purposes).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dedicated_class_id")
    private AcademicClass dedicatedClass;

    /**
     * When true, a class whose dedicated/home room is unavailable may use
     * another suitable SHARED or HOME_PREFERRED room of the same type.
     * Only meaningful for the owning class side; stored here for simplicity
     * so coordinators can set it per room. Default true.
     */
    @Column(name = "allow_fallback", nullable = false)
    private boolean allowFallback = true;

    public String getRoomCode() { return roomCode; }
    public void setRoomCode(String roomCode) { this.roomCode = roomCode; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public RoomType getRoomType() { return roomType; }
    public void setRoomType(RoomType roomType) { this.roomType = roomType; }

    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }

    public RoomAllocationPolicy getAllocationPolicy() {
        return allocationPolicy == null ? RoomAllocationPolicy.SHARED : allocationPolicy;
    }
    public void setAllocationPolicy(RoomAllocationPolicy allocationPolicy) {
        this.allocationPolicy = allocationPolicy;
    }

    public AcademicClass getDedicatedClass() { return dedicatedClass; }
    public void setDedicatedClass(AcademicClass dedicatedClass) {
        this.dedicatedClass = dedicatedClass;
    }

    public boolean isAllowFallback() { return allowFallback; }
    public void setAllowFallback(boolean allowFallback) {
        this.allowFallback = allowFallback;
    }
}
