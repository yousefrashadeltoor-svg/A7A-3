package com.dayflow.domain.themes

import com.dayflow.domain.themes.ThemeColors.Companion.derive

/**
 * The shipped theme catalogue: 16 families, 65 themes.
 *
 * A variant is a complete [ThemeSpec], never a recolour: palette plus at least one other axis moves
 * between siblings, which is exactly what the distinctness gate in `ThemeDistinctness` checks.
 * Palettes were chosen for AA contrast in both variants; `ThemeContrastAudit` re-checks every one.
 */
public object ThemeCatalogData {

    private data class Palette(
        val lightBg: String,
        val lightSurface: String,
        val lightAccent: String,
        val lightText: String,
        val darkBg: String,
        val darkSurface: String,
        val darkAccent: String,
        val darkText: String,
        val gradient: List<String> = emptyList(),
        val darkGradient: List<String> = emptyList(),
    )

    private data class FamilyStyle(
        val material: MaterialStyle,
        val shape: ShapeLanguage,
        val typography: TypographyStyle,
        val icon: IconStyle,
        val motion: MotionPersonality,
        val background: BackgroundStyle,
        val density: DensityStyle = DensityStyle.COMFORTABLE,
        val haptic: HapticProfile = HapticProfile.SOFT,
    )

    private fun familyStyle(family: ThemeFamily): FamilyStyle = when (family) {
        ThemeFamily.AURORA -> FamilyStyle(
            MaterialStyle.GLASS, ShapeLanguage.ROUNDED_24, TypographyStyle.GEOMETRIC_SANS,
            IconStyle.OUTLINED_1_5, MotionPersonality.CALM, BackgroundStyle.GRADIENT_MESH,
            haptic = HapticProfile.SOFT,
        )
        ThemeFamily.FROST_GLASS -> FamilyStyle(
            MaterialStyle.FROSTED, ShapeLanguage.ROUNDED_24, TypographyStyle.HUMANIST_SANS,
            IconStyle.FILLED_ROUNDED, MotionPersonality.CALM, BackgroundStyle.PHOTO_TINT,
        )
        ThemeFamily.PAPER_INK -> FamilyStyle(
            MaterialStyle.PAPER, ShapeLanguage.EDITORIAL, TypographyStyle.EDITORIAL_SERIF,
            IconStyle.OUTLINED_2, MotionPersonality.WEIGHTY, BackgroundStyle.PAPER_GRAIN,
        )
        ThemeFamily.MATERIAL_YOU -> FamilyStyle(
            MaterialStyle.MATTE_SOLID, ShapeLanguage.PILL, TypographyStyle.GROTESK,
            IconStyle.FILLED_ROUNDED, MotionPersonality.CRISP, BackgroundStyle.GRADIENT_MESH,
        )
        ThemeFamily.AMOLED_PURE -> FamilyStyle(
            MaterialStyle.AMOLED_FLAT, ShapeLanguage.SQUARE_2, TypographyStyle.GROTESK,
            IconStyle.OUTLINED_1_5, MotionPersonality.CRISP, BackgroundStyle.NONE,
            density = DensityStyle.COMPACT, haptic = HapticProfile.CRISP,
        )
        ThemeFamily.SOFT_CLAY -> FamilyStyle(
            MaterialStyle.SOFT_CLAY, ShapeLanguage.ORGANIC, TypographyStyle.HUMANIST_SANS,
            IconStyle.FILLED_ROUNDED, MotionPersonality.PLAYFUL, BackgroundStyle.WATERCOLOR,
            haptic = HapticProfile.SOFT,
        )
        ThemeFamily.PHARAONIC -> FamilyStyle(
            MaterialStyle.TEXTURED, ShapeLanguage.ARCH, TypographyStyle.DISPLAY_SERIF,
            IconStyle.OUTLINED_2, MotionPersonality.WEIGHTY, BackgroundStyle.GEOMETRIC_PATTERN,
        )
        ThemeFamily.ISLAMIC_GEOMETRY -> FamilyStyle(
            MaterialStyle.MATTE_SOLID, ShapeLanguage.ARCH, TypographyStyle.NASKH_PAIRING,
            IconStyle.OUTLINED_1_5, MotionPersonality.CALM, BackgroundStyle.GEOMETRIC_PATTERN,
        )
        ThemeFamily.NILE_DESERT -> FamilyStyle(
            MaterialStyle.FROSTED, ShapeLanguage.ROUNDED_16, TypographyStyle.NASKH_PAIRING,
            IconStyle.DUOTONE, MotionPersonality.CALM, BackgroundStyle.WATERCOLOR,
        )
        ThemeFamily.CAIRO_NIGHT -> FamilyStyle(
            MaterialStyle.GLASS, ShapeLanguage.ROUNDED_16, TypographyStyle.NASKH_PAIRING,
            IconStyle.DUOTONE, MotionPersonality.WEIGHTY, BackgroundStyle.GRADIENT_MESH,
        )
        ThemeFamily.SWISS_GRID -> FamilyStyle(
            MaterialStyle.MATTE_SOLID, ShapeLanguage.SHARP_4, TypographyStyle.GROTESK,
            IconStyle.FILLED_SHARP, MotionPersonality.CRISP, BackgroundStyle.NONE,
            density = DensityStyle.DENSE, haptic = HapticProfile.CRISP,
        )
        ThemeFamily.MONO_CONSOLE -> FamilyStyle(
            MaterialStyle.MATTE_SOLID, ShapeLanguage.SQUARE_2, TypographyStyle.MONO,
            IconStyle.OUTLINED_1_5, MotionPersonality.CRISP, BackgroundStyle.SCANLINES,
            density = DensityStyle.DENSE, haptic = HapticProfile.MECHANICAL,
        )
        ThemeFamily.ORGANIC_FOREST -> FamilyStyle(
            MaterialStyle.TEXTURED, ShapeLanguage.ORGANIC, TypographyStyle.HUMANIST_SANS,
            IconStyle.DUOTONE, MotionPersonality.WEIGHTY, BackgroundStyle.WATERCOLOR,
        )
        ThemeFamily.NEON_POP_SOFT -> FamilyStyle(
            MaterialStyle.GLASS, ShapeLanguage.PILL, TypographyStyle.GROTESK,
            IconStyle.FILLED_ROUNDED, MotionPersonality.PLAYFUL, BackgroundStyle.GRADIENT_MESH,
            haptic = HapticProfile.FIRM,
        )
        ThemeFamily.ROYAL_CLASSIC -> FamilyStyle(
            MaterialStyle.TEXTURED, ShapeLanguage.EDITORIAL, TypographyStyle.EDITORIAL_SERIF,
            IconStyle.DUOTONE, MotionPersonality.WEIGHTY, BackgroundStyle.PAPER_GRAIN,
        )
        ThemeFamily.PASTEL_MINIMAL -> FamilyStyle(
            MaterialStyle.MATTE_SOLID, ShapeLanguage.ROUNDED_16, TypographyStyle.GEOMETRIC_SANS,
            IconStyle.OUTLINED_1_5, MotionPersonality.CALM, BackgroundStyle.NONE,
            density = DensityStyle.COMFORTABLE, haptic = HapticProfile.NONE,
        )
    }

