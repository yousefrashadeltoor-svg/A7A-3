package com.dayflow.widgets

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.GlanceId
import androidx.glance.appwidget.provideContent
import com.dayflow.domain.widgets.WidgetCategory

/**
 * GENERATED FILE — do not edit.
 *
 * Source: core/domain/.../widgets/WidgetCatalog.kt
 * Generator: scripts/widgets/generate_widgets.py
 *
 * Each entry below is a registered provider with its own metadata, preview and picker label.
 * Rendering is shared per category by [WidgetCanvas]: the catalogue is a catalogue of widgets,
 * not of ninety-two copies of one drawing routine.
 */

public class ClockDigitalMinimalWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "clock_digital_minimal", category = WidgetCategory.CLOCK)
        }
    }
}

public class ClockDigitalMinimalWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockDigitalMinimalWidget()
}

public class ClockDigitalBoldWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "clock_digital_bold", category = WidgetCategory.CLOCK)
        }
    }
}

public class ClockDigitalBoldWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockDigitalBoldWidget()
}

public class ClockSplitFlapWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "clock_split_flap", category = WidgetCategory.CLOCK)
        }
    }
}

public class ClockSplitFlapWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockSplitFlapWidget()
}

public class ClockAnalogClassicWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "clock_analog_classic", category = WidgetCategory.CLOCK)
        }
    }
}

public class ClockAnalogClassicWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockAnalogClassicWidget()
}

public class ClockAnalogMinimalWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "clock_analog_minimal", category = WidgetCategory.CLOCK)
        }
    }
}

public class ClockAnalogMinimalWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockAnalogMinimalWidget()
}

public class ClockAnalogLuxuryWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "clock_analog_luxury", category = WidgetCategory.CLOCK)
        }
    }
}

public class ClockAnalogLuxuryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockAnalogLuxuryWidget()
}

public class ClockWordArEnWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "clock_word_ar_en", category = WidgetCategory.CLOCK)
        }
    }
}

public class ClockWordArEnWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockWordArEnWidget()
}

public class ClockDualHijriWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "clock_dual_hijri", category = WidgetCategory.CLOCK)
        }
    }
}

public class ClockDualHijriWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockDualHijriWidget()
}

public class ClockWorldFourWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "clock_world_four", category = WidgetCategory.CLOCK)
        }
    }
}

public class ClockWorldFourWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockWorldFourWidget()
}

public class ClockNextAlarmActivityWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "clock_next_alarm_activity", category = WidgetCategory.CLOCK)
        }
    }
}

public class ClockNextAlarmActivityWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockNextAlarmActivityWidget()
}

public class ClockAuroraGlassWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "clock_aurora_glass", category = WidgetCategory.CLOCK)
        }
    }
}

public class ClockAuroraGlassWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockAuroraGlassWidget()
}

public class ClockSeasonalWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "clock_seasonal", category = WidgetCategory.CLOCK)
        }
    }
}

public class ClockSeasonalWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockSeasonalWidget()
}

public class ClockSunriseArcWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "clock_sunrise_arc", category = WidgetCategory.CLOCK)
        }
    }
}

public class ClockSunriseArcWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockSunriseArcWidget()
}

public class CalendarMonthGridWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "calendar_month_grid", category = WidgetCategory.DATE_CALENDAR)
        }
    }
}

public class CalendarMonthGridWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarMonthGridWidget()
}

public class CalendarMonthCompactWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "calendar_month_compact", category = WidgetCategory.DATE_CALENDAR)
        }
    }
}

public class CalendarMonthCompactWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarMonthCompactWidget()
}

public class CalendarWeekStripWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "calendar_week_strip", category = WidgetCategory.DATE_CALENDAR)
        }
    }
}

public class CalendarWeekStripWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarWeekStripWidget()
}

