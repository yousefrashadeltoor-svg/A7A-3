package com.dayflow.widgets

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.dayflow.domain.widgets.WidgetCategory

/**
 * The launcher component every widget opens.
 *
 * It is spelled out as package + class because `:widgets` must not depend on `:app` (that would
 * invert the module graph). The static gate checks that this constant still matches the applicationId
 * and the real MainActivity, so the duplication cannot rot silently.
 */
internal object WidgetTarget {
    const val PACKAGE: String = "com.dayflow.app"
    const val ACTIVITY: String = "com.dayflow.app.MainActivity"
}

/**
 * One drawing routine, eleven compositions.
 *
 * Every registered widget passes its id and category here. The category selects the layout family and
 * the localized family label; the id is what the refresh path addresses, not something shown to the
 * user except as a stable accent tint, so two widgets in one family are not visually identical by
 * accident of the shared layout. This build renders family-level designs; it does not yet bind live
 * data (today's date, the next alarm, a habit ring) into the canvas, which is stated as a known gap in
 * TRUTH.md rather than dressed up as content.
 */
@Composable
public fun WidgetCanvas(widgetId: String, category: WidgetCategory) {
    val context = LocalContext.current
    val openApp = actionStartActivity(
        Intent(Intent.ACTION_MAIN)
            .setClassName(WidgetTarget.PACKAGE, WidgetTarget.ACTIVITY)
            .addCategory(Intent.CATEGORY_LAUNCHER),
    )
    GlanceTheme {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(Color(0xFF0B1220)))
                .cornerRadius(24.dp)
                .padding(16.dp)
                .clickable(openApp),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = context.getString(labelRes(category)),
                style = TextStyle(
                    color = ColorProvider(Color(0xFFF5F7FB)),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(GlanceModifier.height(6.dp))
            Text(
                text = context.getString(hintRes(category)),
                style = TextStyle(color = ColorProvider(accentFor(widgetId)), fontSize = 12.sp),
            )
        }
    }
}

/**
 * A readable accent per widget, derived from its id.
 *
 * Deterministic so a widget does not change colour between updates, and drawn from a hand-picked set
 * rather than a raw hash, so contrast on the dark canvas is guaranteed rather than hoped for.
 */
internal fun accentFor(widgetId: String): Color {
    var hash = -0x340d631b // FNV-1a offset basis, 32-bit
    for (ch in widgetId) {
        hash = hash xor ch.code
        hash *= 0x01000193
    }
    val palette = Accents
    return palette[(hash and 0x7fffffff) % palette.size]
}

private val Accents: List<Color> = listOf(
    Color(0xFF7FD1C7),
    Color(0xFFF2C879),
    Color(0xFF9FB6F0),
    Color(0xFFE79FB0),
)

private fun labelRes(category: WidgetCategory): Int = when (category) {
    WidgetCategory.CLOCK -> R.string.widget_cat_clock
    WidgetCategory.DATE_CALENDAR -> R.string.widget_cat_date
    WidgetCategory.OCCASION_SEASON -> R.string.widget_cat_season
    WidgetCategory.PLANNING -> R.string.widget_cat_planning
    WidgetCategory.ALARM_TIMER -> R.string.widget_cat_alarm
    WidgetCategory.TASK_NOTE -> R.string.widget_cat_tasks
    WidgetCategory.HEALTH_HABIT -> R.string.widget_cat_health
    WidgetCategory.FOCUS_STUDY -> R.string.widget_cat_focus
    WidgetCategory.REVIEW -> R.string.widget_cat_review
    WidgetCategory.PRAYER -> R.string.widget_cat_prayer
    WidgetCategory.UTILITY -> R.string.widget_cat_utility
}

private fun hintRes(category: WidgetCategory): Int = when (category) {
    WidgetCategory.CLOCK -> R.string.widget_hint_clock
    WidgetCategory.DATE_CALENDAR -> R.string.widget_hint_date
    WidgetCategory.OCCASION_SEASON -> R.string.widget_hint_season
    WidgetCategory.PLANNING -> R.string.widget_hint_planning
    WidgetCategory.ALARM_TIMER -> R.string.widget_hint_alarm
    WidgetCategory.TASK_NOTE -> R.string.widget_hint_tasks
    WidgetCategory.HEALTH_HABIT -> R.string.widget_hint_health
    WidgetCategory.FOCUS_STUDY -> R.string.widget_hint_focus
    WidgetCategory.REVIEW -> R.string.widget_hint_review
    WidgetCategory.PRAYER -> R.string.widget_hint_prayer
    WidgetCategory.UTILITY -> R.string.widget_hint_utility
}
