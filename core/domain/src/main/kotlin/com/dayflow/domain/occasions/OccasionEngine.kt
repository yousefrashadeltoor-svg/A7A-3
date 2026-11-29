package com.dayflow.domain.occasions

import com.dayflow.domain.astro.SolarSeasons
import com.dayflow.domain.calendar.CopticCalendar
import com.dayflow.domain.calendar.CopticDate
import com.dayflow.domain.calendar.HijriCalendar
import com.dayflow.domain.calendar.HijriSettings
import com.dayflow.domain.calendar.LocalDateRange
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

/**
 * Resolves the shipped catalog into concrete calendar occurrences.
 *
 * One engine serves the calendar grid, the Occasion Center, the notification scheduler and the
 * widgets. Because it is pure and table-free, a worker with no UI can materialise 400 days of
 * occasion triggers on boot without the app being open.
 */
public class OccasionEngine(
    catalog: List<OccasionDefinition>,
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    public val definitions: List<OccasionDefinition> = catalog.sortedBy { it.id }
    private val byId: Map<String, OccasionDefinition> = catalog.associateBy { it.id }

    init {
        val duplicates = catalog.groupBy { it.id }.filterValues { it.size > 1 }.keys
        require(duplicates.isEmpty()) { "Duplicate occasion ids in catalog: $duplicates" }
    }

    public fun definition(id: String): OccasionDefinition? = byId[id]

    /** Every occurrence that touches [year], ordered by start date. */
    public fun occurrencesInYear(
        year: Int,
        settings: HijriSettings = HijriSettings.Default,
        overrides: List<OccasionOverride> = emptyList(),
        enabledIds: Set<String>? = null,
    ): List<OccasionOccurrence> {
        val window = LocalDateRange(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31))
        return occurrencesInWindow(window, settings, overrides, enabledIds)
    }

    public fun occurrencesInWindow(
        window: LocalDateRange,
        settings: HijriSettings = HijriSettings.Default,
        overrides: List<OccasionOverride> = emptyList(),
        enabledIds: Set<String>? = null,
    ): List<OccasionOccurrence> {
        val raw = mutableListOf<OccasionOccurrence>()
        // A rule near a year boundary (Easter offset, Coptic new year) can land in the neighbouring
        // Gregorian year, so the candidate years are widened by one on each side and then filtered.
        for (year in window.start.year - 1..window.endInclusive.year + 1) {
            for (definition in definitions) {
                if (enabledIds != null && definition.id !in enabledIds) continue
                for (date in resolveDates(definition, year, settings, depth = 0)) {
                    raw += build(definition, date, settings)
                }
            }
        }
        val adjusted = raw.flatMap { applyOverrides(it, overrides) }
        return adjusted
            .filter { it.covers(window.start) || it.covers(window.endInclusive) ||
                (it.start.isAfter(window.start) && it.start.isBefore(window.endInclusive)) }
            .distinctBy { it.occasionId to it.start }
            .sortedWith(compareBy({ it.start }, { -it.definition.importance.ordinal }))
    }

    /** Occasions visible on a single day, most important first. */
    public fun occurrencesOn(
        date: LocalDate,
        settings: HijriSettings = HijriSettings.Default,
        overrides: List<OccasionOverride> = emptyList(),
        enabledIds: Set<String>? = null,
    ): List<OccasionOccurrence> =
        occurrencesInWindow(LocalDateRange(date, date), settings, overrides, enabledIds)

    /** The next occurrence of one occasion at or after [from]. */
    public fun nextOccurrence(
        occasionId: String,
        from: LocalDate,
        settings: HijriSettings = HijriSettings.Default,
        overrides: List<OccasionOverride> = emptyList(),
    ): OccasionOccurrence? {
        val definition = byId[occasionId] ?: return null
        val horizon = from.plusYears(2)
        val candidates = mutableListOf<OccasionOccurrence>()
        for (year in from.year..horizon.year) {
            for (date in resolveDates(definition, year, settings, depth = 0)) {
                candidates += applyOverrides(build(definition, date, settings), overrides)
            }
        }
        return candidates
            .filter { !it.endInclusive.isBefore(from) }
            .minByOrNull { it.start }
    }

    /** Next N occasions of any kind, for countdown widgets and the "upcoming" list. */
    public fun upcoming(
        from: LocalDate,
        count: Int,
        settings: HijriSettings = HijriSettings.Default,
        overrides: List<OccasionOverride> = emptyList(),
        enabledIds: Set<String>? = null,
    ): List<OccasionOccurrence> =
        occurrencesInWindow(
            LocalDateRange(from, from.plusDays(400)),
            settings,
            overrides,
            enabledIds,
        ).filter { !it.endInclusive.isBefore(from) }.take(count)

    private fun build(
        definition: OccasionDefinition,
        date: LocalDate,
        settings: HijriSettings = HijriSettings.Default,
    ): OccasionOccurrence {
        val endInclusive = definition.untilRule?.let { until ->
            // "Until" rules (a fast that ends on a fixed Coptic date, Ramadan ending at Eid) are
            // resolved with the same evaluator, so a Hijri-sighting change moves both ends together.
            val search = LocalDateRange(date, date.plusDays(200))
            resolveRuleDates(until, date.year, settings, depth = 0)
                .plus(resolveRuleDates(until, date.year + 1, settings, depth = 0))
                .filter { it.isAfter(date) }
                .minOrNull()
                ?.minusDays(1)
                ?: search.endInclusive
        } ?: date.plusDays((definition.durationDays - 1).toLong())
        return OccasionOccurrence(
            definition = definition,
            start = date,
            endInclusive = maxOf(endInclusive, date),
        )
    }

    private fun applyOverrides(
        occurrence: OccasionOccurrence,
        overrides: List<OccasionOverride>,
    ): List<OccasionOccurrence> {
        val match = overrides.firstOrNull {
            it.occasionId == occurrence.occasionId && it.originalDate == occurrence.start
        } ?: return listOf(occurrence)
        if (match.cancelled) return emptyList()
        val replacement = match.replacementDate ?: return listOf(occurrence)
        return listOf(
            occurrence.copy(
                start = replacement,
                endInclusive = replacement.plusDays((occurrence.durationDays - 1).toLong()),
                movedByOverride = true,
            ),
        )
    }

    /**
     * Dates a rule produces inside [year].
     *
     * [depth] guards [OccasionRule.OffsetFrom] chains; a cycle in the catalog is a data bug, so the
     * depth limit turns it into a missing occurrence rather than a stack overflow at runtime.
     */
    private fun resolveDates(
        definition: OccasionDefinition,
        year: Int,
        settings: HijriSettings,
        depth: Int,
    ): List<LocalDate> {
        if (depth > 4) return emptyList()
        return resolveRuleDates(definition.rule, year, settings, depth)
    }

    private fun resolveRuleDates(
        rule: OccasionRule,
        year: Int,
        settings: HijriSettings,
        depth: Int,
    ): List<LocalDate> {
        if (depth > 4) return emptyList()
        return when (rule) {
            is OccasionRule.FixedGregorian ->
                listOfNotNull(LocalDate.of(year, rule.month, rule.day).takeIf { it.year == year })

            is OccasionRule.FixedHijri ->
                hijriYearsAround(year, settings).mapNotNull { hijriYear ->
                    runCatching {
                        HijriCalendar.toGregorian(
                            com.dayflow.domain.calendar.HijriDate(hijriYear, rule.month, rule.day),
                            settings,
                        )
                    }.getOrNull()?.takeIf { it.year == year }
                }

            is OccasionRule.MonthlyHijriDays ->
                hijriYearsAround(year, settings).flatMap { hijriYear ->
                    (1..12).flatMap { month ->
                        rule.days.mapNotNull { day ->
                            runCatching {
                                HijriCalendar.toGregorian(
                                    com.dayflow.domain.calendar.HijriDate(hijriYear, month, day),
                                    settings,
                                )
                            }.getOrNull()?.takeIf { it.year == year }
                        }
                    }
                }

            is OccasionRule.FixedCoptic ->
                copticYearsAround(year).mapNotNull { copticYear ->
                    runCatching { CopticCalendar.toGregorian(CopticDate(copticYear, rule.month, rule.day)) }
                        .getOrNull()?.takeIf { it.year == year }
                }

            is OccasionRule.NthWeekday -> listOfNotNull(nthWeekday(year, rule))

            is OccasionRule.OffsetFrom -> {
                val anchor = byId[rule.anchorOccasionId] ?: return emptyList()
                resolveDates(anchor, year, settings, depth + 1)
                    .map { it.plusDays(rule.days.toLong()) }
                    .filter { it.year == year }
            }

            is OccasionRule.EasterBased ->
                listOf(Computus.easter(year, rule.church).plusDays(rule.offsetDays.toLong()))
                    .filter { it.year == year }

            is OccasionRule.SolarTerm ->
                listOf(SolarSeasons.dateIn(rule.marker, year, zone)).filter { it.year == year }
        }.distinct()
    }

    private fun nthWeekday(year: Int, rule: OccasionRule.NthWeekday): LocalDate? {
        val first = LocalDate.of(year, rule.month, 1)
        val daysInMonth = first.lengthOfMonth()
        if (rule.ordinal == -1) {
            val last = LocalDate.of(year, rule.month, daysInMonth)
            var d = last
            while (d.dayOfWeek != rule.dayOfWeek) d = d.minusDays(1)
            return d
        }
        val offset = (rule.dayOfWeek.value - first.dayOfWeek.value + 7) % 7
        val day = 1 + offset + (rule.ordinal - 1) * 7
        return if (day <= daysInMonth) LocalDate.of(year, rule.month, day) else null
    }

    /** Hijri years whose months can fall inside Gregorian [year]. */
    private fun hijriYearsAround(year: Int, settings: HijriSettings): List<Int> {
        val start = HijriCalendar.fromGregorian(LocalDate.of(year, 1, 1), settings).year
        val end = HijriCalendar.fromGregorian(LocalDate.of(year, 12, 31), settings).year
        return (start..end + 1).toList()
    }

    private fun copticYearsAround(year: Int): List<Int> {
        val start = CopticCalendar.fromGregorian(LocalDate.of(year, 1, 1)).year
        val end = CopticCalendar.fromGregorian(LocalDate.of(year, 12, 31)).year
        return (start..end).toList()
    }

    public companion object {
        /** Weekday used by "first Friday" style rules; exposed for tests and the catalog validator. */
        public val CatalogWeekdays: List<DayOfWeek> = DayOfWeek.entries.toList()
    }
}
