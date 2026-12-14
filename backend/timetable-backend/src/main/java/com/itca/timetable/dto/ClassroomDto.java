package com.itca.timetable.dto;

import com.itca.timetable.enums.RoomAllocationPolicy;
import com.itca.timetable.enums.RoomType;

public record ClassroomDto(
        Long id,
        String roomCode,
        String name,
        RoomType roomType,
        int capacity,
        boolean available,
        RoomAllocationPolicy allocationPolicy,
        Long dedicatedClassId,
        String dedicatedClassCode,
        boolean allowFallback
) {
}
