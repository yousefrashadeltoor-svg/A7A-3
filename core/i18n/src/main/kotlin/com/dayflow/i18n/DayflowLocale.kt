package com.dayflow.i18n

/** The two authored languages. There is no machine translation at runtime, ever. */
public enum class DayflowLocale(
    public val tag: String,
    public val isRtl: Boolean,
) {
    AR("ar", true),
    EN("en", false),
    ;

    public val other: DayflowLocale get() = if (this == AR) EN else AR

    public companion object {
        public val Default: DayflowLocale = AR

        /** Resolves a BCP-47 tag by language only; region does not change authored strings. */
        public fun fromTag(tag: String?): DayflowLocale? =
            tag?.substringBefore('-')?.lowercase()?.let { language ->
                entries.firstOrNull { it.tag == language }
            }

        /**
         * The locale to use, in priority order: the user's explicit choice, then the system
         * language if we speak it, then Arabic (the primary market's language).
         */
        public fun resolve(explicitTag: String?, systemTags: List<String>): DayflowLocale =
            fromTag(explicitTag) ?: systemTags.firstNotNullOfOrNull(::fromTag) ?: Default
    }
}
