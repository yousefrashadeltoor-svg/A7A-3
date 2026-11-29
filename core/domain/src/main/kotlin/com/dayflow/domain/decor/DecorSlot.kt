package com.dayflow.domain.decor

/** Where a decoration is allowed to appear, at screen or component scale. */
public enum class DecorSurface {
    SCREEN,
    APP_BAR,
    HERO_CARD,
    CARD,
    DIVIDER,
    SHEET,
    TAB_BAR,
    BOTTOM_NAV,
    FLOATING_BUTTON,
    PROGRESS,
    CALENDAR,
    LIST,
    EMPTY_STATE,
    SPLASH,
    ALARM_SCREEN,
    WIDGET,
}

/** Coarse geometry, used both for placement rules and for contrast checks over decorated regions. */
public enum class DecorRegion {
    TOP_START,
    TOP_CENTER,
    TOP_END,
    SIDE_START,
    SIDE_END,
    BOTTOM_START,
    BOTTOM_CENTER,
    BOTTOM_END,
    FULL_BLEED,
    INLINE,
}

/**
 * The typed registry of decoration slots.
 *
 * Slots are the contract between the design system and the season packs: a season may only paint in
 * a slot that exists here, and each slot declares whether it is safe next to dense content. That is
 * what stops ornaments landing on top of a timeline grid or a text editor.
 */
public enum class DecorSlot(
    public val surface: DecorSurface,
    public val region: DecorRegion,
    public val denseContentSafe: Boolean,
    public val isForeground: Boolean,
) {
    TOP_EDGE_GARLAND(DecorSurface.SCREEN, DecorRegion.TOP_CENTER, denseContentSafe = false, isForeground = true),
    CORNER_TOP_START(DecorSurface.SCREEN, DecorRegion.TOP_START, denseContentSafe = false, isForeground = true),
    CORNER_TOP_END(DecorSurface.SCREEN, DecorRegion.TOP_END, denseContentSafe = false, isForeground = true),
    CORNER_BOTTOM_START(DecorSurface.SCREEN, DecorRegion.BOTTOM_START, denseContentSafe = false, isForeground = true),
    CORNER_BOTTOM_END(DecorSurface.SCREEN, DecorRegion.BOTTOM_END, denseContentSafe = false, isForeground = true),
    SIDE_EDGE_HANGING(DecorSurface.SCREEN, DecorRegion.SIDE_START, denseContentSafe = false, isForeground = true),
    GROUND_LINE(DecorSurface.SCREEN, DecorRegion.BOTTOM_CENTER, denseContentSafe = true, isForeground = true),
    SCROLL_EDGE_VIGNETTE(DecorSurface.SCREEN, DecorRegion.FULL_BLEED, denseContentSafe = true, isForeground = false),
    BACKGROUND_TEXTURE(DecorSurface.SCREEN, DecorRegion.FULL_BLEED, denseContentSafe = true, isForeground = false),
    AMBIENT_PARTICLES(DecorSurface.SCREEN, DecorRegion.FULL_BLEED, denseContentSafe = true, isForeground = false),
    STATUS_BAR_LIGHT(DecorSurface.SCREEN, DecorRegion.TOP_CENTER, denseContentSafe = true, isForeground = false),
    APP_BAR_ACCENT(DecorSurface.APP_BAR, DecorRegion.TOP_CENTER, denseContentSafe = false, isForeground = true),
    HERO_OVERLAY(DecorSurface.HERO_CARD, DecorRegion.FULL_BLEED, denseContentSafe = false, isForeground = true),
    CARD_CORNER_FLOURISH(DecorSurface.CARD, DecorRegion.TOP_END, denseContentSafe = false, isForeground = true),
    SECTION_DIVIDER(DecorSurface.DIVIDER, DecorRegion.INLINE, denseContentSafe = true, isForeground = true),
    SHEET_HANDLE_ORNAMENT(DecorSurface.SHEET, DecorRegion.TOP_CENTER, denseContentSafe = true, isForeground = true),
    TAB_INDICATOR_ACCENT(DecorSurface.TAB_BAR, DecorRegion.INLINE, denseContentSafe = true, isForeground = true),
    BOTTOM_NAV_GLOW(DecorSurface.BOTTOM_NAV, DecorRegion.BOTTOM_CENTER, denseContentSafe = true, isForeground = false),
    FLOATING_BUTTON_AURA(DecorSurface.FLOATING_BUTTON, DecorRegion.BOTTOM_END, denseContentSafe = false, isForeground = false),
    PROGRESS_RING_ACCENT(DecorSurface.PROGRESS, DecorRegion.INLINE, denseContentSafe = true, isForeground = true),
    CALENDAR_HEADER_STRIP(DecorSurface.CALENDAR, DecorRegion.TOP_CENTER, denseContentSafe = true, isForeground = true),
    CALENDAR_CELL_BADGE(DecorSurface.CALENDAR, DecorRegion.BOTTOM_END, denseContentSafe = false, isForeground = true),
    DAY_SHEET_HEADER_BAND(DecorSurface.SHEET, DecorRegion.TOP_CENTER, denseContentSafe = false, isForeground = true),
    LIST_ITEM_LEADING(DecorSurface.LIST, DecorRegion.INLINE, denseContentSafe = true, isForeground = true),
    EMPTY_STATE_ILLUSTRATION(DecorSurface.EMPTY_STATE, DecorRegion.TOP_CENTER, denseContentSafe = true, isForeground = true),
    PULL_TO_REFRESH_MOTIF(DecorSurface.LIST, DecorRegion.TOP_CENTER, denseContentSafe = true, isForeground = true),
    LOADING_MOTIF(DecorSurface.LIST, DecorRegion.INLINE, denseContentSafe = true, isForeground = true),
    SPLASH_VARIANT(DecorSurface.SPLASH, DecorRegion.FULL_BLEED, denseContentSafe = true, isForeground = true),
    ALARM_SCREEN_BACKDROP(DecorSurface.ALARM_SCREEN, DecorRegion.FULL_BLEED, denseContentSafe = false, isForeground = true),
    WIDGET_CORNER(DecorSurface.WIDGET, DecorRegion.TOP_END, denseContentSafe = false, isForeground = true),
    WIDGET_BACKGROUND(DecorSurface.WIDGET, DecorRegion.FULL_BLEED, denseContentSafe = true, isForeground = false),
}