    public val themes: List<ThemeSpec> = applyVariantProgression(buildList {
        // 1 — Aurora
        add(aurora("aurora_dawn", "#F7F4FF", "#FFFFFF", "#6C5CE7", "#1B1730",
            "#0E0B1A", "#171327", "#A99BFF", "#F4F1FF",
            gradient = listOf("#F7F4FF", "#EDE7FF", "#E7F0FF"), shape = ShapeLanguage.ROUNDED_24, isDefault = true))
        add(aurora("aurora_dusk", "#FDF3F8", "#FFFFFF", "#C2557A", "#231521",
            "#150B12", "#20131D", "#F09AB6", "#FDF1F6",
            gradient = listOf("#FDF3F8", "#FBE7F1", "#F3E9FF"), shape = ShapeLanguage.ROUNDED_24))
        add(aurora("aurora_mint", "#F1FBF7", "#FFFFFF", "#128C7E", "#0F2622",
            "#081613", "#0F2320", "#59D3BE", "#EFFBF6",
            gradient = listOf("#F1FBF7", "#E4F7EF", "#E6F3FF"), shape = ShapeLanguage.PILL))
        add(aurora("aurora_rose", "#FFF5F7", "#FFFFFF", "#D1495B", "#2A1418",
            "#170A0D", "#241115", "#FF97A6", "#FFF3F5",
            gradient = listOf("#FFF5F7", "#FFE9EE", "#F6ECFF"), shape = ShapeLanguage.ROUNDED_16))
        add(aurora("aurora_night", "#F4F6FF", "#FFFFFF", "#4F6BED", "#161A2E",
            "#07080F", "#101322", "#8FA6FF", "#EFF2FF",
            gradient = listOf("#F4F6FF", "#E8ECFF", "#EAF7FF"), shape = ShapeLanguage.ROUNDED_24))

        // 2 — Frost Glass
        add(frost("frost_white", "#F6F7F9", "#FFFFFF", "#3A6EA5", "#161A1F",
            "#0A0C0F", "#14181D", "#7FB2E8", "#F4F7FA", shape = ShapeLanguage.ROUNDED_24))
        add(frost("frost_graphite", "#F2F3F5", "#FFFFFF", "#4A4F57", "#15171A",
            "#0B0C0E", "#16181B", "#9AA2AD", "#F1F3F5", shape = ShapeLanguage.ROUNDED_16))
        add(frost("frost_blue", "#EFF5FB", "#FFFFFF", "#2E6FA8", "#101A24",
            "#060C12", "#0E1822", "#6FB4E6", "#EFF7FD", shape = ShapeLanguage.PILL))
        add(frost("frost_sand", "#FAF6F0", "#FFFFFF", "#9A7B4F", "#221C14",
            "#120E09", "#1D180F", "#D8B98A", "#FBF6EE", shape = ShapeLanguage.ROUNDED_24))

        // 3 — Paper & Ink
        add(paper("paper_ivory", "#FBF8F1", "#FFFFFF", "#7A5C3E", "#221E18",
            "#14110D", "#1E1A15", "#C9A87C", "#F7F2E8", shape = ShapeLanguage.EDITORIAL))
        add(paper("paper_newsprint", "#F4F2EC", "#FAF8F2", "#3F4A56", "#1D2228",
            "#111417", "#191D21", "#93A2B2", "#F1EFE9", shape = ShapeLanguage.SHARP_4))
        add(paper("paper_sepia", "#F7EFE0", "#FFFBF2", "#8A5A2B", "#241B10",
            "#130E08", "#1D160E", "#D9A466", "#F7EEDD", shape = ShapeLanguage.ROUNDED_16))
        add(paper("paper_ink_night", "#EDEFF2", "#FFFFFF", "#2B3A44", "#14181B",
            "#08090B", "#121518", "#7F97A6", "#EDF1F4", shape = ShapeLanguage.EDITORIAL))

        // 4 — Material You Dynamic
        add(materialYou("you_tonal", "#FDF8FD", "#FFFFFF", "#6750A4", "#1D1B20",
            "#141218", "#211F26", "#D0BCFF", "#E6E0E9"))
        add(materialYou("you_vibrant", "#FFF8F3", "#FFFFFF", "#B3261E", "#201A18",
            "#1A1110", "#251C1A", "#FFB4AB", "#EDE0DD"))
        add(materialYou("you_expressive", "#F7FFF6", "#FFFFFF", "#386A20", "#191D16",
            "#11140E", "#1B2018", "#B1D18A", "#E1E4DB"))
        add(materialYou("you_neutral", "#FAFAF7", "#FFFFFF", "#4A5960", "#1A1C1D",
            "#111314", "#1A1C1D", "#B7C7CE", "#E2E2DF"))

        // 5 — AMOLED Pure
        add(amoled("amoled_cyan", "#F2FBFD", "#FFFFFF", "#0E7C8C", "#132022",
            "#000000", "#0A0E0F", "#39D0E6", "#E8F6F9"))
        add(amoled("amoled_amber", "#FDF8EF", "#FFFFFF", "#A86A0B", "#221B10",
            "#000000", "#0D0A06", "#F0B44C", "#F8F1E4"))
        add(amoled("amoled_violet", "#F8F5FF", "#FFFFFF", "#6B4DD1", "#1B1730",
            "#000000", "#0C0A12", "#B49BFF", "#F0EDF9"))
        add(amoled("amoled_mono", "#F7F7F7", "#FFFFFF", "#2E2E2E", "#161616",
            "#000000", "#0B0B0B", "#D6D6D6", "#EDEDED"))
        add(amoled("amoled_ember", "#FFF6F1", "#FFFFFF", "#B34A18", "#201612",
            "#000000", "#0D0907", "#FF9A63", "#F9EDE6"))

        // 6 — Soft Clay
        add(clay("clay_peach", "#FFF6F1", "#FFFFFF", "#D9734A", "#2A1A13",
            "#17100C", "#231812", "#F0A883", "#FFF3EC"))
        add(clay("clay_mint", "#F3FBF7", "#FFFFFF", "#3F8F6E", "#14251D",
            "#0A1611", "#122019", "#84CDAA", "#EFFAF4"))
        add(clay("clay_lilac", "#F8F3FF", "#FFFFFF", "#7B5EA7", "#1E1728",
            "#110D18", "#1A1423", "#C2A8E8", "#F5EFFF"))
        add(clay("clay_sky", "#F1F8FF", "#FFFFFF", "#3F7FA8", "#122231",
            "#091218", "#0F1C26", "#8FC4E3", "#EFF7FE"))

        // 7 — Pharaonic
        add(pharaonic("pharaonic_gold_lapis", "#FBF5E6", "#FFFDF6", "#9A7720", "#201A0C",
            "#0B1024", "#131A33", "#E3C468", "#F6EFD9"))
        add(pharaonic("pharaonic_turquoise_sand", "#FAF6EC", "#FFFDF5", "#1F8C86", "#1E1A12",
            "#0B1417", "#12202A", "#6FD3CC", "#F3EEE3"))
        add(pharaonic("pharaonic_obsidian_gold", "#F7F3E8", "#FFFCF2", "#B08A2E", "#1B1710",
            "#07070A", "#101015", "#E9CB7A", "#F2EDE1"))
        add(pharaonic("pharaonic_lapis_night", "#F2F4FB", "#FFFFFF", "#274C9B", "#141A2B",
            "#080B16", "#111726", "#7EA3EC", "#EFF2FA"))

        // 8 — Islamic Geometry
        add(geometry("geometry_emerald_arabesque", "#F2FAF6", "#FFFFFF", "#1C6B57", "#122019",
            "#08130F", "#0F1E18", "#69C9A9", "#EDF8F2"))
        add(geometry("geometry_indigo_muarnas", "#F5F6FD", "#FFFFFF", "#3B4E9B", "#171A2A",
            "#090B15", "#121524", "#96A5F2", "#F0F2FB"))
        add(geometry("geometry_ivory_gold", "#FCF8EE", "#FFFFFF", "#8E6F2A", "#1F1A10",
            "#100D08", "#181309", "#E0C078", "#F8F2E3"))
        add(geometry("geometry_sapphire_tiles", "#F1F5FB", "#FFFFFF", "#275C8F", "#131B24",
            "#070C12", "#0F1620", "#79B6EA", "#EEF4FB"))

        // 9 — Nile & Desert
        add(nile("nile_blue", "#F0F7FC", "#FFFFFF", "#1D6E93", "#10202B",
            "#07131A", "#0E1E27", "#69C4E4", "#EDF6FC"))
        add(nile("nile_desert_gold", "#FCF6EA", "#FFFFFF", "#A8762A", "#251D10",
            "#130F08", "#1E170D", "#E6BC77", "#FBF4E4"))
        add(nile("nile_oasis_green", "#F2FAF2", "#FFFFFF", "#2C7A45", "#132018",
            "#08140D", "#101E15", "#7FD197", "#EFFAF1"))
        add(nile("nile_sunset_dunes", "#FFF6F0", "#FFFFFF", "#C46235", "#291810",
            "#150C08", "#1E120C", "#F0A373", "#FFF2E9"))

        // 10 — Cairo Night
        add(cairo("cairo_night", "#F4F2F8", "#FFFFFF", "#4B3F72", "#191624",
            "#0A0810", "#14111D", "#A99CD6", "#F0EEF6"))
        add(cairo("cairo_khan_amber", "#FBF4E8", "#FFFFFF", "#9C6A1E", "#231A0F",
            "#110C07", "#1C150C", "#E8BE71", "#F9F2E4"))
        add(cairo("cairo_lantern_evening", "#FDF3EE", "#FFFFFF", "#B4552F", "#26160F",
            "#130906", "#1E110B", "#F0A176", "#FBEFE8"))
        add(cairo("cairo_rooftop_dusk", "#F6F3FA", "#FFFFFF", "#6A4E8C", "#1C1526",
            "#0D0A13", "#171020", "#BFA3DA", "#F4EFF9"))

        // 11 — Swiss Grid
        add(swiss("swiss_red", "#FAFAFA", "#FFFFFF", "#D3271C", "#141414",
            "#0A0A0A", "#121212", "#FF6B5E", "#F5F5F5"))
        add(swiss("swiss_blue", "#F7F9FB", "#FFFFFF", "#1A53C0", "#101619",
            "#070B0D", "#0E1417", "#6E9BFF", "#F2F5F8"))
        add(swiss("swiss_mono", "#F5F5F5", "#FFFFFF", "#191919", "#131313",
            "#0A0A0A", "#111111", "#BDBDBD", "#F0F0F0"))

        // 12 — Mono Console
        add(console("console_graphite", "#F4F5F4", "#FFFFFF", "#3D4A3D", "#131714",
            "#0A0C0A", "#121613", "#8FA88F", "#EFF2EF"))
        add(console("console_amber", "#FBF7EE", "#FFFFFF", "#8A5A00", "#1D180D",
            "#0E0B06", "#181309", "#E2B558", "#F7F1E2"))
        add(console("console_green", "#F2F8F2", "#FFFFFF", "#1F6B3A", "#101A13",
            "#080D09", "#0F1712", "#6FC98B", "#EDF7EF"))

        // 13 — Organic Forest
        add(forest("forest_deep", "#F4F7F1", "#FFFFFF", "#2F5A3A", "#121A13",
            "#080D09", "#0F1610", "#88B98D", "#EFF5EE"))
        add(forest("forest_sage", "#F6F8F3", "#FFFFFF", "#5C7554", "#171C15",
            "#0C0F0B", "#141813", "#A8BFA2", "#F1F5EF"))
        add(forest("forest_moss", "#F4F8EF", "#FFFFFF", "#4C6B25", "#151A0E",
            "#0B0E07", "#12170C", "#A5C377", "#EFF5E7"))
        add(forest("forest_coffee", "#F9F4EE", "#FFFFFF", "#6B4A31", "#1F1611",
            "#110C08", "#1A1310", "#C69B7B", "#F7F0E9"))
        add(forest("forest_olive", "#F8F8F0", "#FFFFFF", "#5F6B34", "#191C11",
            "#0D0F08", "#15180D", "#B4C084", "#F4F5E9"))

        // 14 — Neon Pop Soft
        add(neon("neon_sunset_pop", "#FFF6F3", "#FFFFFF", "#E0553C", "#221410",
            "#120A08", "#1B100D", "#FF9576", "#FFF2ED"))
        add(neon("neon_lilac_pulse", "#F9F4FF", "#FFFFFF", "#7B4BE0", "#1C1428",
            "#100A17", "#181022", "#B79CFF", "#F6F0FF"))
        add(neon("neon_lime_fizz", "#F8FFF0", "#FFFFFF", "#4E8B12", "#17200C",
            "#0C1206", "#131C09", "#B4E36A", "#F4FBEA"))
        add(neon("neon_coral_wave", "#FFF4F6", "#FFFFFF", "#D2385F", "#221117",
            "#12080C", "#1B0F13", "#FF87A2", "#FFF1F4"))

        // 15 — Royal Classic
        add(royal("royal_navy", "#F5F6FA", "#FFFFFF", "#1E2F5C", "#131826",
            "#080B14", "#101520", "#8296C9", "#F0F2F8"))
        add(royal("royal_burgundy", "#FBF4F4", "#FFFFFF", "#6E1F32", "#1F1114",
            "#100809", "#1A0E11", "#C98093", "#F8EFF0"))
        add(royal("royal_ruby", "#FCF3F4", "#FFFFFF", "#8C1730", "#221014",
            "#120709", "#1C0D11", "#E07388", "#FAEEF0"))
        add(royal("royal_emerald", "#F3F8F5", "#FFFFFF", "#14584A", "#0F1A17",
            "#070E0C", "#0E1714", "#6CB9A5", "#EEF6F3"))

        // 16 — Pastel Minimal
        add(pastel("pastel_lavender", "#F8F5FF", "#FFFFFF", "#6C5CA8", "#1C1826",
            "#110E18", "#181420", "#B3A6E0", "#F4F1FC"))
        add(pastel("pastel_rose_quartz", "#FFF6F8", "#FFFFFF", "#B0557A", "#24161C",
            "#150C10", "#1E1318", "#EDA3C0", "#FDF1F5"))
        add(pastel("pastel_mint_fresh", "#F2FBF6", "#FFFFFF", "#2F8A6A", "#10211A",
            "#081410", "#0F1C17", "#8AD3B8", "#EFFAF5"))
        add(pastel("pastel_arctic", "#F4F9FC", "#FFFFFF", "#3A7CA5", "#111C24",
            "#08121A", "#0E1820", "#93C6E2", "#EFF7FB"))
        add(pastel("pastel_butter", "#FEFBF1", "#FFFFFF", "#9A7A2E", "#201B10",
            "#120F08", "#1B170D", "#E4C87F", "#FBF6E7"))
    })

