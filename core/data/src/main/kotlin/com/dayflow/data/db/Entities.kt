package com.dayflow.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import java.time.Instant

/**
 * The stored schema.
 *
 * Conventions that hold for every table:
 * - ids are UUID strings (stable across devices and exports) except where a natural key is meaningful;
 * - times inside a day are stored as minute-of-day integers, never as timestamps, so a DST change
 *   cannot move an activity by an hour;
 * - nothing is hard-deleted except child rows: user content carries `deletedAt` so undo is real;
 * - `createdAt`/`updatedAt` are epochs, set by the repository, never by the UI.
 */

@Entity(tableName = "activity", indices = [Index("date"), Index("status"), Index("categoryId")])
public data class ActivityEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String?,
    val categoryId: String?,
    val dateEpochDay: Long,
    val startMinute: Int?,
    val durationMinutes: Int,
    val priority: Int,
    val status: String,
    val recurrenceJson: String?,
    val isEvent: Boolean,
    val location: String?,
    val alarmEnabled: Boolean,
    val reminderMinutesBefore: Int?,
    val sortOrder: Int,
    val createdAt: Instant,
    val updatedAt: Instant,
    val completedAt: Instant?,
    val deletedAt: Instant?,
)

@Entity(tableName = "alarm", indices = [Index("enabled")])
public data class AlarmEntity(
    @PrimaryKey val id: String,
    val label: String,
    /** Stable PendingIntent request code inside the ALARM band; assigned once, never reused. */
    val requestCode: Int,
    val hour: Int,
    val minute: Int,
    val recurrenceJson: String,
    val enabled: Boolean,
    val soundJson: String?,
    val vibrationJson: String?,
    val snoozeMinutes: Int,
    val maxSnoozes: Int,
    val gradualVolumeSeconds: Int,
    val vibrate: Boolean,
    val skipNextOccurrence: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
)

@Entity(tableName = "habit")
public data class HabitEntity(
    @PrimaryKey val id: String,
    val title: String,
    val emojiOrIconKey: String,
    val targetPerDay: Int,
    val weekdayMask: Int,
    val reminderMinute: Int?,
    val colorKey: String,
    val archivedAt: Instant?,
    val createdAt: Instant,
)

@Entity(tableName = "habit_log", primaryKeys = ["habitId", "dateEpochDay"], indices = [Index("habitId")])
public data class HabitLogEntity(
    val habitId: String,
    val dateEpochDay: Long,
    val count: Int,
    val completed: Boolean,
    val loggedAt: Instant,
)

@Entity(tableName = "routine")
public data class RoutineEntity(
    @PrimaryKey val id: String,
    val title: String,
    val anchorMinute: Int,
    val weekdayMask: Int,
    val soundJson: String?,
    val archivedAt: Instant?,
)

@Entity(
    tableName = "routine_step",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("routineId")],
)
public data class RoutineStepEntity(
    @PrimaryKey val id: String,
    val routineId: String,
    val title: String,
    val position: Int,
    val durationSeconds: Int,
)

@Entity(tableName = "note", indices = [Index("updatedAt")])
public data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val pinned: Boolean,
    val colorKey: String,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deletedAt: Instant?,
)

@Entity(tableName = "journal_entry", indices = [Index("dateEpochDay", unique = true)])
public data class JournalEntryEntity(
    @PrimaryKey val id: String,
    val dateEpochDay: Long,
    val body: String,
    val moodScore: Int?,
    val energyScore: Int?,
    val gratitude: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

@Entity(tableName = "occasion_override", indices = [Index("occasionId", "year", unique = true)])
public data class OccasionOverrideEntity(
    @PrimaryKey val id: String,
    val occasionId: String,
    val year: Int,
    /** Moved date (ISO epoch day) when the civil decree shifts the holiday, else null. */
    val movedToEpochDay: Long?,
    val optedOut: Boolean,
    val note: String?,
    val updatedAt: Instant,
)

@Entity(tableName = "personal_occasion", indices = [Index("month"), Index("day")])
public data class PersonalOccasionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val month: Int,
    val day: Int,
    val year: Int?,
    val category: String,
    val reminderDaysBefore: Int,
    val note: String?,
    val createdAt: Instant,
)

@Entity(tableName = "sound_assignment")
public data class SoundAssignmentEntity(
    @PrimaryKey val id: String,
    val scope: String,
    val scopeId: String?,
    val sourceKind: String,
    val sourceRef: String,
    val sourceTitle: String?,
    val volumeStartPercent: Int,
    val gradualVolumeSeconds: Int,
)

@Entity(tableName = "theme_state")
public data class ThemeStateEntity(
    @PrimaryKey val key: String,
    val value: String,
    val updatedAt: Instant,
)

@Entity(tableName = "review_snapshot")
public data class ReviewSnapshotEntity(
    @PrimaryKey val id: String,
    val periodKind: String,
    val periodStartEpochDay: Long,
    val periodEndEpochDay: Long,
    val compositeScore: Double,
    val payloadJson: String,
    val generatedAt: Instant,
    val modelVersion: String,
)

@Entity(tableName = "widget_config")
public data class WidgetConfigEntity(
    @PrimaryKey val widgetId: String,
    val instanceId: Int,
    val configJson: String,
    val updatedAt: Instant,
)

@Entity(tableName = "diagnostic_event", indices = [Index("occurredAt")])
public data class DiagnosticEventEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val message: String,
    val payloadJson: String?,
    val occurredAt: Instant,
)

/** Room type converters. Every conversion is total: a null never silently becomes a default. */
public object Converters {
    @TypeConverter @JvmStatic public fun instantToEpoch(value: Instant?): Long? = value?.toEpochMilli()

    @TypeConverter @JvmStatic public fun epochToInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)
}
