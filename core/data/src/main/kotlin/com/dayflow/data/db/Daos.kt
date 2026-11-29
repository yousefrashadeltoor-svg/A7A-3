package com.dayflow.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
public interface ActivityDao {
    @Query(
        """
        SELECT * FROM activity
        WHERE deletedAt IS NULL AND dateEpochDay BETWEEN :fromDay AND :toDay
        ORDER BY dateEpochDay, sortOrder, startMinute IS NULL, startMinute
        """,
    )
    public fun observeRange(fromDay: Long, toDay: Long): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activity WHERE id = :id AND deletedAt IS NULL")
    public suspend fun byId(id: String): ActivityEntity?

    @Query(
        """
        SELECT * FROM activity
        WHERE deletedAt IS NULL AND status = 'OPEN' AND dateEpochDay <= :day
        ORDER BY dateEpochDay, priority DESC, sortOrder
        """,
    )
    public suspend fun openUpTo(day: Long): List<ActivityEntity>

    @Query("SELECT COUNT(*) FROM activity WHERE deletedAt IS NULL AND dateEpochDay = :day AND status = 'DONE'")
    public suspend fun completedOn(day: Long): Int

    @Query("SELECT COUNT(*) FROM activity WHERE deletedAt IS NULL AND dateEpochDay = :day")
    public suspend fun plannedOn(day: Long): Int

    @Upsert public suspend fun upsert(activity: ActivityEntity)

    @Upsert public suspend fun upsertAll(activities: List<ActivityEntity>)

    /** Soft delete: the row stays so undo and the review history both remain honest. */
    @Query("UPDATE activity SET deletedAt = :at, updatedAt = :at WHERE id = :id")
    public suspend fun softDelete(id: String, at: java.time.Instant)

    @Query("UPDATE activity SET deletedAt = NULL, updatedAt = :at WHERE id = :id")
    public suspend fun restore(id: String, at: java.time.Instant)

    @Query("UPDATE activity SET status = :status, completedAt = :at, updatedAt = :at WHERE id = :id")
    public suspend fun setStatus(id: String, status: String, at: java.time.Instant)

    @Query("DELETE FROM activity WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    public suspend fun purgeDeletedBefore(before: java.time.Instant)

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM activity WHERE dateEpochDay = :day AND deletedAt IS NULL")
    public suspend fun maxSortOrder(day: Long): Int

    @Query("SELECT * FROM activity")
    public suspend fun all(): List<ActivityEntity>

    @Query("DELETE FROM activity")
    public suspend fun clear()
}

@Dao
public interface AlarmDao {
    @Query("SELECT * FROM alarm ORDER BY hour, minute")
    public fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarm WHERE enabled = 1 ORDER BY hour, minute")
    public suspend fun enabled(): List<AlarmEntity>

    @Query("SELECT * FROM alarm WHERE id = :id")
    public suspend fun byId(id: String): AlarmEntity?

    @Upsert public suspend fun upsert(alarm: AlarmEntity)

    @Query("UPDATE alarm SET enabled = :enabled, updatedAt = :at WHERE id = :id")
    public suspend fun setEnabled(id: String, enabled: Boolean, at: java.time.Instant)

    @Query("UPDATE alarm SET skipNextOccurrence = :skip, updatedAt = :at WHERE id = :id")
    public suspend fun setSkipNext(id: String, skip: Boolean, at: java.time.Instant)

    @Query("DELETE FROM alarm WHERE id = :id")
    public suspend fun delete(id: String)

    @Query("SELECT * FROM alarm")
    public suspend fun all(): List<AlarmEntity>

    @Query("SELECT requestCode FROM alarm")
    public suspend fun allRequestCodes(): List<Int>

    @Query("DELETE FROM alarm")
    public suspend fun clear()
}

@Dao
public interface HabitDao {
    @Query("SELECT * FROM habit WHERE archivedAt IS NULL ORDER BY createdAt")
    public fun observeActive(): Flow<List<HabitEntity>>

    @Upsert public suspend fun upsert(habit: HabitEntity)

    @Query("SELECT * FROM habit_log WHERE dateEpochDay = :day")
    public fun observeLogs(day: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_log WHERE dateEpochDay = :day")
    public suspend fun logsOn(day: Long): List<HabitLogEntity>

    @Upsert public suspend fun upsertLog(log: HabitLogEntity)

    @Query("SELECT * FROM habit_log WHERE habitId = :habitId ORDER BY dateEpochDay DESC LIMIT :limit")
    public suspend fun logsFor(habitId: String, limit: Int): List<HabitLogEntity>

    @Query("SELECT * FROM habit")
    public suspend fun all(): List<HabitEntity>

    @Query("SELECT * FROM habit_log")
    public suspend fun allLogs(): List<HabitLogEntity>

    @Query("DELETE FROM habit")
    public suspend fun clear()

    @Query("DELETE FROM habit_log")
    public suspend fun clearLogs()
}

@Dao
public interface RoutineDao {
    @Query("SELECT * FROM routine WHERE archivedAt IS NULL")
    public fun observeAll(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routine_step WHERE routineId = :routineId ORDER BY position")
    public suspend fun steps(routineId: String): List<RoutineStepEntity>

    @Upsert public suspend fun upsert(routine: RoutineEntity)

    @Upsert public suspend fun upsertSteps(steps: List<RoutineStepEntity>)

    @Query("DELETE FROM routine_step WHERE routineId = :routineId")
    public suspend fun clearSteps(routineId: String)

    @Query("SELECT * FROM routine")
    public suspend fun all(): List<RoutineEntity>

    @Query("SELECT * FROM routine_step")
    public suspend fun allSteps(): List<RoutineStepEntity>

    @Query("DELETE FROM routine")
    public suspend fun clear()

    @Query("DELETE FROM routine_step")
    public suspend fun clearSteps()

    @Transaction
    public suspend fun replaceSteps(routineId: String, steps: List<RoutineStepEntity>) {
        clearSteps(routineId)
        upsertSteps(steps)
    }
}

@Dao
public interface NoteDao {
    @Query("SELECT * FROM note WHERE deletedAt IS NULL ORDER BY pinned DESC, updatedAt DESC")
    public fun observeAll(): Flow<List<NoteEntity>>