    /**
     * Deliberate per-variant progression.
     *
     * Siblings inside a family must differ on at least two axes, and on this axis they follow a
     * documented progression rather than a random one: AMOLED runs from austere to soft, Cairo Night
     * runs from weighty to playful, and so on. Theme-distinctness tests enforce the counts.
     */
    private fun applyVariantProgression(input: List<ThemeSpec>): List<ThemeSpec> {
        val counters = mutableMapOf<ThemeFamily, Int>()
        return input.map { theme ->
            val index = counters.getOrElse(theme.family) { 0 }
            counters[theme.family] = index + 1
            when (theme.family) {
                ThemeFamily.AURORA -> theme.copy(shape = listOf(
                    ShapeLanguage.ROUNDED_24, ShapeLanguage.ROUNDED_16, ShapeLanguage.PILL,
                    ShapeLanguage.SHARP_4, ShapeLanguage.ARCH,
                )[index % 5])
                ThemeFamily.FROST_GLASS -> theme.copy(shape = listOf(
                    ShapeLanguage.ROUNDED_24, ShapeLanguage.ROUNDED_16, ShapeLanguage.PILL, ShapeLanguage.ARCH,
                )[index % 4])
                ThemeFamily.PAPER_INK -> theme.copy(shape = listOf(
                    ShapeLanguage.EDITORIAL, ShapeLanguage.SHARP_4, ShapeLanguage.ROUNDED_16, ShapeLanguage.ARCH,
                )[index % 4])
                ThemeFamily.MATERIAL_YOU -> theme.copy(shape = listOf(
                    ShapeLanguage.PILL, ShapeLanguage.ROUNDED_24, ShapeLanguage.ROUNDED_16, ShapeLanguage.SQUARE_2,
                )[index % 4])
                ThemeFamily.AMOLED_PURE -> theme.copy(shape = listOf(
                    ShapeLanguage.SQUARE_2, ShapeLanguage.SHARP_4, ShapeLanguage.ROUNDED_16,
                    ShapeLanguage.ROUNDED_24, ShapeLanguage.PILL,
                )[index % 5])
                ThemeFamily.SOFT_CLAY -> theme.copy(background = listOf(
                    BackgroundStyle.WATERCOLOR, BackgroundStyle.GRADIENT_MESH,
                    BackgroundStyle.PAPER_GRAIN, BackgroundStyle.NONE,
                )[index % 4])
                ThemeFamily.PHARAONIC -> theme.copy(background = listOf(
                    BackgroundStyle.GEOMETRIC_PATTERN, BackgroundStyle.WATERCOLOR,
                    BackgroundStyle.NONE, BackgroundStyle.PAPER_GRAIN,
                )[index % 4])
                ThemeFamily.ISLAMIC_GEOMETRY -> theme.copy(shape = listOf(
                    ShapeLanguage.ARCH, ShapeLanguage.ROUNDED_16,
                    ShapeLanguage.ROUNDED_24, ShapeLanguage.PILL,
                )[index % 4])
                ThemeFamily.NILE_DESERT -> theme.copy(background = listOf(
                    BackgroundStyle.WATERCOLOR, BackgroundStyle.GRADIENT_MESH,
                    BackgroundStyle.PAPER_GRAIN, BackgroundStyle.PHOTO_TINT,
                )[index % 4])
                ThemeFamily.CAIRO_NIGHT -> theme.copy(motion = listOf(
                    MotionPersonality.WEIGHTY, MotionPersonality.CALM,
                    MotionPersonality.CRISP, MotionPersonality.PLAYFUL,
                )[index % 4])
                ThemeFamily.SWISS_GRID -> theme.copy(typography = listOf(
                    TypographyStyle.GROTESK, TypographyStyle.MONO, TypographyStyle.HUMANIST_SANS,
                )[index % 3])
                ThemeFamily.MONO_CONSOLE -> theme.copy(iconStyle = listOf(
                    IconStyle.OUTLINED_1_5, IconStyle.OUTLINED_2, IconStyle.FILLED_SHARP,
                )[index % 3])
                ThemeFamily.ORGANIC_FOREST -> theme.copy(background = listOf(
                    BackgroundStyle.WATERCOLOR, BackgroundStyle.PAPER_GRAIN, BackgroundStyle.NONE,
                    BackgroundStyle.GRADIENT_MESH, BackgroundStyle.PHOTO_TINT,
                )[index % 5])
                ThemeFamily.NEON_POP_SOFT -> theme.copy(motion = listOf(
                    MotionPersonality.PLAYFUL, MotionPersonality.CRISP,
                    MotionPersonality.WEIGHTY, MotionPersonality.CALM,
                )[index % 4])
                ThemeFamily.ROYAL_CLASSIC -> theme.copy(shape = listOf(
                    ShapeLanguage.EDITORIAL, ShapeLanguage.ARCH,
                    ShapeLanguage.ROUNDED_16, ShapeLanguage.SHARP_4,
                )[index % 4])
                ThemeFamily.PASTEL_MINIMAL -> theme.copy(shape = listOf(
                    ShapeLanguage.ROUNDED_16, ShapeLanguage.PILL, ShapeLanguage.ROUNDED_24,
                    ShapeLanguage.SQUARE_2, ShapeLanguage.ARCH,
                )[index % 5])
            }
        }
    }

