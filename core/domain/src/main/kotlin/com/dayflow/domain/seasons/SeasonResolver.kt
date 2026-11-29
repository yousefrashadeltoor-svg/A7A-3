package com.dayflow.domain.seasons

import com.dayflow.domain.calendar.HijriSettings
import com.dayflow.domain.calendar.LocalDateRange
import com.dayflow.domain.calendar.TimeOfDay
import com.dayflow.domain.calendar.WallClock
import com.dayflow.domain.occasions.OccasionCategory
import com.dayflow.domain.occasions.OccasionDefinition
import com.dayflow.domain.occasions.OccasionEngine
import com.dayflow.domain.occasions.OccasionLayer
import com.dayflow.domain.occasions.OccasionOccurrence
import com.dayflow.domain.occasions.OccasionSource
import com.dayflow.domain.occasions.VerificationStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Resolves which season stack applies to a date.
 *
 * Season windows are pairs of [com.dayflow.domain.occasions.OccasionRule]s, so the resolver reuses
 * the occasion engine instead of growing a second date evaluator: a Hijri season such as Ramadan
 * follows the user's sighting settings automatically, and a Coptic feast follows the Coptic calendar.
 */
public class SeasonResolver(
    seasons: List<SeasonDefinition>,
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    private val definitions: List<SeasonDefinition> = seasons.sortedBy { it.id }

    /**
     * Seasons ship with an on/off default: back-to-school and exam season are off until the user asks
     * for them, so a new install is not dressed for a school year it does not have.
     */
    private val defaultEnabledIds: Set<String> =
        seasons.filter { it.enabledByDefault }.map { it.id }.toSet()
    private val ruleEngine: OccasionEngine

    init {
        val duplicates = seasons.groupBy { it.id }.filterValues { it.size > 1 }.keys
        require(duplicates.isEmpty()) { "Duplicate season ids: $duplicates" }
        val syntheticDefinitions = mutableListOf<OccasionDefinition>()
        for (definition in definitions) {
            val window = definition.window ?: continue
            syntheticDefinitions += syntheticOccasion(startId(definition.id), window.start)
            val until = window.end as? SeasonEnd.Until ?: continue
            syntheticDefinitions += syntheticOccasion(endId(definition.id), until.rule)
        }
        ruleEngine = OccasionEngine(syntheticDefinitions, zone)
    }

    public fun stackOn(
        date: LocalDate,
        settings: HijriSettings = HijriSettings.Default,
        enabledIds: Set<String>? = null,
    ): SeasonStack {
        val effective = enabledIds ?: defaultEnabledIds
        val active = mutableListOf<ActiveSeason>()
        for (definition in definitions) {
            if (definition.window == null) {
                // The neutral fallback has no window: it is always underneath everything.
                active += ActiveSeason(definition, date, date)
                continue
            }
            if (definition.id !in effective) continue
            for (start in startsNear(date, definition.id, settings)) {
                val end = endOf(definition, start, settings) ?: continue
                if (!date.isBefore(start) && !date.isAfter(end)) {
                    active += ActiveSeason(definition, start, end)
                }
            }
        }
        return SeasonStack(
            active.sortedWith(compareBy({ it.definition.tier.weight }, { it.definition.priority })),
        )
    }

    /** The next change of primary season at or after [from], for a single transition alarm. */
    public fun nextTransition(
        from: Instant,
        settings: HijriSettings = HijriSettings.Default,
        enabledIds: Set<String>? = null,
        horizonDays: Int = 400,
    ): SeasonTransition? {
        val startDate = from.atZone(zone).toLocalDate()
        var current = stackOn(startDate, settings, enabledIds).primaryId
        var cursor = startDate.plusDays(1)
        val limit = startDate.plusDays(horizonDays.toLong())
        while (cursor.isBefore(limit)) {
            val candidate = stackOn(cursor, settings, enabledIds).primaryId
            if (candidate != current) {
                return SeasonTransition(
                    at = WallClock.instantAt(cursor, TimeOfDay.Midnight, zone),
                    fromSeasonId = current,
                    toSeasonId = candidate,
                )
            }
            current = candidate
            cursor = cursor.plusDays(1)
        }
        return null
    }

    /** Every window overlapping [year], ordered by start — used by the Seasons Gallery and tests. */
    public fun scheduleForYear(
        year: Int,
        settings: HijriSettings = HijriSettings.Default,
    ): List<ActiveSeason> {
        val yearWindow = LocalDateRange(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31))
        val results = mutableListOf<ActiveSeason>()
        for (definition in definitions) {
            if (definition.window == null) continue
            for (start in startsNear(LocalDate.of(year, 7, 1), definition.id, settings)) {
                val end = endOf(definition, start, settings) ?: continue
                if (end.isBefore(yearWindow.start) || start.isAfter(yearWindow.endInclusive)) continue
                results += ActiveSeason(definition, start, end)
            }
        }
        return results.sortedWith(compareBy({ it.start }, { -it.definition.tier.weight }))
    }

    private fun startsNear(
        date: LocalDate,
        seasonId: String,
        settings: HijriSettings,
    ): List<LocalDate> {
        val window = LocalDateRange(date.minusDays(400), date.plusDays(400))
        return ruleEngine.occurrencesInWindow(window, settings, enabledIds = null)
            .filter { it.occasionId == startId(seasonId) }
            .map { it.start }
    }

    private fun endOf(
        definition: SeasonDefinition,
        start: LocalDate,
        settings: HijriSettings,
    ): LocalDate? = when (val end = definition.window?.end) {
        is SeasonEnd.Length -> start.plusDays((end.days - 1).toLong())
        is SeasonEnd.Until -> {
            val search = LocalDateRange(start, start.plusDays(200))
            ruleEngine.occurrencesInWindow(search, settings, enabledIds = null)
                .filter { it.occasionId == endId(definition.id) }
                .map(OccasionOccurrence::start)
                .firstOrNull { !it.isBefore(start) }
                ?.plusDays((end.offsetDays - 1).toLong())
        }
        null -> null
    }

    private fun syntheticOccasion(id: String, rule: com.dayflow.domain.occasions.OccasionRule): OccasionDefinition =
        OccasionDefinition(
            id = id,
            layer = OccasionLayer.SEASONAL_CULTURAL,
            category = OccasionCategory.SEASON,
            rule = rule,
            sources = listOf(OccasionSource(label = "Season window definition")),
            verification = VerificationStatus.PARTIAL,
        )

    private fun startId(seasonId: String): String = "season_$seasonId"

    private fun endId(seasonId: String): String = "season_${seasonId}__end"
}