    @Upsert public suspend fun upsert(note: NoteEntity)

    @Query("UPDATE note SET deletedAt = :at, updatedAt = :at WHERE id = :id")
    public suspend fun softDelete(id: String, at: java.time.Instant)

    @Query("SELECT * FROM note")
    public suspend fun all(): List<NoteEntity>

    @Query("DELETE FROM note")
    public suspend fun clear()
}

@Dao
public interface JournalDao {
    @Query("SELECT * FROM journal_entry ORDER BY dateEpochDay DESC")
    public fun observeAll(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entry WHERE dateEpochDay = :day")
    public suspend fun forDay(day: Long): JournalEntryEntity?

    @Upsert public suspend fun upsert(entry: JournalEntryEntity)

    @Query("SELECT * FROM journal_entry WHERE dateEpochDay BETWEEN :fromDay AND :toDay")
    public suspend fun range(fromDay: Long, toDay: Long): List<JournalEntryEntity>

    @Query("SELECT * FROM journal_entry")
    public suspend fun all(): List<JournalEntryEntity>

    @Query("DELETE FROM journal_entry")
    public suspend fun clear()
}

@Dao
public interface OccasionDao {
    @Query("SELECT * FROM occasion_override WHERE year = :year")
    public suspend fun overrides(year: Int): List<OccasionOverrideEntity>

    @Upsert public suspend fun upsertOverride(override: OccasionOverrideEntity)

    @Query("SELECT * FROM personal_occasion ORDER BY month, day")
    public fun observePersonal(): Flow<List<PersonalOccasionEntity>>

    @Upsert public suspend fun upsertPersonal(occasion: PersonalOccasionEntity)

    @Query("DELETE FROM personal_occasion WHERE id = :id")
    public suspend fun deletePersonal(id: String)

    @Query("SELECT * FROM personal_occasion")
    public suspend fun allPersonal(): List<PersonalOccasionEntity>

    @Query("DELETE FROM personal_occasion")
    public suspend fun clearPersonal()
}

@Dao
public interface SoundDao {
    @Query("SELECT * FROM sound_assignment")
    public fun observeAll(): Flow<List<SoundAssignmentEntity>>

    @Query("SELECT * FROM sound_assignment")
    public suspend fun all(): List<SoundAssignmentEntity>

    @Upsert public suspend fun upsert(assignment: SoundAssignmentEntity)

    @Query("DELETE FROM sound_assignment WHERE id = :id")
    public suspend fun delete(id: String)
}

@Dao
public interface ThemeStateDao {
    @Query("SELECT * FROM theme_state")
    public fun observeAll(): Flow<List<ThemeStateEntity>>

    @Query("SELECT value FROM theme_state WHERE key = :key")
    public suspend fun value(key: String): String?

    @Upsert public suspend fun put(state: ThemeStateEntity)
}

@Dao
public interface ReviewDao {
    @Query("SELECT * FROM review_snapshot WHERE periodKind = :kind ORDER BY periodStartEpochDay DESC")
    public fun observe(kind: String): Flow<List<ReviewSnapshotEntity>>

    @Query("SELECT * FROM review_snapshot WHERE periodStartEpochDay = :start AND periodKind = :kind")
    public suspend fun find(kind: String, start: Long): ReviewSnapshotEntity?

    @Upsert public suspend fun upsert(snapshot: ReviewSnapshotEntity)

    @Query("DELETE FROM review_snapshot WHERE generatedAt < :before")
    public suspend fun purgeBefore(before: java.time.Instant)
}

@Dao
public interface WidgetConfigDao {
    @Query("SELECT * FROM widget_config")
    public suspend fun all(): List<WidgetConfigEntity>

    @Upsert public suspend fun upsert(config: WidgetConfigEntity)

    @Query("DELETE FROM widget_config WHERE widgetId = :widgetId AND instanceId = :instanceId")
    public suspend fun delete(widgetId: String, instanceId: Int)
}

@Dao
public interface DiagnosticDao {
    @Query("SELECT * FROM diagnostic_event ORDER BY occurredAt DESC LIMIT :limit")
    public fun observeRecent(limit: Int): Flow<List<DiagnosticEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insert(event: DiagnosticEventEntity)

    @Query("DELETE FROM diagnostic_event WHERE occurredAt < :before")
    public suspend fun purgeBefore(before: java.time.Instant)
}
