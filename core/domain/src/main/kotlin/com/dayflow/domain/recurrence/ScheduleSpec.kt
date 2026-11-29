package com.dayflow.domain.recurrence

import com.dayflow.domain.calendar.DateKey
import com.dayflow.domain.calendar.HijriSettings
import com.dayflow.domain.calendar.LocalDateRange
import com.dayflow.domain.calendar.TimeOfDay
import com.dayflow.domain.calendar.WallClock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Everything needed to project an item onto real instants.
 *
 * `floating = true` means "07:00 stays 07:00" after a flight or a DST change — the right default for
 * routines and alarms. `floating = false` pins the item to an absolute instant, which is what a
 * meeting booked across zones needs.
 */
public data class ScheduleSpec(
    public val recurrence: RecurrenceRule,
    public val time: TimeOfDay? = null,
    public val durationMinutes: Int? = null,
    public val floating: Boolean = true,
    public val startDate: LocalDate? = null,
    public val endDate: LocalDate? = null,
    public val skippedDates: Set<DateKey> = emptySet(),
    public val pausedWindows: List<LocalDateRange> = emptyList(),
) {
    init {
        require(durationMinutes == null || durationMinutes > 0) { "Duration must be positive" }
        require(endDate == null || startDate == null || !endDate.isBefore(startDate)) {
            "Schedule end precedes start"
        }
    }

    public fun isSkipped(date: LocalDate): Boolean = DateKey.of(date) in skippedDates

    public fun isPaused(date: LocalDate): Boolean = pausedWindows.any { it.contains(date) }
}

/** One concrete placement produced by the expander. */
public data class ScheduleOccurrence(
    public val date: LocalDate,
    public val time: TimeOfDay?,
    public val instantUtc: Instant?,
    public val floating: Boolean,
)

/**
 * Projects a [ScheduleSpec] onto a window.
 *
 * The expander is the single place where DST is handled, and it uses [WallClock]'s documented policy
 * so alarms, reminders and widgets cannot disagree about a 00:30 trigger on a spring-forward night.
 */
public object RecurrenceExpander {

    public fun expand(
        spec: ScheduleSpec,
        window: LocalDateRange,
        zone: ZoneId,
        hijriSettings: HijriSettings = HijriSettings.Default,
        limit: Int = 512,
    ): List<ScheduleOccurrence> {
        val results = mutableListOf<ScheduleOccurrence>()
        val candidates = candidateDates(spec, window, hijriSettings)
        for (date in candidates) {
            if (results.size >= limit) break
            if (date.isBefore(window.start) || date.isAfter(window.endInclusive)) continue
            if (spec.startDate != null && date.isBefore(spec.startDate)) continue
            if (spec.endDate != null && date.isAfter(spec.endDate)) continue
            if (spec.isSkipped(date) || spec.isPaused(date)) continue
            val time = spec.time
            results += ScheduleOccurrence(
                date = date,
                time = time,
                instantUtc = time?.let { WallClock.instantAt(date, it, zone) },
                floating = spec.floating,
            )
        }
        return results.distinctBy { it.date to it.time }.sortedBy { it.instantUtc ?: Instant.MIN }
    }

    /** Next occurrence strictly after [after], or null when the rule ends. */
    public fun next(
        spec: ScheduleSpec,
        after: Instant,
        zone: ZoneId,
        hijriSettings: HijriSettings = HijriSettings.Default,
    ): ScheduleOccurrence? {
        val from = after.atZone(zone).toLocalDate()
        val window = LocalDateRange(from, from.plusDays(400))
        return expand(spec, window, zone, hijriSettings)
            .firstOrNull { occurrence ->
                val instant = occurrence.instantUtc ?: return@firstOrNull occurrence.date.isAfter(from)
                instant.isAfter(after)
            }
    }

