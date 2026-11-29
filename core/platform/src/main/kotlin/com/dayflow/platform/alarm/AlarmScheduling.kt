package com.dayflow.platform.alarm

import java.time.Instant

/**
 * The alarm operations a feature screen may perform.
 *
 * Declared as an interface in the platform module and implemented by the app, because scheduling
 * needs concrete intents and the feature modules must not depend on the app. Screens talk to this
 * contract; the single implementation is the only code that touches `AlarmManager`.
 */
public interface AlarmScheduling {

    public data class Result(
        public val scheduled: Int,
        public val cancelled: Int,
        public val exactAlarmPermissionMissing: Boolean,
        public val next: Instant?,
    )

    public suspend fun reconcileAll(): Result

    public suspend fun snooze(alarmId: String, minutes: Int): Boolean

    public suspend fun dismiss(alarmId: String)
}
