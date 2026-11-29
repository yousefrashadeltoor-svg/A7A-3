package com.dayflow.domain.review

import java.time.Instant

public enum class ReviewTone {
    GENTLE,
    BALANCED,
    DIRECT,
}

/** Locales the narrative layer can produce. Arabic is authored, never machine-translated. */
public enum class NarrativeLocale {
    AR,
    EN,
}

/** Evidence behind a claim, surfaced by the "Why am I seeing this?" affordance. */
public data class MetricEvidence(
    public val metricKey: String,
    public val value: Double,
    public val unit: EvidenceUnit,
    public val comparison: EvidenceComparison = EvidenceComparison.NONE,
)

public enum class EvidenceUnit {
    PERCENT,
    MINUTES,
    COUNT,
    SCORE,
    RATIO,
}

public enum class EvidenceComparison {
    NONE,
    BETTER_THAN_PREVIOUS,
    WORSE_THAN_PREVIOUS,
}

public enum class MetricBand {
    STRONG,
    GOOD,
    MIXED,
    WEAK,
    MISSING,
}

/** One structured claim. [phraseKey] indexes the authored phrase bank. */
public data class ReviewInsight(
    public val phraseKey: String,
    public val band: MetricBand,
    public val evidence: List<MetricEvidence>,
) {
    init {
        require(phraseKey.isNotBlank()) { "An insight needs a phrase key" }
    }

    public val primaryMetric: String? get() = evidence.firstOrNull()?.metricKey
}

/** How the user seems to plan, phrased as an observation, never as a label. */
public data class StyleInsight(
    public val phraseKey: String,
    public val evidence: List<MetricEvidence>,
)

public data class FocusSuggestion(
    public val phraseKey: String,
    public val metricKey: String,
    public val suggestedTaskTitleAr: String,
    public val suggestedTaskTitleEn: String,
)

public data class ReviewReport(
    public val period: ReviewPeriod,
    public val metrics: MetricsSnapshot,
    public val scores: ReviewScores,
    public val strengths: List<ReviewInsight>,
    public val improvements: List<ReviewInsight>,
    public val styleInsight: StyleInsight?,
    public val focus: FocusSuggestion,
    public val narrative: Map<NarrativeLocale, String>,
    public val generatedAt: Instant,
    public val seed: Long,
) {
    public val hasVerdict: Boolean
        get() = metrics.dataSufficiency != DataSufficiency.INSUFFICIENT
}

/**
 * Builds a review from raw daily metrics.
 *
 * The engine is the only component that computes numbers; the narrator only selects words. That
 * separation is what makes the numeric-consistency test possible: a report can be re-generated from
 * its own snapshot and compared text-to-numbers.
 */
public class ReviewEngine(
    private val clock: () -> Instant = { Instant.now() },
) {

    public fun build(
        period: ReviewPeriod,
        days: List<DayMetrics>,
        locale: NarrativeLocale = NarrativeLocale.EN,
        tone: ReviewTone = ReviewTone.BALANCED,
        previous: MetricsSnapshot? = null,
        previousSummary: PeriodSummary? = null,
        wakingMinutesPerDay: Int = 960,
    ): ReviewReport {
        val metrics = MetricsEngine.snapshot(
            period = period,
            days = days,
            previous = previous,
            wakingMinutesPerDay = wakingMinutesPerDay,
            previousSummary = previousSummary,
        )
        val scores = MetricsEngine.scores(metrics)
        val strengths = ReviewNarrative.strengths(metrics, scores)
        val improvements = ReviewNarrative.improvements(metrics, scores)
        val style = ReviewNarrative.styleInsight(metrics)
        val focus = ReviewNarrative.focus(metrics, scores)
        val seed = ReviewNarrative.seedFor(period, locale, tone)
        val narrative = NarrativeLocale.entries.associateWith { target ->
            ReviewNarrative.compose(
                locale = target,
                tone = tone,
                metrics = metrics,
                scores = scores,
                strengths = strengths,
                improvements = improvements,
                style = style,
                focus = focus,
                seed = seed,
            )
        }
        return ReviewReport(
            period = period,
            metrics = metrics,
            scores = scores,
            strengths = strengths,
            improvements = improvements,
            styleInsight = style,
            focus = focus,
            narrative = narrative,
            generatedAt = clock(),
            seed = seed,
        )
    }
}
