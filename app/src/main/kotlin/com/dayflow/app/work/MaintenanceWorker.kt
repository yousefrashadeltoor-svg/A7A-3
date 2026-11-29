package com.dayflow.app.work

import android.content.Context
import android.content.Intent
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.dayflow.app.alarm.AlarmCoordinator
import com.dayflow.app.widgets.WidgetRefreshReceiver
import com.dayflow.data.db.DayflowDatabase
import com.dayflow.data.repo.ActivityRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.Duration
import java.time.ZonedDateTime

/**
 * The only periodic job in the app.
 *
 * It does four bounded things once a day: reconcile alarms (belt and braces after boot), purge
 * soft-deleted rows past the retention window, trim diagnostics and review snapshots, and ask the
 * widgets to redraw. It never touches the network and never wakes more than once a day; the initial
 * delay targets 04:10 local, which is after the midnight date rollover and before the earliest alarms
 * most people set, and the request requires the battery not to be low.
 */
@HiltWorker
public class MaintenanceWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val coordinator: AlarmCoordinator,
    private val activities: ActivityRepository,
    private val database: DayflowDatabase,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = runCatching {
        coordinator.reconcileAll()
        activities.purgeDeletedOlderThan(RetentionDays)
        val cutoff = java.time.Instant.now().minusSeconds(90L * 86_400)
        database.diagnosticDao().purgeBefore(cutoff)
        database.reviewDao().purgeBefore(cutoff)
        applicationContext.sendBroadcast(
            Intent(WidgetRefreshReceiver.ActionRefresh).setPackage(packageName),
        )
        Result.success()
    }.getOrElse { Result.retry() }

    public companion object {
        private const val RetentionDays = 30
        private const val WorkName = "dayflow-maintenance"

        /** Schedules the daily job for the next 04:10 local, then every 24 hours. */
        public fun schedule(context: Context) {
            val now = ZonedDateTime.now()
            var next = now.withHour(4).withMinute(10).withSecond(0).withNano(0)
            if (!next.isAfter(now)) next = next.plusDays(1)
            val initialDelay = Duration.between(now, next)
            val request = PeriodicWorkRequestBuilder<MaintenanceWorker>(Duration.ofDays(1))
                .setInitialDelay(initialDelay)
                .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WorkName, ExistingPeriodicWorkPolicy.UPDATE, request)
        }
    }
}
