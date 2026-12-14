package com.itca.timetable.enums;

/**
 * Kind of rule stored for a faculty member and a time slot.
 *
 *  UNAVAILABLE : cannot teach in this slot (hard).
 *  PREFERRED   : likes this slot; the solver tries it first (soft).
 *  FIXED       : a given session MUST be taught by this faculty in this slot (hard).
 *
 * A slot with no rule means "available".
 */
public enum AvailabilityType {
    UNAVAILABLE, PREFERRED, FIXED
}
