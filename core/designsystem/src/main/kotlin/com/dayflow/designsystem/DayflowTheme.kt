package com.dayflow.designsystem

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dayflow.domain.themes.ColorToken
import com.dayflow.domain.themes.ShapeLanguage
import com.dayflow.domain.themes.ThemeCatalogData
import com.dayflow.domain.themes.ThemeSpec
import com.dayflow.domain.themes.TypographyStyle
import com.dayflow.i18n.DayflowLocale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/** Values the theme exposes beyond Material's colour scheme. */
public data class DayflowTokens(
    public val spec: ThemeSpec,
    public val locale: DayflowLocale,
    public val motionDurationMillis: Int,
    public val surfaceElevationDp: Int,
    public val grainEnabled: Boolean,
)

public val LocalDayflowTokens: androidx.compose.runtime.ProvidableCompositionLocal<DayflowTokens> =
    staticCompositionLocalOf {
        DayflowTokens(ThemeCatalogData.themes.first(), DayflowLocale.Default, 200, 1, false)
    }

/**
 * Maps a [ThemeSpec] onto Material 3.
 *
 * The theme catalogue is the product's design system; Material 3 is the substrate. Every role is
 * mapped explicitly, including the ones Material would otherwise derive, because a theme is a
 * specification of all seven axes and not a hint Material may interpret.
 *
 * Arabic does not get a "translated" typography scale: Arabic is set larger with more line height,
 * which is what makes the two locales look designed rather than localised.
 */
@Composable
public fun DayflowTheme(
    locale: DayflowLocale = DayflowLocale.Default,
    themeId: String? = null,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val spec = ThemeCatalogData.themes.firstOrNull { it.id == themeId } ?: ThemeCatalogData.defaultTheme
    val context = LocalContext.current
    val colors: ColorScheme = when {
        spec.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> spec.dark.toColorScheme()
        else -> spec.light.toColorScheme()
    }
    val typography = spec.typography.toTypography(locale, spec.typographyScale())
    val shapes = spec.shape.toShapes()

    CompositionLocalProvider(
        LocalDayflowTokens provides DayflowTokens(
            spec = spec,
            locale = locale,
            motionDurationMillis = spec.motion.durationMillisFor(),
            surfaceElevationDp = spec.density.elevationDpFor(),
            grainEnabled = spec.background == com.dayflow.domain.themes.BackgroundStyle.PAPER_GRAIN,
        ),
        LocalLayoutDirection provides if (locale.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}

private fun ColorToken.toComposeColor(): Color = Color(argb)

private fun com.dayflow.domain.themes.ThemeColors.toColorScheme(): ColorScheme = lightColorScheme(
    primary = accent.toComposeColor(),
    onPrimary = onAccent.toComposeColor(),
    primaryContainer = accent.blend(background, 0.75f).toComposeColor(),
    onPrimaryContainer = textPrimary.toComposeColor(),
    secondary = gradient.getOrElse(1) { accent }.toComposeColor(),
    onSecondary = onAccent.toComposeColor(),
    background = background.toComposeColor(),
    onBackground = textPrimary.toComposeColor(),
    surface = surface.toComposeColor(),
    onSurface = textPrimary.toComposeColor(),
    surfaceVariant = surfaceElevated.toComposeColor(),
    onSurfaceVariant = textSecondary.toComposeColor(),
    outline = border.toComposeColor(),
    error = error.toComposeColor(),
    onError = Color.White,
    scrim = background.withAlpha(0xCC).toComposeColor(),
)

private fun ShapeLanguage.toShapes(): Shapes {
    val corner = when (this) {
        ShapeLanguage.ROUNDED_16 -> 16.dp
        ShapeLanguage.ROUNDED_24 -> 24.dp
        ShapeLanguage.PILL -> 28.dp
        ShapeLanguage.SQUARE_2 -> 2.dp
        ShapeLanguage.SHARP_4 -> 4.dp
        ShapeLanguage.ORGANIC -> 20.dp
        ShapeLanguage.EDITORIAL -> 8.dp
        ShapeLanguage.ARCH -> 28.dp
    }
    return Shapes(
        extraSmall = RoundedCornerShape(corner / 2),
        small = RoundedCornerShape(corner * 2 / 3),
        medium = RoundedCornerShape(corner),
        large = RoundedCornerShape(corner * 4 / 3),
        extraLarge = RoundedCornerShape(corner * 5 / 3),
    )
}

/** Arabic at 15sp has the apparent size of Latin at 13sp; the scale compensates rather than shrinks. */
private fun TypographyStyle.toTypography(locale: DayflowLocale, scale: Float): Typography {
    val family = when (this) {
        TypographyStyle.GROTESK, TypographyStyle.GEOMETRIC_SANS -> FontFamily.SansSerif
        TypographyStyle.HUMANIST_SANS, TypographyStyle.NASKH_PAIRING -> FontFamily.Serif
        TypographyStyle.DISPLAY_SERIF, TypographyStyle.EDITORIAL_SERIF -> FontFamily.Serif
        TypographyStyle.MONO -> FontFamily.Monospace
    }
    val lineHeight = if (locale == DayflowLocale.AR) 1.6f else 1.35f
    fun style(size: Int, weight: FontWeight = FontWeight.Normal): TextStyle = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = (size * scale).sp,
        lineHeight = (size * scale * lineHeight).sp,
        letterSpacing = if (locale == DayflowLocale.AR) 0.sp else 0.15.sp,
    )
    return Typography(
        displayLarge = style(52, FontWeight.Bold),
        displayMedium = style(42, FontWeight.Bold),
        displaySmall = style(34, FontWeight.SemiBold),
        headlineLarge = style(30, FontWeight.SemiBold),
        headlineMedium = style(26, FontWeight.SemiBold),
        headlineSmall = style(22, FontWeight.SemiBold),
        titleLarge = style(20, FontWeight.SemiBold),
        titleMedium = style(17, FontWeight.Medium),
        titleSmall = style(15, FontWeight.Medium),
        bodyLarge = style(16),
        bodyMedium = style(14),
        bodySmall = style(12),
        labelLarge = style(14, FontWeight.Medium),
        labelMedium = style(12, FontWeight.Medium),
        labelSmall = style(11, FontWeight.Medium),
    )
}

private fun ThemeSpec.typographyScale(): Float = when (typography) {
    TypographyStyle.DISPLAY_SERIF, TypographyStyle.EDITORIAL_SERIF -> 1.02f
    TypographyStyle.MONO -> 0.95f
    else -> 1f
}

private fun com.dayflow.domain.themes.MotionPersonality.durationMillisFor(): Int = when (this) {
    com.dayflow.domain.themes.MotionPersonality.CALM -> 320
    com.dayflow.domain.themes.MotionPersonality.CRISP -> 140
    com.dayflow.domain.themes.MotionPersonality.PLAYFUL -> 220
    com.dayflow.domain.themes.MotionPersonality.WEIGHTY -> 420
}

private fun com.dayflow.domain.themes.DensityStyle.elevationDpFor(): Int = when (this) {
    com.dayflow.domain.themes.DensityStyle.COMFORTABLE -> 2
    com.dayflow.domain.themes.DensityStyle.COMPACT -> 1
    com.dayflow.domain.themes.DensityStyle.DENSE -> 0
}
