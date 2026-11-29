package com.dayflow.domain.calendar

import java.time.LocalDate

/**
 * Canonical day identity used by the database, the widget payloads and the calendar grid.
 *
 * Stored as a `YYYY-MM-DD` string because it sorts lexicographically, is trivially indexable in
 * SQLite, stays readable in exported JSON, and never depends on a JVM's default zone. A day is a
 * *local* concept: two rows that share a [DateKey] but were written in different zones still mean
 * "this calendar day", which is what a planner needs.
 */
@JvmInline
public value class DateKey(public val raw: String) : Comparable<DateKey> {

    init {
        require(raw.length == 10 && raw[4] == '-' && raw[7] == '-') {
            "DateKey must be YYYY-MM-DD, got '$raw'"
        }
    }

    public val year: Int get() = raw.substring(0, 4).toInt()
    public val month: Int get() = raw.substring(5, 7).toInt()
    public val day: Int get() = raw.substring(8, 10).toInt()

    public fun toLocalDate(): LocalDate = LocalDate.of(year, month, day)

    override fun compareTo(other: DateKey): Int = raw.compareTo(other.raw)

    override fun toString(): String = raw

    public companion object {
        public fun of(date: LocalDate): DateKey =
            DateKey(
                buildString(10) {
                    append(date.year.toString().padStart(4, '0'))
                    append('-')
                    append(date.monthValue.toString().padStart(2, '0'))
                    append('-')
                    append(date.dayOfMonth.toString().padStart(2, '0'))
                },
            )

        public fun of(year: Int, month: Int, day: Int): DateKey = of(LocalDate.of(year, month, day))

        public fun parse(value: String): DateKey = DateKey(value.trim())
    }
}
