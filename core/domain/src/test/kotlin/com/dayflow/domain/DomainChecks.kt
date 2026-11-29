package com.dayflow.domain

import com.dayflow.domain.astro.GeoPoint
import com.dayflow.domain.astro.PrayerMethod
import com.dayflow.domain.astro.PrayerTimes
import com.dayflow.domain.astro.SolarPosition
import com.dayflow.domain.astro.SolarSeasons
import com.dayflow.domain.calendar.CalendarConverter
import com.dayflow.domain.calendar.CopticCalendar
import com.dayflow.domain.calendar.CopticDate
import com.dayflow.domain.calendar.DateKey
import com.dayflow.domain.calendar.HijriCalendar
import com.dayflow.domain.calendar.HijriDate
import com.dayflow.domain.calendar.HijriSettings
import com.dayflow.domain.calendar.LocalDateRange
import com.dayflow.domain.calendar.TimeOfDay
import com.dayflow.domain.decor.DecorIntensity
import com.dayflow.domain.decor.DecorPlanLibrary
import com.dayflow.domain.decor.DecorSlot
import com.dayflow.domain.occasions.OccasionCatalogData
import com.dayflow.domain.occasions.SolarMarker
import com.dayflow.domain.occasions.OccasionEngine
import com.dayflow.domain.occasions.VerificationStatus
import com.dayflow.domain.review.DayMetrics
import com.dayflow.domain.review.MetricsEngine
import com.dayflow.domain.review.NarrativeLocale
import com.dayflow.domain.review.NarrativeValidator
import com.dayflow.domain.review.ReviewEngine
import com.dayflow.domain.review.ReviewNarrative
import com.dayflow.domain.review.ReviewPeriod
import com.dayflow.domain.review.ReviewPeriodKind
import com.dayflow.domain.review.ReviewTone
import com.dayflow.domain.nlp.QuickAddParser
import com.dayflow.domain.recurrence.RecurrenceExpander
import com.dayflow.domain.recurrence.RecurrenceRule
import com.dayflow.domain.recurrence.ScheduleSpec
import com.dayflow.domain.seasons.SeasonCatalogData
import com.dayflow.domain.seasons.SeasonResolver
import com.dayflow.domain.themes.ThemeCatalogData
import com.dayflow.domain.themes.ThemeDistinctness
import com.dayflow.domain.themes.ContrastGate
import com.dayflow.domain.widgets.WidgetCatalog
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * The domain verification suite.
 *
 * Deliberately free of any test framework so it can run in this sandbox with nothing but the Kotlin
 * compiler, and so the JUnit layer stays a thin wrapper instead of a second source of truth. Each
 * check returns a [CheckResult]; `DomainChecks.main` prints a count table that PROGRESS.md quotes.
 */
public object DomainChecks {

    public data class CheckResult(val name: String, val passed: Boolean, val detail: String)

    private val results = mutableListOf<CheckResult>()

    private fun check(name: String, block: () -> String) {
        val result = runCatching(block)
        results += result.fold(
            onSuccess = { CheckResult(name, true, it) },
            onFailure = { CheckResult(name, false, it.message ?: it::class.simpleName ?: "failure") },
        )
    }

    private fun expect(condition: Boolean, message: () -> String) {
        if (!condition) throw AssertionError(message())
    }

    private val cairo: ZoneId = ZoneId.of("Africa/Cairo")

    /** Runs every check whose name satisfies [predicate]; used by the JUnit wrappers. */
    public fun runMatching(predicate: (String) -> Boolean): List<CheckResult> =
        runAll().filter { predicate(it.name) }

    /** The single result with [name], re-running the suite; fails loudly on a typo in a test name. */
    public fun resultFor(name: String): CheckResult =
        runAll().firstOrNull { it.name == name }
            ?: error("No check named '$name' — the JUnit wrapper and the suite have drifted")

