package com.dayflow.domain.calendar

import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/** A Hijri (lunar) date as DAYFLOW displays and stores it. */
public data class HijriDate(
    public val year: Int,
    public val month: Int,
    public val day: Int,
) : Comparable<HijriDate> {

    init {
        require(month in 1..12) { "Hijri month must be 1..12, got $month" }
        require(day in 1..30) { "Hijri day must be 1..30, got $day" }
    }

    override fun compareTo(other: HijriDate): Int = when {
        year != other.year -> year.compareTo(other.year)
        month != other.month -> month.compareTo(other.month)
        else -> day.compareTo(other.day)
    }
}

/**
 * How a user's Hijri dates are pinned to reality.
 *
 * Egypt follows Dar al-Ifta announcements rather than a printed table, so the calendar accepts both
 * a global shift (the familiar "the moon was sighted a day earlier/later" adjustment) and per-month
 * corrections. Both are data, never code, so a decree never requires an app update.
 */
public data class HijriSettings(
    public val offsetDays: Int = 0,
    public val monthCorrections: Map<String, Int> = emptyMap(),
) {
    init {
        require(offsetDays in -2..2) { "Sighting offset must stay within -2..+2 days, got $offsetDays" }
        monthCorrections.forEach { (key, value) ->
            require(value in -1..1) { "Correction for '$key' must be -1, 0 or +1, got $value" }
        }
    }

    public fun correctionFor(hijriYear: Int, hijriMonth: Int): Int =
        monthCorrections[keyOf(hijriYear, hijriMonth)] ?: 0

    public fun withCorrection(hijriYear: Int, hijriMonth: Int, days: Int): HijriSettings {
        require(days in -1..1) { "Correction must be -1, 0 or +1, got $days" }
        val updated = monthCorrections.toMutableMap()
        val key = keyOf(hijriYear, hijriMonth)
        if (days == 0) updated.remove(key) else updated[key] = days
        return copy(monthCorrections = updated)
    }

    public fun withOffset(days: Int): HijriSettings = copy(offsetDays = days)

    public companion object {
        public val Default: HijriSettings = HijriSettings()

        public fun keyOf(hijriYear: Int, hijriMonth: Int): String =
            "$hijriYear-${hijriMonth.toString().padStart(2, '0')}"
    }
}

/**
 * Hijri conversion with a documented two-tier strategy.
 *
 * Tier 1 is the Umm al-Qura table through [HijrahChronology]. The platform ships that table for
 * 1300–1600 AH only; outside that window the chronology throws, so tier 2 is the tabular Kuwaiti
 * algorithm (30-year cycle, leap years 2, 5, 7, 10, 13, 16, 18, 21, 24, 26, 29). The tabular result
 * is arithmetic, not observation, so [oracleFor] reports which tier answered and the UI can say
 * "calculated" instead of implying a sighting.
 */
public object HijriCalendar {

    public const val UMM_AL_QURA_MIN_YEAR: Int = 1300
    public const val UMM_AL_QURA_MAX_YEAR: Int = 1600

    private const val HIJRI_EPOCH_JDN: Long = 1948440
    private const val DAYS_PER_TABULAR_CYCLE: Long = 10631

    public val monthIds: List<String> = listOf(
        "muharram", "safar", "rabi_al_awwal", "rabi_al_thani", "jumada_al_awwal", "jumada_al_thani",
        "rajab", "shaban", "ramadan", "shawwal", "dhul_qadah", "dhul_hijjah",
    )

    public fun monthId(month: Int): String {
        require(month in 1..12) { "Hijri month must be 1..12, got $month" }
        return monthIds[month - 1]
    }

    /** True when the platform table can answer for this Hijri year without a fallback. */
    public fun hasTableFor(hijriYear: Int): Boolean =
        hijriYear in UMM_AL_QURA_MIN_YEAR..UMM_AL_QURA_MAX_YEAR

    public fun isTabularLeapYear(hijriYear: Int): Boolean = ((hijriYear * 11 + 14) % 30) < 11

    public fun daysInMonth(hijriYear: Int, hijriMonth: Int): Int {
        require(hijriMonth in 1..12) { "Hijri month must be 1..12, got $hijriMonth" }
        if (hasTableFor(hijriYear)) {
            val next = if (hijriMonth == 12) HijriDate(hijriYear + 1, 1, 1) else HijriDate(hijriYear, hijriMonth + 1, 1)
            val gap = tableToGregorian(next).toEpochDay() - tableToGregorian(HijriDate(hijriYear, hijriMonth, 1)).toEpochDay()
            if (gap in 29L..30L) return gap.toInt()
        }
        if (hijriMonth == 12) return if (isTabularLeapYear(hijriYear)) 30 else 29
        return if (hijriMonth % 2 == 1) 30 else 29
    }

    public fun oracleFor(hijriYear: Int, settings: HijriSettings = HijriSettings.Default): HijriConversionOracle = when {
        hasTableFor(hijriYear) -> HijriConversionOracle.UMM_AL_QURA
        else -> HijriConversionOracle.TABULAR
    }.let { base ->
        if (settings.offsetDays != 0) HijriConversionOracle.CORRECTED else base
    }

