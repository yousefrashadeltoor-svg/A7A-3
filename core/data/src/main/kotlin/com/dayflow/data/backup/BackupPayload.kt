package com.dayflow.data.backup

import com.dayflow.data.db.ActivityEntity
import com.dayflow.data.db.AlarmEntity
import com.dayflow.data.db.HabitEntity
import com.dayflow.data.db.HabitLogEntity
import com.dayflow.data.db.JournalEntryEntity
import com.dayflow.data.db.NoteEntity
import com.dayflow.data.db.PersonalOccasionEntity
import com.dayflow.data.db.RoutineEntity
import com.dayflow.data.db.RoutineStepEntity
import com.dayflow.data.db.SoundAssignmentEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant

/**
 * The backup wire format.
 *
 * Separate from the Room entities on purpose: the database may add a column for its own reasons, but
 * a backup file is a contract with the user's past. Each DTO declares only what a restore needs, so
 * the format changes only when we decide it should.
 */
@Serializable
public data class BackupPayload(
    public val activity: List<ActivityDto> = emptyList(),
    public val alarm: List<AlarmDto> = emptyList(),
    public val habit: List<HabitDto> = emptyList(),
    public val habitLog: List<HabitLogDto> = emptyList(),
    public val routine: List<RoutineDto> = emptyList(),
    public val routineStep: List<RoutineStepDto> = emptyList(),
    public val note: List<NoteDto> = emptyList(),
    public val journal: List<JournalDto> = emptyList(),
    public val personalOccasion: List<PersonalOccasionDto> = emptyList(),
    public val soundAssignment: List<SoundAssignmentDto> = emptyList(),
) {
    public val totalRows: Int
        get() = activity.size + alarm.size + habit.size + habitLog.size + routine.size +
            routineStep.size + note.size + journal.size + personalOccasion.size + soundAssignment.size
}

@Serializable
public data class ActivityDto(
    val id: String, val title: String, val notes: String?, val categoryId: String?,
    val dateEpochDay: Long, val startMinute: Int?, val durationMinutes: Int, val priority: Int,
    val status: String, val recurrenceJson: String?, val isEvent: Boolean, val location: String?,
    val alarmEnabled: Boolean, val reminderMinutesBefore: Int?, val sortOrder: Int,
    val createdAt: Long, val updatedAt: Long, val completedAt: Long?, val deletedAt: Long?,
) {
    fun toEntity(): ActivityEntity = ActivityEntity(
        id, title, notes, categoryId, dateEpochDay, startMinute, durationMinutes, priority, status,
        recurrenceJson, isEvent, location, alarmEnabled, reminderMinutesBefore, sortOrder,
        Instant.ofEpochMilli(createdAt), Instant.ofEpochMilli(updatedAt),
        completedAt?.let(Instant::ofEpochMilli), deletedAt?.let(Instant::ofEpochMilli),
    )

    companion object {
        fun from(entity: ActivityEntity): ActivityDto = ActivityDto(
            entity.id, entity.title, entity.notes, entity.categoryId, entity.dateEpochDay,
            entity.startMinute, entity.durationMinutes, entity.priority, entity.status,
            entity.recurrenceJson, entity.isEvent, entity.location, entity.alarmEnabled,
            entity.reminderMinutesBefore, entity.sortOrder, entity.createdAt.toEpochMilli(),
            entity.updatedAt.toEpochMilli(), entity.completedAt?.toEpochMilli(), entity.deletedAt?.toEpochMilli(),
        )
    }
}

@Serializable
public data class AlarmDto(
    val id: String, val label: String, val requestCode: Int, val hour: Int, val minute: Int, val recurrenceJson: String,
    val enabled: Boolean, val soundJson: String?, val vibrationJson: String?, val snoozeMinutes: Int,
    val maxSnoozes: Int, val gradualVolumeSeconds: Int, val vibrate: Boolean,
    val skipNextOccurrence: Boolean, val createdAt: Long, val updatedAt: Long,
) {
    fun toEntity(): AlarmEntity = AlarmEntity(
        id, label, requestCode, hour, minute, recurrenceJson, enabled, soundJson, vibrationJson, snoozeMinutes,
        maxSnoozes, gradualVolumeSeconds, vibrate, skipNextOccurrence,
        Instant.ofEpochMilli(createdAt), Instant.ofEpochMilli(updatedAt),
    )

    companion object {
        fun from(entity: AlarmEntity): AlarmDto = AlarmDto(
            entity.id, entity.label, entity.requestCode, entity.hour, entity.minute, entity.recurrenceJson, entity.enabled,
            entity.soundJson, entity.vibrationJson, entity.snoozeMinutes, entity.maxSnoozes,
            entity.gradualVolumeSeconds, entity.vibrate, entity.skipNextOccurrence,
            entity.createdAt.toEpochMilli(), entity.updatedAt.toEpochMilli(),
        )
    }
}

@Serializable
public data class HabitDto(
    val id: String, val title: String, val emojiOrIconKey: String, val targetPerDay: Int,
    val weekdayMask: Int, val reminderMinute: Int?, val colorKey: String, val archivedAt: Long?, val createdAt: Long,
) {
    fun toEntity(): HabitEntity = HabitEntity(
        id, title, emojiOrIconKey, targetPerDay, weekdayMask, reminderMinute, colorKey,
        archivedAt?.let(Instant::ofEpochMilli), Instant.ofEpochMilli(createdAt),
    )

    companion object {
        fun from(entity: HabitEntity): HabitDto = HabitDto(
            entity.id, entity.title, entity.emojiOrIconKey, entity.targetPerDay, entity.weekdayMask,
            entity.reminderMinute, entity.colorKey, entity.archivedAt?.toEpochMilli(), entity.createdAt.toEpochMilli(),
        )
    }
}

