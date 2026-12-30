package cz.kubav.darkroomtimer.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import cz.kubav.darkroomtimer.engine.Cue
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/** Short synthesized beeps on the media stream, faded at both ends to avoid speaker pops. */
class SoundPlayer(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val executor = Executors.newSingleThreadExecutor()
    private val tracks = mutableMapOf<Cue, AudioTrack>()

    init {
        executor.execute {
            for (cue in Cue.entries) {
                runCatching { tracks[cue] = createTrack(samplesFor(cue)) }
            }
        }
    }

    fun play(cue: Cue) {
        executor.execute {
            val track = tracks[cue] ?: return@execute
            // A missing beep must never disturb an exposure.
            runCatching {
                track.stop()
                track.reloadStaticData()
                track.play()
            }
        }
    }

    val maxVolume: Int get() = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    val volume: Int get() = audio.getStreamVolume(AudioManager.STREAM_MUSIC)

    /** Flags 0: no system volume panel. */
    fun setVolume(index: Int) {
        runCatching {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, index.coerceIn(0, maxVolume), 0)
        }
    }

    /**
     * The development timer reuses the known tones; a round ends with the usual end tone, the
     * last one with three of them.
     */
    private fun samplesFor(cue: Cue): ShortArray = when (cue) {
        Cue.COUNT_IN, Cue.DEV_HALF -> tone(660.0, 90)
        Cue.TICK -> tone(1000.0, 30, level = 0.5)
        Cue.START, Cue.DEV_MINUTE -> tone(880.0, 150)
        Cue.END, Cue.DEV_ROUND -> endTone()
        Cue.DEV_END -> endTone() + silence(350) + endTone() + silence(350) + endTone()
    }

    private fun endTone() = tone(880.0, 140) + silence(70) + tone(1320.0, 300)

    private fun silence(ms: Int) = ShortArray(SAMPLE_RATE * ms / 1000)

    private fun tone(hz: Double, ms: Int, level: Double = 0.8): ShortArray {
        val count = SAMPLE_RATE * ms / 1000
        val fade = SAMPLE_RATE * FADE_MS / 1000
        return ShortArray(count) { i ->
            val envelope = min(1.0, min(i, count - 1 - i) / fade.toDouble())
            (sin(2 * PI * hz * i / SAMPLE_RATE) * envelope * level * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun createTrack(samples: ShortArray): AudioTrack {
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2)
            .build()
        track.write(samples, 0, samples.size)
        return track
    }

    private companion object {
        const val SAMPLE_RATE = 44_100
        const val FADE_MS = 6
    }
}
