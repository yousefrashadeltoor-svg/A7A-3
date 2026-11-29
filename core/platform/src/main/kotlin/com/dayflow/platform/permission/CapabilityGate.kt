package com.dayflow.platform.permission

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat

/** A capability the app needs, with the exact remedy the UI should offer. */
public enum class Capability(
    public val labelKey: String,
    public val explanationKey: String,
    public val blocking: Boolean,
) {
    EXACT_ALARMS("capability.exact_alarms", "capability.exact_alarms.explain", true),
    NOTIFICATIONS("capability.notifications", "capability.notifications.explain", true),
    FULL_SCREEN_INTENT("capability.full_screen", "capability.full_screen.explain", false),
    BATTERY_UNRESTRICTED("capability.battery", "capability.battery.explain", false),
    DND_ACCESS("capability.dnd", "capability.dnd.explain", false),
    AUDIO_PERMISSION("capability.audio", "capability.audio.explain", false),
}

public data class CapabilityStatus(
    public val capability: Capability,
    public val granted: Boolean,
)

/**
 * One place that answers "can this phone do what the user asked for?".
 *
 * Every alarm surface consults this rather than catching failures after the fact, so the user sees
 * "allow exact alarms" instead of an alarm that never rings.
 */
public class CapabilityGate(private val context: Context) {

    public fun status(capability: Capability): CapabilityStatus = CapabilityStatus(capability, isGranted(capability))

    public fun statuses(): List<CapabilityStatus> = Capability.entries.map(::status)

    public fun isGranted(capability: Capability): Boolean = when (capability) {
        Capability.EXACT_ALARMS -> exactAlarmsGranted()
        Capability.NOTIFICATIONS -> notificationsGranted()
        Capability.FULL_SCREEN_INTENT -> fullScreenIntentGranted()
        Capability.BATTERY_UNRESTRICTED -> batteryUnrestricted()
        Capability.DND_ACCESS -> dndAccessGranted()
        Capability.AUDIO_PERMISSION -> audioPermissionGranted()
    }

    private fun exactAlarmsGranted(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
        } else {
            true
        }

    private fun notificationsGranted(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            context.getSystemService(NotificationManager::class.java)?.areNotificationsEnabled() != false
        }

    private fun fullScreenIntentGranted(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            context.getSystemService(NotificationManager::class.java)?.canUseFullScreenIntent() == true
        } else {
            true
        }

    private fun batteryUnrestricted(): Boolean =
        context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) == true

    private fun dndAccessGranted(): Boolean =
        context.getSystemService(NotificationManager::class.java)?.isNotificationPolicyAccessGranted == true

    private fun audioPermissionGranted(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }

    /** Settings intents the UI can launch to fix each capability. */
    public fun settingsIntent(capability: Capability): android.content.Intent = when (capability) {
        Capability.EXACT_ALARMS ->
            android.content.Intent(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
                } else {
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                },
                Uri.parse("package:${context.packageName}"),
            )
        Capability.NOTIFICATIONS ->
            android.content.Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        Capability.FULL_SCREEN_INTENT ->
            android.content.Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${context.packageName}"))
        Capability.BATTERY_UNRESTRICTED ->
            android.content.Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
        Capability.DND_ACCESS -> android.content.Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
        Capability.AUDIO_PERMISSION ->
            android.content.Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
    }.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)

    public fun missingBlocking(): List<CapabilityStatus> = statuses().filter { !it.granted && it.capability.blocking }
}
