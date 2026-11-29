package com.dayflow.domain.occasions

import com.dayflow.domain.calendar.DateKey
import java.time.LocalDate

/** A concrete placement of an occasion on the calendar, after rules and overrides are applied. */
public data class OccasionOccurrence(
    public val definition: OccasionDefinition,
    public val start: LocalDate,
    public val endInclusive: LocalDate,
    /** True when a civil-decree override moved this occurrence from its computed date. */
    public val movedByOverride: Boolean = false,
) {
    init {
        require(!endInclusive.isBefore(start)) { "Occasion end before start for '${definition.id}'" }
    }

    public val occasionId: String get() = definition.id
    public val startKey: DateKey get() = DateKey.of(start)
    public val durationDays: Int get() = (endInclusive.toEpochDay() - start.toEpochDay()).toInt() + 1

    public fun covers(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(endInclusive)

    public fun dayIndex(date: LocalDate): Int? =
        if (covers(date)) (date.toEpochDay() - start.toEpochDay()).toInt() else null
}

/**
 * A civil correction to one occasion date, e.g. a cabinet decree moving the day off for 25 January
 * to the following Thursday.
 *
 * Overrides are keyed by the *computed* date so a decree never has to be re-entered when the rule
 * changes, and a cancelled override simply hides the occurrence.
 */
public data class OccasionOverride(
    public val occasionId: String,
    public val originalDate: LocalDate,
    public val replacementDate: LocalDate?,
    public val cancelled: Boolean = false,
    public val reason: String? = null,
    public val source: OccasionSource? = null,
) {
    init {
        require(!(cancelled && replacementDate != null)) {
            "An override cannot both cancel and move '${occasionId}' on $originalDate"
        }
        require(cancelled || replacementDate != null) {
            "An override must either cancel or provide a replacement date"
        }
    }
}
