package com.dayflow.domain.themes

import com.dayflow.domain.themes.ColorToken.Companion.parse

/** The sixteen stylistic families. Themes may share a palette idea; they may not share a style. */
public enum class ThemeFamily {
    AURORA,
    FROST_GLASS,
    PAPER_INK,
    MATERIAL_YOU,
    AMOLED_PURE,
    SOFT_CLAY,
    PHARAONIC,
    ISLAMIC_GEOMETRY,
    NILE_DESERT,
    CAIRO_NIGHT,
    SWISS_GRID,
    MONO_CONSOLE,
    ORGANIC_FOREST,
    NEON_POP_SOFT,
    ROYAL_CLASSIC,
    PASTEL_MINIMAL,
}

/** The seven axes a theme is specified on. Two themes in different families must differ on ≥4. */
public enum class ThemeAxis {
    PALETTE,
    MATERIAL,
    SHAPE,
    TYPOGRAPHY,
    ICONOGRAPHY,
    MOTION,
    BACKGROUND,
}

public enum class MaterialStyle {
    GLASS,
    FROSTED,
    PAPER,
    MATTE_SOLID,
    SOFT_CLAY,
    AMOLED_FLAT,
    TEXTURED,
}

public enum class ShapeLanguage {
    ROUNDED_16,
    ROUNDED_24,
    PILL,
    SQUARE_2,
    SHARP_4,
    ORGANIC,
    EDITORIAL,
    ARCH,
}

public enum class TypographyStyle {
    HUMANIST_SANS,
    GEOMETRIC_SANS,
    EDITORIAL_SERIF,
    MONO,
    NASKH_PAIRING,
    DISPLAY_SERIF,
    GROTESK,
}

public enum class IconStyle {
    OUTLINED_1_5,
    OUTLINED_2,
    FILLED_ROUNDED,
    FILLED_SHARP,
    DUOTONE,
}

public enum class MotionPersonality {
    CALM,
    CRISP,
    PLAYFUL,
    WEIGHTY,
}

public enum class BackgroundStyle {
    GRADIENT_MESH,
    PAPER_GRAIN,
    GEOMETRIC_PATTERN,
    WATERCOLOR,
    NONE,
    PHOTO_TINT,
    SCANLINES,
}

public enum class DensityStyle {
    COMFORTABLE,
    COMPACT,
    DENSE,
}

public enum class HapticProfile {
    NONE,
    SOFT,
    FIRM,
    CRISP,
    MECHANICAL,
}

/** One colour set for one variant (light or dark). */
public data class ThemeColors(
    public val background: ColorToken,
    public val surface: ColorToken,
    public val surfaceElevated: ColorToken,
    public val accent: ColorToken,
    public val textPrimary: ColorToken,
    public val textSecondary: ColorToken,
    public val border: ColorToken,
    public val success: ColorToken,
    public val warning: ColorToken,
    public val error: ColorToken,
    public val gradient: List<ColorToken>,
    public val onAccent: ColorToken,
) {
    public companion object {
        /**
         * Derives the secondary roles from four authored colours.
         *
         * Authors specify background, surface, accent and primary text; the rest are derived with
         * published rules and then audited for WCAG AA contrast in `ThemeContrastAudit`. Deriving
         * keeps 64 themes coherent without letting any single role drift out of the system.
         */
        public fun derive(
            background: String,
            surface: String,
            accent: String,
            textPrimary: String,
            gradient: List<String> = emptyList(),
            success: String = "#2E7D5B",
            warning: String = "#B26A00",
            error: String = "#B3261E",
        ): ThemeColors {
            val bg = parse(background)
            val surf = parse(surface)
            val text = parse(textPrimary)

            /**
             * Nudges a derived colour toward the readable end of the scheme until it clears
             * [target] against [against]. Authored hues keep their identity; only the lightness
             * moves, and only as far as the threshold requires.
             */
            fun readable(candidate: ColorToken, against: ColorToken, target: Double): ColorToken {
                var current = candidate
                var steps = 0
                while (current.contrastRatio(against) < target && steps < 24) {
                    current = current.blend(onColorFor(against), 0.06f)
                    steps++
                }
                return current
            }

            // Accent is corrected before onAccent so the label colour is derived from the final hue.
            val acc = readable(parse(accent), bg, 3.1)
            return ThemeColors(
                background = bg,
                surface = surf,
                surfaceElevated = surf.blend(bg, 0.35f),
                accent = acc,
                textPrimary = text,
                textSecondary = readable(text.blend(bg, 0.42f), bg, 4.6),
                border = text.withAlpha(0x22),
                success = readable(parse(success), surf, 3.2),
                warning = readable(parse(warning), surf, 3.2),
                error = readable(parse(error), bg, 3.2),
                gradient = gradient.map(::parse),
                onAccent = onColorFor(acc),
            )
        }
    }
}

/**
 * A theme as a full specification across seven axes, not a colour swap.
 *
 * `nameKey` and `descriptionKey` resolve in the string catalogue, so both locales are authored, not
 * translated at runtime.
 */
public data class ThemeSpec(
    public val id: String,
    public val family: ThemeFamily,
    public val nameKey: String,
    public val light: ThemeColors,
    public val dark: ThemeColors,
    public val material: MaterialStyle,
    public val shape: ShapeLanguage,
    public val typography: TypographyStyle,
    public val iconStyle: IconStyle,
    public val motion: MotionPersonality,
    public val background: BackgroundStyle,
    public val density: DensityStyle = DensityStyle.COMFORTABLE,
    public val haptic: HapticProfile = HapticProfile.SOFT,
    public val dynamicColor: Boolean = false,
    public val isDefault: Boolean = false,
) {
    init {
        require(id.matches(Regex("[a-z0-9_]+"))) { "Theme id must be snake_case, got '$id'" }
        require(!dynamicColor || family == ThemeFamily.MATERIAL_YOU) {
            "Dynamic colour is only meaningful for Material You themes"
        }
    }

    /** The style axes that differ between two themes, ignoring palette families and names. */
    public fun differingAxes(other: ThemeSpec): Set<ThemeAxis> = buildSet {
        if (light != other.light || dark != other.dark) add(ThemeAxis.PALETTE)
        if (material != other.material) add(ThemeAxis.MATERIAL)
        if (shape != other.shape) add(ThemeAxis.SHAPE)
        if (typography != other.typography) add(ThemeAxis.TYPOGRAPHY)
        if (iconStyle != other.iconStyle) add(ThemeAxis.ICONOGRAPHY)
        if (motion != other.motion) add(ThemeAxis.MOTION)
        if (background != other.background) add(ThemeAxis.BACKGROUND)
    }
}
