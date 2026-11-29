package com.dayflow.data.schedule

import com.dayflow.domain.calendar.DateKey
import com.dayflow.domain.calendar.LocalDateRange
import com.dayflow.domain.calendar.TimeOfDay
import com.dayflow.domain.recurrence.RecurrenceRule
import com.dayflow.domain.recurrence.ScheduleSpec
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Storage format for recurrence rules.
 *
 * A hand-written codec instead of `@Serializable` on the domain sealed hierarchy: the domain stays
 * free of serialization annotations (they leak a storage concern into the model), and the wire
 * format can be versioned independently. Unknown fields are rejected loudly — silently dropping a
 * rule field would make an alarm fire on the wrong days.
 */
public object RecurrenceCodec {

    private const val Version = 1

    private val json = Json { ignoreUnknownKeys = false }

    public fun encodeSpec(spec: ScheduleSpec): String = buildJsonObject {
        put("v", Version)
        put("rule", encodeRule(spec.recurrence))
        spec.time?.let { put("time", "%02d:%02d".format(it.hour, it.minute)) }
        spec.durationMinutes?.let { put("durationMinutes", it) }
        put("floating", spec.floating)
        spec.startDate?.let { put("startDate", DateKey.of(it).toString()) }
        spec.endDate?.let { put("endDate", DateKey.of(it).toString()) }
        if (spec.skippedDates.isNotEmpty()) {
            put("skipped", JsonArray(spec.skippedDates.map { kotlinx.serialization.json.JsonPrimitive(it.toString()) }))
        }
        if (spec.pausedWindows.isNotEmpty()) {
            put("paused", JsonArray(spec.pausedWindows.map { window ->
                buildJsonObject {
                    put("start", DateKey.of(window.start).toString())
                    put("end", DateKey.of(window.endInclusive).toString())
                }
            }))
        }
    }.toString()

    public fun decodeSpec(raw: String): ScheduleSpec {
        val root = json.parseToJsonElement(raw).jsonObject
        val version = root["v"]?.jsonPrimitive?.int ?: 1
        require(version <= Version) { "Recurrence payload version $version is newer than this build" }
        val time = root["time"]?.jsonPrimitive?.content?.let { text ->
            val (hour, minute) = text.split(':').map(String::toInt)
            TimeOfDay(hour, minute)
        }
        return ScheduleSpec(
            recurrence = decodeRule(root.getValue("rule").jsonObject),
            time = time,
            durationMinutes = root["durationMinutes"]?.jsonPrimitive?.int,
            floating = root["floating"]?.jsonPrimitive?.content?.toBoolean() ?: true,
            startDate = root["startDate"]?.jsonPrimitive?.content?.let(DateKey::parse)?.toLocalDate(),
            endDate = root["endDate"]?.jsonPrimitive?.content?.let(DateKey::parse)?.toLocalDate(),
            skippedDates = root["skipped"]?.jsonArray?.map { DateKey.parse(it.jsonPrimitive.content) }?.toSet() ?: emptySet(),
            pausedWindows = root["paused"]?.jsonArray?.map { element ->
                val window = element.jsonObject
                LocalDateRange(
                    DateKey.parse(window.getValue("start").jsonPrimitive.content).toLocalDate(),
                    DateKey.parse(window.getValue("end").jsonPrimitive.content).toLocalDate(),
                )
            } ?: emptyList(),
        )
    }

    private fun encodeRule(rule: RecurrenceRule): JsonObject = buildJsonObject {
        when (rule) {
            is RecurrenceRule.Once -> {
                put("type", "once")
                put("date", DateKey.of(rule.date).toString())
            }
            is RecurrenceRule.Daily -> {
                put("type", "daily")
                put("interval", rule.interval)
            }
            is RecurrenceRule.Weekly -> {
                put("type", "weekly")
                put("days", JsonArray(rule.days.sortedBy { it.value }.map { kotlinx.serialization.json.JsonPrimitive(it.name) }))
            }
            is RecurrenceRule.MonthlyDay -> {
                put("type", "monthly_day")
                put("day", rule.day)
                put("interval", rule.interval)
            }
            is RecurrenceRule.YearlyGregorian -> {
                put("type", "yearly_gregorian")
                put("month", rule.month)
                put("day", rule.day)
            }
            is RecurrenceRule.YearlyHijri -> {
                put("type", "yearly_hijri")
                put("month", rule.month)
                put("day", rule.day)
            }
            is RecurrenceRule.YearlyCoptic -> {
                put("type", "yearly_coptic")
                put("month", rule.month)
                put("day", rule.day)
            }
            is RecurrenceRule.HijriMonthlyDays -> {
                put("type", "hijri_monthly_days")
                put("days", JsonArray(rule.days.map { kotlinx.serialization.json.JsonPrimitive(it) }))
            }
            is RecurrenceRule.NthWeekdayOfMonth -> {
                put("type", "nth_weekday")
                put("ordinal", rule.ordinal)
                put("dayOfWeek", rule.dayOfWeek.name)
                put("months", JsonArray(rule.months.map { kotlinx.serialization.json.JsonPrimitive(it) }))
            }
            is RecurrenceRule.LastDayOfMonth -> {
                put("type", "last_day")
                put("months", JsonArray(rule.months.map { kotlinx.serialization.json.JsonPrimitive(it) }))
            }
            is RecurrenceRule.EveryNDays -> {
                put("type", "every_n_days")
                put("anchor", DateKey.of(rule.anchor).toString())
                put("interval", rule.interval)
            }
        }
    }

    private fun decodeRule(rule: JsonObject): RecurrenceRule {
        fun int(key: String): Int = rule.getValue(key).jsonPrimitive.int
        fun text(key: String): String = rule.getValue(key).jsonPrimitive.content
        fun dates(key: String): List<LocalDate> =
            rule[key]?.jsonArray?.map { DateKey.parse(it.jsonPrimitive.content).toLocalDate() } ?: emptyList()
        fun ints(key: String): List<Int> =
            rule[key]?.jsonArray?.map { it.jsonPrimitive.int } ?: emptyList()

        return when (val type = text("type")) {
            "once" -> RecurrenceRule.Once(DateKey.parse(text("date")).toLocalDate())
            "daily" -> RecurrenceRule.Daily(int("interval"))
            "weekly" -> RecurrenceRule.Weekly(
                rule.getValue("days").jsonArray.map { DayOfWeek.valueOf(it.jsonPrimitive.content) }.toSet(),
            )
            "monthly_day" -> RecurrenceRule.MonthlyDay(int("day"), int("interval"))
            "yearly_gregorian" -> RecurrenceRule.YearlyGregorian(int("month"), int("day"))
            "yearly_hijri" -> RecurrenceRule.YearlyHijri(int("month"), int("day"))
            "yearly_coptic" -> RecurrenceRule.YearlyCoptic(int("month"), int("day"))
            "hijri_monthly_days" -> RecurrenceRule.HijriMonthlyDays(ints("days"))
            "nth_weekday" -> RecurrenceRule.NthWeekdayOfMonth(
                ordinal = int("ordinal"),
                dayOfWeek = DayOfWeek.valueOf(text("dayOfWeek")),
                months = ints("months").ifEmpty { (1..12).toList() },
            )
            "last_day" -> RecurrenceRule.LastDayOfMonth(ints("months").ifEmpty { (1..12).toList() })
            "every_n_days" -> RecurrenceRule.EveryNDays(
                anchor = DateKey.parse(text("anchor")).toLocalDate(),
                interval = int("interval"),
            )
            else -> error("Unknown recurrence type '$type' in stored schedule")
        }
    }
}
