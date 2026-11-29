package com.dayflow.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * The single database. One file, one WAL, one backup unit.
 *
 * `exportSchema = true` is not optional here: the exported JSON is committed under `schemas/` so a
 * schema change is visible in review, and migrations are written against a diff rather than a guess.
 *
 * Migration policy (documented in docs/DATA_MODEL.md): a released version never changes schema
 * without a migration; destructive fallback is disabled in every build type, because losing a
 * user's journal to a version bump is not an acceptable failure mode.
 */
@Database(
    entities = [
        ActivityEntity::class,
        AlarmEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        RoutineEntity::class,
        RoutineStepEntity::class,
        NoteEntity::class,
        JournalEntryEntity::class,
        OccasionOverrideEntity::class,
        PersonalOccasionEntity::class,
        SoundAssignmentEntity::class,
        ThemeStateEntity::class,
        ReviewSnapshotEntity::class,
        WidgetConfigEntity::class,
        DiagnosticEventEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
public abstract class DayflowDatabase : RoomDatabase() {
    public abstract fun activityDao(): ActivityDao
    public abstract fun alarmDao(): AlarmDao
    public abstract fun habitDao(): HabitDao
    public abstract fun routineDao(): RoutineDao
    public abstract fun noteDao(): NoteDao
    public abstract fun journalDao(): JournalDao
    public abstract fun occasionDao(): OccasionDao
    public abstract fun soundDao(): SoundDao
    public abstract fun themeStateDao(): ThemeStateDao
    public abstract fun reviewDao(): ReviewDao
    public abstract fun widgetConfigDao(): WidgetConfigDao
    public abstract fun diagnosticDao(): DiagnosticDao

    public companion object {
        public const val Name: String = "dayflow.db"
    }
}