    public val byId: Map<String, ThemeSpec> = themes.associateBy { it.id }

    public fun familyThemes(family: ThemeFamily): List<ThemeSpec> = themes.filter { it.family == family }

    public val defaultTheme: ThemeSpec = themes.first { it.isDefault }

    // ---- builders -------------------------------------------------------------------------

    private fun build(
        id: String,
        family: ThemeFamily,
        palette: Palette,
        style: FamilyStyle,
        shape: ShapeLanguage = style.shape,
        background: BackgroundStyle = style.background,
        dynamic: Boolean = false,
        isDefault: Boolean = false,
    ): ThemeSpec = ThemeSpec(
        id = id,
        family = family,
        nameKey = "theme.$id.name",
        light = derive(
            background = palette.lightBg,
            surface = palette.lightSurface,
            accent = palette.lightAccent,
            textPrimary = palette.lightText,
            gradient = palette.gradient,
        ),
        dark = derive(
            background = palette.darkBg,
            surface = palette.darkSurface,
            accent = palette.darkAccent,
            textPrimary = palette.darkText,
            gradient = palette.darkGradient,
        ),
        material = style.material,
        shape = shape,
        typography = style.typography,
        iconStyle = style.icon,
        motion = style.motion,
        background = background,
        density = style.density,
        haptic = style.haptic,
        dynamicColor = dynamic,
        isDefault = isDefault,
    )

