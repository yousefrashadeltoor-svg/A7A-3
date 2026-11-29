package com.dayflow.platform.sound

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.media.RingtoneManager
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.dayflow.data.db.SoundAssignmentEntity
import com.dayflow.domain.sounds.DeviceSoundKind
import com.dayflow.domain.sounds.SoundSource
import java.io.File

/**
 * Turns a stored assignment into something playable, and enumerates what may be chosen.
 *
 * Three sources, in this order in the picker: DAYFLOW's own licensed library, the device's sounds and
 * the user's imported files. The device's tones are referenced by URI and never copied — bundling a
 * manufacturer's tone would be both a licence problem and a lie about whose sound it is.
 */
public class SoundResolver(
    private val context: Context,
    private val assignments: List<SoundAssignmentEntity>,
) {

    public sealed interface Resolved {
        public data class Playable(
            public val uri: Uri,
            public val displayName: String,
            public val fromBundledLibrary: Boolean,
        ) : Resolved

        /** The URI is gone (uninstalled app, removed SD card). The caller must fall back and warn. */
        public data class Missing(public val reference: String) : Resolved

        public data object None : Resolved
    }

    public fun resolve(scope: String, scopeId: String?): Resolved {
        val entity = assignments.firstOrNull { it.scope == scope && it.scopeId == scopeId }
            ?: assignments.firstOrNull { it.scope == "GLOBAL" }
            ?: return Resolved.None
        val reference = entity.sourceRef
        return when (entity.sourceKind) {
            "BUNDLED" -> Resolved.Playable(
                uri = Uri.parse("android.resource://${context.packageName}/raw/$reference"),
                displayName = reference,
                fromBundledLibrary = true,
            )
            "DEVICE", "IMPORTED" -> {
                val uri = Uri.parse(reference)
                if (canRead(uri)) {
                    Resolved.Playable(uri, entity.sourceTitle ?: reference, fromBundledLibrary = false)
                } else {
                    Resolved.Missing(reference)
                }
            }
            else -> Resolved.Missing(reference)
        }
    }

    private fun canRead(uri: Uri): Boolean = runCatching {
        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
    }.getOrDefault(false)

    public fun deviceSounds(kind: DeviceSoundKind): List<SoundSource.Device> {
        val uriType = when (kind) {
            DeviceSoundKind.RINGTONE -> RingtoneManager.TYPE_RINGTONE
            DeviceSoundKind.NOTIFICATION -> RingtoneManager.TYPE_NOTIFICATION
            DeviceSoundKind.ALARM -> RingtoneManager.TYPE_ALARM
        }
        val manager = RingtoneManager(context).apply {
            setType(uriType)
            stopPreviousRingtone()
        }
        val result = mutableListOf<SoundSource.Device>()
        manager.cursor.use { cursor: Cursor? ->
            while (cursor != null && cursor.moveToNext()) {
                val title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX)
                val uri = manager.getRingtoneUri(cursor.position) ?: continue
                result += SoundSource.Device(uri.toString(), title, kind)
            }
        }
        return result
    }

    public fun displayNameOf(uri: Uri): String {
        val projection = arrayOf(OpenableColumns.DISPLAY_NAME)
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)
            }
        }
        return uri.lastPathSegment ?: "Imported sound"
    }

    /**
     * Copies a user-selected audio file into app storage.
     *
     * Copying (rather than holding a URI) is the only way an imported sound survives the source file
     * being moved; it is also why the import sheet shows the resulting size before committing.
     */
    public fun importCopy(uri: Uri): SoundSource.Imported {
        val resolver: ContentResolver = context.contentResolver
        val targetDir = File(context.filesDir, "sounds").apply { mkdirs() }
        val name = displayNameOf(uri).substringAfterLast('/').take(64)
        val target = File(targetDir, "${System.currentTimeMillis()}_$name")
        resolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Could not read the selected file")
        return SoundSource.Imported(
            uri = Uri.fromFile(target).toString(),
            displayName = name,
            copiedIntoLibrary = true,
            sizeBytes = target.length(),
        )
    }
}
