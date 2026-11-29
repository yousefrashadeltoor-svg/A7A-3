package com.dayflow.domain.calendar

import java.time.LocalDate

/** One day expressed in every calendar the user has enabled. */
public data class TripleDate(
    public val gregorian: LocalDate,
    public val hijri: HijriDate,
    public val coptic: CopticDate,
) {
    public val dateKey: DateKey get() = DateKey.of(gregorian)

    public val hijriOracle: HijriConversionOracle
        get() = if (HijriCalendar.hasTableFor(hijri.year)) {
            HijriConversionOracle.UMM_AL_QURA
        } else {
            HijriConversionOracle.TABULAR
        }
}

/**
 * The single entry point the app uses to ask "what is this day called?".
 *
 * Keeping the triple derivation here (instead of inside each Compose screen or widget provider)
 * guarantees the calendar cell, the widget, the notification and the exported PDF all agree.
 */
public object CalendarConverter {

    public fun triple(date: LocalDate, hijriSettings: HijriSettings = HijriSettings.Default): TripleDate =
        TripleDate(
            gregorian = date,
            hijri = HijriCalendar.fromGregorian(date, hijriSettings),
            coptic = CopticCalendar.fromGregorian(date),
        )

    /** Gregorian day for a Hijri intent, e.g. "1 Ramadan 1448". */
    public fun gregorianForHijri(
        hijri: HijriDate,
        settings: HijriSettings = HijriSettings.Default,
    ): LocalDate = HijriCalendar.toGregorian(hijri, settings)

    public fun gregorianForCoptic(coptic: CopticDate): LocalDate = CopticCalendar.toGregorian(coptic)
}
