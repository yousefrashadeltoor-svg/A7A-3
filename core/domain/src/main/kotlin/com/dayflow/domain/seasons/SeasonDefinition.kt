package com.dayflow.domain.seasons

import com.dayflow.domain.occasions.OccasionRule

/**
 * The three tiers of DAYFLOW's appearance.
 *
 * A season is ambient and long, an occasion lasts days, and the day-of tier exists for the single
 * date of a major occasion. The higher tier wins and layers over the lower one, which is why
 * Ramadan in winter reads as Ramadan while still keeping winter light in the background.
 */
public enum class SeasonTier(public val weight: Int) {
    SEASON(1),
    OCCASION(2),
    DAY_OF(3),
}

/** How a season window ends. */
public sealed interface SeasonEnd {

    /** Fixed number of days from the start, inclusive. */
    public data class Length(public val days: Int) : SeasonEnd

    /** Runs until another rule's date (the last day before it), e.g. Ramadan ends the day before Eid. */
    public data class Until(public val rule: OccasionRule, public val offsetDays: Int = 0) : SeasonEnd
}

/** The date range a season occupies, expressed as rules so it can be projected for any year. */
public data class SeasonWindow(
    public val start: OccasionRule,
    public val end: SeasonEnd,
)

/**
 * Everything a season contributes to the product surface.
 *
 * The keys are deliberately opaque strings: assets, palettes and notification styles are looked up
 * in resource maps, which keeps this model free of Android types while still naming every surface a
 * season is allowed to touch.
 */
public data class SeasonDefinition(
    public val id: String,
    public val tier: SeasonTier,
    public val priority: Int,
    public val window: SeasonWindow?,
    public val paletteKey: String,
    public val motifSetKey: String,
    public val iconSetKey: String,
    public val notificationStyleKey: String,
    public val widgetSkinKey: String,
    public val decorPackKey: String,
    public val soundAccentKey: String? = null,
    public val enabledByDefault: Boolean = true,
    /** Seasons that tint the theme accent only when the user opts into seasonal colours. */
    public val tintsAccent: Boolean = false,
) {
    init {
        require(id.isNotBlank()) { "Season id must not be blank" }
        require(id.matches(Regex("[a-z0-9_]+"))) { "Season id must be snake_case, got '$id'" }
        require(window != null || tier == SeasonTier.SEASON) {
            "Only fallback season-tier definitions may omit a window: '$id'"
        }
        val length = window?.end as? SeasonEnd.Length
        if (length != null) {
            require(length.days in 1..60) {
                "Season length must be 1..60 days for '$id'"
            }
        }
    }
}

/** A season as it actually applies to a day. */
public data class ActiveSeason(
    public val definition: SeasonDefinition,
    public val start: java.time.LocalDate,
    public val endInclusive: java.time.LocalDate,
)

/** The layered result: primary wins, the rest are still available for background decoration. */
public data class SeasonStack(
    public val layers: List<ActiveSeason>,
) {
    public val primary: ActiveSeason? get() = layers.maxWithOrNull(
        compareBy({ it.definition.tier.weight }, { it.definition.priority }),
    )

    public val primaryId: String get() = primary?.definition?.id ?: SeasonCatalog.FallbackSeasonId

    public fun seasonTier(): ActiveSeason? = layers.firstOrNull { it.definition.tier == SeasonTier.SEASON }

    public fun occasionTier(): ActiveSeason? = layers.firstOrNull { it.definition.tier == SeasonTier.OCCASION }

    public fun dayOfTier(): ActiveSeason? = layers.firstOrNull { it.definition.tier == SeasonTier.DAY_OF }

    public companion object {
        public val Empty: SeasonStack = SeasonStack(emptyList())
    }
}

/** The next moment the primary season changes, used to arm a single transition alarm. */
public data class SeasonTransition(
    public val at: java.time.Instant,
    public val fromSeasonId: String,
    public val toSeasonId: String,
)

/** Identifier constants shared with the asset pipeline and the generated catalog. */
public object SeasonCatalog {
    public const val FallbackSeasonId: String = "default"
}
