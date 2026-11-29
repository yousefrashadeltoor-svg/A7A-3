package com.dayflow.domain.seasons

import com.dayflow.domain.occasions.Church
import com.dayflow.domain.occasions.OccasionRule
import com.dayflow.domain.occasions.SolarMarker

/**
 * The shipped season catalogue.
 *
 * Each entry names the exact surfaces it is allowed to touch. Palette, motif, icon, notification,
 * widget and decor keys are resolved by the resource layer, and the asset pipeline verifies that a
 * key exists for every season before a release is cut.
 */
public object SeasonCatalogData {

    public val seasons: List<SeasonDefinition> = listOf(
        season(
            id = "default",
            tier = SeasonTier.SEASON,
            priority = 0,
            start = null,
            end = null,
            palette = "aurora_default",
            motif = "neutral",
            icon = "default",
        ),
        season("winter", SeasonTier.SEASON, 10, solar(SolarMarker.DECEMBER_SOLSTICE),
            SeasonEnd.Until(solar(SolarMarker.MARCH_EQUINOX)), palette = "winter_frost", sound = "accent_winter"),
        season("spring", SeasonTier.SEASON, 10, solar(SolarMarker.MARCH_EQUINOX),
            SeasonEnd.Until(solar(SolarMarker.JUNE_SOLSTICE)), palette = "spring_bloom"),
        season("summer", SeasonTier.SEASON, 10, solar(SolarMarker.JUNE_SOLSTICE),
            SeasonEnd.Until(solar(SolarMarker.SEPTEMBER_EQUINOX)), palette = "summer_coast"),
        season("autumn", SeasonTier.SEASON, 10, solar(SolarMarker.SEPTEMBER_EQUINOX),
            SeasonEnd.Until(solar(SolarMarker.DECEMBER_SOLSTICE)), palette = "autumn_amber"),
        season("ramadan", SeasonTier.OCCASION, 80, hijri(9, 1), SeasonEnd.Until(hijri(10, 1)),
            palette = "ramadan_night", tintsAccent = true, sound = "accent_ramadan"),
        season("eid_al_fitr", SeasonTier.OCCASION, 90, hijri(10, 1), SeasonEnd.Length(4),
            palette = "eid_fitr_gold", tintsAccent = true, sound = "accent_eid"),
        season("eid_al_adha", SeasonTier.OCCASION, 90, hijri(12, 10), SeasonEnd.Length(4),
            palette = "eid_adha_green", tintsAccent = true, sound = "accent_eid"),
        season("islamic_new_year", SeasonTier.DAY_OF, 95, hijri(1, 1), SeasonEnd.Length(1),
            palette = "hijri_quiet"),
        season("mawlid", SeasonTier.DAY_OF, 95, hijri(3, 12), SeasonEnd.Length(1), palette = "mawlid_lantern"),
        season("isra_miraj", SeasonTier.DAY_OF, 92, hijri(7, 27), SeasonEnd.Length(1),
            palette = "hijri_quiet", icon = "islamic_new_year"),
        season("coptic_christmas", SeasonTier.OCCASION, 85, coptic(4, 29), SeasonEnd.Length(2),
            palette = "coptic_joy"),
        season("new_year_holidays", SeasonTier.OCCASION, 60, gregorian(12, 25),
            SeasonEnd.Until(gregorian(1, 2)), palette = "new_year_warm", enabledByDefault = false),
        season("jan25", SeasonTier.DAY_OF, 96, gregorian(1, 25), SeasonEnd.Length(1), palette = "egypt_modern"),
        season("sinai_liberation", SeasonTier.DAY_OF, 94, gregorian(4, 25), SeasonEnd.Length(1),
            palette = "sinai_sand"),
        season("labour_day", SeasonTier.DAY_OF, 70, gregorian(5, 1), SeasonEnd.Length(1),
            palette = "egypt_modern", icon = "jan25", notification = "jan25", widget = "jan25"),
        season("sham_el_nessim", SeasonTier.OCCASION, 88,
            OccasionRule.EasterBased(Church.ORTHODOX, offsetDays = 1), SeasonEnd.Length(3),
            palette = "sham_green", notification = "sham", widget = "sham"),
        season("jun30", SeasonTier.DAY_OF, 96, gregorian(6, 30), SeasonEnd.Length(1),
            palette = "egypt_modern", notification = "jan25", widget = "jan25"),
        season("jul23", SeasonTier.DAY_OF, 96, gregorian(7, 23), SeasonEnd.Length(1),
            palette = "egypt_modern", notification = "jan25", widget = "jan25"),
        season("october_victory", SeasonTier.OCCASION, 87, gregorian(10, 6),
            SeasonEnd.Until(gregorian(10, 24)), palette = "october_earth", tintsAccent = true),
        season("nayrouz", SeasonTier.DAY_OF, 90, coptic(1, 1), SeasonEnd.Length(1), palette = "nayrouz_blue"),
        season("wafaa_el_nil", SeasonTier.OCCASION, 65, gregorian(8, 15), SeasonEnd.Length(3),
            palette = "nile_blue", notification = "nile", widget = "nile"),
        season("back_to_school", SeasonTier.OCCASION, 50, gregorian(9, 1), SeasonEnd.Length(14),
            palette = "school_ink", notification = "school", widget = "school", enabledByDefault = false),
        season("exam_season", SeasonTier.OCCASION, 52, gregorian(5, 15), SeasonEnd.Length(30),
            palette = "school_ink", icon = "back_to_school", notification = "school", widget = "school",
            enabledByDefault = false),
        season("mothers_day", SeasonTier.DAY_OF, 60, gregorian(3, 21), SeasonEnd.Length(1),
            palette = "mothers_rose", enabledByDefault = false),
        season("valentine", SeasonTier.DAY_OF, 55, gregorian(2, 14), SeasonEnd.Length(1),
            palette = "valentine_rose", enabledByDefault = false),
    )