@Serializable
public data class HabitLogDto(
    val habitId: String, val dateEpochDay: Long, val count: Int, val completed: Boolean, val loggedAt: Long,
) {
    fun toEntity(): HabitLogEntity = HabitLogEntity(habitId, dateEpochDay, count, completed, Instant.ofEpochMilli(loggedAt))

    companion object {
        fun from(entity: HabitLogEntity): HabitLogDto =
            HabitLogDto(entity.habitId, entity.dateEpochDay, entity.count, entity.completed, entity.loggedAt.toEpochMilli())
    }
}

@Serializable
public data class RoutineDto(
    val id: String, val title: String, val anchorMinute: Int, val weekdayMask: Int,
    val soundJson: String?, val archivedAt: Long?,
) {
    fun toEntity(): RoutineEntity =
        RoutineEntity(id, title, anchorMinute, weekdayMask, soundJson, archivedAt?.let(Instant::ofEpochMilli))

    companion object {
        fun from(entity: RoutineEntity): RoutineDto =
            RoutineDto(entity.id, entity.title, entity.anchorMinute, entity.weekdayMask, entity.soundJson, entity.archivedAt?.toEpochMilli())
    }
}

@Serializable
public data class RoutineStepDto(
    val id: String, val routineId: String, val title: String, val position: Int, val durationSeconds: Int,
) {
    fun toEntity(): RoutineStepEntity = RoutineStepEntity(id, routineId, title, position, durationSeconds)

    companion object {
        fun from(entity: RoutineStepEntity): RoutineStepDto =
            RoutineStepDto(entity.id, entity.routineId, entity.title, entity.position, entity.durationSeconds)
    }
}

@Serializable
public data class NoteDto(
    val id: String, val title: String, val body: String, val pinned: Boolean, val colorKey: String,
    val createdAt: Long, val updatedAt: Long, val deletedAt: Long?,
) {
    fun toEntity(): NoteEntity = NoteEntity(
        id, title, body, pinned, colorKey, Instant.ofEpochMilli(createdAt), Instant.ofEpochMilli(updatedAt),
        deletedAt?.let(Instant::ofEpochMilli),
    )

    companion object {
        fun from(entity: NoteEntity): NoteDto = NoteDto(
            entity.id, entity.title, entity.body, entity.pinned, entity.colorKey,
            entity.createdAt.toEpochMilli(), entity.updatedAt.toEpochMilli(), entity.deletedAt?.toEpochMilli(),
        )
    }
}

@Serializable
public data class JournalDto(
    val id: String, val dateEpochDay: Long, val body: String, val moodScore: Int?, val energyScore: Int?,
    val gratitude: String?, val createdAt: Long, val updatedAt: Long,
) {
    fun toEntity(): JournalEntryEntity = JournalEntryEntity(
        id, dateEpochDay, body, moodScore, energyScore, gratitude,
        Instant.ofEpochMilli(createdAt), Instant.ofEpochMilli(updatedAt),
    )

    companion object {
        fun from(entity: JournalEntryEntity): JournalDto = JournalDto(
            entity.id, entity.dateEpochDay, entity.body, entity.moodScore, entity.energyScore,
            entity.gratitude, entity.createdAt.toEpochMilli(), entity.updatedAt.toEpochMilli(),
        )
    }
}

@Serializable
public data class PersonalOccasionDto(
    val id: String, val title: String, val month: Int, val day: Int, val year: Int?,
    val category: String, val reminderDaysBefore: Int, val note: String?, val createdAt: Long,
) {
    fun toEntity(): PersonalOccasionEntity = PersonalOccasionEntity(
        id, title, month, day, year, category, reminderDaysBefore, note, Instant.ofEpochMilli(createdAt),
    )

    companion object {
        fun from(entity: PersonalOccasionEntity): PersonalOccasionDto = PersonalOccasionDto(
            entity.id, entity.title, entity.month, entity.day, entity.year, entity.category,
            entity.reminderDaysBefore, entity.note, entity.createdAt.toEpochMilli(),
        )
    }
}

@Serializable
public data class SoundAssignmentDto(
    val id: String, val scope: String, val scopeId: String?, val sourceKind: String, val sourceRef: String,
    val sourceTitle: String?, val volumeStartPercent: Int, val gradualVolumeSeconds: Int,
) {
    fun toEntity(): SoundAssignmentEntity = SoundAssignmentEntity(
        id, scope, scopeId, sourceKind, sourceRef, sourceTitle, volumeStartPercent, gradualVolumeSeconds,
    )

    companion object {
        fun from(entity: SoundAssignmentEntity): SoundAssignmentDto = SoundAssignmentDto(
            entity.id, entity.scope, entity.scopeId, entity.sourceKind, entity.sourceRef,
            entity.sourceTitle, entity.volumeStartPercent, entity.gradualVolumeSeconds,
        )
    }
}

/** The envelope written to disk: format version, digest over the payload, then the payload. */
@Serializable
public data class BackupFile(
    public val format: String = "dayflow-backup",
    public val schemaVersion: Int,
    public val appVersion: String,
    public val createdAt: String,
    public val digest: String,
    public val payload: BackupPayload,
) {
    public companion object {
        public const val CurrentSchema: Int = 1
        public val json: Json = Json { prettyPrint = true; encodeDefaults = true; ignoreUnknownKeys = false }
    }
}
