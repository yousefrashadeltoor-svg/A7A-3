package com.dayflow.domain.sounds

/** The three legitimate sources of a sound, in the order the picker shows them. */
public sealed interface SoundSource {
    public val displayKey: String

    /** A file shipped inside DAYFLOW, with a documented licence. */
    public data class Bundled(
        public val soundId: String,
    ) : SoundSource {
        override val displayKey: String get() = soundId
    }

    /**
     * A ringtone, notification or alarm sound installed on the device.
     *
     * Referenced by URI and never copied: the manufacturer's tones stay the manufacturer's. If the
     * URI disappears (uninstall, SD card removed) the assignment falls back with a visible warning.
     */
    public data class Device(
        public val uri: String,
        public val title: String,
        public val kind: DeviceSoundKind,
    ) : SoundSource {
        override val displayKey: String get() = "device:$uri"
    }

    /** A user file. Either referenced by a persisted URI or copied into app storage. */
    public data class Imported(
        public val uri: String,
        public val displayName: String,
        public val copiedIntoLibrary: Boolean,
        public val sizeBytes: Long?,
    ) : SoundSource {
        override val displayKey: String get() = "imported:$uri"
    }
}

public enum class DeviceSoundKind {
    RINGTONE,
    NOTIFICATION,
    ALARM,
}

/** The twelve sound families the bundled library is organised into. */
public enum class SoundCategory(
    public val targetMinimum: Int,
    public val labelKey: String,
) {
    CLASSIC_ALARM(12, "sound.category.classic_alarm"),
    PREMIUM_DIGITAL(12, "sound.category.premium_digital"),
    GENTLE_WAKE(12, "sound.category.gentle_wake"),
    STRONG_REMINDER(10, "sound.category.strong_reminder"),
    STUDY(10, "sound.category.study"),
    WORKOUT(10, "sound.category.workout"),
    NATURE_AMBIENT(12, "sound.category.nature_ambient"),
    NOTIFICATION(14, "sound.category.notification"),
    OCCASION(8, "sound.category.occasion"),
    SEASONAL(6, "sound.category.seasonal"),
    CALM_MELODIC(10, "sound.category.calm_melodic"),
    MODERN_POP(8, "sound.category.modern_pop"),
    ;

    public companion object {
        /** The library target from the product brief; the manifest validator reports against it. */
        public val bundledTarget: Int get() = entries.sumOf { it.targetMinimum }
    }
}

/**
 * Licence record for one audio file. Every bundled sound must carry one — the validator fails the
 * build if a file ships without a resolvable licence, which is the only honest way to ship audio.
 */
public data class SoundLicense(
    public val id: String,
    public val title: String,
    public val creator: String,
    public val sourceUrl: String,
    public val licenseName: String,
    public val licenseUrl: String,
    public val retrievedOn: String,
    public val modifications: String,
    /** True only when the licence permits redistribution of the file inside a paid or free app. */
    public val redistributionPermitted: Boolean,
    public val attributionRequired: Boolean,
) {
    init {
        require(id.isNotBlank()) { "Licence id must not be blank" }
        require(sourceUrl.startsWith("https://")) { "Licence '$id' needs an https source URL" }
        require(licenseUrl.startsWith("https://")) { "Licence '$id' needs an https licence URL" }
    }
}

/** One bundled sound as shipped. Display names live in the string catalogue under `sound.<id>.name`. */
public data class BundledSound(
    public val id: String,
    public val category: SoundCategory,
    public val fileName: String,
    public val durationMillis: Int,
    public val licenseId: String,
    public val integratedLufs: Double,
    public val sampleRateHz: Int,
    public val channels: Int,
) {
    init {
        require(id.matches(Regex("[a-z0-9_]+"))) { "Sound id must be snake_case, got '$id'" }
        require(fileName.endsWith(".ogg") || fileName.endsWith(".opus")) {
            "Bundled audio must be OGG/Opus for size and minSdk compatibility, got '$fileName'"
        }
        require(durationMillis in 250..120_000) { "Sound '$id' has an implausible duration: ${durationMillis}ms" }
    }

    public val nameKey: String get() = "sound.$id.name"
}

/**
 * Inheritance for sound assignment: global default, then per category, then per item.
 *
 * Resolving outside-in means a user can set one alarm tone for everything and override a single
 * study session without repeating the choice fifteen times.
 */
public enum class SoundScope {
    GLOBAL,
    ALARM,
    ACTIVITY_CATEGORY,
    ACTIVITY,
    STUDY,
    WORKOUT,
    BREAK,
    WATER,
    BEDTIME,
    WAKE_UP,
    DAILY_SUMMARY,
    REVIEW,
    OCCASION_CATEGORY,
}

public data class SoundAssignment(
    public val scope: SoundScope,
    /** Null for [SoundScope.GLOBAL]; otherwise the category or entity id. */
    public val scopeId: String?,
    public val source: SoundSource,
    public val volumeStartPercent: Int = 60,
    public val gradualVolumeSeconds: Int = 20,
) {
    init {
        require(volumeStartPercent in 0..100) { "Start volume must be 0..100" }
        require(gradualVolumeSeconds in 0..120) { "Gradual volume must be 0..120 seconds" }
    }
}

/** Resolves the assignment chain for a concrete sound slot. */
public class SoundAssignments(assignments: List<SoundAssignment>) {

    private val byScope: Map<Pair<SoundScope, String?>, SoundAssignment> =
        assignments.associateBy { it.scope to it.scopeId }

    public fun resolve(slot: SoundScope, slotId: String? = null): SoundAssignment? {
        byScope[slot to slotId]?.let { return it }
        if (slot == SoundScope.ACTIVITY || slot == SoundScope.STUDY || slot == SoundScope.WORKOUT) {
            byScope[SoundScope.ACTIVITY_CATEGORY to null]?.let { return it }
        }
        return byScope[SoundScope.GLOBAL to null]
    }

    public companion object {
        /** Documented default: the first bundled classic alarm, at a moderate fixed volume. */
        public fun default(soundId: String): SoundAssignments = SoundAssignments(
            listOf(
                SoundAssignment(
                    scope = SoundScope.GLOBAL,
                    scopeId = null,
                    source = SoundSource.Bundled(soundId),
                    volumeStartPercent = 100,
                    gradualVolumeSeconds = 0,
                ),
            ),
        )
    }
}
