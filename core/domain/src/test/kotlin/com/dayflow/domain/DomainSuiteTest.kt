package com.dayflow.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance

/**
 * JUnit 5 wrappers around [DomainChecks].
 *
 * The checks live in one framework-free object so the exact same assertions run in this sandbox
 * (where only the Kotlin compiler is available) and under Gradle. Each method below is a real,
 * individually reported test; none of them re-implements an assertion.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
internal abstract class SuiteSlice(private val prefix: String) {

    private lateinit var results: Map<String, DomainChecks.CheckResult>

    @BeforeAll
    fun runSuite() {
        results = DomainChecks.runMatching { it.startsWith(prefix) }.associateBy { it.name }
        assertTrue(results.isNotEmpty()) { "no checks matched prefix '$prefix'" }
    }

    protected fun assertCheck(name: String) {
        val result = results[name] ?: error("check '$name' is missing")
        assertTrue(result.passed) { "${result.name}: ${result.detail}" }
    }

    protected fun assertSuiteSize(expected: Int) {
        assertEquals(expected, results.size, "check count for prefix '$prefix' changed")
    }
}

@DisplayName("Calendar conversion")
internal class CalendarTest : SuiteSlice("coptic.") {
    @Test fun nayrouzAnchors() = assertCheck("coptic.nayrouz_anchors")
    @Test fun roundTrip() = assertCheck("coptic.round_trip_1901_2199")
}

@DisplayName("Hijri calendar")
internal class HijriTest : SuiteSlice("hijri.") {
    @Test fun anchors() = assertCheck("hijri.anchors")
    @Test fun roundTrip() = assertCheck("hijri.round_trip_1901_2199")
    @Test fun offsetSetting() = assertCheck("hijri.offset_setting_moves_month_start")
    @Test fun tabularFallback() = assertCheck("hijri.tabular_fallback_outside_table")
}

@DisplayName("Triple date")
internal class TripleDateTest : SuiteSlice("triple_date") {
    @Test fun convertsAllThreeCalendars() = assertCheck("triple_date_conversion")
}

@DisplayName("Occasion catalog")
internal class OccasionTest : SuiteSlice("occasions.") {
    @Test fun catalogSize() = assertCheck("occasions.catalog_size")
    @Test fun uniqueIds() = assertCheck("occasions.unique_ids")
    @Test fun unverifiedAreDisabled() = assertCheck("occasions.unverified_are_disabled")
    @Test fun verifiedDates2026() = assertCheck("occasions.2026_verified_dates")
    @Test fun copticEaster() = assertCheck("occasions.coptic_easter_and_sham_el_nessim")
    @Test fun lentLength() = assertCheck("occasions.lent_spans_55_days")
    @Test fun apostlesFast() = assertCheck("occasions.apostles_fast_until_rule")
    @Test fun ramadanStart() = assertCheck("occasions.ramadan_span_by_hijri_table")
    @Test fun nextOccasion() = assertCheck("occasions.next_after_is_stable")
}

@DisplayName("Astronomy and prayer")
internal class AstroTest : SuiteSlice("solar.") {
    @Test fun seasonMarkers() = assertCheck("solar.season_markers_2026")
}

@DisplayName("Prayer times")
internal class PrayerTest : SuiteSlice("prayer.") {
    @Test fun cairoTimes() = assertCheck("prayer.cairo_2026_11_23")
    @Test fun noFallbackInCairo() = assertCheck("prayer.no_high_latitude_fallback_in_cairo")
    @Test fun fallbackInOslo() = assertCheck("prayer.high_latitude_fallback_triggered")
    @Test fun nextPrayer() = assertCheck("prayer.next_prayer_after")
}

@DisplayName("Seasons")
internal class SeasonTest : SuiteSlice("seasons.") {
    @Test fun singleSeasonDay() = assertCheck("seasons.single_season_day")
    @Test fun overlapOrdering() = assertCheck("seasons.overlap_ordering")
    @Test fun everySeasonResolves() = assertCheck("seasons.every_catalog_season_resolves")
}

@DisplayName("Decoration plans")
internal class DecorTest : SuiteSlice("decor.") {
    @Test fun fiveValidPlansPerSeason() = assertCheck("decor.five_plans_per_season_composition_valid")
    @Test fun intensityFilter() = assertCheck("decor.intensity_filter")
}

@DisplayName("Themes")
internal class ThemeTest : SuiteSlice("themes.") {
    @Test fun catalogSize() = assertCheck("themes.catalog_size_and_families")
    @Test fun contrastGate() = assertCheck("themes.contrast")
    @Test fun distinctnessGate() = assertCheck("themes.distinctness")
    @Test fun dynamicColorScope() = assertCheck("themes.dynamic_color_only_material_you")
}

@DisplayName("Recurrence")
internal class RecurrenceTest : SuiteSlice("recurrence.") {
    @Test fun dstIsStable() = assertCheck("recurrence.daily_respects_dst")
    @Test fun weeklyAndOnce() = assertCheck("recurrence.weekly_and_once")
    @Test fun limitIsBounded() = assertCheck("recurrence.limit_bound")
}

@DisplayName("Local review")
internal class ReviewTest : SuiteSlice("review.") {
    @Test fun snapshotAndScores() = assertCheck("review.snapshot_and_scores")
    @Test fun emptyDayIsNotAFailure() = assertCheck("review.empty_day_is_not_a_failure")
    @Test fun narrativeMatchesMetrics() = assertCheck("review.narrative_numbers_match_metrics")
    @Test fun arabicNarrative() = assertCheck("review.arabic_narrative_is_arabic")
    @Test fun reproduciblePhrasing() = assertCheck("review.narrative_is_reproducible")
    @Test fun insufficientReport() = assertCheck("review.insufficient_report_is_honest")
    @Test fun validatorCatchesNumbers() = assertCheck("review.validator_catches_invented_numbers")
    @Test fun validatorReadsArabicDigits() = assertCheck("review.validator_reads_arabic_indic_digits")
}

@DisplayName("Quick add parser")
internal class QuickAddTest : SuiteSlice("nlp.") {
    @Test fun arabicRelativeDay() = assertCheck("nlp.arabic_relative_day_and_time")
    @Test fun englishDuration() = assertCheck("nlp.english_duration_and_tag")
    @Test fun unknownTextPreserved() = assertCheck("nlp.unknown_text_stays_in_title")
}

@DisplayName("Widgets")
internal class WidgetTest : SuiteSlice("widgets.") {
    @Test fun catalogSize() = assertCheck("widgets.catalog_size")
    @Test fun stringKeyScheme() = assertCheck("widgets.every_widget_has_two_strings")
}

@DisplayName("Sounds")
internal class SoundTest : SuiteSlice("sounds.") {
    @Test fun taxonomyAndInheritance() = assertCheck("sounds.taxonomy_and_inheritance")
}
