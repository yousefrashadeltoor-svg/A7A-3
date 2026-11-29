package com.dayflow.domain.calendar

import java.time.LocalDate

/**
 * Julian Day Number arithmetic.
 *
 * The Coptic calendar is anchored to the Julian calendar, whose leap rule does not match the
 * proleptic Gregorian rule in use by [LocalDate]. Converting through JDN keeps the two systems
 * honest: Coptic <-> JDN is exact and fixed, Gregorian <-> JDN is exact, and the Julian/Gregorian
 * drift (the 1900, 2100 and 2200 non-leap centuries) falls out of the arithmetic instead of being
 * patched with century tables.
 */
public object JulianDay {

    /** JDN of 1970-01-01, the origin of [LocalDate.toEpochDay]. */
    private const val EPOCH_DAY_AT_JDN: Long = 2440588L

    public fun fromGregorian(date: LocalDate): Long = date.toEpochDay() + EPOCH_DAY_AT_JDN

    public fun toGregorian(jdn: Long): LocalDate = LocalDate.ofEpochDay(jdn - EPOCH_DAY_AT_JDN)

    /**
     * Meeus, *Astronomical Algorithms*, chapter 7 (Julian calendar branch). Integer division is
     * intentional: the algorithm is defined on floor division and all supported years are positive.
     */
    public fun fromJulian(year: Int, month: Int, day: Int): Long {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day + (153L * m + 2) / 5 + 365L * y + y / 4 - 32083
    }

    public fun toJulian(jdn: Long): Triple<Int, Int, Int> {
        val c = jdn + 32082
        val d = (4 * c + 3) / 1461
        val e = c - 1461 * d / 4
        val m = (5 * e + 2) / 153
        val day = (e - (153 * m + 2) / 5 + 1).toInt()
        val month = (m + 3 - 12 * (m / 10)).toInt()
        val year = (d - 4800 + m / 10).toInt()
        return Triple(year, month, day)
    }
}
