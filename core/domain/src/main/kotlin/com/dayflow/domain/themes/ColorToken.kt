package com.dayflow.domain.themes

/**
 * A colour as 0xAARRGGBB, kept as a plain [Long] so the domain module stays free of Android types.
 *
 * Having the model here (not in the Compose module) is what lets the theme-distinctness gate, the
 * contrast audit and the build-time thumbnail pipeline run on a plain JVM.
 */
@JvmInline
public value class ColorToken(public val argb: Long) {

    public val alpha: Int get() = ((argb shr 24) and 0xFF).toInt()
    public val red: Int get() = ((argb shr 16) and 0xFF).toInt()
    public val green: Int get() = ((argb shr 8) and 0xFF).toInt()
    public val blue: Int get() = (argb and 0xFF).toInt()

    public fun withAlpha(alpha: Int): ColorToken {
        require(alpha in 0..255) { "Alpha must be 0..255, got $alpha" }
        return ColorToken((argb and 0x00FFFFFFL) or (alpha.toLong() shl 24))
    }

    /** Linear blend towards [other]; 0.0 keeps this colour, 1.0 returns [other]. */
    public fun blend(other: ColorToken, ratio: Float): ColorToken {
        require(ratio in 0f..1f) { "Blend ratio must be 0..1" }
        fun mix(a: Int, b: Int): Int = (a + (b - a) * ratio).toInt().coerceIn(0, 255)
        return ColorToken(
            (mix(alpha, other.alpha).toLong() shl 24) or
                (mix(red, other.red).toLong() shl 16) or
                (mix(green, other.green).toLong() shl 8) or
                mix(blue, other.blue).toLong(),
        )
    }

    /**
     * WCAG 2.1 relative luminance. Used by the contrast audit and by [onColorFor] so labels on an
     * accent surface always pick the legible of white and near-black instead of guessing.
     */
    public fun relativeLuminance(): Double {
        fun channel(value: Int): Double {
            val srgb = value / 255.0
            return if (srgb <= 0.03928) srgb / 12.92 else Math.pow((srgb + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(red) + 0.7152 * channel(green) + 0.0722 * channel(blue)
    }

    public fun contrastRatio(other: ColorToken): Double {
        val a = relativeLuminance()
        val b = other.relativeLuminance()
        val lighter = maxOf(a, b)
        val darker = minOf(a, b)
        return (lighter + 0.05) / (darker + 0.05)
    }

    public fun toHex(): String = "#%08X".format(argb)

    public companion object {
        public val White: ColorToken = ColorToken(0xFFFFFFFFL)
        public val Black: ColorToken = ColorToken(0xFF000000L)

        public fun rgb(red: Int, green: Int, blue: Int): ColorToken =
            ColorToken((0xFFL shl 24) or (red.toLong() shl 16) or (green.toLong() shl 8) or blue.toLong())

        public fun parse(hex: String): ColorToken {
            val cleaned = hex.removePrefix("#")
            require(cleaned.length == 6 || cleaned.length == 8) { "Colour must be #RRGGBB or #AARRGGBB, got '$hex'" }
            val value = cleaned.toLong(16)
            return ColorToken(if (cleaned.length == 6) (0xFFL shl 24) or value else value)
        }
    }
}

/** Which of white/near-black is legible on [background], per WCAG. */
public fun onColorFor(background: ColorToken): ColorToken =
    if (background.contrastRatio(ColorToken.White) >= background.contrastRatio(ColorToken.Black)) {
        ColorToken.White
    } else {
        ColorToken.Black
    }
