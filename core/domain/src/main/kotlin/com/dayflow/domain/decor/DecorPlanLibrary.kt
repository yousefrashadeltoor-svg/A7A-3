package com.dayflow.domain.decor

/**
 * The five composition archetypes every season is dressed with.
 *
 * Each archetype paints a *different set of slots* — that is what stops a season from looking like
 * one template repeated: on any given day the Today screen may get a garland while Settings gets a
 * corner composition and the Day Sheet gets a hanging side edge.
 *
 * The archetypes are shared, the motifs are not: every placement is keyed to the season's own motif
 * pack, and the scale/asymmetry of each season's instance is derived from the season id so no two
 * seasons render identically.
 */
public object DecorPlanLibrary {

    private data class Archetype(
        val key: String,
        val nameKey: String,
        val placements: List<Triple<DecorSlot, String, DecorAlignment>>,
    )

    private val archetypes: List<Archetype> = listOf(
        Archetype(
            key = "garland",
            nameKey = "decor.plan.garland",
            placements = listOf(
                Triple(DecorSlot.TOP_EDGE_GARLAND, "garland", DecorAlignment.CENTER),
                Triple(DecorSlot.SECTION_DIVIDER, "divider", DecorAlignment.FILL),
                Triple(DecorSlot.APP_BAR_ACCENT, "accent", DecorAlignment.END),
                Triple(DecorSlot.AMBIENT_PARTICLES, "particles", DecorAlignment.FILL),
            ),
        ),
        Archetype(
            key = "corners",
            nameKey = "decor.plan.corners",
            placements = listOf(
                Triple(DecorSlot.CORNER_TOP_START, "corner", DecorAlignment.START),
                Triple(DecorSlot.CORNER_BOTTOM_END, "corner", DecorAlignment.END),
                Triple(DecorSlot.GROUND_LINE, "ground", DecorAlignment.FILL),
                Triple(DecorSlot.BACKGROUND_TEXTURE, "texture", DecorAlignment.FILL),
            ),
        ),
        Archetype(
            key = "hanging",
            nameKey = "decor.plan.hanging",
            placements = listOf(
                Triple(DecorSlot.SIDE_EDGE_HANGING, "hanging", DecorAlignment.START),
                Triple(DecorSlot.CARD_CORNER_FLOURISH, "flourish", DecorAlignment.END),
                Triple(DecorSlot.SHEET_HANDLE_ORNAMENT, "handle", DecorAlignment.CENTER),
                Triple(DecorSlot.SCROLL_EDGE_VIGNETTE, "vignette", DecorAlignment.FILL),
            ),
        ),
        Archetype(
            key = "hero",
            nameKey = "decor.plan.hero",
            placements = listOf(
                Triple(DecorSlot.HERO_OVERLAY, "hero", DecorAlignment.FILL),
                Triple(DecorSlot.TAB_INDICATOR_ACCENT, "accent", DecorAlignment.CENTER),
                Triple(DecorSlot.LIST_ITEM_LEADING, "bullet", DecorAlignment.START),
                Triple(DecorSlot.BACKGROUND_TEXTURE, "texture", DecorAlignment.FILL),
            ),
        ),
        Archetype(
            key = "edges",
            nameKey = "decor.plan.edges",
            placements = listOf(
                Triple(DecorSlot.CORNER_TOP_END, "corner", DecorAlignment.END),
                Triple(DecorSlot.TAB_INDICATOR_ACCENT, "accent", DecorAlignment.CENTER),
                Triple(DecorSlot.EMPTY_STATE_ILLUSTRATION, "scene", DecorAlignment.CENTER),
                Triple(DecorSlot.AMBIENT_PARTICLES, "particles", DecorAlignment.FILL),
            ),
        ),
    )

    /**
     * Every archetype instantiated for [seasonId], five plans, guaranteed composition-valid.
     *
     * Scale and asymmetry shift with the season so the same archetype feels like winter in December
     * and like Ramadan in March.
     */
    public fun plansFor(seasonId: String): List<PlacementPlan> {
        val seasonSeed = DecorPlanSelector.hash(seasonId)
        return archetypes.mapIndexed { index, archetype ->
            val placements = archetype.placements.mapIndexed { position, (slot, motif, alignment) ->
                val jitter = ((seasonSeed shr (position * 7)) and 0x7).toInt()
                SlotPlacement(
                    slot = slot,
                    motifKey = "%s/%s/%d".format(seasonId, motif, jitter % 3),
                    scale = 0.85f + jitter * 0.04f,
                    alignment = alignment,
                    minIntensity = if (slot == DecorSlot.AMBIENT_PARTICLES || slot.isForeground) {
                        DecorIntensity.SUBTLE
                    } else {
                        DecorIntensity.RICH
                    },
                )
            }
            PlacementPlan(
                id = "$seasonId/${archetype.key}",
                seasonId = seasonId,
                nameKey = archetype.nameKey,
                placements = placements,
            ).also { plan ->
                check(plan.isValid()) {
                    "Plan ${plan.id} violates composition rules: ${plan.violations()}"
                }
            }
        }
    }

    public fun allSeasons(seasonIds: List<String>): Map<String, List<PlacementPlan>> =
        seasonIds.associateWith(::plansFor)

    /** Drops placements the current intensity setting does not allow. */
    public fun applyIntensity(plan: PlacementPlan, intensity: DecorIntensity): PlacementPlan? {
        if (intensity == DecorIntensity.OFF) return null
        val filtered = if (intensity == DecorIntensity.SUBTLE) {
            plan.placements.filter { it.minIntensity == DecorIntensity.SUBTLE }
        } else {
            plan.placements
        }
        return if (filtered.isEmpty()) null else plan.copy(placements = filtered)
    }
}
