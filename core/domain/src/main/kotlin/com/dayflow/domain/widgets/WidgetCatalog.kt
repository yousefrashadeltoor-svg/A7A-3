package com.dayflow.domain.widgets

/** How a widget is implemented. Glance is the default; RemoteViews is chosen where it is better. */
public enum class WidgetImplementation {
    GLANCE,
    REMOTE_VIEWS,
}

public enum class WidgetCategory {
    CLOCK,
    DATE_CALENDAR,
    OCCASION_SEASON,
    PLANNING,
    ALARM_TIMER,
    TASK_NOTE,
    HEALTH_HABIT,
    FOCUS_STUDY,
    REVIEW,
    PRAYER,
    UTILITY,
}

/** Widget cells the launcher will use: width x height. */
public enum class WidgetSize(public val cells: String) {
    WIDE_4x1("4x1"),
    SMALL_2x1("2x1"),
    SQUARE_2x2("2x2"),
    MEDIUM_4x2("4x2"),
    LARGE_4x4("4x4"),
}

public enum class WidgetRefreshPolicy {
    /** Redraws on database, theme, language and season changes; no periodic polling. */
    EVENT_DRIVEN,

    /** Adds a WorkManager boundary refresh (next alarm, next occasion, midnight). */
    BOUNDARY,

    /** Uses platform-managed time text (TextClock/Chronometer) and never wakes the app. */
    PLATFORM_TEXT,
}

/**
 * A widget as data.
 *
 * The catalogue drives three things at once: the generated provider sources, the picker previews and
 * the in-app gallery. Keeping it in the domain module means the generator script, the tests and the
 * app all read one list — eighty-plus widgets cannot drift apart from their descriptions.
 */
public data class WidgetDefinition(
    public val id: String,
    public val category: WidgetCategory,
    public val implementation: WidgetImplementation,
    public val sizes: List<WidgetSize>,
    public val defaultSize: WidgetSize,
    public val refresh: WidgetRefreshPolicy,
    public val configurable: Boolean = true,
    public val seasonalSkin: Boolean = true,
    public val requiresSensor: Boolean = false,
) {
    init {
        require(id.matches(Regex("[a-z0-9_]+"))) { "Widget id must be snake_case, got '$id'" }
        require(sizes.contains(defaultSize)) { "Default size must be one of the declared sizes for '$id'" }
    }

    public val titleKey: String get() = "widget.$id.title"
    public val descriptionKey: String get() = "widget.$id.description"
    public val providerClass: String get() = "com.dayflow.widgets." + id.split('_').joinToString("") { part ->
        part.replaceFirstChar { it.uppercase() }
    } + "Widget"
}

/**
 * The shipped widget catalogue: 92 widgets across eleven categories.
 *
 * Every entry is a distinct composition with its own layout family; none is a copy of another with a
 * different clock face. Sizes follow the launcher cell model so previews match what the launcher draws.
 */
public object WidgetCatalog {

    private fun w(
        id: String,
        category: WidgetCategory,
        sizes: List<WidgetSize>,
        default: WidgetSize = sizes.first(),
        implementation: WidgetImplementation = WidgetImplementation.GLANCE,
        refresh: WidgetRefreshPolicy = WidgetRefreshPolicy.EVENT_DRIVEN,
        configurable: Boolean = true,
        seasonalSkin: Boolean = true,
        requiresSensor: Boolean = false,
    ): WidgetDefinition = WidgetDefinition(
        id = id,
        category = category,
        implementation = implementation,
        sizes = sizes,
        defaultSize = default,
        refresh = refresh,
        configurable = configurable,
        seasonalSkin = seasonalSkin,
        requiresSensor = requiresSensor,
    )

    private val S = WidgetSize.SMALL_2x1
    private val W1 = WidgetSize.WIDE_4x1
    private val Q = WidgetSize.SQUARE_2x2
    private val M = WidgetSize.MEDIUM_4x2
    private val L = WidgetSize.LARGE_4x4

