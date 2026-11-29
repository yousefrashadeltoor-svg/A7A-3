package com.dayflow.domain.occasions

/**
 * Where an occasion sits in the product. Layers can be switched off wholesale (an English-only user
 * may not want Coptic feasts) while single entries stay individually toggleable.
 */
public enum class OccasionLayer {
    EGYPT_NATIONAL,
    ISLAMIC,
    COPTIC_CHRISTIAN,
    INTERNATIONAL_AWARENESS,
    SEASONAL_CULTURAL,
    ASTRONOMY,
    PERSONAL,

    /** Governorate days: visible but off by default outside their governorate. */
    GOVERNORATE,
}

/** Sub-grouping inside a layer, used for filters and notification routing. */
public enum class OccasionCategory {
    NATIONAL_DAY,
    REVOLUTION,
    MILITARY_COMMEMORATION,
    PROFESSIONAL_DAY,
    FAMILY_DAY,
    RELIGIOUS_FAST,
    RELIGIOUS_FEAST,
    RELIGIOUS_COMMEMORATION,
    AGRICULTURAL,
    CULTURAL,
    SEASON,
    AWARENESS,
    ASTRONOMY,
    GOVERNORATE_DAY,
    PERSONAL,
}

/** How loudly an occasion presents itself: artwork weight, notification priority, banner colour. */
public enum class Importance {
    MAJOR,
    STANDARD,
    MINOR,
    OBSERVANCE,
}

/**
 * Verification state, deliberately part of the data so the app can be honest with the user and with
 * itself: `UNVERIFIED` entries are disabled by default and surface in diagnostics as unconfirmed.
 */
public enum class VerificationStatus {
    VERIFIED,
    PARTIAL,
    UNVERIFIED,
}

/** A citation for a date rule. A URL is required for [VerificationStatus.VERIFIED]. */
public data class OccasionSource(
    public val label: String,
    public val url: String? = null,
    public val retrievedOn: String? = null,
) {
    init {
        require(label.isNotBlank()) { "A source needs a label" }
    }
}

/** Defaults an occasion asks for; everything here remains user-editable per occasion. */
public data class OccasionNotificationDefaults(
    public val dayBeforeTime: String = "20:00",
    public val dayOfTime: String = "08:00",
    public val extraLeadDays: List<Int> = emptyList(),
    public val notifyOnLaterDays: Boolean = false,
    public val exemptFromQuietHours: Boolean = false,
)

/**
 * One entry of the shipped catalog.
 *
 * Display text is *not* here: names and descriptions live in the string catalogue keyed by
 * `occasion.<id>.name` / `occasion.<id>.description`, generated from the same source JSON so the two
 * locales can never drift apart.
 */
public data class OccasionDefinition(
    public val id: String,
    public val layer: OccasionLayer,
    public val category: OccasionCategory,
    public val rule: OccasionRule,
    /** When set, the occasion runs from [rule] until the day before this rule fires again. */
    public val untilRule: OccasionRule? = null,
    public val durationDays: Int = 1,
    public val importance: Importance = Importance.STANDARD,
    public val officialHoliday: Boolean = false,
    public val egyptDayOff: Boolean = false,
    public val artworkKey: String? = null,
    public val seasonKey: String? = null,
    public val paletteKey: String = "neutral",
    public val notificationDefaults: OccasionNotificationDefaults = OccasionNotificationDefaults(),
    public val sources: List<OccasionSource> = emptyList(),
    public val verification: VerificationStatus = VerificationStatus.UNVERIFIED,
    public val enabledByDefault: Boolean = true,
    /** True when the civil holiday date is announced by decree rather than derived. */
    public val civilDecreeDate: Boolean = false,
) {
    init {
        require(id.isNotBlank()) { "Occasion id must not be blank" }
        require(id.matches(Regex("[a-z0-9_]+"))) { "Occasion id must be snake_case, got '$id'" }
        require(durationDays in 1..60) { "Duration must be 1..60 days, got $durationDays" }
        require(sources.isNotEmpty() || verification == VerificationStatus.UNVERIFIED) {
            "Occasion '$id' claims verification without a source"
        }
        require(verification != VerificationStatus.VERIFIED || sources.any { !it.url.isNullOrBlank() }) {
            "Occasion '$id' is VERIFIED but no source has a retrievable URL"
        }
        require(verification != VerificationStatus.UNVERIFIED || !enabledByDefault) {
            "Occasion '$id' is unverified and must be disabled by default"
        }
    }
}