public class CalendarWeekGridWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "calendar_week_grid", category = WidgetCategory.DATE_CALENDAR)
        }
    }
}

public class CalendarWeekGridWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarWeekGridWidget()
}

public class CalendarHijriCopticCardWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "calendar_hijri_coptic_card", category = WidgetCategory.DATE_CALENDAR)
        }
    }
}

public class CalendarHijriCopticCardWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarHijriCopticCardWidget()
}

public class CalendarTripleDateWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "calendar_triple_date", category = WidgetCategory.DATE_CALENDAR)
        }
    }
}

public class CalendarTripleDateWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarTripleDateWidget()
}

public class CalendarYearProgressWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "calendar_year_progress", category = WidgetCategory.DATE_CALENDAR)
        }
    }
}

public class CalendarYearProgressWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarYearProgressWidget()
}

public class CalendarDayProgressWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "calendar_day_progress", category = WidgetCategory.DATE_CALENDAR)
        }
    }
}

public class CalendarDayProgressWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarDayProgressWidget()
}

public class CalendarAgendaListWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "calendar_agenda_list", category = WidgetCategory.DATE_CALENDAR)
        }
    }
}

public class CalendarAgendaListWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarAgendaListWidget()
}

public class CalendarHeatMapWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "calendar_heat_map", category = WidgetCategory.DATE_CALENDAR)
        }
    }
}

public class CalendarHeatMapWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarHeatMapWidget()
}

public class OccasionNextHeroWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "occasion_next_hero", category = WidgetCategory.OCCASION_SEASON)
        }
    }
}

public class OccasionNextHeroWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OccasionNextHeroWidget()
}

public class OccasionCountdownWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "occasion_countdown", category = WidgetCategory.OCCASION_SEASON)
        }
    }
}

public class OccasionCountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OccasionCountdownWidget()
}

public class OccasionListWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "occasion_list", category = WidgetCategory.OCCASION_SEASON)
        }
    }
}

public class OccasionListWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OccasionListWidget()
}

public class OccasionSeasonalGreetingWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "occasion_seasonal_greeting", category = WidgetCategory.OCCASION_SEASON)
        }
    }
}

public class OccasionSeasonalGreetingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OccasionSeasonalGreetingWidget()
}

public class OccasionRamadanImsakIftarWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "occasion_ramadan_imsak_iftar", category = WidgetCategory.OCCASION_SEASON)
        }
    }
}

public class OccasionRamadanImsakIftarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OccasionRamadanImsakIftarWidget()
}

public class OccasionEidCountdownWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "occasion_eid_countdown", category = WidgetCategory.OCCASION_SEASON)
        }
    }
}

public class OccasionEidCountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OccasionEidCountdownWidget()
}

public class OccasionSeasonBannerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "occasion_season_banner", category = WidgetCategory.OCCASION_SEASON)
        }
    }
}

public class OccasionSeasonBannerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OccasionSeasonBannerWidget()
}

public class OccasionOnThisDayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "occasion_on_this_day", category = WidgetCategory.OCCASION_SEASON)
        }
    }
}

public class OccasionOnThisDayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OccasionOnThisDayWidget()
}

public class OccasionMovedHolidayNoticeWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "occasion_moved_holiday_notice", category = WidgetCategory.OCCASION_SEASON)
        }
    }
}

public class OccasionMovedHolidayNoticeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OccasionMovedHolidayNoticeWidget()
}

public class PlanCurrentActivityWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "plan_current_activity", category = WidgetCategory.PLANNING)
        }
    }
}

public class PlanCurrentActivityWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PlanCurrentActivityWidget()
}

public class PlanNextUpWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "plan_next_up", category = WidgetCategory.PLANNING)
        }
    }
}

public class PlanNextUpWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PlanNextUpWidget()
}

public class PlanTodayScheduleWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "plan_today_schedule", category = WidgetCategory.PLANNING)
        }
    }
}