    private fun aurora(
        id: String,
        lightBg: String,
        lightSurface: String,
        lightAccent: String,
        lightText: String,
        darkBg: String,
        darkSurface: String,
        darkAccent: String,
        darkText: String,
        gradient: List<String> = emptyList(),
        shape: ShapeLanguage = ShapeLanguage.ROUNDED_24,
        isDefault: Boolean = false,
    ): ThemeSpec = build(
        id, ThemeFamily.AURORA,
        Palette(lightBg, lightSurface, lightAccent, lightText, darkBg, darkSurface, darkAccent, darkText, gradient),
        familyStyle(ThemeFamily.AURORA), shape = shape, isDefault = isDefault,
    )

    private fun frost(
        id: String,
        lightBg: String,
        lightSurface: String,
        lightAccent: String,
        lightText: String,
        darkBg: String,
        darkSurface: String,
        darkAccent: String,
        darkText: String,
        shape: ShapeLanguage,
    ): ThemeSpec = build(
        id, ThemeFamily.FROST_GLASS,
        Palette(lightBg, lightSurface, lightAccent, lightText, darkBg, darkSurface, darkAccent, darkText),
        familyStyle(ThemeFamily.FROST_GLASS), shape = shape,
    )

    private fun paper(
        id: String,
        lightBg: String,
        lightSurface: String,
        lightAccent: String,
        lightText: String,
        darkBg: String,
        darkSurface: String,
        darkAccent: String,
        darkText: String,
        shape: ShapeLanguage,
    ): ThemeSpec = build(
        id, ThemeFamily.PAPER_INK,
        Palette(lightBg, lightSurface, lightAccent, lightText, darkBg, darkSurface, darkAccent, darkText),
        familyStyle(ThemeFamily.PAPER_INK), shape = shape,
    )

