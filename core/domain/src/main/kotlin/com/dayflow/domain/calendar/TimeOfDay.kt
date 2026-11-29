package com.dayflow.domain.calendar

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** A wall-clock time of day. Zoneless by design: the zone is supplied when an instant is needed. */
public data class TimeOfDay(
    public val hour: Int,
    public val minute: Int,
) : Comparable<TimeOfDay> {

    init {
        require(hour in 0..23) { "Hour must be 0..23, got $hour" }
        require(minute in 0..59) { "Minute must be 0..59, got $minute" }
    }

    public fun toLocalTime(): LocalTime = LocalTime.of(hour, minute)

    public val minuteOfDay: Int get() = hour * 60 + minute

    override fun compareTo(other: TimeOfDay): Int = minuteOfDay.compareTo(other.minuteOfDay)

    override fun toString(): String = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

    public companion object {
        public val Midnight: TimeOfDay = TimeOfDay(0, 0)

        public fun of(hour: Int, minute: Int = 0): TimeOfDay = TimeOfDay(hour, minute)

        public fun ofMinuteOfDay(minutes: Int): TimeOfDay = TimeOfDay(minutes / 60, minutes % 60)

        public fun parse(value: String): TimeOfDay {
            val parts = value.trim().split(':')
            require(parts.size == 2) { "Time must be HH:mm, got '$value'" }
            return TimeOfDay(parts[0].toInt(), parts[1].toInt())
        }
    }
}

/**
 * Resolves a wall-clock intent against a zone.
 *
 * DST policy, chosen once and applied everywhere so alarms and reminders agree:
 * - a time that does not exist (spring-forward gap) fires at the first valid instant after the gap,
 *   which is the platform's own behaviour and never loses the trigger;
 * - a time that exists twice (autumn overlap) fires at the *earlier* of the two instants, so a
 *   07:00 alarm rings once, early, rather than after the shift.
 */
public object WallClock {

    public fun instantAt(date: LocalDate, time: TimeOfDay, zone: ZoneId): Instant {
        val localDateTime = date.atTime(time.toLocalTime())
        var zoned = ZonedDateTime.of(localDateTime, zone)
        // ZonedDateTime already handles gaps by shifting forward, but a whole-hour gap on some
        // historical zones can land back on an invalid time; step forward until it is valid.
        var guard = 0
        while (zoned.toLocalDateTime() != localDateTime && guard < 4) {
            zoned = zoned.plusMinutes(15)
            if (zoned.toLocalDateTime() == localDateTime) break
            if (zoned.toLocalDateTime().isAfter(localDateTime)) {
                // Gap: take the first valid local time after the requested one.
                zoned = ZonedDateTime.of(zoned.toLocalDateTime(), zone)
                break
            }
            guard++
        }
        return zoned.toInstant()
    }

    /** The wall-clock time the user will see on the clock for [instant] in [zone]. */
    public fun localDateAt(instant: Instant, zone: ZoneId): LocalDate =
        instant.atZone(zone).toLocalDate()

    public fun localTimeAt(instant: Instant, zone: ZoneId): TimeOfDay {
        val local = instant.atZone(zone).toLocalTime()
        return TimeOfDay(local.hour, local.minute)
    }
}
