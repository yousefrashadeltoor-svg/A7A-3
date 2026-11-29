package com.dayflow.data.repo

import com.dayflow.data.db.OccasionDao
import com.dayflow.data.db.OccasionOverrideEntity
import com.dayflow.data.db.PersonalOccasionEntity
import com.dayflow.domain.calendar.HijriSettings
import com.dayflow.domain.calendar.LocalDateRange
import com.dayflow.domain.occasions.OccasionCatalogData
import com.dayflow.domain.occasions.OccasionEngine
import com.dayflow.domain.occasions.OccasionOccurrence
import com.dayflow.domain.occasions.OccasionOverride
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/**
 * Occasions, merged from three sources: the versioned catalog, the user's civil-date overrides, and
 * the user's own dates (birthdays, anniversaries).
 *
 * Overrides exist because Egypt's official holiday dates are announced by decree and are not always
 * the astronomically derived date. Storing them per year — rather than editing the catalog — keeps
 * the catalog verifiable and the user's reality correct at the same time.
 */
public class OccasionRepository(
    private val dao: OccasionDao,
    private val engine: OccasionEngine = OccasionEngine(OccasionCatalogData.entries),
    private val zoneId: String = "Africa/Cairo",
) {

    public fun observePersonal(): Flow<List<PersonalOccasionEntity>> = dao.observePersonal()

    public suspend fun occurrences(
        from: LocalDate,
        to: LocalDate,
        hijriOffsetDays: Int = 0,
        enabledIds: Set<String>? = null,
    ): List<OccasionOccurrence> {
        val settings = HijriSettings(offsetDays = hijriOffsetDays)
        val overrides = (from.year..to.year).flatMap { year -> dao.overrides(year) }
            .map { entity ->
                OccasionOverride(
                    occasionId = entity.occasionId,
                    year = entity.year,
                    movedTo = entity.movedToEpochDay?.let(LocalDate::ofEpochDay),
                    optedOut = entity.optedOut,
                    note = entity.note,
                )
            }
        return engine.occurrencesInWindow(LocalDateRange(from, to), settings, overrides, enabledIds)
    }

    public suspend fun nextOccurrence(occasionId: String, from: LocalDate, hijriOffsetDays: Int = 0): OccasionOccurrence? =
        engine.nextOccurrence(occasionId, from, HijriSettings(offsetDays = hijriOffsetDays))

    public suspend fun addPersonalOccasion(
        title: String,
        month: Int,
        day: Int,
        year: Int?,
        category: String,
        reminderDaysBefore: Int = 1,
    ): String {
        require(month in 1..12 && day in 1..31) { "Invalid month/day for a personal occasion" }
        val id = UUID.randomUUID().toString()
        dao.upsertPersonal(
            PersonalOccasionEntity(
                id = id,
                title = title.trim(),
                month = month,
                day = day,
                year = year,
                category = category,
                reminderDaysBefore = reminderDaysBefore.coerceIn(0, 30),
                note = null,
                createdAt = Instant.now(),
            ),
        )
        return id
    }

    public suspend fun deletePersonalOccasion(id: String) = dao.deletePersonal(id)

    /**
     * Records the civil decree for one year. [movedTo] null with [optedOut] true means "this year the
     * date is not observed at all" (some commemorations are suspended).
     */
    public suspend fun recordOverride(
        occasionId: String,
        year: Int,
        movedTo: LocalDate?,
        optedOut: Boolean,
        note: String?,
    ) {
        dao.upsertOverride(
            OccasionOverrideEntity(
                id = "$occasionId:$year",
                occasionId = occasionId,
                year = year,
                movedToEpochDay = movedTo?.toEpochDay(),
                optedOut = optedOut,
                note = note,
                updatedAt = Instant.now(),
            ),
        )
    }

    public val catalogVersion: String get() = OccasionCatalogData.catalogVersion

    public val zone: String get() = zoneId
}
