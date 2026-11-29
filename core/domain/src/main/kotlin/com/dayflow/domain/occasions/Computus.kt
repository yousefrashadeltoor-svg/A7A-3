package com.dayflow.domain.occasions

import com.dayflow.domain.calendar.JulianDay
import java.time.LocalDate

/** The two Easter reckonings DAYFLOW can compute. */
public enum class Church {
    /** Coptic/Orthodox: Julian computus, then converted to the Gregorian calendar. */
    ORTHODOX,

    /** Western: the anonymous Gregorian computus. */
    WESTERN,
}

/**
 * Easter computation, implemented rather than looked up.
 *
 * Both algorithms are deterministic for any Gregorian year, which is what lets occasions such as
 * Sham El-Nessim (the Monday after Coptic Easter) be projected centuries ahead without a data table.
 */
public object Computus {

    /** Anonymous Gregorian algorithm (Meeus/Jones/Butcher). */
    public fun westernEaster(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }

    /**
     * Orthodox Easter: Meeus's Julian algorithm, then the Julian result is mapped onto the
     * Gregorian calendar through the Julian Day Number — the same path the Coptic calendar uses,
     * so the two never disagree about which civil day a feast lands on.
     */
    public fun orthodoxEaster(year: Int): LocalDate {
        val a = year % 4
        val b = year % 7
        val c = year % 19
        val d = (19 * c + 15) % 30
        val e = (2 * a + 4 * b - d + 34) % 7
        val month = (d + e + 114) / 31
        val day = ((d + e + 114) % 31) + 1
        return JulianDay.toGregorian(JulianDay.fromJulian(year, month, day))
    }

    public fun easter(year: Int, church: Church): LocalDate = when (church) {
        Church.ORTHODOX -> orthodoxEaster(year)
        Church.WESTERN -> westernEaster(year)
    }
}