public class PlanTodayScheduleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PlanTodayScheduleWidget()
}

public class PlanFullTimelineWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "plan_full_timeline", category = WidgetCategory.PLANNING)
        }
    }
}

public class PlanFullTimelineWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PlanFullTimelineWidget()
}

public class PlanFreeTimeGaugeWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "plan_free_time_gauge", category = WidgetCategory.PLANNING)
        }
    }
}

public class PlanFreeTimeGaugeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PlanFreeTimeGaugeWidget()
}

public class PlanDayLoadMeterWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "plan_day_load_meter", category = WidgetCategory.PLANNING)
        }
    }
}

public class PlanDayLoadMeterWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PlanDayLoadMeterWidget()
}

public class PlanBoardMiniWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "plan_board_mini", category = WidgetCategory.PLANNING)
        }
    }
}

public class PlanBoardMiniWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PlanBoardMiniWidget()
}

public class PlanDeadlineRadarWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "plan_deadline_radar", category = WidgetCategory.PLANNING)
        }
    }
}

public class PlanDeadlineRadarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PlanDeadlineRadarWidget()
}

public class PlanTimeBudgetBarsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "plan_time_budget_bars", category = WidgetCategory.PLANNING)
        }
    }
}

public class PlanTimeBudgetBarsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PlanTimeBudgetBarsWidget()
}

public class AlarmNextWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "alarm_next", category = WidgetCategory.ALARM_TIMER)
        }
    }
}

public class AlarmNextWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AlarmNextWidget()
}

public class AlarmListTogglesWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "alarm_list_toggles", category = WidgetCategory.ALARM_TIMER)
        }
    }
}

public class AlarmListTogglesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AlarmListTogglesWidget()
}

public class AlarmQuickPresetsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "alarm_quick_presets", category = WidgetCategory.ALARM_TIMER)
        }
    }
}

public class AlarmQuickPresetsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AlarmQuickPresetsWidget()
}

public class AlarmTimerStopwatchWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "alarm_timer_stopwatch", category = WidgetCategory.ALARM_TIMER)
        }
    }
}

public class AlarmTimerStopwatchWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AlarmTimerStopwatchWidget()
}

public class AlarmBedtimeWakeupWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "alarm_bedtime_wakeup", category = WidgetCategory.ALARM_TIMER)
        }
    }
}

public class AlarmBedtimeWakeupWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AlarmBedtimeWakeupWidget()
}

public class AlarmWakeCountdownWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "alarm_wake_countdown", category = WidgetCategory.ALARM_TIMER)
        }
    }
}

public class AlarmWakeCountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AlarmWakeCountdownWidget()
}

public class AlarmSleepDebtWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "alarm_sleep_debt", category = WidgetCategory.ALARM_TIMER)
        }
    }
}

public class AlarmSleepDebtWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AlarmSleepDebtWidget()
}

public class TaskChecklistWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "task_checklist", category = WidgetCategory.TASK_NOTE)
        }
    }
}

public class TaskChecklistWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TaskChecklistWidget()
}

public class TaskRingWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "task_ring", category = WidgetCategory.TASK_NOTE)
        }
    }
}

public class TaskRingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TaskRingWidget()
}

public class TaskPriorityListWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "task_priority_list", category = WidgetCategory.TASK_NOTE)
        }
    }
}

public class TaskPriorityListWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TaskPriorityListWidget()
}

public class NoteSingleWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "note_single", category = WidgetCategory.TASK_NOTE)
        }
    }
}

public class NoteSingleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NoteSingleWidget()
}

public class NoteGridWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "note_grid", category = WidgetCategory.TASK_NOTE)
        }
    }
}

public class NoteGridWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NoteGridWidget()
}

public class NoteQuickCaptureWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "note_quick_capture", category = WidgetCategory.TASK_NOTE)
        }
    }
}

public class NoteQuickCaptureWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NoteQuickCaptureWidget()
}