/** The user-facing decoration intensity. Subtle is the default because calm is the product's promise. */
public enum class DecorIntensity {
    OFF,
    SUBTLE,
    RICH,
}

/** How a motif is anchored inside its slot. */
public enum class DecorAlignment {
    START,
    CENTER,
    END,
    FILL,
}

/** One motif placed in one slot. */
public data class SlotPlacement(
    public val slot: DecorSlot,
    public val motifKey: String,
    public val scale: Float = 1f,
    public val alignment: DecorAlignment = DecorAlignment.CENTER,
    public val minIntensity: DecorIntensity = DecorIntensity.SUBTLE,
) {
    init {
        require(scale in 0.25f..2.5f) { "Decoration scale must stay between 0.25 and 2.5, got $scale" }
        require(motifKey.isNotBlank()) { "A placement needs a motif key" }
    }
}

/**
 * A named composition: which slots a season paints, at what scale, with which motif.
 *
 * Plans are authored per season (at least five each) so that screens never feel like one template
 * with different stickers.
 */
public data class PlacementPlan(
    public val id: String,
    public val seasonId: String,
    public val nameKey: String,
    public val placements: List<SlotPlacement>,
) {
    init {
        require(id.isNotBlank()) { "Plan id must not be blank" }
        require(placements.isNotEmpty()) { "Plan '$id' has no placements" }
        require(placements.map { it.slot }.distinct().size == placements.size) {
            "Plan '$id' places two motifs in the same slot"
        }
    }

    public val foregroundCount: Int get() = placements.count { it.slot.isForeground }
    public val ambientCount: Int get() = placements.count { !it.slot.isForeground }
    public val touchesDenseContent: Boolean get() = placements.any { !it.slot.denseContentSafe }

    /** Composition rules from the design brief, enforced in code rather than in review notes. */
    public fun violations(): List<String> = buildList {
        if (foregroundCount > 3) add("more than three foreground ornaments ($foregroundCount)")
        if (ambientCount > 1) add("more than one ambient layer ($ambientCount)")
        if (placements.count { it.slot == DecorSlot.BACKGROUND_TEXTURE } > 1) add("duplicate background texture")
    }

    public fun isValid(): Boolean = violations().isEmpty()
}
