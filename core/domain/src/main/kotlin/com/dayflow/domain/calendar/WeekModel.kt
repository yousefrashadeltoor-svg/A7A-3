package com.dayflow.domain.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.WeekFields

/**
 * Regional week shape. Egypt's default — Saturday start with a Friday/Saturday weekend — is a real
 * product decision, not a locale guess, because a planner that starts the week on Monday mislabels
 * every Egyptian weekend.
 */
public data class WeekModel(
    public val firstDay: DayOfWeek = DayOfWeek.SATURDAY,
    public val weekend: Set<DayOfWeek> = setOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY),
    public val showWeekNumbers: Boolean = false,
) {
    public fun isWeekend(day: DayOfWeek): Boolean = day in weekend

    public fun startOfWeek(date: LocalDate): LocalDate {
        var candidate = date
        while (candidate.dayOfWeek != firstDay) candidate = candidate.minusDays(1)
        return candidate
    }

    public fun weekDays(date: LocalDate): List<LocalDate> {
        val start = startOfWeek(date)
        return (0L until 7L).map { start.plusDays(it) }
    }

    /** Week of year, computed with the same first-day rule the grid uses. */
    public fun weekOfYear(date: LocalDate): Int {
        val fields = WeekFields.of(firstDay, 4)
        return date.get(fields.weekOfWeekBasedYear())
    }

    public fun weekBasedYear(date: LocalDate): Int = date.get(WeekFields.of(firstDay, 4).weekBasedYear())

    public companion object {
        /** Friday–Saturday weekend, Saturday-start week (Egypt). */
        public val Egypt: WeekModel = WeekModel()

        /** Monday-start, Saturday–Sunday weekend. */
        public val Western: WeekModel = WeekModel(
            firstDay = DayOfWeek.MONDAY,
            weekend = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
        )

        /** Sunday-start, Friday–Saturday weekend (Gulf). */
        public val Gulf: WeekModel = WeekModel(
            firstDay = DayOfWeek.SUNDAY,
            weekend = setOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY),
        )
    }
}
