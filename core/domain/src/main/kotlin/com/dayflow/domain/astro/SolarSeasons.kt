package com.dayflow.domain.astro

import com.dayflow.domain.occasions.SolarMarker
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Astronomical season boundaries.
 *
 * Uses Meeus, *Astronomical Algorithms*, table 27.B (mean JDE polynomials, valid 1000–3000). The
 * periodic correction terms are omitted: their combined effect is under a minute, and a calendar
 * only needs the civil day. Results are converted through UTC, which is the reference the published
 * equinox tables use.
 */
public object SolarSeasons {

    public fun instant(marker: SolarMarker, year: Int): Instant {
        val y = (year - 2000) / 1000.0
        val jde = when (marker) {
            SolarMarker.MARCH_EQUINOX ->
                2451623.80984 + 365242.37404 * y + 0.05169 * y * y - 0.00411 * y * y * y - 0.00057 * y * y * y * y
            SolarMarker.JUNE_SOLSTICE ->
                2451716.56767 + 365241.62603 * y + 0.00325 * y * y + 0.00888 * y * y * y - 0.00030 * y * y * y * y
            SolarMarker.SEPTEMBER_EQUINOX ->
                2451810.21715 + 365242.01767 * y - 0.11575 * y * y + 0.00337 * y * y * y + 0.00078 * y * y * y * y
            SolarMarker.DECEMBER_SOLSTICE ->
                2451900.05952 + 365242.74049 * y - 0.06223 * y * y - 0.00823 * y * y * y + 0.00032 * y * y * y * y
        }
        // JDE -> Unix epoch: 2440587.5 is 1970-01-01T00:00Z in Julian Date.
        val secondsSinceEpoch = ((jde - 2440587.5) * 86_400.0).toLong()
        return Instant.ofEpochSecond(secondsSinceEpoch)
    }

    /** Civil date of the marker in [zone], which is what the calendar cell shows. */
    public fun dateIn(marker: SolarMarker, year: Int, zone: java.time.ZoneId): LocalDate =
        instant(marker, year).atZone(zone).toLocalDate()

    public fun utcDate(marker: SolarMarker, year: Int): LocalDate =
        instant(marker, year).atZone(ZoneOffset.UTC).toLocalDate()
}