    private fun materialYou(
        id: String,
        lightBg: String,
        lightSurface: String,
        lightAccent: String,
        lightText: String,
        darkBg: String,
        darkSurface: String,
        darkAccent: String,
        darkText: String,
    ): ThemeSpec = build(
        id,
        ThemeFamily.MATERIAL_YOU,
        Palette(lightBg, lightSurface, lightAccent, lightText, darkBg, darkSurface, darkAccent, darkText),
        familyStyle(ThemeFamily.MATERIAL_YOU), dynamic = true,
    )

    private fun amoled(
        id: String,
        lightBg: String,
        lightSurface: String,
        lightAccent: String,
        lightText: String,
        darkBg: String,
        darkSurface: String,
        darkAccent: String,
        darkText: String,
    ): ThemeSpec = build(
        id, ThemeFamily.AMOLED_PURE,
        Palette(lightBg, lightSurface, lightAccent, lightText, darkBg, darkSurface, darkAccent, darkText),
        familyStyle(ThemeFamily.AMOLED_PURE),
    )

    private fun clay(
        id: String,
        lightBg: String,
        lightSurface: String,
        lightAccent: String,
        lightText: String,
        darkBg: String,
        darkSurface: String,
        darkAccent: String,
        darkText: String,
    ): ThemeSpec = build(
        id, ThemeFamily.SOFT_CLAY,
        Palette(lightBg, lightSurface, lightAccent, lightText, darkBg, darkSurface, darkAccent, darkText),
        familyStyle(ThemeFamily.SOFT_CLAY),
    )