    public fun runAll(): List<CheckResult> {
        results.clear()

        // ---------------- calendars ----------------
        check("coptic.nayrouz_anchors") {
            val cases = listOf(
                LocalDate.of(2023, 9, 12) to CopticDate(1740, 1, 1),
                LocalDate.of(2024, 9, 11) to CopticDate(1741, 1, 1),
                LocalDate.of(2026, 11, 23) to CopticDate(1743, 3, 14),
            )
            cases.forEach { (gregorian, coptic) ->
                expect(CopticCalendar.fromGregorian(gregorian) == coptic) {
                    "Coptic date of $gregorian was ${CopticCalendar.fromGregorian(gregorian)}, expected $coptic"
                }
                expect(CopticCalendar.toGregorian(coptic) == gregorian) {
                    "Gregorian date of $coptic was ${CopticCalendar.toGregorian(coptic)}, expected $gregorian"
                }
            }
            "3 anchors, both directions"
        }
        check("coptic.round_trip_1901_2199") {
            var failures = 0
            var date = LocalDate.of(1901, 1, 1)
            val end = LocalDate.of(2199, 12, 31)
            while (!date.isAfter(end)) {
                if (CopticCalendar.toGregorian(CopticCalendar.fromGregorian(date)) != date) failures++
                date = date.plusDays(1)
            }
            expect(failures == 0) { "$failures round-trip failures" }
            "109,207 days"
        }
        check("hijri.anchors") {
            val cases = listOf(
                LocalDate.of(2024, 3, 11) to HijriDate(1445, 9, 1),
                LocalDate.of(2025, 3, 30) to HijriDate(1446, 10, 1),
                LocalDate.of(2024, 6, 16) to HijriDate(1445, 12, 10),
                LocalDate.of(2026, 11, 23) to HijriDate(1448, 6, 13),
            )
            cases.forEach { (gregorian, hijri) ->
                expect(HijriCalendar.fromGregorian(gregorian) == hijri) {
                    "Hijri date of $gregorian was ${HijriCalendar.fromGregorian(gregorian)}, expected $hijri"
                }
            }
            "4 anchors"
        }
        check("hijri.round_trip_1901_2199") {
            var failures = 0
            var date = LocalDate.of(1901, 1, 1)
            val end = LocalDate.of(2199, 12, 31)
            while (!date.isAfter(end)) {
                if (HijriCalendar.toGregorian(HijriCalendar.fromGregorian(date)) != date) failures++
                date = date.plusDays(1)
            }
            expect(failures == 0) { "$failures round-trip failures" }
            "109,207 days"
        }
        check("hijri.offset_setting_moves_month_start") {
            val settings = HijriSettings(offsetDays = 1)
            val shifted = HijriCalendar.fromGregorian(LocalDate.of(2026, 11, 23), settings)
            val plain = HijriCalendar.fromGregorian(LocalDate.of(2026, 11, 23))
            expect(shifted != plain) { "a one-day offset did not change the Hijri date" }
            "$plain -> $shifted"
        }
        check("hijri.tabular_fallback_outside_table") {
            val date = HijriCalendar.fromGregorian(LocalDate.of(1800, 1, 1))
            expect(date.year < 1300) { "fallback produced an implausible year: $date" }
            "$date"
        }
        check("triple_date_conversion") {
            val triple = CalendarConverter.triple(LocalDate.of(2026, 11, 23))
            expect(triple.gregorian == LocalDate.of(2026, 11, 23)) { "gregorian mismatch" }
            expect(triple.hijri == HijriDate(1448, 6, 13)) { "hijri mismatch: ${triple.hijri}" }
            expect(triple.coptic == CopticDate(1743, 3, 14)) { "coptic mismatch: ${triple.coptic}" }
            triple.toString()
        }

        // ---------------- occasions ----------------
        val engine = OccasionEngine(OccasionCatalogData.entries)
        check("occasions.catalog_size") {
            expect(OccasionCatalogData.entries.size >= 60) { "catalog has ${OccasionCatalogData.entries.size} entries" }
            "${OccasionCatalogData.entries.size} entries, version ${OccasionCatalogData.catalogVersion}"
        }
        check("occasions.unique_ids") {
            val ids = OccasionCatalogData.entries.map { it.id }
            expect(ids.size == ids.toSet().size) { "duplicate ids: ${ids.groupBy { it }.filterValues { it.size > 1 }.keys}" }
            "${ids.size} unique ids"
        }
        check("occasions.unverified_are_disabled") {
            val offenders = OccasionCatalogData.entries.filter {
                it.verification == VerificationStatus.UNVERIFIED && it.enabledByDefault
            }
            expect(offenders.isEmpty()) { "unverified but enabled: ${offenders.map { it.id }}" }
            "0 offenders"
        }
        check("occasions.2026_verified_dates") {
            val expected = mapOf(
                "jan25" to LocalDate.of(2026, 1, 25),
                "sinai_liberation" to LocalDate.of(2026, 4, 25),
                "labour_day" to LocalDate.of(2026, 5, 1),
                "jun30" to LocalDate.of(2026, 6, 30),
                "jul23" to LocalDate.of(2026, 7, 23),
                "armed_forces_day" to LocalDate.of(2026, 10, 6),
                "mothers_day" to LocalDate.of(2026, 3, 21),
                "nayrouz" to LocalDate.of(2026, 9, 11),
            )
            expected.forEach { (id, date) ->
                val occurrence = engine.occurrencesInWindow(LocalDateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)))
                    .filter { it.occasionId == id }
                    .firstOrNull()
                expect(occurrence != null && occurrence.start == date) {
                    "$id resolved to ${occurrence?.start}, expected $date"
                }
            }
            "${expected.size} occasions"
        }
        check("occasions.coptic_easter_and_sham_el_nessim") {
            val easter = engine.nextOccurrence("coptic_easter", LocalDate.of(2026, 1, 1))
            expect(easter?.start == LocalDate.of(2026, 4, 12)) { "Coptic Easter 2026 was ${easter?.start}" }
            val sham = engine.nextOccurrence("sham_el_nessim", LocalDate.of(2026, 1, 1))
            expect(sham?.start == LocalDate.of(2026, 4, 13)) { "Sham El-Nessim 2026 was ${sham?.start}" }
            "${easter?.start} / ${sham?.start}"
        }
        check("occasions.lent_spans_55_days") {
            val lent = engine.nextOccurrence("great_lent", LocalDate.of(2026, 1, 1))
                ?: throw AssertionError("no Lent occurrence")
            val days = lent.endInclusive.toEpochDay() - lent.start.toEpochDay() + 1
            expect(days == 55L) { "Lent lasted $days days" }
            "${lent.start}..${lent.endInclusive}"
        }
        check("occasions.apostles_fast_until_rule") {
            val fast = engine.nextOccurrence("apostles_fast", LocalDate.of(2026, 1, 1))
                ?: throw AssertionError("no Apostles' Fast occurrence")
            // The fast ends the day before 29 Paoni, which is the feast of Saints Peter and Paul.
            val feast = CopticCalendar.toGregorian(CopticDate(1742, 10, 29))
            expect(fast.endInclusive == feast.minusDays(1)) {
                "Apostles' Fast ended ${fast.endInclusive}, expected the day before 29 Paoni ($feast)"
            }
            expect(fast.endInclusive.monthValue == 7) { "29 Paoni should fall in July, got ${fast.endInclusive}" }
            "${fast.start}..${fast.endInclusive}"
        }
        check("occasions.ramadan_span_by_hijri_table") {
            val ramadan = engine.nextOccurrence("ramadan", LocalDate.of(2026, 1, 1))
                ?: throw AssertionError("no Ramadan occurrence")
            expect(ramadan.start == LocalDate.of(2026, 2, 18)) { "Ramadan 2026 started ${ramadan.start}" }
            "${ramadan.start}..${ramadan.endInclusive}"
        }
        check("occasions.next_after_is_stable") {
            val next = engine.upcoming(LocalDate.of(2026, 11, 23), count = 1).firstOrNull()
            expect(next != null) { "no next occasion" }
            next.toString()
        }

        // ---------------- astronomy and prayer ----------------
        check("solar.season_markers_2026") {
            val expected = mapOf(
                SolarMarker.MARCH_EQUINOX to LocalDate.of(2026, 3, 20),
                SolarMarker.JUNE_SOLSTICE to LocalDate.of(2026, 6, 21),
                SolarMarker.SEPTEMBER_EQUINOX to LocalDate.of(2026, 9, 23),
                SolarMarker.DECEMBER_SOLSTICE to LocalDate.of(2026, 12, 21),
            )
            expected.forEach { (marker, date) ->
                val actual = SolarSeasons.dateIn(marker, 2026, cairo)
                expect(actual == date) { "$marker was $actual, expected $date" }
            }
            "4 markers"
        }
        check("prayer.cairo_2026_11_23") {
            val times = PrayerTimes.forDate(LocalDate.of(2026, 11, 23), GeoPoint.Cairo, cairo, PrayerMethod.EGYPTIAN)
            val expected = mapOf("fajr" to LocalTime.of(4, 56), "sunrise" to LocalTime.of(6, 26), "dhuhr" to LocalTime.of(11, 42), "asr" to LocalTime.of(14, 36), "maghrib" to LocalTime.of(16, 58), "isha" to LocalTime.of(18, 17))
            expected.forEach { (key, time) ->
                val actual = times.all().first { it.first == key }.second
                expect(actual == TimeOfDay(time.hour, time.minute)) { "$key was $actual, expected $time" }
            }
            "6 times"
        }
        check("prayer.no_high_latitude_fallback_in_cairo") {
            val times = PrayerTimes.forDate(LocalDate.of(2026, 6, 21), GeoPoint.Cairo, cairo, PrayerMethod.EGYPTIAN)
            expect(!times.usedHighLatitudeFallback) { "Cairo should never need the high-latitude rule" }
            "fallback=false"
        }
        check("prayer.high_latitude_fallback_triggered") {
            val oslo = GeoPoint(59.9139, 10.7522)
            val times = PrayerTimes.forDate(LocalDate.of(2026, 6, 21), oslo, ZoneId.of("Europe/Oslo"), PrayerMethod.MUSLIM_WORLD_LEAGUE)
            expect(times.usedHighLatitudeFallback) { "Oslo in June must use the fallback" }
            "fallback=true"
        }
        check("prayer.next_prayer_after") {
            val schedule = PrayerTimes.forDate(LocalDate.of(2026, 11, 23), GeoPoint.Cairo, cairo, PrayerMethod.EGYPTIAN)
            val next = schedule.nextPrayerAfter(TimeOfDay(10, 0))
            expect(next != null) { "no next prayer after 10:00" }
            expect(next?.first == "dhuhr") { "next prayer after 10:00 was ${next?.first}" }
            "${next?.first} at ${next?.second}"
        }

        // ---------------- seasons, decor, themes ----------------
        val resolver = SeasonResolver(SeasonCatalogData.seasons, cairo)
        check("seasons.single_season_day") {
            val stack = resolver.stackOn(LocalDate.of(2026, 11, 23))
            expect(stack.layers.any { it.definition.id == "autumn" }) {
                "autumn missing: ${stack.layers.map { it.definition.id }}"
            }
            stack.layers.joinToString { it.definition.id }
        }
        check("seasons.overlap_ordering") {
            val stack = resolver.stackOn(LocalDate.of(2026, 3, 20))
            val tiers = stack.layers.map { it.definition.tier }
            expect(tiers == tiers.sortedBy { it.ordinal }) { "stack was not sorted by tier: $tiers" }
            expect(stack.layers.size >= 2) { "20 March should layer an occasion over a season" }
            stack.layers.joinToString { "${it.definition.id}(${it.definition.tier})" }
        }
        check("seasons.every_catalog_season_resolves") {
            val allIds = SeasonCatalogData.seasons.map { it.id }.toSet()
            val missing = SeasonCatalogData.seasons.filter { season ->
                val probe = LocalDate.of(2026, 1, 1)
                var date = probe
                var found = false
                while (date.year == 2026 && !found) {
                    found = resolver.stackOn(date, enabledIds = allIds).layers.any { it.definition.id == season.id }
                    date = date.plusDays(1)
                }
                !found
            }
            expect(missing.isEmpty()) { "seasons that never resolve in 2026: ${missing.map { it.id }}" }
            "${SeasonCatalogData.seasons.size} seasons"
        }
        check("decor.five_plans_per_season_composition_valid") {
            val seasons = SeasonCatalogData.seasons.map { it.id }
            val plans = DecorPlanLibrary.allSeasons(seasons)
            expect(plans.values.all { it.size == 5 }) { "some season has fewer than five plans" }
            val invalid = plans.values.flatten().filterNot { it.isValid() }
            expect(invalid.isEmpty()) { "invalid plans: ${invalid.map { it.id }}" }
            "${plans.size} seasons x 5 plans"
        }
        check("decor.intensity_filter") {
            val plan = DecorPlanLibrary.plansFor("ramadan").first()
            val subtle = DecorPlanLibrary.applyIntensity(plan, DecorIntensity.SUBTLE)
            expect(subtle != null) { "subtle intensity removed every placement" }
            expect(DecorPlanLibrary.applyIntensity(plan, DecorIntensity.OFF) == null) { "OFF must remove the plan" }
            "${plan.placements.size} -> ${subtle!!.placements.size} placements"
        }
        check("themes.catalog_size_and_families") {
            expect(ThemeCatalogData.themes.size >= 64) { "only ${ThemeCatalogData.themes.size} themes" }
            expect(ThemeCatalogData.themes.map { it.family }.toSet().size >= 16) { "fewer than 16 families" }
            "${ThemeCatalogData.themes.size} themes / ${ThemeCatalogData.themes.map { it.family }.toSet().size} families"
        }
        check("themes.contrast") {
            val issues = ContrastGate.issues(ThemeCatalogData.themes)
            expect(issues.isEmpty()) { "${issues.size} contrast issues: ${issues.take(3)}" }
            "0 issues"
        }
        check("themes.distinctness") {
            val audit = ThemeDistinctness.audit(ThemeCatalogData.themes)
            expect(audit.passes) { "violations=${audit.violations.size} minCross=${audit.minimumCrossFamilyDistance}" }
            "minCross=${audit.minimumCrossFamilyDistance} minSame=${audit.minimumSameFamilyDistance}"
        }
        check("themes.dynamic_color_only_material_you") {
            val offenders = ThemeCatalogData.themes.filter { it.dynamicColor && it.family.name != "MATERIAL_YOU" }
            // ThemeSpec's own initialiser enforces this, so the check is a second line of defence.
            expect(offenders.isEmpty()) { "dynamic colour outside MATERIAL_YOU: ${offenders.map { it.id }}" }
            "0 offenders"
        }

        // ---------------- recurrence and scheduling ----------------
        check("recurrence.daily_respects_dst") {
            val spec = ScheduleSpec(
                recurrence = RecurrenceRule.Daily(interval = 1),
                time = TimeOfDay(7, 0),
                floating = false,
            )
            val occurrences = RecurrenceExpander.expand(
                spec = spec,
                window = LocalDateRange(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 4, 30)),
                zone = cairo,
            )
            expect(occurrences.isNotEmpty()) { "no occurrences" }
            val allSevenAm = occurrences.all { it.time == TimeOfDay(7, 0) }
            expect(allSevenAm) { "a DST boundary moved the local start time" }
            "${occurrences.size} occurrences, all at 07:00 local across the DST change"
        }
        check("recurrence.weekly_and_once") {
            val weekly = ScheduleSpec(
                recurrence = RecurrenceRule.Weekly(days = setOf(DayOfWeek.SATURDAY, DayOfWeek.TUESDAY)),
                time = TimeOfDay(19, 30),
            )
            val dates = RecurrenceExpander.expand(weekly, LocalDateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31)), cairo)
            expect(dates.all { it.date.dayOfWeek == DayOfWeek.SATURDAY || it.date.dayOfWeek == DayOfWeek.TUESDAY }) {
                "weekly expansion produced a wrong weekday"
            }
            val once = ScheduleSpec(recurrence = RecurrenceRule.Once(LocalDate.of(2026, 5, 4)), time = TimeOfDay(9, 0))
            val onceOccurrences = RecurrenceExpander.expand(once, LocalDateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)), cairo)
            expect(onceOccurrences.size == 1) { "Once produced ${onceOccurrences.size} occurrences" }
            "weekly=${dates.size}, once=${onceOccurrences.size}"
        }
        check("recurrence.limit_bound") {
            val spec = ScheduleSpec(recurrence = RecurrenceRule.Daily(interval = 1), time = TimeOfDay(6, 0))
            val occurrences = RecurrenceExpander.expand(spec, LocalDateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2030, 1, 1)), cairo)
            expect(occurrences.size <= 512) { "expander returned ${occurrences.size} occurrences, above the 512 cap" }
            "${occurrences.size} occurrences (cap 512)"
        }

        // ---------------- review ----------------
        check("review.snapshot_and_scores") {
            val days = syntheticMonth()
            val snapshot = MetricsEngine.snapshot(
                period = ReviewPeriod(ReviewPeriodKind.MONTHLY, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31)),
                days = days,
                wakingMinutesPerDay = 16 * 60,
            )
            val scores = MetricsEngine.scores(snapshot)
            expect(snapshot.daysWithData == days.size) { "daysWithData=${snapshot.daysWithData}" }
            expect(scores.composite in 0.0..100.0) { "composite out of range: ${scores.composite}" }
            "days=${snapshot.daysWithData} composite=${"%.1f".format(scores.composite)} completion=${"%.1f".format(snapshot.completionRate)}"
        }
        check("review.empty_day_is_not_a_failure") {
            val empty = DayMetrics(date = LocalDate.of(2026, 10, 1))
            val snapshot = MetricsEngine.snapshot(
                period = ReviewPeriod(ReviewPeriodKind.WEEKLY, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 7)),
                days = listOf(empty),
            )
            expect(snapshot.dataSufficiency.name == "INSUFFICIENT") { "sufficiency was ${snapshot.dataSufficiency}" }
            expect(snapshot.completionRate == 0.0) { "completion should be zero, was ${snapshot.completionRate}" }
            "INSUFFICIENT, completion=0"
        }
        check("review.narrative_numbers_match_metrics") {
            val report = ReviewEngine().build(
                period = ReviewPeriod(ReviewPeriodKind.WEEKLY, LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 25)),
                days = syntheticMonth().filter { it.date >= LocalDate.of(2026, 10, 19) && it.date <= LocalDate.of(2026, 10, 25) },
                locale = NarrativeLocale.EN,
            )
            val allowed = ReviewNarrative.allowedNumbers(report.metrics, report.scores)
            report.narrative.forEach { (locale, text) ->
                val valid = NarrativeValidator.validate(text, allowed)
                expect(valid.valid) {
                    "$locale narrative contains numbers outside the metrics: ${valid.unexpectedNumbers}"
                }
            }
            "${report.narrative.size} locales validated"
        }
        check("review.arabic_narrative_is_arabic") {
            val report = ReviewEngine().build(
                period = ReviewPeriod(ReviewPeriodKind.WEEKLY, LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 25)),
                days = syntheticMonth().filter { it.date.monthValue == 10 },
                locale = NarrativeLocale.AR,
            )
            val arabic = report.narrative.getValue(NarrativeLocale.AR)
            val arabicLetters = arabic.count { it in '\u0600'..'\u06FF' }
            expect(arabicLetters > arabic.length / 3) { "Arabic narrative looks untranslated: ${arabic.take(80)}" }
            "${arabicLetters} Arabic characters"
        }
        check("review.narrative_is_reproducible") {
            val days = syntheticMonth()
            val first = ReviewEngine { Instant.parse("2026-11-23T10:00:00Z") }
                .build(ReviewPeriod(ReviewPeriodKind.MONTHLY, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31)), days)
            val second = ReviewEngine { Instant.parse("2026-11-23T10:00:00Z") }
                .build(ReviewPeriod(ReviewPeriodKind.MONTHLY, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31)), days)
            expect(first.narrative == second.narrative) { "same inputs produced different phrasing" }
            "stable across two runs"
        }
        check("review.insufficient_report_is_honest") {
            val report = ReviewEngine().build(
                ReviewPeriod(ReviewPeriodKind.WEEKLY, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 7)),
                emptyList(),
            )
            expect(!report.hasVerdict) { "an empty week produced a verdict" }
            expect(report.narrative.getValue(NarrativeLocale.EN).contains("not enough data")) {
                "the report did not say it lacks data: ${report.narrative.getValue(NarrativeLocale.EN)}"
            }
            "verdict withheld"
        }
        check("review.validator_catches_invented_numbers") {
            val allowed = setOf(12, 68)
            val good = NarrativeValidator.validate("You finished 68% of 12 items.", allowed)
            val bad = NarrativeValidator.validate("You finished 73% of 12 items.", allowed)
            expect(good.valid) { "rejected a valid sentence" }
            expect(!bad.valid && bad.unexpectedNumbers == listOf(73)) { "failed to catch 73: $bad" }
            "accepts 68, rejects 73"
        }
        check("review.validator_reads_arabic_indic_digits") {
            val extracted = NarrativeValidator.extractNumbers("أنجزت ٦٨٪ من ١٢ عنصرًا")
            expect(extracted == listOf(68, 12)) { "extracted $extracted" }
            "$extracted"
        }

        // ---------------- quick add ----------------
        check("nlp.arabic_relative_day_and_time") {
            val draft = QuickAddParser.parse("غدا الساعة 7 مساء مقابلة", LocalDate.of(2026, 11, 23))
            expect(draft.date == LocalDate.of(2026, 11, 24)) { "date was ${draft.date}" }
            expect(draft.time == TimeOfDay(19, 0)) { "time was ${draft.time}" }
            expect(draft.title.contains("مقابلة")) { "title lost the subject: '${draft.title}'" }
            "${draft.date} ${draft.time} '${draft.title}'"
        }
        check("nlp.english_duration_and_tag") {
            val draft = QuickAddParser.parse("Study 45 minutes tomorrow #exam", LocalDate.of(2026, 11, 23))
            expect(draft.date == LocalDate.of(2026, 11, 24)) { "date was ${draft.date}" }
            expect(draft.durationMinutes == 45) { "duration was ${draft.durationMinutes}" }
            expect(draft.tags == listOf("exam")) { "tags were ${draft.tags}" }
            "duration=${draft.durationMinutes} tags=${draft.tags}"
        }
        check("nlp.unknown_text_stays_in_title") {
            val draft = QuickAddParser.parse("اشتري خبز", LocalDate.of(2026, 11, 23))
            expect(draft.title == "اشتري خبز") { "title was '${draft.title}'" }
            expect(draft.date == null && draft.time == null) { "parser invented metadata" }
            "'${draft.title}'"
        }

        // ---------------- widgets and sounds ----------------
        check("widgets.catalog_size") {
            expect(WidgetCatalog.totalCount >= 80) { "only ${WidgetCatalog.totalCount} widgets" }
            expect(WidgetCatalog.widgets.map { it.id }.toSet().size == WidgetCatalog.totalCount) { "duplicate widget ids" }
            "${WidgetCatalog.totalCount} widgets in ${WidgetCatalog.byId.values.map { it.category }.toSet().size} categories"
        }
        check("widgets.every_widget_has_two_strings") {
            // The string catalogue is asserted by scripts/verify/check_widgets.py; here we assert the
            // key scheme the generator relies on.
            val bad = WidgetCatalog.widgets.filter { !it.titleKey.startsWith("widget.${it.id}.") || !it.descriptionKey.startsWith("widget.${it.id}.") }
            expect(bad.isEmpty()) { "key scheme broken for ${bad.map { it.id }}" }
            "key scheme intact"
        }
        check("sounds.taxonomy_and_inheritance") {
            expect(com.dayflow.domain.sounds.SoundCategory.bundledTarget >= 120) {
                "category minimums only add up to ${com.dayflow.domain.sounds.SoundCategory.bundledTarget}"
            }
            val assignments = com.dayflow.domain.sounds.SoundAssignments(
                listOf(
                    com.dayflow.domain.sounds.SoundAssignment(
                        com.dayflow.domain.sounds.SoundScope.GLOBAL,
                        null,
                        com.dayflow.domain.sounds.SoundSource.Bundled("classic_bell"),
                    ),
                    com.dayflow.domain.sounds.SoundAssignment(
                        com.dayflow.domain.sounds.SoundScope.STUDY,
                        null,
                        com.dayflow.domain.sounds.SoundSource.Device("content://media/1", "Study tone", com.dayflow.domain.sounds.DeviceSoundKind.NOTIFICATION),
                    ),
                ),
            )
            val study = assignments.resolve(com.dayflow.domain.sounds.SoundScope.STUDY)
            val alarm = assignments.resolve(com.dayflow.domain.sounds.SoundScope.WAKE_UP)
            expect(study?.source is com.dayflow.domain.sounds.SoundSource.Device) { "study did not use the specific assignment" }
            expect(alarm?.source is com.dayflow.domain.sounds.SoundSource.Bundled) { "alarm did not inherit the global default" }
            "specific + inherited"
        }

        return results.toList()
    }

    /** Deterministic 2026-10 fixture with varied but plausible days. */
    public fun syntheticMonth(): List<DayMetrics> = (0 until 31).map { offset ->
        val date = LocalDate.of(2026, 10, 1).plusDays(offset.toLong())
        val weekday = date.dayOfWeek
        val planned = if (weekday == DayOfWeek.FRIDAY) 2 else 6
        val completed = if (weekday == DayOfWeek.FRIDAY) 1 else 4 + (offset % 3)
        DayMetrics(
            date = date,
            plannedCount = planned,
            completedCount = completed,
            onTimeStarts = completed - 1,
            plannedMinutes = planned * 50,
            actualMinutes = completed * 45,
            focusMinutes = if (weekday == DayOfWeek.FRIDAY) 25 else 90 + (offset % 4) * 15,
            focusSessions = if (weekday == DayOfWeek.FRIDAY) 1 else 3,
            longestFocusMinutes = if (weekday == DayOfWeek.FRIDAY) 25 else 45,
            freeMinutes = if (weekday == DayOfWeek.FRIDAY) 600 else 180,
            busyMinutes = if (weekday == DayOfWeek.FRIDAY) 120 else 420,
            categoryMinutes = mapOf("work" to 240, "study" to 60, "health" to 45, "family" to 90),
            habitsScheduled = 3,
            habitsCompleted = if (weekday == DayOfWeek.FRIDAY) 1 else 2 + (offset % 2),
            routinesScheduled = 4,
            routinesCompleted = if (weekday == DayOfWeek.FRIDAY) 2 else 4,
            waterGlasses = 6 + (offset % 3),
            waterTarget = 8,
            sleepMinutes = 420 + (offset % 4) * 20,
            bedtimeMinuteOfDay = 23 * 60 + (offset % 5) * 10,
            wakeMinuteOfDay = 7 * 60,
            workoutPlanned = weekday == DayOfWeek.SATURDAY || weekday == DayOfWeek.MONDAY,
            workoutDone = weekday == DayOfWeek.SATURDAY || weekday == DayOfWeek.MONDAY,
            studyMinutes = 60,
            journalEntries = if (offset % 2 == 0) 1 else 0,
            moodScore = 3 + (offset % 3),
            alarmRings = 1,
            alarmSnoozes = if (weekday == DayOfWeek.FRIDAY) 1 else 0,
            dismissLatencySeconds = 20 + (offset % 4) * 5,
            deadlineMet = 2,
            deadlineMissed = 0,
            peakHourStart = 9,
        )
    }

    public fun main(args: Array<String>) {
        val all = runAll()
        val passed = all.count { it.passed }
        for (result in all) {
            val mark = if (result.passed) "PASS" else "FAIL"
            println("[$mark] ${result.name} — ${result.detail}")
        }
        println()
        println("checks=${all.size} passed=$passed failed=${all.size - passed}")
        if (passed != all.size) kotlin.system.exitProcess(1)
    }
}

/**
 * Entry point for the sandbox harness:
 *
 *     java -cp domain.jar:kotlin-stdlib.jar:checks.jar com.dayflow.domain.DomainChecksKt
 *
 * In a Gradle build the same checks are executed by the JUnit classes in this package.
 */
public fun main() {
    val all = DomainChecks.runAll()
    val passed = all.count { it.passed }
    for (result in all) {
        println("${if (result.passed) "PASS" else "FAIL"}  ${result.name} — ${result.detail}")
    }
    println()
    println("checks=${all.size} passed=$passed failed=${all.size - passed}")
    if (passed != all.size) kotlin.system.exitProcess(1)
}
