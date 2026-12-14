package com.itca.timetable.dto;

import com.itca.timetable.enums.RoomAllocationPolicy;
import com.itca.timetable.enums.RoomType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of POST /api/classrooms and PUT /api/classrooms/{id}. */
public record ClassroomRequest(
        @NotBlank(message = "Room code is required")
        @Size(max = 20, message = "Room code must be at most 20 characters") String roomCode,
        @NotBlank(message = "Room name is required")
        @Size(max = 100, message = "Room name must be at most 100 characters") String name,
        @NotNull(message = "Room type is required") RoomType roomType,
        @Min(value = 1, message = "Capacity must be at least 1")
        @Max(value = 500, message = "Capacity must be at most 500") int capacity,
        Boolean available,
        RoomAllocationPolicy allocationPolicy,
        Long dedicatedClassId,
        Boolean allowFallback) {

    public boolean availableOrDefault() {
        return available == null || available;
    }

    public RoomAllocationPolicy policyOrDefault() {
        return allocationPolicy == null ? RoomAllocationPolicy.SHARED : allocationPolicy;
    }

    public boolean allowFallbackOrDefault() {
        return allowFallback == null || allowFallback;
    }
}
