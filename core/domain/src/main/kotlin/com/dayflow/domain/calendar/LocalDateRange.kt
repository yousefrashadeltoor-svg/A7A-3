package com.dayflow.domain.calendar

import java.time.LocalDate

/** Inclusive date window used by planners, engines and repositories. */
public data class LocalDateRange(
    public val start: LocalDate,
    public val endInclusive: LocalDate,
) {
    init {
        require(!endInclusive.isBefore(start)) { "Range end $endInclusive precedes start $start" }
    }

    public val days: Int get() = (endInclusive.toEpochDay() - start.toEpochDay()).toInt() + 1

    public fun contains(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(endInclusive)

    public fun overlaps(other: LocalDateRange): Boolean =
        !endInclusive.isBefore(other.start) && !other.endInclusive.isBefore(start)

    public fun dates(): List<LocalDate> =
        generateSequence(start) { if (it == endInclusive) null else it.plusDays(1) }.toList()

    public companion object {
        public fun around(date: LocalDate, daysBefore: Int, daysAfter: Int): LocalDateRange =
            LocalDateRange(date.minusDays(daysBefore.toLong()), date.plusDays(daysAfter.toLong()))
    }
}