public class NoteChecklistWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "note_checklist", category = WidgetCategory.TASK_NOTE)
        }
    }
}

public class NoteChecklistWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NoteChecklistWidget()
}

public class NoteJournalPromptWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "note_journal_prompt", category = WidgetCategory.TASK_NOTE)
        }
    }
}

public class NoteJournalPromptWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NoteJournalPromptWidget()
}

public class NoteTimeCapsuleTeaserWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "note_time_capsule_teaser", category = WidgetCategory.TASK_NOTE)
        }
    }
}

public class NoteTimeCapsuleTeaserWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NoteTimeCapsuleTeaserWidget()
}

public class WaterTrackerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "water_tracker", category = WidgetCategory.HEALTH_HABIT)
        }
    }
}

public class WaterTrackerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WaterTrackerWidget()
}

public class WaterBottleWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "water_bottle", category = WidgetCategory.HEALTH_HABIT)
        }
    }
}

public class WaterBottleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WaterBottleWidget()
}

public class HabitGridWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "habit_grid", category = WidgetCategory.HEALTH_HABIT)
        }
    }
}

public class HabitGridWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HabitGridWidget()
}

public class HabitStreakWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "habit_streak", category = WidgetCategory.HEALTH_HABIT)
        }
    }
}

public class HabitStreakWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HabitStreakWidget()
}

public class HealthWorkoutTodayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "health_workout_today", category = WidgetCategory.HEALTH_HABIT)
        }
    }
}

public class HealthWorkoutTodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HealthWorkoutTodayWidget()
}

public class HealthRestTimerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "health_rest_timer", category = WidgetCategory.HEALTH_HABIT)
        }
    }
}

public class HealthRestTimerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HealthRestTimerWidget()
}

public class HealthSleepSummaryWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "health_sleep_summary", category = WidgetCategory.HEALTH_HABIT)
        }
    }
}

public class HealthSleepSummaryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HealthSleepSummaryWidget()
}

public class HealthMoodCheckinWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "health_mood_checkin", category = WidgetCategory.HEALTH_HABIT)
        }
    }
}

public class HealthMoodCheckinWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HealthMoodCheckinWidget()
}

public class HealthMoodWeekWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "health_mood_week", category = WidgetCategory.HEALTH_HABIT)
        }
    }
}

public class HealthMoodWeekWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HealthMoodWeekWidget()
}

public class FocusTimerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "focus_timer", category = WidgetCategory.FOCUS_STUDY)
        }
    }
}

public class FocusTimerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FocusTimerWidget()
}

public class FocusPomodoroRingWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "focus_pomodoro_ring", category = WidgetCategory.FOCUS_STUDY)
        }
    }
}

public class FocusPomodoroRingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FocusPomodoroRingWidget()
}

public class StudyPlannerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "study_planner", category = WidgetCategory.FOCUS_STUDY)
        }
    }
}

public class StudyPlannerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StudyPlannerWidget()
}

public class StudyExamCountdownWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "study_exam_countdown", category = WidgetCategory.FOCUS_STUDY)
        }
    }
}

public class StudyExamCountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StudyExamCountdownWidget()
}

public class StudyStreakWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "study_streak", category = WidgetCategory.FOCUS_STUDY)
        }
    }
}

public class StudyStreakWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StudyStreakWidget()
}

public class FocusNowCardWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "focus_now_card", category = WidgetCategory.FOCUS_STUDY)
        }
    }
}

public class FocusNowCardWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FocusNowCardWidget()
}

public class ReviewDailyScoreWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "review_daily_score", category = WidgetCategory.REVIEW)
        }
    }
}

public class ReviewDailyScoreWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ReviewDailyScoreWidget()
}

public class ReviewWeeklyScoreChartWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "review_weekly_score_chart", category = WidgetCategory.REVIEW)
        }
    }
}

public class ReviewWeeklyScoreChartWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ReviewWeeklyScoreChartWidget()
}

