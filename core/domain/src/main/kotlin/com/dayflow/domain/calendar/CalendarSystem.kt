package com.dayflow.domain.calendar

/**
 * The three calendars DAYFLOW can print side by side. The Gregorian calendar is always the spine:
 * storage, queries and triggers key off Gregorian days, and Hijri/Coptic are derived views.
 */
public enum class CalendarSystem {
    GREGORIAN,
    HIJRI,
    COPTIC,
}
