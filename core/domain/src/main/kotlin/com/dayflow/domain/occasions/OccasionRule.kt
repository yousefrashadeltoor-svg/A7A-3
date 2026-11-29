package com.dayflow.domain.occasions

import java.time.DayOfWeek

/**
 * A rule that projects an occasion onto concrete civil dates.
 *
 * Rules are data: the shipped catalog is a list of these, and a single evaluator resolves any year
 * from 1900 to 2200 for both the UI and the headless notification scheduler. Nothing about an
 * occasion's date lives in UI code.
 */
public sealed interface OccasionRule {

    /** Same Gregorian month/day every year. */
    public data class FixedGregorian(public val month: Int, public val day: Int) : OccasionRule

    /** Same Hijri month/day every year — subject to the user's sighting settings. */
    public data class FixedHijri(public val month: Int, public val day: Int) : OccasionRule

    /** Monthly Hijri days, e.g. the White Days (13–15) of every Hijri month. */
    public data class MonthlyHijriDays(public val days: List<Int>) : OccasionRule

    /** Same Coptic month/day every year. */
    public data class FixedCoptic(public val month: Int, public val day: Int) : OccasionRule

    /** e.g. "third Sunday of March"; [ordinal] = -1 means the last such weekday of the month. */
    public data class NthWeekday(
        public val month: Int,
        public val dayOfWeek: DayOfWeek,
        public val ordinal: Int,
    ) : OccasionRule

    /** Computed from another occasion, e.g. Sham El-Nessim = Orthodox Easter + 1. */
    public data class OffsetFrom(public val anchorOccasionId: String, public val days: Int) : OccasionRule

    /** Easter-derived, e.g. Palm Sunday = Easter − 7. */
    public data class EasterBased(public val church: Church, public val offsetDays: Int) : OccasionRule

    /** Astronomical season markers. */
    public data class SolarTerm(public val marker: SolarMarker) : OccasionRule
}

/** The four astronomical season boundaries the app can compute offline. */
public enum class SolarMarker {
    MARCH_EQUINOX,
    JUNE_SOLSTICE,
    SEPTEMBER_EQUINOX,
    DECEMBER_SOLSTICE,
}
