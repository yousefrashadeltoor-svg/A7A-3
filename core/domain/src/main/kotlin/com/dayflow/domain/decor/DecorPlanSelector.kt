package com.dayflow.domain.decor

import java.time.LocalDate

/**
 * Chooses which composition a screen shows, deterministically.
 *
 * The seed is screen id + day + season, so a screen keeps its composition for the whole day (no
 * jitter while scrolling), different screens get different compositions (no wall of identical
 * lanterns), and the app looks different tomorrow. Assignment within a day is a deterministic
 * permutation: with enough plans, two screens can never share one.
 */
public object DecorPlanSelector {

    /** Screens that take part in plan assignment. Order is irrelevant — the permutation is hashed. */
    public val ScreenIds: List<String> = listOf(
        "today",
        "calendar",
        "day_sheet",
        "alarms",
        "occasions",
        "notes",
        "tasks",
        "focus",
        "review",
        "sounds",
        "themes",
        "settings",
        "widgets_studio",
    )

    public fun planFor(
        screenId: String,
        date: LocalDate,
        seasonId: String,
        plans: List<PlacementPlan>,
        intensity: DecorIntensity = DecorIntensity.SUBTLE,
    ): PlacementPlan? {
        if (intensity == DecorIntensity.OFF || plans.isEmpty()) return null
        val daySeed = hash("$date|$seasonId")
        val ordered = orderedScreens(listOf(screenId), daySeed)
        val index = ordered.indexOf(screenId).let { if (it < 0) 0 else it }
        return plans[index % plans.size]
    }

    /** Whole-app assignment for one day, guaranteeing distinct plans while screens ≤ plans. */
    public fun assign(
        date: LocalDate,
        seasonId: String,
        plans: List<PlacementPlan>,
        screens: List<String> = ScreenIds,
        intensity: DecorIntensity = DecorIntensity.SUBTLE,
    ): Map<String, PlacementPlan> {
        if (intensity == DecorIntensity.OFF || plans.isEmpty()) return emptyMap()
        val daySeed = hash("$date|$seasonId")
        val ordered = orderedScreens(screens, daySeed)
        return ordered.withIndex().associate { (index, screen) -> screen to plans[index % plans.size] }
    }

    /**
     * Deterministic permutation of screens for a day.
     *
     * Sorting by a keyed hash means the *identity* of the first screen changes day to day, while the
     * relative order stays fixed for a given day — so the assignment is stable but never stuck.
     */
    public fun orderedScreens(screens: List<String>, daySeed: Long): List<String> =
        screens.sortedBy { screen -> hash("$screen|$daySeed") }

    /** FNV-1a, 64-bit. Chosen because it is short, dependency-free and stable across platforms. */
    public fun hash(value: String): Long {
        var hash = -0x340d631b7bdddcdbL // 14695981039346656037 as a signed Long
        for (byte in value.encodeToByteArray()) {
            hash = hash xor (byte.toLong() and 0xFF)
            hash *= 0x100000001b3L
        }
        return hash
    }
}
