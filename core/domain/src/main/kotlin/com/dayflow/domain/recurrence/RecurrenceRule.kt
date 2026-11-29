package com.dayflow.domain.recurrence

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * How an item repeats.
 *
 * Gregorian, Hijri and Coptic yearly rules live in the same model because users mix them freely:
 * a birthday may be Hijri while the school run is Gregorian. Every rule is expandable by pure
 * arithmetic, which is what allows a headless worker to rebuild a month of triggers after a reboot.
 */
public sealed interface RecurrenceRule {

    /** A single dated item. */
    public data class Once(public val date: LocalDate) : RecurrenceRule

    /** Every [interval] days; 1 means every day. */
    public data class Daily(public val interval: Int = 1) : RecurrenceRule {
        init {
            require(interval >= 1) { "Daily interval must be >= 1" }
        }
    }

    /** Fixed weekdays, e.g. Saturday–Thursday study days. */
    public data class Weekly(public val days: Set<DayOfWeek>) : RecurrenceRule {
        init {
            require(days.isNotEmpty()) { "Weekly recurrence needs at least one day" }
        }
    }

    /** A day number each month; 29–31 clamps to the last day of shorter months. */
    public data class MonthlyDay(public val day: Int, public val interval: Int = 1) : RecurrenceRule {
        init {
            require(day in 1..31) { "Monthly day must be 1..31" }
            require(interval >= 1) { "Monthly interval must be >= 1" }
        }
    }

    public data class YearlyGregorian(public val month: Int, public val day: Int) : RecurrenceRule

    public data class YearlyHijri(public val month: Int, public val day: Int) : RecurrenceRule

    public data class YearlyCoptic(public val month: Int, public val day: Int) : RecurrenceRule

    /** Hijri days of every Hijri month, e.g. the White Days. */
    public data class HijriMonthlyDays(public val days: Set<Int>) : RecurrenceRule {
        init {
            require(days.isNotEmpty()) { "Hijri monthly recurrence needs at least one day" }
        }
    }

    /** "First Friday of the month", or of one month when [month] is set. */
    public data class NthWeekdayOfMonth(
        public val dayOfWeek: DayOfWeek,
        public val ordinal: Int,
        public val month: Int? = null,
    ) : RecurrenceRule {
        init {
            require(ordinal in 1..5 || ordinal == -1) { "Ordinal must be 1..5 or -1 for last" }
        }
    }

    public data class LastDayOfMonth(public val months: Set<Int> = emptySet()) : RecurrenceRule

    /** Fixed cadence measured from [anchor], e.g. "every 10 days from the 3rd". */
    public data class EveryNDays(public val anchor: LocalDate, public val interval: Int) : RecurrenceRule {
        init {
            require(interval >= 2) { "Use Daily(1) rather than EveryNDays with interval < 2" }
        }
    }
}
