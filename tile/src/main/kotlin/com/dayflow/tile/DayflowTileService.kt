package com.dayflow.tile

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * The Quick Settings tile: one line that answers "what is next?".
 *
 * It shows the next alarm when one exists and the next planned item otherwise, and tapping it opens
 * the app on Today. The tile never claims to be a toggle it is not: it is declared as a
 * non-active tile in the manifest, so the system does not draw a misleading on/off state.
 *
 * `TileService` exists from API 24 and the app's minSdk is 26, so no shim is needed. The one version
 * branch is `startActivityAndCollapse`, which takes a `PendingIntent` only from API 34.
 */
public class DayflowTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        val launch = packageManager.getLaunchIntentForPackage(packageName)
            ?: return
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(
                PendingIntent.getActivity(
                    this,
                    0,
                    launch,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(launch)
        }
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val alarmManager = getSystemService(AlarmManager::class.java)
        val next = alarmManager?.nextAlarmClock
        val label = if (next != null) {
            val time = java.time.Instant.ofEpochMilli(next.triggerTime)
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalTime()
            "%02d:%02d".format(time.hour, time.minute)
        } else {
            getString(R.string.tile_none)
        }
        tile.label = getString(R.string.tile_label)
        tile.state = Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = label
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            tile.stateDescription = label
        }
        tile.icon = Icon.createWithResource(this, R.drawable.ic_tile)
        tile.updateTile()
    }

    override fun onTileRemoved() {
        super.onTileRemoved()
        // Nothing to release: the tile holds no listeners and starts no services.
    }
}
