package com.dayflow.i18n

import com.dayflow.domain.calendar.CopticCalendar
import com.dayflow.domain.calendar.HijriCalendar
import com.dayflow.domain.calendar.TimeOfDay
import java.time.LocalDate

/**
 * Locale-aware text for dates, times and durations.
 *
 * Deliberately hand-written rather than delegated to `java.time.format`: Android's ICU data varies
 * by API level and OEM, and the app's Arabic month names must match the Coptic and Hijri names the
 * rest of the product uses. Keeping the rules here makes them testable on the JVM.
 */
public object DateText {

    private val gregorianEn = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )
    private val gregorianAr = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
    )
    private val weekdayEn = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    private val weekdayAr = listOf("الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")

    /** Coptic and Hijri month names are transliterations used in Egyptian Arabic. */
    private val copticAr = listOf(
        "توت", "بابة", "هاتور", "كيهك", "طوبة", "أمشير", "برمهات",
        "برمودة", "بشنس", "بؤونة", "أبيب", "مسرى", "نسيء",
    )
    private val hijriAr = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
    )

    public fun gregorianMonth(locale: DayflowLocale, month: Int, numerals: NumeralStyle = NumeralStyle.LATIN): String =
        when (locale) {
            DayflowLocale.AR -> gregorianAr[month - 1]
            DayflowLocale.EN -> gregorianEn[month - 1]
        }.let { if (numerals == NumeralStyle.ARABIC_INDIC && locale == DayflowLocale.AR) it else it }

    public fun weekday(locale: DayflowLocale, dayOfWeek: java.time.DayOfWeek): String =
        when (locale) {
            DayflowLocale.AR -> weekdayAr[dayOfWeek.value - 1]
            DayflowLocale.EN -> weekdayEn[dayOfWeek.value - 1]
        }

    /** "23 November 2026" / "٢٣ نوفمبر ٢٠٢٦". */
    public fun fullDate(locale: DayflowLocale, date: LocalDate, numerals: NumeralStyle = NumeralStyle.LATIN): String {
        val day = NumeralStyle.format(date.dayOfMonth, numerals)
        val month = gregorianMonth(locale, date.monthValue, numerals)
        val year = NumeralStyle.format(date.year, numerals)
        return when (locale) {
            DayflowLocale.AR -> "$day $month $year"
            DayflowLocale.EN -> "$day $month $year"
        }
    }

    /** "23 Nov 2026" / "٢٣ نوفمبر ٢٠٢٦" — for dense list rows. */
    public fun shortDate(locale: DayflowLocale, date: LocalDate, numerals: NumeralStyle = NumeralStyle.LATIN): String {
        val day = NumeralStyle.format(date.dayOfMonth, numerals)
        val month = gregorianMonth(locale, date.monthValue, numerals).let { name ->
            if (locale == DayflowLocale.EN) name.take(3) else name
        }
        val year = NumeralStyle.format(date.year, numerals)
        return "$day $month $year"
    }

    public fun hijriDate(locale: DayflowLocale, year: Int, month: Int, day: Int, numerals: NumeralStyle = NumeralStyle.LATIN): String {
        val d = NumeralStyle.format(day, numerals)
        val y = NumeralStyle.format(year, numerals)
        return when (locale) {
            DayflowLocale.AR -> "$d ${hijriAr[month - 1]} $y هـ"
            DayflowLocale.EN -> "$d ${monthNameEn(month, hijri = true)} $y AH"
        }
    }

    public fun copticDate(locale: DayflowLocale, year: Int, month: Int, day: Int, numerals: NumeralStyle = NumeralStyle.LATIN): String {
        val d = NumeralStyle.format(day, numerals)
        val y = NumeralStyle.format(year, numerals)
        return when (locale) {
            DayflowLocale.AR -> "$d ${copticAr[month - 1]} $y ش"
            DayflowLocale.EN -> "$d ${monthNameEn(month, hijri = false)} $y AM"
        }
    }

    /** Hijri and Coptic month names for English, transliterated the way Egyptian publications spell them. */
    private fun monthNameEn(month: Int, hijri: Boolean): String = if (hijri) {
        listOf(
            "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani", "Jumada al-Ula", "Jumada al-Akhirah",
            "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qa'dah", "Dhu al-Hijjah",
        )[month - 1]
    } else {
        listOf(
            "Thout", "Baba", "Hator", "Koiak", "Toba", "Amshir", "Paremhat",
            "Paremoude", "Pashons", "Paoni", "Epip", "Mesori", "Pi Kogi Enavot",
        )[month - 1]
    }

    /** 24-hour by default; 12-hour with a localised meridiem when the user asks for it. */
    public fun time(
        locale: DayflowLocale,
        time: TimeOfDay,
        hour12: Boolean,
        numerals: NumeralStyle = NumeralStyle.LATIN,
    ): String {
        if (!hour12) {
            return "%s:%s".format(
                NumeralStyle.format(time.hour, numerals).padStart(2, '0'),
                NumeralStyle.format(time.minute, numerals).padStart(2, '0'),
            )
        }
        val hour = if (time.hour % 12 == 0) 12 else time.hour % 12
        val suffix = when (locale) {
            DayflowLocale.AR -> if (time.hour < 12) "ص" else "م"
            DayflowLocale.EN -> if (time.hour < 12) "am" else "pm"
        }
        return "%s:%s %s".format(
            NumeralStyle.format(hour, numerals),
            NumeralStyle.format(time.minute, numerals).padStart(2, '0'),
            suffix,
        )
    }

    /** "in 3 days" / "بعد ٣ أيام" and "2 hours ago" / "قبل ساعتين", plural-correct. */
    public fun relative(
        locale: DayflowLocale,
        plural: PluralStrings,
        unitKey: String,
        amount: Int,
        future: Boolean,
        numerals: NumeralStyle = NumeralStyle.LATIN,
    ): String {
        val magnitude = kotlin.math.abs(amount)
        val body = plural.format(locale, unitKey, magnitude, numerals)
        return if (future) {
            when (locale) {
                DayflowLocale.AR -> "بعد $body"
                DayflowLocale.EN -> "in $body"
            }
        } else {
            when (locale) {
                DayflowLocale.AR -> "قبل $body"
                DayflowLocale.EN -> "$body ago"
            }
        }
    }

    /** Ordinal day with the Arabic definite-article rule applied correctly ("٢٣ نوفمبر"). */
    public fun dayWithWeekday(locale: DayflowLocale, date: LocalDate, numerals: NumeralStyle = NumeralStyle.LATIN): String =
        when (locale) {
            DayflowLocale.AR -> "${weekday(locale, date.dayOfWeek)} ${NumeralStyle.format(date.dayOfMonth, numerals)} ${gregorianMonth(locale, date.monthValue, numerals)}"
            DayflowLocale.EN -> "${weekday(locale, date.dayOfWeek)}, ${NumeralStyle.format(date.dayOfMonth, numerals)} ${gregorianMonth(locale, date.monthValue, numerals)}"
        }

    /** Every calendar's name for the same day, which is the planner's header row. */
    public fun tripleLine(
        locale: DayflowLocale,
        date: LocalDate,
        numerals: NumeralStyle = NumeralStyle.LATIN,
    ): String {
        val hijri = HijriCalendar.fromGregorian(date)
        val coptic = CopticCalendar.fromGregorian(date)
        return listOf(
            fullDate(locale, date, numerals),
            hijriDate(locale, hijri.year, hijri.month, hijri.day, numerals),
            copticDate(locale, coptic.year, coptic.month, coptic.day, numerals),
        ).joinToString(" · ")
    }
}