public class ReviewStrengthsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "review_strengths", category = WidgetCategory.REVIEW)
        }
    }
}

public class ReviewStrengthsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ReviewStrengthsWidget()
}

public class ReviewFocusOfWeekWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "review_focus_of_week", category = WidgetCategory.REVIEW)
        }
    }
}

public class ReviewFocusOfWeekWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ReviewFocusOfWeekWidget()
}

public class ReviewYearlyProgressWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "review_yearly_progress", category = WidgetCategory.REVIEW)
        }
    }
}

public class ReviewYearlyProgressWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ReviewYearlyProgressWidget()
}

public class PrayerTimesWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "prayer_times", category = WidgetCategory.PRAYER)
        }
    }
}

public class PrayerTimesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerTimesWidget()
}

public class PrayerNextCountdownWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "prayer_next_countdown", category = WidgetCategory.PRAYER)
        }
    }
}

public class PrayerNextCountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerNextCountdownWidget()
}

public class PrayerQiblaCompassWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "prayer_qibla_compass", category = WidgetCategory.PRAYER)
        }
    }
}

public class PrayerQiblaCompassWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerQiblaCompassWidget()
}

public class PrayerAdhkarCardWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "prayer_adhkar_card", category = WidgetCategory.PRAYER)
        }
    }
}

public class PrayerAdhkarCardWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerAdhkarCardWidget()
}

public class PrayerTasbihCounterWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "prayer_tasbih_counter", category = WidgetCategory.PRAYER)
        }
    }
}

public class PrayerTasbihCounterWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerTasbihCounterWidget()
}

public class PrayerQuranGoalWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "prayer_quran_goal", category = WidgetCategory.PRAYER)
        }
    }
}

public class PrayerQuranGoalWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerQuranGoalWidget()
}

public class UtilityBatteryWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "utility_battery", category = WidgetCategory.UTILITY)
        }
    }
}

public class UtilityBatteryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UtilityBatteryWidget()
}

public class UtilityBatteryDetailsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "utility_battery_details", category = WidgetCategory.UTILITY)
        }
    }
}

public class UtilityBatteryDetailsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UtilityBatteryDetailsWidget()
}

public class UtilityStorageMeterWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "utility_storage_meter", category = WidgetCategory.UTILITY)
        }
    }
}

public class UtilityStorageMeterWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UtilityStorageMeterWidget()
}

public class UtilityQuickActionsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "utility_quick_actions", category = WidgetCategory.UTILITY)
        }
    }
}

public class UtilityQuickActionsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UtilityQuickActionsWidget()
}

public class UtilityQuickLauncherWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "utility_quick_launcher", category = WidgetCategory.UTILITY)
        }
    }
}

public class UtilityQuickLauncherWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UtilityQuickLauncherWidget()
}

public class UtilityFlashlightToggleWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "utility_flashlight_toggle", category = WidgetCategory.UTILITY)
        }
    }
}

public class UtilityFlashlightToggleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UtilityFlashlightToggleWidget()
}

public class UtilityDashboardNotesTasksWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "utility_dashboard_notes_tasks", category = WidgetCategory.UTILITY)
        }
    }
}

public class UtilityDashboardNotesTasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UtilityDashboardNotesTasksWidget()
}

public class UtilityWeeklyOverviewWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "utility_weekly_overview", category = WidgetCategory.UTILITY)
        }
    }
}

public class UtilityWeeklyOverviewWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UtilityWeeklyOverviewWidget()
}

public class UtilityDailyProgressRingWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            WidgetCanvas(widgetId = "utility_daily_progress_ring", category = WidgetCategory.UTILITY)
        }
    }
}

public class UtilityDailyProgressRingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UtilityDailyProgressRingWidget()
}