    public val widgets: List<WidgetDefinition> = listOf(
        // ---- clocks (13) ----
        w("clock_digital_minimal", WidgetCategory.CLOCK, listOf(S, W1, Q), refresh = WidgetRefreshPolicy.PLATFORM_TEXT),
        w("clock_digital_bold", WidgetCategory.CLOCK, listOf(W1, M), refresh = WidgetRefreshPolicy.PLATFORM_TEXT),
        w("clock_split_flap", WidgetCategory.CLOCK, listOf(M, Q), refresh = WidgetRefreshPolicy.BOUNDARY),
        w("clock_analog_classic", WidgetCategory.CLOCK, listOf(Q, M)),
        w("clock_analog_minimal", WidgetCategory.CLOCK, listOf(Q, S)),
        w("clock_analog_luxury", WidgetCategory.CLOCK, listOf(Q, L)),
        w("clock_word_ar_en", WidgetCategory.CLOCK, listOf(M, Q), refresh = WidgetRefreshPolicy.BOUNDARY),
        w("clock_dual_hijri", WidgetCategory.CLOCK, listOf(M, Q), refresh = WidgetRefreshPolicy.BOUNDARY),
        w("clock_world_four", WidgetCategory.CLOCK, listOf(M, L), refresh = WidgetRefreshPolicy.BOUNDARY),
        w("clock_next_alarm_activity", WidgetCategory.CLOCK, listOf(W1, M), refresh = WidgetRefreshPolicy.BOUNDARY),
        w("clock_aurora_glass", WidgetCategory.CLOCK, listOf(M, Q), refresh = WidgetRefreshPolicy.PLATFORM_TEXT),
        w("clock_seasonal", WidgetCategory.CLOCK, listOf(Q, M, L), refresh = WidgetRefreshPolicy.PLATFORM_TEXT),
        w("clock_sunrise_arc", WidgetCategory.CLOCK, listOf(W1, M), refresh = WidgetRefreshPolicy.BOUNDARY),

        // ---- date and calendar (10) ----
        w("calendar_month_grid", WidgetCategory.DATE_CALENDAR, listOf(L, M), default = L, refresh = WidgetRefreshPolicy.BOUNDARY),
        w("calendar_month_compact", WidgetCategory.DATE_CALENDAR, listOf(M, Q)),
        w("calendar_week_strip", WidgetCategory.DATE_CALENDAR, listOf(W1, M), refresh = WidgetRefreshPolicy.BOUNDARY),
        w("calendar_week_grid", WidgetCategory.DATE_CALENDAR, listOf(L, M), default = M),
        w("calendar_hijri_coptic_card", WidgetCategory.DATE_CALENDAR, listOf(S, Q)),
        w("calendar_triple_date", WidgetCategory.DATE_CALENDAR, listOf(S, W1)),
        w("calendar_year_progress", WidgetCategory.DATE_CALENDAR, listOf(W1, S), refresh = WidgetRefreshPolicy.BOUNDARY),
        w("calendar_day_progress", WidgetCategory.DATE_CALENDAR, listOf(S, W1), refresh = WidgetRefreshPolicy.BOUNDARY),
        w("calendar_agenda_list", WidgetCategory.DATE_CALENDAR, listOf(L, M), default = M),
        w("calendar_heat_map", WidgetCategory.DATE_CALENDAR, listOf(M, L), default = M),

        // ---- occasions and seasons (9) ----
        w("occasion_next_hero", WidgetCategory.OCCASION_SEASON, listOf(M, L), default = M),
        w("occasion_countdown", WidgetCategory.OCCASION_SEASON, listOf(S, Q), refresh = WidgetRefreshPolicy.BOUNDARY),
        w("occasion_list", WidgetCategory.OCCASION_SEASON, listOf(L, M), default = M),
        w("occasion_seasonal_greeting", WidgetCategory.OCCASION_SEASON, listOf(M, W1)),
        w("occasion_ramadan_imsak_iftar", WidgetCategory.OCCASION_SEASON, listOf(M, Q), refresh = WidgetRefreshPolicy.BOUNDARY),
        w("occasion_eid_countdown", WidgetCategory.OCCASION_SEASON, listOf(S, Q), refresh = WidgetRefreshPolicy.BOUNDARY),
        w("occasion_season_banner", WidgetCategory.OCCASION_SEASON, listOf(W1, S)),
        w("occasion_on_this_day", WidgetCategory.OCCASION_SEASON, listOf(M, Q)),
        w("occasion_moved_holiday_notice", WidgetCategory.OCCASION_SEASON, listOf(W1, S), configurable = false),

        // ---- planning (9) ----
        w("plan_current_activity", WidgetCategory.PLANNING, listOf(M, W1), refresh = WidgetRefreshPolicy.BOUNDARY),
        w("plan_next_up", WidgetCategory.PLANNING, listOf(M, Q), refresh = WidgetRefreshPolicy.BOUNDARY),
        w("plan_today_schedule", WidgetCategory.PLANNING, listOf(L, M), default = L),
        w("plan_full_timeline", WidgetCategory.PLANNING, listOf(L, M), default = M),
        w("plan_free_time_gauge", WidgetCategory.PLANNING, listOf(S, Q)),
        w("plan_day_load_meter", WidgetCategory.PLANNING, listOf(S, W1)),
        w("plan_board_mini", WidgetCategory.PLANNING, listOf(M, L), default = M),
        w("plan_deadline_radar", WidgetCategory.PLANNING, listOf(M, Q)),
        w("plan_time_budget_bars", WidgetCategory.PLANNING, listOf(M, L), default = M),

        // ---- alarms and timers (7) ----
        w("alarm_next", WidgetCategory.ALARM_TIMER, listOf(S, W1), refresh = WidgetRefreshPolicy.BOUNDARY),
        w("alarm_list_toggles", WidgetCategory.ALARM_TIMER, listOf(M, L), default = M, implementation = WidgetImplementation.REMOTE_VIEWS),
        w("alarm_quick_presets", WidgetCategory.ALARM_TIMER, listOf(W1, M), implementation = WidgetImplementation.REMOTE_VIEWS),
        w("alarm_timer_stopwatch", WidgetCategory.ALARM_TIMER, listOf(S, Q), refresh = WidgetRefreshPolicy.BOUNDARY, implementation = WidgetImplementation.REMOTE_VIEWS),
        w("alarm_bedtime_wakeup", WidgetCategory.ALARM_TIMER, listOf(M, Q)),
        w("alarm_wake_countdown", WidgetCategory.ALARM_TIMER, listOf(S, Q), refresh = WidgetRefreshPolicy.BOUNDARY),
        w("alarm_sleep_debt", WidgetCategory.ALARM_TIMER, listOf(S, W1)),

        // ---- tasks and notes (9) ----
        w("task_checklist", WidgetCategory.TASK_NOTE, listOf(M, L), default = M, implementation = WidgetImplementation.REMOTE_VIEWS),
        w("task_ring", WidgetCategory.TASK_NOTE, listOf(S, Q)),
        w("task_priority_list", WidgetCategory.TASK_NOTE, listOf(M, L), default = M),
        w("note_single", WidgetCategory.TASK_NOTE, listOf(S, Q)),
        w("note_grid", WidgetCategory.TASK_NOTE, listOf(M, L), default = M),
        w("note_quick_capture", WidgetCategory.TASK_NOTE, listOf(W1, S), configurable = false),
        w("note_checklist", WidgetCategory.TASK_NOTE, listOf(M, Q), implementation = WidgetImplementation.REMOTE_VIEWS),
        w("note_journal_prompt", WidgetCategory.TASK_NOTE, listOf(M, W1)),
        w("note_time_capsule_teaser", WidgetCategory.TASK_NOTE, listOf(S, Q)),

        // ---- health and habits (9) ----
        w("water_tracker", WidgetCategory.HEALTH_HABIT, listOf(S, Q), implementation = WidgetImplementation.REMOTE_VIEWS),
        w("water_bottle", WidgetCategory.HEALTH_HABIT, listOf(Q, M)),
        w("habit_grid", WidgetCategory.HEALTH_HABIT, listOf(M, L), default = M),
        w("habit_streak", WidgetCategory.HEALTH_HABIT, listOf(S, Q)),
        w("health_workout_today", WidgetCategory.HEALTH_HABIT, listOf(M, Q)),
        w("health_rest_timer", WidgetCategory.HEALTH_HABIT, listOf(S, Q), refresh = WidgetRefreshPolicy.BOUNDARY, implementation = WidgetImplementation.REMOTE_VIEWS),
        w("health_sleep_summary", WidgetCategory.HEALTH_HABIT, listOf(M, S)),
        w("health_mood_checkin", WidgetCategory.HEALTH_HABIT, listOf(S, Q), implementation = WidgetImplementation.REMOTE_VIEWS),
        w("health_mood_week", WidgetCategory.HEALTH_HABIT, listOf(M, W1)),

        // ---- focus and study (6) ----
        w("focus_timer", WidgetCategory.FOCUS_STUDY, listOf(S, Q), refresh = WidgetRefreshPolicy.BOUNDARY, implementation = WidgetImplementation.REMOTE_VIEWS),
        w("focus_pomodoro_ring", WidgetCategory.FOCUS_STUDY, listOf(Q, S), refresh = WidgetRefreshPolicy.BOUNDARY),
        w("study_planner", WidgetCategory.FOCUS_STUDY, listOf(M, L), default = M),
        w("study_exam_countdown", WidgetCategory.FOCUS_STUDY, listOf(S, W1), refresh = WidgetRefreshPolicy.BOUNDARY),
        w("study_streak", WidgetCategory.FOCUS_STUDY, listOf(S, Q)),
        w("focus_now_card", WidgetCategory.FOCUS_STUDY, listOf(M, Q), refresh = WidgetRefreshPolicy.BOUNDARY),

        // ---- local review (5) ----
        w("review_daily_score", WidgetCategory.REVIEW, listOf(S, Q)),
        w("review_weekly_score_chart", WidgetCategory.REVIEW, listOf(M, L), default = M),
        w("review_strengths", WidgetCategory.REVIEW, listOf(M, Q)),
        w("review_focus_of_week", WidgetCategory.REVIEW, listOf(M, W1)),
        w("review_yearly_progress", WidgetCategory.REVIEW, listOf(M, L), default = M),

        // ---- prayer (6) ----
        w("prayer_times", WidgetCategory.PRAYER, listOf(M, L), default = M, refresh = WidgetRefreshPolicy.BOUNDARY),
        w("prayer_next_countdown", WidgetCategory.PRAYER, listOf(S, Q), refresh = WidgetRefreshPolicy.BOUNDARY, implementation = WidgetImplementation.REMOTE_VIEWS),
        w("prayer_qibla_compass", WidgetCategory.PRAYER, listOf(Q, S), requiresSensor = true),
        w("prayer_adhkar_card", WidgetCategory.PRAYER, listOf(M, Q), implementation = WidgetImplementation.REMOTE_VIEWS),
        w("prayer_tasbih_counter", WidgetCategory.PRAYER, listOf(S, Q), implementation = WidgetImplementation.REMOTE_VIEWS),
        w("prayer_quran_goal", WidgetCategory.PRAYER, listOf(S, W1)),

        // ---- utility (9) ----
        w("utility_battery", WidgetCategory.UTILITY, listOf(S, W1)),
        w("utility_battery_details", WidgetCategory.UTILITY, listOf(M, Q)),
        w("utility_storage_meter", WidgetCategory.UTILITY, listOf(S, W1)),
        w("utility_quick_actions", WidgetCategory.UTILITY, listOf(Q, M), implementation = WidgetImplementation.REMOTE_VIEWS, configurable = false),
        w("utility_quick_launcher", WidgetCategory.UTILITY, listOf(Q, W1), implementation = WidgetImplementation.REMOTE_VIEWS),
        w("utility_flashlight_toggle", WidgetCategory.UTILITY, listOf(S, Q), configurable = false),
        w("utility_dashboard_notes_tasks", WidgetCategory.UTILITY, listOf(L, M), default = M),
        w("utility_weekly_overview", WidgetCategory.UTILITY, listOf(L, M), default = M),
        w("utility_daily_progress_ring", WidgetCategory.UTILITY, listOf(S, Q)),
    )

    public val byId: Map<String, WidgetDefinition> = widgets.associateBy { it.id }

    public fun byCategory(category: WidgetCategory): List<WidgetDefinition> = widgets.filter { it.category == category }

    public val totalCount: Int get() = widgets.size
}
