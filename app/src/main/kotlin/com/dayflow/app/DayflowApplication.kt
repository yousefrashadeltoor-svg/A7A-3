package com.dayflow.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.dayflow.app.work.MaintenanceWorker
import com.dayflow.platform.notification.NotificationChannels
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * The process entry point.
 *
 * Deliberately quiet: it creates notification channels (an idempotent, cheap operation the platform
 * requires before any notification can be posted), installs the WorkManager factory, and enqueues the
 * single daily maintenance job. The enqueue is `ExistingPeriodicWorkPolicy.UPDATE` on a fixed unique
 * name, so a cold start from a notification tap costs one no-op call rather than a reschedule loop.
 * Alarms themselves are never rescheduled here: that is the boot/time-change receiver's job.
 */
@HiltAndroidApp
public class DayflowApplication : Application(), Configuration.Provider {

    @Inject public lateinit var workerFactory: HiltWorkerFactory

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensure(this)
        MaintenanceWorker.schedule(this)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(if (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) android.util.Log.DEBUG else android.util.Log.WARN)
            .build()
}
