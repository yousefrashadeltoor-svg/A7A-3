package com.dayflow.i18n

/** Numeral style is a user setting; Arabic-Indic digits are offered but not imposed. */
public enum class NumeralStyle {
    LATIN,
    ARABIC_INDIC,
    ;

    public companion object {
        public fun format(value: Int, style: NumeralStyle): String = when (style) {
            LATIN -> value.toString()
            ARABIC_INDIC -> value.toString().map { digit ->
                if (digit in '0'..'9') ('\u0660' + (digit - '0')) else digit
            }.joinToString("")
        }

        public fun format(value: Long, style: NumeralStyle): String =
            if (value in Int.MIN_VALUE..Int.MAX_VALUE) format(value.toInt(), style) else value.toString()

        /** Parses either digit set, so a user can type in the style they read. */
        public fun parse(text: String): Int? {
            val normalised = text.map { character ->
                when (character) {
                    in '\u0660'..'\u0669' -> '0' + (character - '\u0660')
                    in '\u06F0'..'\u06F9' -> '0' + (character - '\u06F0')
                    else -> character
                }
            }.joinToString("")
            return normalised.trim().toIntOrNull()
        }
    }
}
