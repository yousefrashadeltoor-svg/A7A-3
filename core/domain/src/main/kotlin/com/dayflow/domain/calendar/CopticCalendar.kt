package com.dayflow.domain.calendar

import java.time.LocalDate

/**
 * A date in the Coptic calendar: 12 months of 30 days plus a short thirteenth month of five days
 * (six in a leap year). Month 13 is "Pi Kogi Enavot" — the little month.
 */
public data class CopticDate(
    public val year: Int,
    public val month: Int,
    public val day: Int,
) {
    init {
        require(year in MIN_YEAR..MAX_YEAR) { "Coptic year out of supported range: $year" }
        require(month in 1..13) { "Coptic month must be 1..13, got $month" }
        require(day in 1..CopticCalendar.daysInMonth(year, month)) {
            "Day $day does not exist in Coptic month $month of $year"
        }
    }

    public companion object {
        internal const val MIN_YEAR: Int = 1600
        internal const val MAX_YEAR: Int = 2000
    }
}

/**
 * Coptic calendar conversion, implemented from the calendar's own arithmetic rather than by
 * reusing [java.time.chrono.HijrahChronology]-style tables: the Coptic calendar has a clean,
 * provable rule set, and DAYFLOW needs it for years the platform has no data for.
 *
 * Anchor: the Coptic era begins on 29 August 284 (Julian), which is 1 Thout 1. The leap day is the
 * sixth day of month 13, in every year where `year mod 4 == 3`. Because the rule is fixed to the
 * Julian calendar, conversion goes through the Julian Day Number.
 */
public object CopticCalendar {

    /** JDN of 1 Thout 1 — 29 August 284 in the Julian calendar. */
    private val EPOCH_JDN: Long = JulianDay.fromJulian(284, 8, 29)

    public fun isLeapYear(year: Int): Boolean = year % 4 == 3

    public fun daysInMonth(year: Int, month: Int): Int = when {
        month == 13 -> if (isLeapYear(year)) 6 else 5
        month in 1..12 -> 30
        else -> throw IllegalArgumentException("Coptic month must be 1..13, got $month")
    }

    public fun daysInYear(year: Int): Int = if (isLeapYear(year)) 366 else 365

    /** Month identifiers for the string catalogue; the visible names live in `:core:i18n`. */
    public val monthIds: List<String> = listOf(
        "thout", "paopi", "hathor", "koiak", "tobi", "meshir", "paremhat",
        "paremoude", "pashons", "paoni", "epip", "mesori", "pi_kogi_enavot",
    )

    public fun monthId(month: Int): String {
        require(month in 1..13) { "Coptic month must be 1..13, got $month" }
        return monthIds[month - 1]
    }

    public fun toJulianDay(date: CopticDate): Long {
        val daysBeforeYear = 365L * (date.year - 1) + date.year / 4
        val daysBeforeMonth = if (date.month <= 12) 30L * (date.month - 1) else 360L
        return EPOCH_JDN + daysBeforeYear + daysBeforeMonth + (date.day - 1)
    }

    public fun fromJulianDay(jdn: Long): CopticDate {
        val elapsed = jdn - EPOCH_JDN
        require(elapsed >= 0) { "Dates before the Coptic era are not representable" }
        // 365.2425... is close enough for a starting guess; the loop fixes the off-by-one that a
        // naive division produces around leap boundaries.
        var year = ((4 * elapsed + 1463) / 1461).toInt()
        while (daysBeforeYear(year) > elapsed) year--
        while (daysBeforeYear(year + 1) <= elapsed) year++
        val dayOfYear = (elapsed - daysBeforeYear(year)).toInt()
        val month = if (dayOfYear >= 360) 13 else dayOfYear / 30 + 1
        val day = if (month == 13) dayOfYear - 360 + 1 else dayOfYear % 30 + 1
        return CopticDate(year, month, day)
    }

    public fun fromGregorian(date: LocalDate): CopticDate = fromJulianDay(JulianDay.fromGregorian(date))

    public fun toGregorian(date: CopticDate): LocalDate = JulianDay.toGregorian(toJulianDay(date))

    /** Coptic new year (Nayrouz) for a Gregorian year. */
    public fun nayrouzOf(gregorianYear: Int): LocalDate {
        val copticYear = copticYearAtStartOf(gregorianYear)
        return toGregorian(CopticDate(copticYear, 1, 1))
    }

    /** The Coptic year in progress on 1 January of [gregorianYear]. */
    private fun copticYearAtStartOf(gregorianYear: Int): Int =
        fromGregorian(LocalDate.of(gregorianYear, 1, 1)).year

    private fun daysBeforeYear(year: Int): Long = 365L * (year - 1) + year / 4
}
