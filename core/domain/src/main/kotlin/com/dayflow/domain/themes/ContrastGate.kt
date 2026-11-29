package com.dayflow.domain.themes

/**
 * WCAG-based contrast gate for every theme, in both light and dark schemes.
 *
 * Thresholds follow WCAG 2.2: 4.5:1 for body text, 3.0:1 for large text and non-text indicators, and
 * a low 1.25:1 floor that only asserts that borders are visible at all. Roles are checked in the
 * pairs users actually read them in — text on background, text on surface, label on accent — rather
 * than against an abstract palette matrix.
 */
public object ContrastGate {

    public const val BodyText: Double = 4.5
    public const val LargeTextOrIndicator: Double = 3.0
    public const val VisibleEdge: Double = 1.25

    public data class Issue(
        public val themeId: String,
        public val scheme: String,
        public val pair: String,
        public val ratio: Double,
        public val required: Double,
    ) {
        override fun toString(): String =
            "$themeId/$scheme $pair = %.2f:1 (needs %.2f:1)".format(ratio, required)
    }

    public fun issues(theme: ThemeSpec): List<Issue> = listOf("light" to theme.light, "dark" to theme.dark)
        .flatMap { (scheme, colors) -> issuesFor(theme.id, scheme, colors) }

    private fun issuesFor(themeId: String, scheme: String, colors: ThemeColors): List<Issue> {
        val checks = listOf(
            Triple("textPrimary/background", colors.textPrimary to colors.background, BodyText),
            Triple("textPrimary/surface", colors.textPrimary to colors.surface, BodyText),
            Triple("textSecondary/background", colors.textSecondary to colors.background, BodyText),
            Triple("textSecondary/surface", colors.textSecondary to colors.surface, BodyText),
            Triple("onAccent/accent", colors.onAccent to colors.accent, BodyText),
            Triple("accent/background", colors.accent to colors.background, LargeTextOrIndicator),
            Triple("error/background", colors.error to colors.background, LargeTextOrIndicator),
            Triple("warning/surface", colors.warning to colors.surface, LargeTextOrIndicator),
            Triple("success/surface", colors.success to colors.surface, LargeTextOrIndicator),
            Triple("border/background", colors.border to colors.background, VisibleEdge),
        )
        return checks.mapNotNull { (pair, tokens, required) ->
            val ratio = tokens.first.contrastRatio(tokens.second)
            if (ratio + 1e-9 >= required) {
                null
            } else {
                Issue(themeId, scheme, pair, ratio, required)
            }
        }
    }

    public fun issues(themes: List<ThemeSpec>): List<Issue> = themes.flatMap(::issues)
}

/** Convenience alias used by tests and the build gate. */
public fun contrastIssues(theme: ThemeSpec): List<ContrastGate.Issue> = ContrastGate.issues(theme)