    /**
     * Seasons that also ship a launcher icon alias.
     *
     * Launchers start to struggle once an app declares dozens of aliases (some cache the list at
     * install time), so the twelve below are the documented set; every other season reuses the
     * nearest set through its `iconSetKey` instead of registering its own alias. See ADR-0009.
     */
    public val iconAliasSeasons: List<String> = listOf(
        "default", "winter", "spring", "summer", "autumn", "ramadan", "eid_al_fitr", "eid_al_adha",
        "coptic_christmas", "jan25", "october_victory", "new_year_holidays",
    )

    private fun season(
        id: String,
        tier: SeasonTier,
        priority: Int,
        start: OccasionRule?,
        end: SeasonEnd?,
        palette: String,
        motif: String = id,
        icon: String = id,
        notification: String = id,
        widget: String = id,
        sound: String? = null,
        enabledByDefault: Boolean = true,
        tintsAccent: Boolean = false,
    ): SeasonDefinition = SeasonDefinition(
        id = id,
        tier = tier,
        priority = priority,
        window = if (start == null || end == null) null else SeasonWindow(start, end),
        paletteKey = palette,
        motifSetKey = motif,
        iconSetKey = icon,
        notificationStyleKey = notification,
        widgetSkinKey = widget,
        decorPackKey = motif,
        soundAccentKey = sound,
        enabledByDefault = enabledByDefault,
        tintsAccent = tintsAccent,
    )

    private fun gregorian(month: Int, day: Int): OccasionRule = OccasionRule.FixedGregorian(month, day)

    private fun hijri(month: Int, day: Int): OccasionRule = OccasionRule.FixedHijri(month, day)

    private fun coptic(month: Int, day: Int): OccasionRule = OccasionRule.FixedCoptic(month, day)

    private fun solar(marker: SolarMarker): OccasionRule = OccasionRule.SolarTerm(marker)
}
