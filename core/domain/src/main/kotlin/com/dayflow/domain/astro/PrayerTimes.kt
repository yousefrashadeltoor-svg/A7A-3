package com.dayflow.domain.astro

import com.dayflow.domain.calendar.TimeOfDay
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Calculation conventions. Angles are the published Fajr/Isha depression angles; the Egyptian
 * General Authority of Survey is the default in Egypt and is documented as such in the app.
 */
public enum class PrayerMethod(
    public val fajrAngle: Double,
    public val ishaAngle: Double?,
    public val ishaMinutes: Int?,
    public val labelKey: String,
) {
    EGYPTIAN(19.5, 17.5, null, "prayer.method.egyptian"),
    MUSLIM_WORLD_LEAGUE(18.0, 17.0, null, "prayer.method.mwl"),
    UMM_AL_QURA(18.5, null, 90, "prayer.method.umm_al_qura"),
    KARACHI(18.0, 18.0, null, "prayer.method.karachi"),
    ISNA(15.0, 15.0, null, "prayer.method.isna"),
    DUBAI(18.2, 18.2, null, "prayer.method.dubai"),
    KUWAIT(18.0, 17.5, null, "prayer.method.kuwait"),
    QATAR(18.0, null, 90, "prayer.method.qatar"),
    SINGAPORE(20.0, 18.0, null, "prayer.method.singapore"),
    TURKEY(18.0, 17.0, null, "prayer.method.turkey"),
    MOONSIGHTING_COMMITTEE(18.0, 18.0, null, "prayer.method.moonsighting"),
}

/** The five daily prayers plus sunrise, all as local wall-clock times. */
public data class PrayerSchedule(
    public val date: LocalDate,
    public val fajr: TimeOfDay?,
    public val sunrise: TimeOfDay?,
    public val dhuhr: TimeOfDay,
    public val asr: TimeOfDay?,
    public val maghrib: TimeOfDay?,
    public val isha: TimeOfDay?,
    public val method: PrayerMethod,
    /** True when a high-latitude fallback was needed; the UI labels those times as estimated. */
    public val usedHighLatitudeFallback: Boolean,
) {
    public fun nextPrayerAfter(time: TimeOfDay): Pair<String, TimeOfDay>? =
        listOf(
            "fajr" to fajr, "sunrise" to sunrise, "dhuhr" to dhuhr,
            "asr" to asr, "maghrib" to maghrib, "isha" to isha,
        ).mapNotNull { (name, at) -> at?.takeIf { it > time }?.let { name to it } }
            .minByOrNull { it.second.minuteOfDay }

    public fun all(): List<Pair<String, TimeOfDay?>> = listOf(
        "fajr" to fajr, "sunrise" to sunrise, "dhuhr" to dhuhr,
        "asr" to asr, "maghrib" to maghrib, "isha" to isha,
    )
}

/**
 * Prayer time calculation, offline and table-free.
 *
 * The sun's declination at solar noon drives every angle; the resulting minute error is well below
 * the rounding we display, so no iterative refinement is needed. Angles come from the selected
 * convention (Egyptian General Authority of Survey by default in Egypt).
 *
 * High-latitude rule: when the sun never reaches the required depression angle, the night is split
 * in the standard one-seventh / two-thirds proportion and the result is flagged as estimated.
 */
public object PrayerTimes {

