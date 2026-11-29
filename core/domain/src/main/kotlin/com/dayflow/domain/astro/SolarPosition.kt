package com.dayflow.domain.astro

import com.dayflow.domain.calendar.TimeOfDay
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** A place on Earth, in decimal degrees. */
public data class GeoPoint(
    public val latitude: Double,
    public val longitude: Double,
) {
    init {
        require(latitude in -90.0..90.0) { "Latitude must be -90..90, got $latitude" }
        require(longitude in -180.0..180.0) { "Longitude must be -180..180, got $longitude" }
    }

    public companion object {
        /** Cairo — the documented default when the user grants no location permission. */
        public val Cairo: GeoPoint = GeoPoint(30.0444, 31.2357)
    }
}

/**
 * Solar position and rise/set times (NOAA solar calculator equations).
 *
 * Deliberately platform-free: the same code computes sunset for the Today screen, the prayer module
 * and the automatic light/dark switch, so a device with no network still gets identical numbers.
 * Accuracy is about a minute at Egyptian latitudes, which is what a calendar needs.
 */
public object SolarPosition {

    private const val SUNRISE_ZENITH: Double = 90.833

    /** Equation of time in minutes, and solar declination in radians. */
    public fun equationOfTimeAndDeclination(date: LocalDate): Pair<Double, Double> {
        val dayOfYear = date.dayOfYear
        val gamma = 2.0 * Math.PI / 365.0 * (dayOfYear - 1)
        val eqTime = 229.18 * (
            0.000075 +
                0.001868 * Math.cos(gamma) - 0.032077 * Math.sin(gamma) -
                0.014615 * Math.cos(2 * gamma) - 0.040849 * Math.sin(2 * gamma)
            )
        val declination = 0.006918 -
            0.399912 * Math.cos(gamma) + 0.070257 * Math.sin(gamma) -
            0.006758 * Math.cos(2 * gamma) + 0.000907 * Math.sin(2 * gamma) -
            0.002697 * Math.cos(3 * gamma) + 0.00148 * Math.sin(3 * gamma)
        return eqTime to declination
    }

    private fun hourAngle(latitude: Double, declination: Double, zenith: Double): Double? {
        val latRad = Math.toRadians(latitude)
        val cosHa = Math.cos(Math.toRadians(zenith)) / (Math.cos(latRad) * Math.cos(declination)) -
            Math.tan(latRad) * Math.tan(declination)
        if (cosHa > 1.0 || cosHa < -1.0) return null
        return Math.toDegrees(Math.acos(cosHa))
    }

    /** Minutes after UTC midnight for [zenith]-based sunrise/sunset, or null on polar days. */
    public fun riseSetMinutesUtc(date: LocalDate, point: GeoPoint, zenith: Double = SUNRISE_ZENITH): Pair<Double, Double>? {
        val (eqTime, declination) = equationOfTimeAndDeclination(date)
        val ha = hourAngle(point.latitude, declination, zenith) ?: return null
        val solarNoon = 720.0 - 4.0 * point.longitude - eqTime
        return (solarNoon - 4.0 * ha) to (solarNoon + 4.0 * ha)
    }

    /** Solar noon in minutes after UTC midnight. */
    public fun solarNoonMinutesUtc(date: LocalDate, point: GeoPoint): Double {
        val (eqTime, _) = equationOfTimeAndDeclination(date)
        return 720.0 - 4.0 * point.longitude - eqTime
    }

    public fun sunrise(date: LocalDate, point: GeoPoint, zone: ZoneId): TimeOfDay? =
        riseSetMinutesUtc(date, point)?.first?.let { minutesToLocal(minutesToUtcDate(date, it), it, zone) }

    public fun sunset(date: LocalDate, point: GeoPoint, zone: ZoneId): TimeOfDay? =
        riseSetMinutesUtc(date, point)?.second?.let { minutesToLocal(minutesToUtcDate(date, it), it, zone) }

    private fun minutesToUtcDate(date: LocalDate, minutesAfterUtcMidnight: Double): LocalDate =
        if (minutesAfterUtcMidnight < 0) date.minusDays(1) else date

    private fun minutesToLocal(utcDate: LocalDate, minutesAfterUtcMidnight: Double, zone: ZoneId): TimeOfDay {
        val seconds = (minutesAfterUtcMidnight * 60).toLong()
        val instant = utcDate.atStartOfDay(ZoneId.of("UTC")).plusSeconds(seconds).toInstant()
        val local = ZonedDateTime.ofInstant(instant, zone)
        return TimeOfDay(local.hour, local.minute)
    }
}
