package com.dayflow.domain.review

/**
 * Holds any narrative to the numbers it claims to describe.
 *
 * Every integer in the text must exist in the metric snapshot. That single check is what allows an
 * optional on-device language model to rephrase a report safely: if the model changes "68%" to "72%"
 * — or invents a week it never saw — the output is discarded and the template narrator is used
 * instead. The same check guards the template bank itself, so a phrase that quotes a stale value
 * fails in tests rather than in front of a user.
 */
public object NarrativeValidator {

    public data class Result(
        public val valid: Boolean,
        public val unexpectedNumbers: List<Int>,
        public val checkedNumbers: Int,
    )

    public fun validate(narrative: String, allowed: Set<Int>): Result {
        val numbers = extractNumbers(narrative)
        val unexpected = numbers.filter { it !in allowed }
        return Result(valid = unexpected.isEmpty(), unexpectedNumbers = unexpected, checkedNumbers = numbers.size)
    }

    /**
     * Extracts Western and Arabic-Indic digits.
     *
     * Arabic-Indic digits are normalised because the Arabic narrative may be rendered with either
     * numeral style (a user setting), and the check must survive that choice.
     */
    public fun extractNumbers(text: String): List<Int> {
        val normalised = StringBuilder(text.length)
        for (character in text) {
            val mapped = when (character) {
                in '\u0660'..'\u0669' -> ('0' + (character - '\u0660'))
                in '\u06F0'..'\u06F9' -> ('0' + (character - '\u06F0'))
                else -> character
            }
            normalised.append(mapped)
        }
        return Regex("\\d+")
            .findAll(normalised)
            .mapNotNull { it.value.toIntOrNull() }
            .toList()
    }
}