    public fun forDate(
        date: LocalDate,
        point: GeoPoint,
        zone: ZoneId,
        method: PrayerMethod = PrayerMethod.EGYPTIAN,
        asrShadowFactor: Int = 1,
        adjustmentsMinutes: Map<String, Int> = emptyMap(),
        maghribOffsetMinutes: Int = 2,
    ): PrayerSchedule {
        val (eqTime, declination) = SolarPosition.equationOfTimeAndDeclination(date)
        val solarNoonMinutes = 720.0 - 4.0 * point.longitude - eqTime
        val latRad = Math.toRadians(point.latitude)

        /** Hour angle in degrees for a solar altitude, or null when the sun never reaches it. */
        fun hourAngleDegrees(altitudeDegrees: Double): Double? {
            val cosHa = (Math.sin(Math.toRadians(altitudeDegrees)) - Math.sin(latRad) * Math.sin(declination)) /
                (Math.cos(latRad) * Math.cos(declination))
            if (cosHa > 1.0 || cosHa < -1.0) return null
            return Math.toDegrees(Math.acos(cosHa))
        }

        val fajrHa = hourAngleDegrees(-method.fajrAngle)
        val sunriseHa = hourAngleDegrees(-0.833)
        val asrAltitude = asrAltitude(point.latitude, declination, asrShadowFactor)
        val asrHa = hourAngleDegrees(asrAltitude)
        val ishaHa = method.ishaAngle?.let { hourAngleDegrees(-it) }

        var fallback = false
        if (sunriseHa == null) {
            // Polar day or night: every time is an estimate, and the flag says so.
            fallback = true
        }
        if (fajrHa == null || asrHa == null || (method.ishaAngle != null && ishaHa == null)) fallback = true

        val sunriseMinutes = sunriseHa?.let { solarNoonMinutes - 4.0 * it } ?: (solarNoonMinutes - 360)
        val sunsetMinutes = sunriseHa?.let { solarNoonMinutes + 4.0 * it } ?: (solarNoonMinutes + 360)
        val nightMinutes = 1440.0 - (sunsetMinutes - sunriseMinutes)

        val fajrMinutes = fajrHa?.let { solarNoonMinutes - 4.0 * it }
            ?: (sunriseMinutes - nightMinutes / 7.0)
        val asrMinutes = asrHa?.let { solarNoonMinutes + 4.0 * it }
            ?: (solarNoonMinutes + (sunsetMinutes - solarNoonMinutes) * 0.7)
        val maghribMinutes = sunsetMinutes
        val ishaMinutes = when {
            ishaHa != null -> solarNoonMinutes + 4.0 * ishaHa
            method.ishaMinutes != null -> maghribMinutes + method.ishaMinutes
            else -> maghribMinutes + nightMinutes * 2.0 / 7.0
        }

        fun timeAt(minutesUtc: Double, extraAdjustment: Int = 0): TimeOfDay {
            val total = minutesUtc + extraAdjustment
            val startOfDay = date.atStartOfDay(ZoneOffset.UTC).toInstant()
            val local = startOfDay.plusSeconds((total * 60).toLong()).atZone(zone)
            return TimeOfDay(local.hour, local.minute)
        }

        return PrayerSchedule(
            date = date,
            fajr = timeAt(fajrMinutes, adjustmentsMinutes["fajr"] ?: 0),
            sunrise = timeAt(sunriseMinutes, adjustmentsMinutes["sunrise"] ?: 0),
            dhuhr = timeAt(solarNoonMinutes + 1.0, adjustmentsMinutes["dhuhr"] ?: 0),
            asr = timeAt(asrMinutes, adjustmentsMinutes["asr"] ?: 0),
            maghrib = timeAt(maghribMinutes, (adjustmentsMinutes["maghrib"] ?: 0) + maghribOffsetMinutes),
            isha = timeAt(ishaMinutes, adjustmentsMinutes["isha"] ?: 0),
            method = method,
            usedHighLatitudeFallback = fallback,
        )
    }

    /** Asr shadow angle: the sun's altitude when a gnomon's shadow is [shadowFactor] times its length. */
    public fun asrAltitude(latitude: Double, declination: Double, shadowFactor: Int): Double {
        val latRad = Math.toRadians(latitude)
        val cot = shadowFactor + Math.tan(Math.abs(latRad - declination))
        return Math.toDegrees(Math.PI / 2 - Math.atan(cot))
    }
}
