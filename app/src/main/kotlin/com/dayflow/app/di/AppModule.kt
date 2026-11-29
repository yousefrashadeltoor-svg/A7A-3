package com.dayflow.app.di

import android.content.Context
import com.dayflow.data.db.DayflowDatabase
import com.dayflow.data.repo.AlarmRepository
import com.dayflow.data.settings.SettingsStore
import com.dayflow.platform.alarm.AlarmPlanner
import com.dayflow.platform.alarm.AlarmScheduling
import com.dayflow.platform.alarm.ExactAlarmScheduler
import com.dayflow.platform.alarm.RingPlayer
import com.dayflow.platform.notification.DayflowNotifications
import com.dayflow.platform.permission.CapabilityGate
import com.dayflow.platform.policy.NotificationPolicy
import com.dayflow.platform.sound.SoundResolver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.Binds
import dagger.hilt.InstallIn as HiltInstallIn
import kotlinx.coroutines.flow.first
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
public abstract class AlarmBindingModule {
    @Binds
    @Singleton
    public abstract fun bindAlarmScheduling(coordinator: com.dayflow.app.alarm.AlarmCoordinator): AlarmScheduling
}

@Module
@InstallIn(SingletonComponent::class)
public object AppModule {

    @Provides
    @Singleton
    public fun exactAlarmScheduler(@ApplicationContext context: Context): ExactAlarmScheduler =
        ExactAlarmScheduler(context)

    @Provides
    @Singleton
    public fun alarmPlanner(
        alarmRepository: AlarmRepository,
        settingsStore: SettingsStore,
    ): AlarmPlanner = AlarmPlanner(alarmRepository) {
        // The zone is read per call rather than cached: a time-zone change must take effect on the
        // very next reconcile, and the settings store is the only writer.
        kotlinx.coroutines.runBlocking { settingsStore.snapshot().zone }
    }

    @Provides
    @Singleton
    public fun ringPlayer(@ApplicationContext context: Context): RingPlayer = RingPlayer(context)

    @Provides
    @Singleton
    public fun notifications(@ApplicationContext context: Context): DayflowNotifications =
        DayflowNotifications(context)

    @Provides
    @Singleton
    public fun capabilityGate(@ApplicationContext context: Context): CapabilityGate = CapabilityGate(context)

    @Provides
    @Singleton
    public fun soundResolver(
        @ApplicationContext context: Context,
        database: DayflowDatabase,
    ): SoundResolver = SoundResolver(context, database.soundDao().let { dao ->
        kotlinx.coroutines.runBlocking { dao.all() }
    })

    @Provides
    public fun notificationPolicy(settings: SettingsStore): NotificationPolicy {
        val snapshot = kotlinx.coroutines.runBlocking { settings.flow.first() }
        return NotificationPolicy(snapshot.quietHoursStart, snapshot.quietHoursEnd, snapshot.zone)
    }
}
