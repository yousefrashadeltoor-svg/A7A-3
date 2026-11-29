package com.dayflow.domain.nlp

import com.dayflow.domain.calendar.DateKey
import com.dayflow.domain.calendar.TimeOfDay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month

/** What the parser understood. Everything is a hint the confirmation sheet shows before saving. */
public data class QuickAddDraft(
    public val title: String,
    public val date: LocalDate? = null,
    public val time: TimeOfDay? = null,
    public val durationMinutes: Int? = null,
    public val priority: Int? = null,
    public val tags: List<String> = emptyList(),
    public val matchedTokens: List<String> = emptyList(),
    public val leftoverUnparsed: List<String> = emptyList(),
) {
    public val isConfident: Boolean get() = title.isNotBlank() && (date != null || time != null || durationMinutes != null)
}

/**
 * Offline natural-language quick add for Arabic and English.
 *
 * A rule-based parser runs entirely on the device: no model download, no network, no latency, and
 * predictable behaviour that can be unit-tested. It is intentionally conservative — anything it does
 * not recognise stays in the title rather than being discarded, and the UI always shows the parsed
 * result for confirmation before saving.
 *
 * Arabic handling covers the dialects a user actually types: "غدًا", "بكرة", "بعد بكرة",
 * "الساعة سبعة مساءً", "٣٠ دقيقة", "بعد ١٠ دقائق".
 */
public object QuickAddParser {

    private val relativeDays: Map<String, Int> = mapOf(
        "today" to 0, "اليوم" to 0,
        "tomorrow" to 1, "غدا" to 1, "غداً" to 1, "غدًا" to 1, "بكرة" to 1,
        "day after tomorrow" to 2, "بعد غد" to 2, "بعد بكرة" to 2,
    )

    private val weekdays: Map<String, DayOfWeek> = mapOf(
        "sunday" to DayOfWeek.SUNDAY, "sun" to DayOfWeek.SUNDAY, "الأحد" to DayOfWeek.SUNDAY, "الاحد" to DayOfWeek.SUNDAY,
        "monday" to DayOfWeek.MONDAY, "mon" to DayOfWeek.MONDAY, "الاثنين" to DayOfWeek.MONDAY, "الإثنين" to DayOfWeek.MONDAY,
        "tuesday" to DayOfWeek.TUESDAY, "tue" to DayOfWeek.TUESDAY, "الثلاثاء" to DayOfWeek.TUESDAY,
        "wednesday" to DayOfWeek.WEDNESDAY, "wed" to DayOfWeek.WEDNESDAY, "الأربعاء" to DayOfWeek.WEDNESDAY,
        "thursday" to DayOfWeek.THURSDAY, "thu" to DayOfWeek.THURSDAY, "الخميس" to DayOfWeek.THURSDAY,
        "friday" to DayOfWeek.FRIDAY, "fri" to DayOfWeek.FRIDAY, "الجمعة" to DayOfWeek.FRIDAY,
        "saturday" to DayOfWeek.SATURDAY, "sat" to DayOfWeek.SATURDAY, "السبت" to DayOfWeek.SATURDAY,
    )

    private val arabicMonths: Map<String, Int> = mapOf(
        "يناير" to 1, "فبراير" to 2, "مارس" to 3, "أبريل" to 4, "ابريل" to 4, "مايو" to 5, "يونيو" to 6,
        "يوليو" to 7, "أغسطس" to 8, "اغسطس" to 8, "سبتمبر" to 9, "أكتوبر" to 10, "اكتوبر" to 10,
        "نوفمبر" to 11, "ديسمبر" to 12,
    )

