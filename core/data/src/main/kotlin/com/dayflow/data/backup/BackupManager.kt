package com.dayflow.data.backup

import androidx.room.withTransaction
import com.dayflow.data.db.DayflowDatabase
import kotlinx.serialization.encodeToString
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.time.Instant

/**
 * Export and import of everything the user created.
 *
 * Guarantees, in order of importance:
 *
 * 1. **Nothing is lost on a failed import.** The whole restore runs inside one Room transaction; a
 *    digest mismatch, a newer schema or a decode error leaves the existing database untouched.
 * 2. **A damaged file is detected, not half-applied.** The digest covers the exact payload text.
 * 3. **Preferences are excluded.** Theme, language and location describe *this phone*; restoring a
 *    backup on another device must not change them.
 * 4. **Soft-deleted rows travel too.** An undo that was still available before the export is still
 *    available after the restore.
 */
public class BackupManager(private val database: DayflowDatabase) {

    public data class ImportResult(
        public val success: Boolean,
        public val message: String,
        public val counts: Map<String, Int> = emptyMap(),
    )

    public suspend fun exportTo(output: OutputStream, appVersion: String): BackupFile {
        val payload = BackupPayload(
            activity = database.activityDao().all().map(ActivityDto::from),
            alarm = database.alarmDao().all().map(AlarmDto::from),
            habit = database.habitDao().all().map(HabitDto::from),
            habitLog = database.habitDao().allLogs().map(HabitLogDto::from),
            routine = database.routineDao().all().map(RoutineDto::from),
            routineStep = database.routineDao().allSteps().map(RoutineStepDto::from),
            note = database.noteDao().all().map(NoteDto::from),
            journal = database.journalDao().all().map(JournalDto::from),
            personalOccasion = database.occasionDao().allPersonal().map(PersonalOccasionDto::from),
            soundAssignment = database.soundDao().all().map(SoundAssignmentDto::from),
        )
        val payloadText = BackupFile.json.encodeToString(BackupPayload.serializer(), payload)
        val file = BackupFile(
            schemaVersion = BackupFile.CurrentSchema,
            appVersion = appVersion,
            createdAt = Instant.now().toString(),
            digest = sha256(payloadText),
            payload = payload,
        )
        output.write(BackupFile.json.encodeToString(BackupFile.serializer(), file).toByteArray(Charsets.UTF_8))
        output.flush()
        return file
    }

    public suspend fun importFrom(input: InputStream, appVersion: String): ImportResult {
        val text = input.readBytes().toString(Charsets.UTF_8)
        val file = runCatching { BackupFile.json.decodeFromString(BackupFile.serializer(), text) }
            .getOrElse { return ImportResult(false, "The file is not a DAYFLOW backup, or it is damaged.") }

        if (file.format != "dayflow-backup") {
            return ImportResult(false, "The file is not a DAYFLOW backup.")
        }
        if (file.schemaVersion > BackupFile.CurrentSchema) {
            return ImportResult(
                false,
                "This backup was written by DAYFLOW ${file.appVersion}; update the app before restoring it.",
            )
        }
        val recomputed = sha256(BackupFile.json.encodeToString(BackupPayload.serializer(), file.payload))
        if (recomputed != file.digest) {
            return ImportResult(false, "The backup is damaged: its digest does not match its contents.")
        }

        val payload = file.payload
        val counts = mapOf(
            "activity" to payload.activity.size,
            "alarm" to payload.alarm.size,
            "habit" to payload.habit.size,
            "habitLog" to payload.habitLog.size,
            "routine" to payload.routine.size,
            "routineStep" to payload.routineStep.size,
            "note" to payload.note.size,
            "journal" to payload.journal.size,
            "personalOccasion" to payload.personalOccasion.size,
            "soundAssignment" to payload.soundAssignment.size,
        )

        return runCatching {
            database.withTransaction {
                replaceAll(payload)
            }
            ImportResult(true, "Restored ${counts.values.sum()} rows from DAYFLOW ${file.appVersion}.", counts)
        }.getOrElse { failure ->
            ImportResult(false, "Restore failed and nothing was changed: ${failure.message ?: "unknown error"}")
        }
    }

    private suspend fun replaceAll(payload: BackupPayload) {
        database.activityDao().clear()
        database.alarmDao().clear()
        database.habitDao().clearLogs()
        database.habitDao().clear()
        database.routineDao().clearSteps()
        database.routineDao().clear()
        database.noteDao().clear()
        database.journalDao().clear()
        database.occasionDao().clearPersonal()
        database.soundDao().all().forEach { database.soundDao().delete(it.id) }

        // Parents before children: routines before steps, habits before logs.
        payload.routine.forEach { database.routineDao().upsert(it.toEntity()) }
        payload.routineStep.forEach { database.routineDao().upsertSteps(listOf(it.toEntity())) }
        payload.habit.forEach { database.habitDao().upsert(it.toEntity()) }
        payload.habitLog.forEach { database.habitDao().upsertLog(it.toEntity()) }
        payload.activity.forEach { database.activityDao().upsert(it.toEntity()) }
        payload.alarm.forEach { database.alarmDao().upsert(it.toEntity()) }
        payload.note.forEach { database.noteDao().upsert(it.toEntity()) }
        payload.journal.forEach { database.journalDao().upsert(it.toEntity()) }
        payload.personalOccasion.forEach { database.occasionDao().upsertPersonal(it.toEntity()) }
        payload.soundAssignment.forEach { database.soundDao().upsert(it.toEntity()) }
    }

    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    public companion object {
        public const val FileExtension: String = "dayflow"
        public const val MimeType: String = "application/json"
        public const val SuggestedFileName: String = "dayflow-backup.dayflow"
    }
}
