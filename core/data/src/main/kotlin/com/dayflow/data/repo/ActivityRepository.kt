package com.dayflow.data.repo

import com.dayflow.data.db.ActivityDao
import com.dayflow.data.db.ActivityEntity
import com.dayflow.data.schedule.RecurrenceCodec
import com.dayflow.domain.calendar.DateKey
import com.dayflow.domain.recurrence.ScheduleSpec
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** A task or a calendar event, as the UI edits it. */
public data class ActivityDraft(
    public val id: String? = null,
    public val title: String,
    public val notes: String? = null,
    public val categoryId: String? = null,
    public val date: LocalDate,
    public val startMinuteOfDay: Int? = null,
    public val durationMinutes: Int = 30,
    public val priority: Int = 1,
    public val isEvent: Boolean = false,
    public val location: String? = null,
    public val schedule: ScheduleSpec? = null,
    public val alarmEnabled: Boolean = false,
    public val reminderMinutesBefore: Int? = 10,
)

public enum class ActivityStatus { OPEN, DONE, SKIPPED, POSTPONED }

/**
 * Writes for activities.
 *
 * Two rules are enforced here rather than in a ViewModel, because every entry point (quick add,
 * planner, widget, shortcut, notification action) must obey them:
 *
 * 1. every mutation sets `updatedAt` from one clock, so the reconciler can trust the ordering;
 * 2. deleting is a soft delete with the timestamp returned, which is what makes undo a one-line
 *    operation rather than a discarded feature.
 */
public class ActivityRepository(
    private val dao: ActivityDao,
    private val clock: () -> Instant = { Instant.now() },
) {

    public fun observeDay(date: LocalDate): Flow<List<ActivityEntity>> =
        dao.observeRange(date.toEpochDay(), date.toEpochDay())

    public fun observeRange(from: LocalDate, to: LocalDate): Flow<List<ActivityEntity>> =
        dao.observeRange(from.toEpochDay(), to.toEpochDay())

    public suspend fun openUpTo(date: LocalDate): List<ActivityEntity> = dao.openUpTo(date.toEpochDay())

    public suspend fun save(draft: ActivityDraft): String {
        require(draft.title.isNotBlank()) { "An activity needs a title" }
        val now = clock()
        val existing = draft.id?.let { dao.byId(it) }
        val id = draft.id ?: UUID.randomUUID().toString()
        dao.upsert(
            ActivityEntity(
                id = id,
                title = draft.title.trim(),
                notes = draft.notes,
                categoryId = draft.categoryId,
                dateEpochDay = draft.date.toEpochDay(),
                startMinute = draft.startMinuteOfDay,
                durationMinutes = draft.durationMinutes.coerceIn(5, 24 * 60),
                priority = draft.priority.coerceIn(0, 3),
                status = existing?.status ?: ActivityStatus.OPEN.name,
                recurrenceJson = draft.schedule?.let(RecurrenceCodec::encodeSpec),
                isEvent = draft.isEvent,
                location = draft.location,
                alarmEnabled = draft.alarmEnabled,
                reminderMinutesBefore = draft.reminderMinutesBefore,
                sortOrder = existing?.sortOrder ?: dao.maxSortOrder(draft.date.toEpochDay()) + 1,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
                completedAt = existing?.completedAt,
                deletedAt = null,
            ),
        )
        return id
    }

    public suspend fun complete(id: String) = dao.setStatus(id, ActivityStatus.DONE.name, clock())

    public suspend fun reopen(id: String) = dao.setStatus(id, ActivityStatus.OPEN.name, clock())

    /** Returns the deletion instant so the snackbar can offer a real undo. */
    public suspend fun delete(id: String): Instant {
        val at = clock()
        dao.softDelete(id, at)
        return at
    }

    public suspend fun undoDelete(id: String) = dao.restore(id, clock())

    public suspend fun purgeDeletedOlderThan(days: Int) =
        dao.purgeDeletedBefore(clock().minusSeconds(days * 86_400L))

    /** Moves an open item to today, which is the planner's most-used gesture. */
    public suspend fun moveToToday(id: String, today: LocalDate) {
        val existing = dao.byId(id) ?: return
        val now = clock()
        dao.upsert(
            existing.copy(
                dateEpochDay = today.toEpochDay(),
                updatedAt = now,
                sortOrder = dao.maxSortOrder(today.toEpochDay()) + 1,
            ),
        )
    }

    public suspend fun dayKey(id: String): DateKey? =
        dao.byId(id)?.let { DateKey.of(LocalDate.ofEpochDay(it.dateEpochDay)) }
}
