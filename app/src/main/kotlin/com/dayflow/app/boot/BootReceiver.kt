package com.dayflow.app.boot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dayflow.app.alarm.AlarmCoordinator
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Restores every scheduled trigger after the events that invalidate them.
 *
 * `AlarmManager` forgets everything across a reboot, a time change, a time-zone change and an app
 * update. Each of those broadcasts lands here and runs the same reconciler the app uses, which is the
 * only way to guarantee that "the alarm did not ring after I restarted my phone" cannot happen.
 */
@AndroidEntryPoint
public class BootReceiver : BroadcastReceiver() {

    @Inject public lateinit var coordinator: AlarmCoordinator

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            -> Unit
            else -> return
        }
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val summary = coordinator.reconcileAll()
                if (summary.exactAlarmPermissionMissing) {
                    // The permission can be revoked while the app is not running; the settings screen
                    // and the diagnostics card both explain how to restore it.
                    android.util.Log.w("BootReceiver", "Exact-alarm permission is missing; alarms cannot be scheduled")
                }
            } finally {
                pending.finish()
            }
        }
    }
}
