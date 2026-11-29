package com.dayflow.i18n

/**
 * CLDR plural categories for Arabic and English.
 *
 * Arabic has six categories and English two, and Arabic uses *both* the zero and the two category,
 * which is why a naive `count == 1 ? one : other` produces the "٣ يوم" and "٢ يوم" errors that make an
 * Arabic app feel translated. The rules below are CLDR's integer rules for `ar` and `en`.
 */
public enum class PluralCategory {
    ZERO,
    ONE,
    TWO,
    FEW,
    MANY,
    OTHER,
}

public object PluralRules {

    public fun select(locale: DayflowLocale, count: Int): PluralCategory = when (locale) {
        DayflowLocale.EN -> if (count == 1) PluralCategory.ONE else PluralCategory.OTHER
        DayflowLocale.AR -> selectArabic(count)
    }

    /**
     * CLDR `ar` integer rules:
     * 0 → zero; 1 → one; 2 → two; 3–10 → few; 11–99 → many; 100+ → other (with 0/1/2 mod 100
     * handled first, which CLDR expresses through the `n % 100` conditions).
     */
    public fun selectArabic(count: Int): PluralCategory {
        val n = kotlin.math.abs(count)
        val mod100 = n % 100
        return when {
            n == 0 -> PluralCategory.ZERO
            n == 1 -> PluralCategory.ONE
            n == 2 -> PluralCategory.TWO
            mod100 in 3..10 -> PluralCategory.FEW
            mod100 in 11..99 -> PluralCategory.MANY
            else -> PluralCategory.OTHER
        }
    }

    /** The categories a locale actually uses, for the string-parity check. */
    public fun categories(locale: DayflowLocale): Set<PluralCategory> = when (locale) {
        DayflowLocale.EN -> setOf(PluralCategory.ONE, PluralCategory.OTHER)
        DayflowLocale.AR -> PluralCategory.entries.toSet()
    }
}

/**
 * Plural-aware lookup.
 *
 * A catalogue key looks like `calendar.days`, with variants `calendar.days.one`, `.two`, `.few`,
 * `.many`, `.other`. [format] substitutes `%d` with the localised numeral, so the caller never has
 * to concatenate a number onto a noun.
 */
public class PluralStrings(private val lookup: (String) -> String?) {

    public fun format(locale: DayflowLocale, key: String, count: Int, numerals: NumeralStyle = NumeralStyle.LATIN): String {
        val category = PluralRules.select(locale, count)
        val suffix = category.name.lowercase()
        val template = lookup("$key.$suffix") ?: lookup("$key.other") ?: lookup(key)
            ?: error("Missing plural string '$key' for ${locale.tag}")
        return template.replace("%d", NumeralStyle.format(count, numerals))
    }
}