    private fun pharaonic(
        id: String,
        lightBg: String,
        lightSurface: String,
        lightAccent: String,
        lightText: String,
        darkBg: String,
        darkSurface: String,
        darkAccent: String,
        darkText: String,
    ): ThemeSpec = build(
        id, ThemeFamily.PHARAONIC,
        Palette(lightBg, lightSurface, lightAccent, lightText, darkBg, darkSurface, darkAccent, darkText),
        familyStyle(ThemeFamily.PHARAONIC),
    )

    private fun geometry(
        id: String,
        lightBg: String,
        lightSurface: String,
        lightAccent: String,
        lightText: String,
        darkBg: String,
        darkSurface: String,
        darkAccent: String,
        darkText: String,
    ): ThemeSpec = build(
        id, ThemeFamily.ISLAMIC_GEOMETRY,
        Palette(lightBg, lightSurface, lightAccent, lightText, darkBg, darkSurface, darkAccent, darkText),
        familyStyle(ThemeFamily.ISLAMIC_GEOMETRY),
    )

    private fun nile(
        id: String,
        lightBg: String,
        lightSurface: String,
        lightAccent: String,
        lightText: String,
        darkBg: String,
        darkSurface: String,
        darkAccent: String,
        darkText: String,
    ): ThemeSpec = build(
        id, ThemeFamily.NILE_DESERT,
        Palette(lightBg, lightSurface, lightAccent, lightText, darkBg, darkSurface, darkAccent, darkText),
        familyStyle(ThemeFamily.NILE_DESERT),
    )