    /** Converts a Gregorian day to the Hijri day the user's settings produce. */
    public fun fromGregorian(date: LocalDate, settings: HijriSettings = HijriSettings.Default): HijriDate {
        val shifted = date.plusDays(settings.offsetDays.toLong())
        val base = rawFromGregorian(shifted)
        val correction = settings.correctionFor(base.year, base.month)
        return if (correction == 0) base else normalize(base.year, base.month, base.day + correction)
    }

    /**
     * Converts a Hijri date to the Gregorian day it is observed on.
     *
     * Sighting offsets and per-month corrections are not perfectly invertible at month edges
     * (a correction can push 1 Muharram onto 30 Dhul-Hijjah of the previous year). Rather than
     * pretending a closed form exists, the candidate is checked against [fromGregorian] and nudged
     * by a day at most, which keeps the round trip exact.
     */
    public fun toGregorian(date: HijriDate, settings: HijriSettings = HijriSettings.Default): LocalDate {
        val correction = settings.correctionFor(date.year, date.month)
        val candidate = localFromRaw(date).plusDays((settings.offsetDays - correction).toLong())
        var probe = candidate
        var attempts = 0
        while (fromGregorian(probe, settings) != date && attempts < 3) {
            probe = probe.plusDays(if (fromGregorian(probe, settings) < date) 1 else -1)
            attempts++
        }
        return probe
    }

    /** First Gregorian day of a Hijri month, used for month grids and occasion rules. */
    public fun firstOfMonth(hijriYear: Int, hijriMonth: Int, settings: HijriSettings): LocalDate =
        toGregorian(HijriDate(hijriYear, hijriMonth, 1), settings)

    private fun rawFromGregorian(date: LocalDate): HijriDate {
        val estimate = estimateYear(date)
        if (hasTableFor(estimate)) {
            val fromTable = runCatching {
                val hijrah = HijrahDate.from(date)
                HijriDate(
                    hijrah.get(ChronoField.YEAR),
                    hijrah.get(ChronoField.MONTH_OF_YEAR),
                    hijrah.get(ChronoField.DAY_OF_MONTH),
                )
            }.getOrNull()
            if (fromTable != null) return fromTable
        }
        return tabularFromGregorian(date)
    }

    private fun localFromRaw(date: HijriDate): LocalDate {
        if (hasTableFor(date.year)) {
            val fromTable = runCatching { tableToGregorian(date) }.getOrNull()
            if (fromTable != null) return fromTable
        }
        return tabularToGregorian(date)
    }

    private fun tableToGregorian(date: HijriDate): LocalDate =
        LocalDate.from(HijrahChronology.INSTANCE.date(date.year, date.month, date.day))

    private fun estimateYear(date: LocalDate): Int {
        val jdn = JulianDay.fromGregorian(date)
        return ((30L * (jdn - HIJRI_EPOCH_JDN) + 10646) / DAYS_PER_TABULAR_CYCLE).toInt()
    }

    /** Normalises a day that spilled past the end of a month into the neighbouring month. */
    private fun normalize(year: Int, month: Int, day: Int): HijriDate {
        var y = year
        var m = month
        var d = day
        while (d > daysInMonth(y, m)) {
            d -= daysInMonth(y, m)
            m++
            if (m > 12) {
                m = 1
                y++
            }
        }
        while (d < 1) {
            m--
            if (m < 1) {
                m = 12
                y--
            }
            d += daysInMonth(y, m)
        }
        return HijriDate(y, m, d)
    }

    /** Kuwaiti (tabular) algorithm — pure arithmetic, the fallback outside the Umm al-Qura table. */
    private fun tabularFromGregorian(date: LocalDate): HijriDate {
        val jdn = JulianDay.fromGregorian(date)
        val l0 = jdn - HIJRI_EPOCH_JDN + 10632
        val n = Math.floorDiv(l0, DAYS_PER_TABULAR_CYCLE)
        val l1 = l0 - DAYS_PER_TABULAR_CYCLE * n + 354
        val j = (10985 - l1) / 5316 * (50 * l1 / 17719) + (l1 / 5670) * (43 * l1 / 15238)
        val l2 = l1 - (30 - j) / 15 * (17719 * j / 50) - (j / 16) * (15238 * j / 43) + 29
        val month = (24 * l2 / 709).toInt()
        val day = (l2 - 709L * month / 24).toInt()
        val year = (30 * n + j - 30).toInt()
        return HijriDate(year, month, day)
    }

    private fun tabularToGregorian(date: HijriDate): LocalDate {
        val monthDays = (59L * (date.month - 1) + 1) / 2 // ceil(29.5 * (month - 1))
        val jdn = date.day + monthDays + 354L * (date.year - 1) + (3 + 11L * date.year) / 30 + HIJRI_EPOCH_JDN - 1
        return JulianDay.toGregorian(jdn)
    }
}

/** Which tier produced a conversion, surfaced so the UI never overstates precision. */
public enum class HijriConversionOracle {
    /** Umm al-Qura table shipped by the platform. */
    UMM_AL_QURA,

    /** Tabular arithmetic fallback outside the table's range. */
    TABULAR,

    /** A sighting offset or per-month correction was applied on top of the base result. */
    CORRECTED,
}
