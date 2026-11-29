package com.dayflow.app.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import com.dayflow.data.settings.SettingsStore
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Redraws widgets after the events that change what they show.
 *
 * Widgets are event-driven: no periodic polling, no hourly wake-ups. A theme change, a language
 * change, midnight, a completed task or a rescheduled alarm all post this broadcast, and every live
 * widget instance redraws once.
 */
@AndroidEntryPoint
public class WidgetRefreshReceiver : BroadcastReceiver() {

    @Inject public lateinit var settings: SettingsStore

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                // The settings read warms the cache the Glance composition needs; the update itself is
                // per-provider, which is why the generated providers all expose the same contract.
                settings.snapshot()
                WidgetProviders.all.forEach { provider ->
                    runCatching { provider.updateAll(context) }
                }
            } finally {
                pending.finish()
            }
        }
    }

    public companion object {
        public const val ActionRefresh: String = "com.dayflow.app.action.REFRESH_WIDGETS"
    }
}
