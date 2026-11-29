package com.dayflow.data.repo

import com.dayflow.data.db.AlarmDao
import com.dayflow.data.db.AlarmEntity
import com.dayflow.data.schedule.RecurrenceCodec
import com.dayflow.domain.recurrence.RecurrenceRule
import com.dayflow.domain.recurrence.ScheduleSpec
import com.dayflow.domain.scheduling.RequestCodeAllocator
import com.dayflow.domain.scheduling.TriggerOwner
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

public data class AlarmDraft(
    public val id: String? = null,
    public val label: String = "",
    public val hour: Int,
    public val minute: Int,
    public val recurrence: RecurrenceRule,
    public val enabled: Boolean = true,
    public val soundJson: String? = null,
    public val vibrationJson: String? = null,
    public val snoozeMinutes: Int = 5,
    public val maxSnoozes: Int = 3,
    public val gradualVolumeSeconds: Int = 20,
    public val vibrate: Boolean = true,
)

/**
 * Alarm persistence.
 *
 * The repository is deliberately unaware of `AlarmManager`: saving an alarm and scheduling it are
 * separate steps, performed in that order by the caller, so a scheduling failure can never leave the
 * database claiming an alarm exists that the system was never told about.
 */
public class AlarmRepository(
    private val dao: AlarmDao,
    private val clock: () -> Instant = { Instant.now() },
) {

    public fun observeAll(): Flow<List<AlarmEntity>> = dao.observeAll()

    public suspend fun enabled(): List<AlarmEntity> = dao.enabled()

    public suspend fun byId(id: String): AlarmEntity? = dao.byId(id)

    public suspend fun save(draft: AlarmDraft): String {
        require(draft.hour in 0..23 && draft.minute in 0..59) { "Alarm time out of range" }
        val now = clock()
        val id = draft.id ?: UUID.randomUUID().toString()
        val existing = draft.id?.let { dao.byId(it) }
        val requestCode = existing?.requestCode ?: allocateRequestCode()
        val spec = ScheduleSpec(recurrence = draft.recurrence, time = null, floating = true)
        dao.upsert(
            AlarmEntity(
                id = id,
                label = draft.label.trim(),
                requestCode = requestCode,
                hour = draft.hour,
                minute = draft.minute,
                recurrenceJson = RecurrenceCodec.encodeSpec(spec),
                enabled = draft.enabled,
                soundJson = draft.soundJson,
                vibrationJson = draft.vibrationJson,
                snoozeMinutes = draft.snoozeMinutes.coerceIn(1, 60),
                maxSnoozes = draft.maxSnoozes.coerceIn(0, 10),
                gradualVolumeSeconds = draft.gradualVolumeSeconds.coerceIn(0, 120),
                vibrate = draft.vibrate,
                skipNextOccurrence = existing?.skipNextOccurrence ?: false,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
            ),
        )
        return id
    }

    /**
     * Allocates a request code inside the alarm band, skipping codes that are already in use.
     *
     * The band is 10,000 wide and the app is unlikely to ever hold that many alarms; if it does, the
     * allocation fails loudly rather than silently reusing a code and cancelling another alarm.
     */
    private suspend fun allocateRequestCode(): Int {
        val band = RequestCodeAllocator.rangeFor(TriggerOwner.ALARM)
        val used = dao.allRequestCodes().toSet()
        for (slot in 0 until (band.last - band.first + 1)) {
            val candidate = band.first + slot
            if (candidate !in used) return candidate
        }
        error("The alarm request-code band is exhausted")
    }

    public suspend fun setEnabled(id: String, enabled: Boolean) = dao.setEnabled(id, enabled, clock())

    public suspend fun skipNext(id: String) = dao.setSkipNext(id, true, clock())

    public suspend fun clearSkipNext(id: String) = dao.setSkipNext(id, false, clock())

    public suspend fun delete(id: String) = dao.delete(id)

    public fun scheduleOf(alarm: AlarmEntity): ScheduleSpec = RecurrenceCodec.decodeSpec(alarm.recurrenceJson)
}