/** Every live widget, so a refresh broadcasts once to all of them. */
public object WidgetProviders {
    public val all: List<GlanceAppWidget> = listOf(
        ClockDigitalMinimalWidget(),
        ClockDigitalBoldWidget(),
        ClockSplitFlapWidget(),
        ClockAnalogClassicWidget(),
        ClockAnalogMinimalWidget(),
        ClockAnalogLuxuryWidget(),
        ClockWordArEnWidget(),
        ClockDualHijriWidget(),
        ClockWorldFourWidget(),
        ClockNextAlarmActivityWidget(),
        ClockAuroraGlassWidget(),
        ClockSeasonalWidget(),
        ClockSunriseArcWidget(),
        CalendarMonthGridWidget(),
        CalendarMonthCompactWidget(),
        CalendarWeekStripWidget(),
        CalendarWeekGridWidget(),
        CalendarHijriCopticCardWidget(),
        CalendarTripleDateWidget(),
        CalendarYearProgressWidget(),
        CalendarDayProgressWidget(),
        CalendarAgendaListWidget(),
        CalendarHeatMapWidget(),
        OccasionNextHeroWidget(),
        OccasionCountdownWidget(),
        OccasionListWidget(),
        OccasionSeasonalGreetingWidget(),
        OccasionRamadanImsakIftarWidget(),
        OccasionEidCountdownWidget(),
        OccasionSeasonBannerWidget(),
        OccasionOnThisDayWidget(),
        OccasionMovedHolidayNoticeWidget(),
        PlanCurrentActivityWidget(),
        PlanNextUpWidget(),
        PlanTodayScheduleWidget(),
        PlanFullTimelineWidget(),
        PlanFreeTimeGaugeWidget(),
        PlanDayLoadMeterWidget(),
        PlanBoardMiniWidget(),
        PlanDeadlineRadarWidget(),
        PlanTimeBudgetBarsWidget(),
        AlarmNextWidget(),
        AlarmListTogglesWidget(),
        AlarmQuickPresetsWidget(),
        AlarmTimerStopwatchWidget(),
        AlarmBedtimeWakeupWidget(),
        AlarmWakeCountdownWidget(),
        AlarmSleepDebtWidget(),
        TaskChecklistWidget(),
        TaskRingWidget(),
        TaskPriorityListWidget(),
        NoteSingleWidget(),
        NoteGridWidget(),
        NoteQuickCaptureWidget(),
        NoteChecklistWidget(),
        NoteJournalPromptWidget(),
        NoteTimeCapsuleTeaserWidget(),
        WaterTrackerWidget(),
        WaterBottleWidget(),
        HabitGridWidget(),
        HabitStreakWidget(),
        HealthWorkoutTodayWidget(),
        HealthRestTimerWidget(),
        HealthSleepSummaryWidget(),
        HealthMoodCheckinWidget(),
        HealthMoodWeekWidget(),
        FocusTimerWidget(),
        FocusPomodoroRingWidget(),
        StudyPlannerWidget(),
        StudyExamCountdownWidget(),
        StudyStreakWidget(),
        FocusNowCardWidget(),
        ReviewDailyScoreWidget(),
        ReviewWeeklyScoreChartWidget(),
        ReviewStrengthsWidget(),
        ReviewFocusOfWeekWidget(),
        ReviewYearlyProgressWidget(),
        PrayerTimesWidget(),
        PrayerNextCountdownWidget(),
        PrayerQiblaCompassWidget(),
        PrayerAdhkarCardWidget(),
        PrayerTasbihCounterWidget(),
        PrayerQuranGoalWidget(),
        UtilityBatteryWidget(),
        UtilityBatteryDetailsWidget(),
        UtilityStorageMeterWidget(),
        UtilityQuickActionsWidget(),
        UtilityQuickLauncherWidget(),
        UtilityFlashlightToggleWidget(),
        UtilityDashboardNotesTasksWidget(),
        UtilityWeeklyOverviewWidget(),
        UtilityDailyProgressRingWidget(),
    )
}
