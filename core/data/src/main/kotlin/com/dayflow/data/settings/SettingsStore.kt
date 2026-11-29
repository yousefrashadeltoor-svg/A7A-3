package com.dayflow.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dayflow.domain.astro.PrayerMethod
import com.dayflow.domain.decor.DecorIntensity
import com.dayflow.domain.review.ReviewTone
import com.dayflow.i18n.DayflowLocale
import com.dayflow.i18n.NumeralStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.ZoneId

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "dayflow_settings")

/**
 * Every user-visible preference, in one place.
 *
 * Preferences are read as a stream, so a change to the language or theme applies immediately without
 * a restart. Nothing here is derived from a BuildConfig flag: the shipped binary is identical for
 * every install.
 */
public class SettingsStore(private val context: Context) {

    public data class Snapshot(
        public val localeTag: String?,
        public val numerals: NumeralStyle,
        public val weekStart: DayOfWeek,
        public val hour12: Boolean,
        public val themeId: String,
        public val followSystemDark: Boolean,
        public val hijriOffsetDays: Int,
        public val prayerMethod: PrayerMethod,
        public val latitude: Double,
        public val longitude: Double,
        public val zoneId: String,
        public val decorIntensity: DecorIntensity,
        public val seasonalIcons: Boolean,
        public val reviewTone: ReviewTone,
        public val notificationsEnabled: Boolean,
        public val occasionNotifications: Boolean,
        public val quietHoursStart: Int,
        public val quietHoursEnd: Int,
        public val onboardingDone: Boolean,
        public val wakingMinutesPerDay: Int,
        public val seasonAutomation: Boolean,
    ) {
        public val locale: DayflowLocale get() = DayflowLocale.fromTag(localeTag) ?: DayflowLocale.Default
        public val zone: ZoneId get() = ZoneId.of(zoneId)
    }

    private object Keys {
        val locale = stringPreferencesKey("locale")
        val numerals = stringPreferencesKey("numerals")
        val weekStart = stringPreferencesKey("week_start")
        val hour12 = booleanPreferencesKey("hour12")
        val themeId = stringPreferencesKey("theme_id")
        val followSystemDark = booleanPreferencesKey("follow_system_dark")
        val hijriOffset = intPreferencesKey("hijri_offset_days")
        val prayerMethod = stringPreferencesKey("prayer_method")
        val latitude = stringPreferencesKey("latitude")
        val longitude = stringPreferencesKey("longitude")
        val zoneId = stringPreferencesKey("zone_id")
        val decorIntensity = stringPreferencesKey("decor_intensity")
        val seasonalIcons = booleanPreferencesKey("seasonal_icons")
        val reviewTone = stringPreferencesKey("review_tone")
        val notifications = booleanPreferencesKey("notifications_enabled")
        val occasionNotifications = booleanPreferencesKey("occasion_notifications")
        val quietStart = intPreferencesKey("quiet_start")
        val quietEnd = intPreferencesKey("quiet_end")
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val wakingMinutes = intPreferencesKey("waking_minutes")
        val seasonAutomation = booleanPreferencesKey("season_automation")
    }

    public val flow: Flow<Snapshot> = context.settingsDataStore.data.map(::toSnapshot)

    public suspend fun snapshot(): Snapshot = toSnapshot(context.settingsDataStore.data.first())

