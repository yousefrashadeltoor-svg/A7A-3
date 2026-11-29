package com.dayflow.platform.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.CombinedVibration
import android.os.VibrationEffect
import android.os.VibrationAttributes
import android.os.Vibrator
import android.os.VibratorManager
import java.io.IOException

/**
 * Plays and vibrates for a ringing alarm.
 *
 * Two platform details that are easy to get wrong and expensive when wrong:
 *
 * - the player must use `USAGE_ALARM` so it is routed to the alarm stream and survives Do Not Disturb
 *   the way the user configured their alarm volume;
 * - vibration must use the alarm attributes on API 33+, otherwise the vibration is suppressed in
 *   silent mode even though the alarm is allowed to ring.
 */
public class RingPlayer(private val context: Context) {

    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    public data class Request(
        public val soundUri: Uri?,
        public val volumeStartPercent: Int = 100,
        public val gradualSeconds: Int = 0,
        public val vibrate: Boolean = true,
        public val loop: Boolean = true,
    )

    /** Returns false when the sound could not be played, so the caller can fall back to the default. */
    public fun start(request: Request): Boolean {
        stop()
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val uri = request.soundUri ?: return playFallback(attributes)
        player = MediaPlayer().apply {
            setAudioAttributes(attributes)
            try {
                setDataSource(context, uri)
                isLooping = request.loop
                setVolume(initialVolume(request), initialVolume(request))
                prepare()
                start()
            } catch (io: IOException) {
                releaseQuietly(this)
                player = null
                return playFallback(attributes)
            } catch (state: IllegalStateException) {
                releaseQuietly(this)
                player = null
                return playFallback(attributes)
            }
        }
        if (request.gradualSeconds > 0) rampVolume(request)
        if (request.vibrate) startVibration()
        return true
    }

    private fun playFallback(attributes: AudioAttributes): Boolean {
        val fallback = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
            ?: return false
        player = MediaPlayer().apply {
            setAudioAttributes(attributes)
            runCatching {
                setDataSource(context, fallback)
                isLooping = true
                prepare()
                start()
            }.onFailure {
                releaseQuietly(this)
                player = null
                return false
            }
        }
        return true
    }

    private fun initialVolume(request: Request): Float =
        (request.volumeStartPercent.coerceIn(0, 100) / 100f)

    /** Ramps to full volume in small steps on a background thread owned by the player. */
    private fun rampVolume(request: Request) {
        val mediaPlayer = player ?: return
        val steps = 20
        val stepMillis = (request.gradualSeconds * 1000L) / steps
        val start = initialVolume(request)
        Thread {
            for (step in 1..steps) {
                Thread.sleep(stepMillis)
                val volume = start + (1f - start) * step / steps
                runCatching { mediaPlayer.setVolume(volume, volume) }
            }
        }.apply { isDaemon = true; name = "alarm-volume-ramp" }.start()
    }

    private fun startVibration() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        val effect = VibrationEffect.createWaveform(longArrayOf(0, 800, 600, 800, 600, 1200), 0)
        val vibratorService = vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val attributes = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_ALARM)
                .build()
            vibratorService.vibrate(effect, attributes)
        } else {
            vibratorService.vibrate(effect)
        }
    }

    public fun stop() {
        player?.let { media -> runCatching { media.stop() }; releaseQuietly(media) }
        player = null
        vibrator?.cancel()
        vibrator = null
    }

    private fun releaseQuietly(media: MediaPlayer) {
        runCatching { media.reset() }
        runCatching { media.release() }
    }

    /** True when the alarm stream is at zero, which the ring screen surfaces as a hint. */
    public fun isAlarmStreamSilent(): Boolean {
        val audio = context.getSystemService(AudioManager::class.java) ?: return false
        return audio.getStreamVolume(AudioManager.STREAM_ALARM) == 0
    }
}