    private fun candidateDates(
        spec: ScheduleSpec,
        window: LocalDateRange,
        hijriSettings: HijriSettings,
    ): List<LocalDate> {
        val rule = spec.recurrence
        return when (rule) {
            is RecurrenceRule.Once -> listOf(rule.date)

            is RecurrenceRule.Daily -> {
                // Anchoring on the schedule start keeps "every 3 days" stable across windows:
                // a window starting on an unrelated date must not re-phase the cadence.
                val anchor = spec.startDate ?: window.start
                window.dates().filter { date ->
                    val delta = java.time.temporal.ChronoUnit.DAYS.between(anchor, date)
                    delta >= 0 && delta % rule.interval == 0L
                }
            }

            is RecurrenceRule.Weekly -> window.dates().filter { it.dayOfWeek in rule.days }

            is RecurrenceRule.MonthlyDay -> {
                var cursor = window.start.withDayOfMonth(1)
                val dates = mutableListOf<LocalDate>()
                while (!cursor.isAfter(window.endInclusive)) {
                    val day = minOf(rule.day, cursor.lengthOfMonth())
                    dates += cursor.withDayOfMonth(day)
                    cursor = cursor.plusMonths(rule.interval.toLong()).withDayOfMonth(1)
                }
                dates
            }

            is RecurrenceRule.YearlyGregorian -> (window.start.year..window.endInclusive.year).mapNotNull {
                runCatching { LocalDate.of(it, rule.month, rule.day) }.getOrNull()
            }

            is RecurrenceRule.YearlyHijri -> yearlyLunar(
                window = window,
                settings = hijriSettings,
                month = rule.month,
                day = rule.day,
            )

            is RecurrenceRule.YearlyCoptic -> (window.start.year..window.endInclusive.year + 1).mapNotNull { gregorianYear ->
                val copticYear = com.dayflow.domain.calendar.CopticCalendar.fromGregorian(LocalDate.of(gregorianYear, 6, 1)).year
                runCatching {
                    com.dayflow.domain.calendar.CopticCalendar.toGregorian(
                        com.dayflow.domain.calendar.CopticDate(copticYear, rule.month, rule.day),
                    )
                }.getOrNull()
            }.distinct()

            is RecurrenceRule.HijriMonthlyDays -> monthlyLunar(window, hijriSettings, rule.days)

            is RecurrenceRule.NthWeekdayOfMonth -> window.dates().filter { date ->
                if (rule.month != null && date.monthValue != rule.month) return@filter false
                if (date.dayOfWeek != rule.dayOfWeek) return@filter false
                if (rule.ordinal == -1) {
                    date.plusWeeks(1).monthValue != date.monthValue
                } else {
                    (date.dayOfMonth - 1) / 7 + 1 == rule.ordinal
                }
            }

            is RecurrenceRule.LastDayOfMonth -> window.dates().filter { date ->
                date.dayOfMonth == date.lengthOfMonth() &&
                    (rule.months.isEmpty() || date.monthValue in rule.months)
            }

            is RecurrenceRule.EveryNDays -> {
                val anchor = rule.anchor
                window.dates().filter { date ->
                    val delta = java.time.temporal.ChronoUnit.DAYS.between(anchor, date)
                    delta >= 0 && delta % rule.interval == 0L
                }
            }
        }
    }

    private fun yearlyLunar(
        window: LocalDateRange,
        settings: HijriSettings,
        month: Int,
        day: Int,
    ): List<LocalDate> {
        val startYear = com.dayflow.domain.calendar.HijriCalendar.fromGregorian(window.start, settings).year
        val endYear = com.dayflow.domain.calendar.HijriCalendar.fromGregorian(window.endInclusive, settings).year
        return (startYear..endYear + 1).mapNotNull { hijriYear ->
            runCatching {
                com.dayflow.domain.calendar.HijriCalendar.toGregorian(
                    com.dayflow.domain.calendar.HijriDate(hijriYear, month, day),
                    settings,
                )
            }.getOrNull()
        }
    }

    private fun monthlyLunar(
        window: LocalDateRange,
        settings: HijriSettings,
        days: Set<Int>,
    ): List<LocalDate> {
        val startYear = com.dayflow.domain.calendar.HijriCalendar.fromGregorian(window.start, settings).year
        val endYear = com.dayflow.domain.calendar.HijriCalendar.fromGregorian(window.endInclusive, settings).year
        val dates = mutableListOf<LocalDate>()
        for (hijriYear in startYear..endYear + 1) {
            for (month in 1..12) {
                for (day in days) {
                    runCatching {
                        com.dayflow.domain.calendar.HijriCalendar.toGregorian(
                            com.dayflow.domain.calendar.HijriDate(hijriYear, month, day),
                            settings,
                        )
                    }.getOrNull()?.let { dates += it }
                }
            }
        }
        return dates.distinct()
    }
}