    private val englishMonths: Map<String, Int> =
        Month.entries.associate { it.name.lowercase() to it.value } +
            mapOf("jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "jun" to 6, "jul" to 7, "aug" to 8, "sep" to 9, "oct" to 10, "nov" to 11, "dec" to 12, "sept" to 9)

    private val afternoonMarkers: Set<String> = setOf("pm", "p.m", "م", "مساء", "مساءً", "بعد الظهر", "عصرا", "عصرًا")
    private val morningMarkers: Set<String> = setOf("am", "a.m", "ص", "صباح", "صباحا", "صباحًا")

    private val durationHours: Set<String> = setOf("h", "hr", "hrs", "hour", "hours", "ساعة", "ساعات", "ساعه")
    private val durationMinutes: Set<String> = setOf("m", "min", "mins", "minute", "minutes", "دقيقة", "دقائق", "دقيقه", "دقايق")

    public fun parse(
        input: String,
        today: LocalDate,
        defaultHour24: Boolean = true,
    ): QuickAddDraft {
        val tokens = input.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        var date: LocalDate? = null
        var time: TimeOfDay? = null
        var duration: Int? = null
        var priority: Int? = null
        val tags = mutableListOf<String>()
        val matched = mutableListOf<String>()
        val consumed = mutableSetOf<Int>()

        fun tokenAt(index: Int): String = tokens.getOrNull(index)?.lowercase()?.trim('.', ',', '،') ?: ""

        for ((index, raw) in tokens.withIndex()) {
            if (index in consumed) continue
            val token = raw.lowercase().trim('.', ',', '،', ':', '!', '؟', '?')
            when {
                token.startsWith("#") || token.startsWith("＃") -> {
                    tags += raw.drop(1)
                    consumed += index
                    matched += raw
                }
                raw.count { it == '!' } > 0 -> {
                    priority = raw.count { it == '!' }
                    consumed += index
                    matched += raw
                }
                token in setOf("عاجل", "urgent", "asap") -> {
                    priority = maxOf(priority ?: 0, 2)
                    consumed += index
                    matched += raw
                }
                token in relativeDays -> {
                    date = today.plusDays(relativeDays.getValue(token).toLong())
                    consumed += index
                    matched += raw
                }
                token in weekdays -> {
                    val target = weekdays.getValue(token)
                    var candidate = today.plusDays(1)
                    while (candidate.dayOfWeek != target) candidate = candidate.plusDays(1)
                    date = candidate
                    consumed += index
                    matched += raw
                }
                token.toIntOrNull() != null && index + 1 < tokens.size && tokenAt(index + 1) in englishMonths + arabicMonths -> {
                    val month = (englishMonths + arabicMonths).getValue(tokenAt(index + 1))
                    date = safeDate(today.year, month, token.toInt()) ?: date
                    consumed += index
                    consumed += index + 1
                    matched += raw
                    matched += tokens[index + 1]
                }
                token.toIntOrNull() != null && index + 1 < tokens.size && tokenAt(index + 1) in durationMinutes -> {
                    duration = token.toInt()
                    consumed += index
                    consumed += index + 1
                    matched += raw
                    matched += tokens[index + 1]
                }
                token.toIntOrNull() != null && index + 1 < tokens.size && tokenAt(index + 1) in durationHours -> {
                    duration = token.toInt() * 60
                    consumed += index
                    consumed += index + 1
                    matched += raw
                    matched += tokens[index + 1]
                }
                looksLikeTime(token) -> {
                    val parsed = parseTime(token, tokens.getOrNull(index + 1)?.lowercase() ?: "")
                    if (parsed != null) {
                        time = parsed.first
                        consumed += index
                        if (parsed.second) consumed += index + 1
                        matched += raw
                        if (parsed.second) matched += tokens[index + 1]
                    }
                }
                token in setOf("at", "الساعة", "في") && index + 1 < tokens.size && looksLikeTime(tokenAt(index + 1)) -> {
                    val parsed = parseTime(tokenAt(index + 1), tokens.getOrNull(index + 2)?.lowercase() ?: "")
                    if (parsed != null) {
                        time = parsed.first
                        consumed += index
                        consumed += index + 1
                        if (parsed.second) consumed += index + 2
                        matched += raw
                    }
                }
            }
        }

        val titleTokens = tokens.filterIndexed { index, _ -> index !in consumed }
        return QuickAddDraft(
            title = titleTokens.joinToString(" ").trim(),
            date = date,
            time = time,
            durationMinutes = duration,
            priority = priority,
            tags = tags,
            matchedTokens = matched,
            leftoverUnparsed = titleTokens,
        )
    }

    private fun looksLikeTime(token: String): Boolean =
        Regex("^\\d{1,2}(:\\d{2})?$").matches(token) || Regex("^\\d{1,2}(am|pm)$").matches(token)

    /** Returns the time and whether the following token was consumed as an am/pm marker. */
    private fun parseTime(token: String, next: String): Pair<TimeOfDay, Boolean>? {
        val cleaned = token.trim('.', ',', '،')
        val withMarker = Regex("^(\\d{1,2})(am|pm)$").find(cleaned)
        if (withMarker != null) {
            val hour = withMarker.groupValues[1].toInt()
            val marker = withMarker.groupValues[2]
            return adjust(hour, 0, marker == "pm") to false
        }
        val parts = cleaned.split(':')
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        if (hour !in 0..23 || minute !in 0..59) return null
        val usesMarker = next in afternoonMarkers || next in morningMarkers
        val isPm = next in afternoonMarkers
        return if (hour <= 12 && usesMarker) adjust(hour, minute, isPm) to true else TimeOfDay(hour.coerceIn(0, 23), minute) to false
    }

    private fun adjust(hour: Int, minute: Int, isPm: Boolean): TimeOfDay {
        val hour24 = when {
            isPm && hour < 12 -> hour + 12
            !isPm && hour == 12 -> 0
            else -> hour
        }
        return TimeOfDay(hour24.coerceIn(0, 23), minute)
    }

    private fun safeDate(year: Int, month: Int, day: Int): LocalDate? = runCatching {
        val candidate = LocalDate.of(year, month, day)
        // A bare "25 December" typed in January means the coming December, not the last one.
        if (candidate.isBefore(LocalDate.now())) candidate.plusYears(1) else candidate
    }.getOrNull()

    /** Stable identity for a parsed draft, used by the confirmation sheet to detect edits. */
    public fun draftKey(draft: QuickAddDraft): String =
        "${draft.title}|${draft.date?.let(DateKey::of) ?: "-"}|${draft.time ?: "-"}|${draft.durationMinutes ?: "-"}"
}
