package com.itca.timetable.enums;

/**
 * How a classroom may be used by the solver.
 *
 * DEDICATED       – only the assigned home class may use this room.
 *                   Other classes are blocked unless allowRoomFallback is true
 *                   on the requesting class and the dedicated room is free.
 * HOME_PREFERRED  – preferred for its home class (soft), but other classes
 *                   may use it when free (shared-like behaviour with preference).
 * SHARED          – any eligible class may use the room; no home ownership.
 */
public enum RoomAllocationPolicy {
    DEDICATED,
    HOME_PREFERRED,
    SHARED
}
