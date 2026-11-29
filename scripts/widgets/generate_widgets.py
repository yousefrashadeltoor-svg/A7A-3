#!/usr/bin/env python3
"""Generates the widget provider set from the domain catalogue.

Source of truth: `WidgetCatalog.widgets` in `core/domain`. This script mirrors that list (it is
parsed from the Kotlin file so the two cannot drift) and emits:

    widgets/src/main/kotlin/com/dayflow/widgets/GeneratedWidgets.kt   providers + registry
    widgets/src/main/AndroidManifest.xml                              92 receivers
    widgets/src/main/res/xml/widget_<id>_info.xml                     provider metadata
    widgets/src/main/res/layout/widget_<id>_preview.xml               picker preview
    app/src/main/res/values/strings_widgets.xml                       English titles
    app/src/main/res/values-ar/strings_widgets.xml                    Arabic titles

Names are authored per widget in both languages; descriptions are authored per category. Anything
missing is a hard failure, because a widget with no picker text is a widget nobody can find.

Usage: python3 scripts/widgets/generate_widgets.py --write | --check
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path
from xml.sax.saxutils import escape

ROOT = Path(__file__).resolve().parents[2]
CATALOG_KT = ROOT / "core/domain/src/main/kotlin/com/dayflow/domain/widgets/WidgetCatalog.kt"
KOTLIN_OUT = ROOT / "widgets/src/main/kotlin/com/dayflow/widgets/GeneratedWidgets.kt"
MANIFEST_OUT = ROOT / "widgets/src/main/AndroidManifest.xml"
XML_DIR = ROOT / "widgets/src/main/res/xml"
LAYOUT_DIR = ROOT / "widgets/src/main/res/layout"
STRINGS_EN = ROOT / "app/src/main/res/values/strings_widgets.xml"
STRINGS_AR = ROOT / "app/src/main/res/values-ar/strings_widgets.xml"

# Authored picker labels: id -> (English, Arabic).
NAMES = {
    "clock_digital_minimal": ("Digital clock, minimal", "ساعة رقمية بسيطة"),
    "clock_digital_bold": ("Digital clock, bold", "ساعة رقمية عريضة"),
    "clock_split_flap": ("Split-flap clock", "ساعة قلابة"),
    "clock_analog_classic": ("Classic analog clock", "ساعة تناظرية كلاسيكية"),
    "clock_analog_minimal": ("Minimal analog clock", "ساعة تناظرية بسيطة"),
    "clock_analog_luxury": ("Luxury analog clock", "ساعة تناظرية فاخرة"),
    "clock_word_ar_en": ("Clock in words", "الساعة بالكلمات"),
    "clock_dual_hijri": ("Clock with Hijri date", "ساعة بالتاريخ الهجري"),
    "clock_world_four": ("Four world clocks", "أربع ساعات عالمية"),
    "clock_next_alarm_activity": ("Clock with next alarm", "ساعة بالمنبه القادم"),
    "clock_aurora_glass": ("Aurora glass clock", "ساعة زجاجية بشفق"),
    "clock_seasonal": ("Seasonal clock", "ساعة موسمية"),
    "clock_sunrise_arc": ("Sunrise and sunset", "الشروق والغروب"),
    "calendar_month_grid": ("Month grid", "شبكة الشهر"),
    "calendar_month_compact": ("Compact month", "شهر مختصر"),
    "calendar_week_strip": ("Week strip", "شريط الأسبوع"),
    "calendar_week_grid": ("Week grid", "شبكة الأسبوع"),
    "calendar_hijri_coptic_card": ("Hijri and Coptic date", "التاريخ الهجري والقبطي"),
    "calendar_triple_date": ("Triple date", "التواريخ الثلاثة"),
    "calendar_year_progress": ("Year progress", "تقدم السنة"),
    "calendar_day_progress": ("Day progress", "تقدم اليوم"),
    "calendar_agenda_list": ("Agenda", "جدول الأعمال"),
    "calendar_heat_map": ("Month heat map", "خريطة حرارية للشهر"),
    "occasion_next_hero": ("Next occasion", "المناسبة القادمة"),
    "occasion_countdown": ("Occasion countdown", "عد تنازلي للمناسبة"),
    "occasion_list": ("Upcoming occasions", "المناسبات القادمة"),
    "occasion_seasonal_greeting": ("Seasonal greeting", "تحية موسمية"),
    "occasion_ramadan_imsak_iftar": ("Imsak and iftar", "الإمساك والإفطار"),
    "occasion_eid_countdown": ("Eid countdown", "عد تنازلي للعيد"),
    "occasion_season_banner": ("Season banner", "لافتة الموسم"),
    "occasion_on_this_day": ("On this day", "في مثل هذا اليوم"),
    "occasion_moved_holiday_notice": ("Moved holiday notice", "تنبيه عطلة مؤجلة"),
    "plan_current_activity": ("Current activity", "النشاط الحالي"),
    "plan_next_up": ("Next up", "التالي"),
    "plan_today_schedule": ("Today’s schedule", "جدول اليوم"),
    "plan_full_timeline": ("Full timeline", "الخط الزمني الكامل"),
    "plan_free_time_gauge": ("Free time gauge", "مؤشر الوقت الحر"),
    "plan_day_load_meter": ("Day load meter", "مقياس حمل اليوم"),
    "plan_board_mini": ("Mini board", "لوحة مصغرة"),
    "plan_deadline_radar": ("Deadline radar", "رادار المواعيد"),
    "plan_time_budget_bars": ("Time budget bars", "أشرطة ميزانية الوقت"),
    "alarm_next": ("Next alarm", "المنبه القادم"),
    "alarm_list_toggles": ("Alarm list", "قائمة المنبهات"),
    "alarm_quick_presets": ("Alarm presets", "إعدادات منبه سريعة"),
    "alarm_timer_stopwatch": ("Timer and stopwatch", "المؤقت وساعة الإيقاف"),
    "alarm_bedtime_wakeup": ("Bedtime and wake-up", "النوم والاستيقاظ"),
    "alarm_wake_countdown": ("Wake-up countdown", "عد تنازلي للاستيقاظ"),
    "alarm_sleep_debt": ("Sleep debt", "دين النوم"),
    "task_checklist": ("Checklist", "قائمة مهام"),
    "task_ring": ("Task ring", "حلقة المهام"),
    "task_priority_list": ("Priority list", "قائمة الأولويات"),
    "note_single": ("Single note", "مذكرة واحدة"),
    "note_grid": ("Note grid", "شبكة مذكرات"),
    "note_quick_capture": ("Quick capture", "التقاط سريع"),
    "note_checklist": ("Note checklist", "مذكرة قائمة"),
    "note_journal_prompt": ("Journal prompt", "سؤال اليوميات"),
    "note_time_capsule_teaser": ("Time capsule", "كبسولة زمنية"),
    "water_tracker": ("Water tracker", "متابعة الماء"),
    "water_bottle": ("Water bottle", "زجاجة الماء"),
    "habit_grid": ("Habit grid", "شبكة العادات"),
    "habit_streak": ("Habit streak", "سلسلة العادات"),
    "health_workout_today": ("Workout today", "تمرين اليوم"),
    "health_rest_timer": ("Rest timer", "مؤقت الراحة"),
    "health_sleep_summary": ("Sleep summary", "ملخص النوم"),
    "health_mood_checkin": ("Mood check-in", "تسجيل المزاج"),
    "health_mood_week": ("Mood this week", "مزاج الأسبوع"),
    "focus_timer": ("Focus timer", "مؤقت التركيز"),
    "focus_pomodoro_ring": ("Pomodoro ring", "حلقة بومودورو"),
    "study_planner": ("Study planner", "مخطط الدراسة"),
    "study_exam_countdown": ("Exam countdown", "عد تنازلي للامتحان"),
    "study_streak": ("Study streak", "سلسلة الدراسة"),
    "focus_now_card": ("Focus now", "ركّز الآن"),
    "review_daily_score": ("Daily score", "نتيجة اليوم"),
    "review_weekly_score_chart": ("Weekly score chart", "مخطط نتيجة الأسبوع"),
    "review_strengths": ("Strengths", "نقاط القوة"),
    "review_focus_of_week": ("Focus of the week", "تركيز الأسبوع"),
    "review_yearly_progress": ("Yearly progress", "تقدم السنة"),
    "prayer_times": ("Prayer times", "مواقيت الصلاة"),
    "prayer_next_countdown": ("Next prayer", "الصلاة القادمة"),
    "prayer_qibla_compass": ("Qibla compass", "بوصلة القبلة"),
    "prayer_adhkar_card": ("Adhkar", "أذكار"),
    "prayer_tasbih_counter": ("Tasbih counter", "عداد التسبيح"),
    "prayer_quran_goal": ("Quran goal", "هدف القرآن"),
    "utility_battery": ("Battery", "البطارية"),
    "utility_battery_details": ("Battery details", "تفاصيل البطارية"),
    "utility_storage_meter": ("Storage", "المساحة"),
    "utility_quick_actions": ("Quick actions", "إجراءات سريعة"),
    "utility_quick_launcher": ("Quick launcher", "مشغّل سريع"),
    "utility_flashlight_toggle": ("Flashlight", "المصباح"),
    "utility_dashboard_notes_tasks": ("Notes and tasks", "مذكرات ومهام"),
    "utility_weekly_overview": ("Weekly overview", "نظرة أسبوعية"),
    "utility_daily_progress_ring": ("Daily progress ring", "حلقة تقدم اليوم"),
}

CATEGORY_DESCRIPTIONS = {
    "CLOCK": ("Shows the time and the next event, without waking the app to poll.",
              "يعرض الوقت والحدث القادم دون إيقاظ التطبيق للاستطلاع."),
    "DATE_CALENDAR": ("Shows today in the Gregorian, Hijri and Coptic calendars.",
                      "يعرض اليوم في التقويم الميلادي والهجري والقبطي."),
    "OCCASION_SEASON": ("Shows the current season and the occasions it belongs to.",
                        "يعرض الموسم الحالي والمناسبات التي ينتمي إليها."),
    "PLANNING": ("Shows what is planned now and what comes next.",
                 "يعرض ما هو مخطط الآن وما يأتي بعده."),
    "ALARM_TIMER": ("Shows the scheduled alarm and lets you act on it.",
                    "يعرض المنبه المجدول ويتيح التعامل معه."),
    "TASK_NOTE": ("Shows tasks and notes you can complete or capture without opening the app.",
                  "يعرض المهام والمذكرات ويمكن إنجازها أو إضافتها دون فتح التطبيق."),
    "HEALTH_HABIT": ("Shows the habit or health figure you are keeping an eye on.",
                     "يعرض العادة أو المؤشر الصحي الذي تتابعه."),
    "FOCUS_STUDY": ("Shows the focus session or study plan in progress.",
                    "يعرض جلسة التركيز أو خطة الدراسة الجارية."),
    "REVIEW": ("Shows the local review without sending anything anywhere.",
               "يعرض المراجعة المحلية دون إرسال أي شيء إلى أي مكان."),
    "PRAYER": ("Shows prayer times computed on the device from your coordinates.",
               "يعرض مواقيت الصلاة المحسوبة على الجهاز من إحداثياتك."),
    "UTILITY": ("Shows a small system or app figure in one glance.",
                "يعرض مؤشرًا صغيرًا من النظام أو التطبيق في نظرة واحدة."),
}


def parse_catalog() -> list[dict]:
    source = CATALOG_KT.read_text(encoding="utf-8")
    entries: list[dict] = []
    pattern = re.compile(
        r'w\("(?P<id>[a-z0-9_]+)",\s*WidgetCategory\.(?P<category>[A-Z_]+),\s*'
        r'listOf\((?P<sizes>[^)]*)\)(?P<rest>[^)]*)\)',
        re.S,
    )
    for match in pattern.finditer(source):
        rest = match.group("rest")
        implementation = "REMOTE_VIEWS" if "REMOTE_VIEWS" in rest else "GLANCE"
        entries.append(
            {
                "id": match.group("id"),
                "category": match.group("category"),
                "sizes": match.group("sizes"),
                "implementation": implementation,
                "sensor": "requiresSensor = true" in rest,
            }
        )
    return entries


def class_name(widget_id: str) -> str:
    return "".join(part.capitalize() for part in widget_id.split("_"))


def validate(entries: list[dict]) -> list[str]:
    problems: list[str] = []
    ids = [entry["id"] for entry in entries]
    if len(ids) != len(set(ids)):
        problems.append("duplicate widget ids")
    if len(entries) < 80:
        problems.append(f"only {len(entries)} widgets, the brief requires at least 80")
    for entry in entries:
        if entry["id"] not in NAMES:
            problems.append(f"{entry['id']} has no authored picker label")
        if entry["category"] not in CATEGORY_DESCRIPTIONS:
            problems.append(f"{entry['id']} has an unknown category {entry['category']}")
    return problems


def render_kotlin(entries: list[dict]) -> str:
    lines = [
        "package com.dayflow.widgets",
        "",
        "import androidx.glance.appwidget.GlanceAppWidget",
        "import androidx.glance.appwidget.GlanceAppWidgetReceiver",
        "import androidx.glance.appwidget.GlanceId",
        "import androidx.glance.appwidget.provideContent",
        "import com.dayflow.domain.widgets.WidgetCategory",
        "",
        "/**",
        " * GENERATED FILE — do not edit.",
        " *",
        " * Source: core/domain/.../widgets/WidgetCatalog.kt",
        " * Generator: scripts/widgets/generate_widgets.py",
        " *",
        " * Each entry below is a registered provider with its own metadata, preview and picker label.",
        " * Rendering is shared per category by [WidgetCanvas]: the catalogue is a catalogue of widgets,",
        " * not of ninety-two copies of one drawing routine.",
        " */",
        "",
    ]
    for entry in entries:
        cls = class_name(entry["id"])
        lines += [
            f"public class {cls}Widget : GlanceAppWidget() {{",
            "    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {",
            "        provideContent {",
            f'            WidgetCanvas(widgetId = "{entry["id"]}", category = WidgetCategory.{entry["category"]})',
            "        }",
            "    }",
            "}",
            "",
            f"public class {cls}WidgetReceiver : GlanceAppWidgetReceiver() {{",
            f"    override val glanceAppWidget: GlanceAppWidget = {cls}Widget()",
            "}",
            "",
        ]
    lines += [
        "/** Every live widget, so a refresh broadcasts once to all of them. */",
        "public object WidgetProviders {",
        "    public val all: List<GlanceAppWidget> = listOf(",
    ]
    lines += [f"        {class_name(entry['id'])}Widget()," for entry in entries]
    lines += ["    )", "}", ""]
    return "\n".join(lines)


def render_manifest(entries: list[dict]) -> str:
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        '<manifest xmlns:android="http://schemas.android.com/apk/res/android">',
        "    <application>",
    ]
    for entry in entries:
        cls = class_name(entry["id"])
        lines += [
            "        <receiver",
            f'            android:name=".{cls}WidgetReceiver"',
            '            android:exported="true"',
            '            android:label="@string/widget_' + entry["id"] + '_title">',
            "            <intent-filter>",
            '                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />',
            "            </intent-filter>",
            "            <meta-data",
            '                android:name="android.appwidget.provider"',
            f'                android:resource="@xml/widget_{entry["id"]}_info" />',
            "        </receiver>",
        ]
    lines += ["    </application>", "</manifest>", ""]
    return "\n".join(lines)


def render_info(entry: dict) -> str:
    sizes = entry["sizes"]
    default_width = "250dp" if "MEDIUM_4x2" in sizes or "LARGE_4x4" in sizes else "180dp"
    default_height = "110dp" if "MEDIUM_4x2" in sizes else "180dp" if "SQUARE_2x2" in sizes else "70dp"
    min_width = "110dp"
    min_height = "40dp"
    resize = "horizontal|vertical"
    return f"""<?xml version="1.0" encoding="utf-8"?>
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
    android:description="@string/widget_{entry['id']}_description"
    android:initialLayout="@layout/widget_{entry['id']}_preview"
    android:minWidth="{min_width}"
    android:minHeight="{min_height}"
    android:minResizeWidth="{min_width}"
    android:minResizeHeight="40dp"
    android:previewLayout="@layout/widget_{entry['id']}_preview"
    android:resizeMode="{resize}"
    android:targetCellWidth="2"
    android:targetCellHeight="1"
    android:updatePeriodMillis="0"
    android:widgetCategory="home_screen"
    android:widgetFeatures="reconfigurable|configuration_optional" />
