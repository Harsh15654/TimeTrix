package com.itca.timetable.enums;

/**
 * WHOLE_COLLEGE  – all selected (or all) classes solved jointly.
 * PROGRAM        – all classes of one program solved jointly;
 *                  other programs' active timetables are protected as external bookings.
 * INDIVIDUAL     – exactly one class; every other live timetable is protected.
 */
public enum GenerationMode {
    WHOLE_COLLEGE,
    PROGRAM,
    INDIVIDUAL
}