    private fun cairo(
        id: String,
        lightBg: String,
        lightSurface: String,
        lightAccent: String,
        lightText: String,
        darkBg: String,
        darkSurface: String,
        darkAccent: String,
        darkText: String,
    ): ThemeSpec = build(
        id, ThemeFamily.CAIRO_NIGHT,
        Palette(lightBg, lightSurface, lightAccent, lightText, darkBg, darkSurface, darkAccent, darkText),
        familyStyle(ThemeFamily.CAIRO_NIGHT),
    )

    private fun swiss(
        id: String,
        lightBg: String,
        lightSurface: String,
        lightAccent: String,
        lightText: String,
        darkBg: String,
        darkSurface: String,
        darkAccent: String,
        darkText: String,
    ): ThemeSpec = build(
        id, ThemeFamily.SWISS_GRID,
        Palette(lightBg, lightSurface, lightAccent, lightText, darkBg, darkSurface, darkAccent, darkText),
        familyStyle(ThemeFamily.SWISS_GRID),
    )

    private fun console(
        id: String,
        lightBg: String,
        lightSurface: String,
        lightAccent: String,
        lightText: String,
        darkBg: String,
        darkSurface: String,
        darkAccent: String,
        darkText: String,
    ): ThemeSpec = build(
        id, ThemeFamily.MONO_CONSOLE,
        Palette(lightBg, lightSurface, lightAccent, lightText, darkBg, darkSurface, darkAccent, darkText),
        familyStyle(ThemeFamily.MONO_CONSOLE),
    )

    private fun forest(
        id: String,
        lightBg: String,
        lightSurface: String,
        lightAccent: String,
        lightText: String,
        darkBg: String,
        darkSurface: String,
        darkAccent: String,
        darkText: String,
    ): ThemeSpec = build(
        id, ThemeFamily.ORGANIC_FOREST,
        Palette(lightBg, lightSurface, lightAccent, lightText, darkBg, darkSurface, darkAccent, darkText),
        familyStyle(ThemeFamily.ORGANIC_FOREST),
    )

    private fun neon(
        id: String,
        lightBg: String,
        lightSurface: String,
        lightAccent: String,
        lightText: String,
        darkBg: String,
        darkSurface: String,
        darkAccent: String,
        darkText: String,
    ): ThemeSpec = build(
        id, ThemeFamily.NEON_POP_SOFT,
        Palette(lightBg, lightSurface, lightAccent, lightText, darkBg, darkSurface, darkAccent, darkText),
        familyStyle(ThemeFamily.NEON_POP_SOFT),
    )

    private fun royal(
        id: String,
        lightBg: String,
        lightSurface: String,
        lightAccent: String,
        lightText: String,
        darkBg: String,
        darkSurface: String,
        darkAccent: String,
        darkText: String,
    ): ThemeSpec = build(
        id, ThemeFamily.ROYAL_CLASSIC,
        Palette(lightBg, lightSurface, lightAccent, lightText, darkBg, darkSurface, darkAccent, darkText),
        familyStyle(ThemeFamily.ROYAL_CLASSIC),
    )

    private fun pastel(
        id: String,
        lightBg: String,
        lightSurface: String,
        lightAccent: String,
        lightText: String,
        darkBg: String,
        darkSurface: String,
        darkAccent: String,
        darkText: String,
    ): ThemeSpec = build(
        id, ThemeFamily.PASTEL_MINIMAL,
        Palette(lightBg, lightSurface, lightAccent, lightText, darkBg, darkSurface, darkAccent, darkText),
        familyStyle(ThemeFamily.PASTEL_MINIMAL),
    )
}