"""


def render_layout(entry: dict) -> str:
    en_title = NAMES[entry["id"]][0]
    return f"""<?xml version="1.0" encoding="utf-8"?>
<!-- Picker preview: the launcher draws this before the widget has any data. -->
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/widget_preview_background"
    android:gravity="center"
    android:orientation="vertical"
    android:padding="12dp">

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:maxLines="2"
        android:text="@string/widget_{entry['id']}_title"
        android:textColor="@color/widget_preview_text"
        android:textSize="14sp" />
</LinearLayout>
"""


def render_strings(entries: list[dict], locale: str) -> str:
    index = 0 if locale == "en" else 1
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        "<!-- GENERATED from WidgetCatalog.kt by scripts/widgets/generate_widgets.py -->",
        "<resources>",
    ]
    for entry in entries:
        name = escape(NAMES[entry["id"]][index])
        description = escape(CATEGORY_DESCRIPTIONS[entry["category"]][index])
        lines.append(f'    <string name="widget_{entry["id"]}_title">{name}</string>')
        lines.append(f'    <string name="widget_{entry["id"]}_description">{description}</string>')
    lines += ["</resources>", ""]
    return "\n".join(lines)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--write", action="store_true")
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()

    entries = parse_catalog()
    problems = validate(entries)
    if problems:
        print("Widget generation failed:", file=sys.stderr)
        for problem in problems:
            print(f"  - {problem}", file=sys.stderr)
        return 1
    print(f"Widget catalogue OK: {len(entries)} widgets")

    if args.write:
        KOTLIN_OUT.parent.mkdir(parents=True, exist_ok=True)
        KOTLIN_OUT.write_text(render_kotlin(entries), encoding="utf-8")
        MANIFEST_OUT.write_text(render_manifest(entries), encoding="utf-8")
        XML_DIR.mkdir(parents=True, exist_ok=True)
        LAYOUT_DIR.mkdir(parents=True, exist_ok=True)
        for entry in entries:
            (XML_DIR / f"widget_{entry['id']}_info.xml").write_text(render_info(entry), encoding="utf-8")
            (LAYOUT_DIR / f"widget_{entry['id']}_preview.xml").write_text(render_layout(entry), encoding="utf-8")
        STRINGS_EN.write_text(render_strings(entries, "en"), encoding="utf-8")
        STRINGS_AR.parent.mkdir(parents=True, exist_ok=True)
        STRINGS_AR.write_text(render_strings(entries, "ar"), encoding="utf-8")
        print(f"Wrote {len(entries)} providers, {len(entries)} info files, {len(entries)} previews")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