    private fun toSnapshot(preferences: Preferences): Snapshot = Snapshot(
        localeTag = preferences[Keys.locale],
        numerals = preferences[Keys.numerals]?.let { runCatching { NumeralStyle.valueOf(it) }.getOrNull() } ?: NumeralStyle.LATIN,
        weekStart = preferences[Keys.weekStart]?.let { runCatching { DayOfWeek.valueOf(it) }.getOrNull() } ?: DayOfWeek.SATURDAY,
        hour12 = preferences[Keys.hour12] ?: true,
        themeId = preferences[Keys.themeId] ?: "aurora_dawn",
        followSystemDark = preferences[Keys.followSystemDark] ?: true,
        hijriOffsetDays = preferences[Keys.hijriOffset] ?: 0,
        prayerMethod = preferences[Keys.prayerMethod]?.let { runCatching { PrayerMethod.valueOf(it) }.getOrNull() } ?: PrayerMethod.EGYPTIAN,
        latitude = preferences[Keys.latitude]?.toDoubleOrNull() ?: 30.0444,
        longitude = preferences[Keys.longitude]?.toDoubleOrNull() ?: 31.2357,
        zoneId = preferences[Keys.zoneId] ?: "Africa/Cairo",
        decorIntensity = preferences[Keys.decorIntensity]?.let { runCatching { DecorIntensity.valueOf(it) }.getOrNull() } ?: DecorIntensity.STANDARD,
        seasonalIcons = preferences[Keys.seasonalIcons] ?: false,
        reviewTone = preferences[Keys.reviewTone]?.let { runCatching { ReviewTone.valueOf(it) }.getOrNull() } ?: ReviewTone.BALANCED,
        notificationsEnabled = preferences[Keys.notifications] ?: true,
        occasionNotifications = preferences[Keys.occasionNotifications] ?: true,
        quietHoursStart = preferences[Keys.quietStart] ?: (22 * 60 + 30),
        quietHoursEnd = preferences[Keys.quietEnd] ?: (7 * 60),
        onboardingDone = preferences[Keys.onboardingDone] ?: false,
        wakingMinutesPerDay = preferences[Keys.wakingMinutes] ?: (16 * 60),
        seasonAutomation = preferences[Keys.seasonAutomation] ?: true,
    )

    public suspend fun setLocale(tag: String?) = edit { it[Keys.locale] = tag.orEmpty() }

    public suspend fun setNumerals(style: NumeralStyle) = edit { it[Keys.numerals] = style.name }

    public suspend fun setWeekStart(day: DayOfWeek) = edit { it[Keys.weekStart] = day.name }

    public suspend fun setHour12(enabled: Boolean) = edit { it[Keys.hour12] = enabled }

    public suspend fun setTheme(themeId: String) = edit { it[Keys.themeId] = themeId }

    public suspend fun setFollowSystemDark(enabled: Boolean) = edit { it[Keys.followSystemDark] = enabled }

    public suspend fun setHijriOffset(days: Int) = edit { it[Keys.hijriOffset] = days.coerceIn(-3, 3) }

    public suspend fun setPrayerMethod(method: PrayerMethod) = edit { it[Keys.prayerMethod] = method.name }

    public suspend fun setLocation(latitude: Double, longitude: Double) = edit {
        it[Keys.latitude] = latitude.toString()
        it[Keys.longitude] = longitude.toString()
    }

    public suspend fun setZone(zoneId: String) = edit { it[Keys.zoneId] = zoneId }

    public suspend fun setDecorIntensity(intensity: DecorIntensity) = edit { it[Keys.decorIntensity] = intensity.name }

    public suspend fun setSeasonalIcons(enabled: Boolean) = edit { it[Keys.seasonalIcons] = enabled }

    public suspend fun setReviewTone(tone: ReviewTone) = edit { it[Keys.reviewTone] = tone.name }

    public suspend fun setNotificationsEnabled(enabled: Boolean) = edit { it[Keys.notifications] = enabled }

    public suspend fun setOccasionNotifications(enabled: Boolean) = edit { it[Keys.occasionNotifications] = enabled }

    public suspend fun setQuietHours(startMinute: Int, endMinute: Int) = edit {
        it[Keys.quietStart] = startMinute.coerceIn(0, 1439)
        it[Keys.quietEnd] = endMinute.coerceIn(0, 1439)
    }

    public suspend fun setOnboardingDone() = edit { it[Keys.onboardingDone] = true }

    public suspend fun setWakingMinutes(minutes: Int) = edit { it[Keys.wakingMinutes] = minutes.coerceIn(240, 1440) }

    public suspend fun setSeasonAutomation(enabled: Boolean) = edit { it[Keys.seasonAutomation] = enabled }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.settingsDataStore.edit(block)
    }
}
