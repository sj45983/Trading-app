package com.example.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val SAMPLE_RATE = 22_050

/**
 * Synthesizes tactile Android vibration waveforms and warm harmonic celebratory chimes
 * for 3D birthday card interactions and live trade executions.
 */
class TactileAudioEngine(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var enabled: Boolean = true

    @Volatile
    private var lastTiltTickMs: Long = 0L

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    /** Ultra-subtle haptic tick when tilting/dragging the 3D birthday card across angle detents. */
    fun playCardTiltTick() {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastTiltTickMs < 130L) return
        lastTiltTickMs = now
        vibrateOneShot(durationMs = 10L, amplitude = 55)
    }

    /** Crisp dual-pulse haptic + holographic metallic shimmer chime when flipping the 3D card. */
    fun playCardFlip() {
        if (!enabled) return
        vibrateWaveform(
            timings = longArrayOf(0L, 16L, 26L, 28L),
            amplitudes = intArrayOf(0, 115, 0, 195)
        )
        playSequence(
            listOf(
                ToneNote(freqHz = 587.33, durationMs = 75, gain = 0.28),  // D5
                ToneNote(freqHz = 880.00, durationMs = 115, gain = 0.32), // A5
                ToneNote(freqHz = 1174.66, durationMs = 170, gain = 0.24) // D6 shimmer
            ),
            overlapRatio = 0.45
        )
    }

    /** Escalating celebration vibration + ascending golden birthday fanfare when unlocking the terminal. */
    fun playBirthdayUnlockCelebration() {
        if (!enabled) return
        vibrateWaveform(
            timings = longArrayOf(0L, 24L, 38L, 32L, 42L, 48L, 52L, 90L),
            amplitudes = intArrayOf(0, 110, 0, 155, 0, 200, 0, 255)
        )
        playSequence(
            listOf(
                ToneNote(freqHz = 523.25, durationMs = 95, gain = 0.30),  // C5
                ToneNote(freqHz = 659.25, durationMs = 95, gain = 0.32),  // E5
                ToneNote(freqHz = 783.99, durationMs = 95, gain = 0.34),  // G5
                ToneNote(freqHz = 987.77, durationMs = 110, gain = 0.34), // B5
                ToneNote(freqHz = 1046.50, durationMs = 140, gain = 0.36), // C6
                ToneNote(freqHz = 1567.98, durationMs = 340, gain = 0.32)  // G6 golden ring
            ),
            overlapRatio = 0.55
        )
    }

    /** Decisive institutional double-tap haptic + order-fill ping when executing a BUY or SELL trade. */
    fun playTradeExecuted(isLong: Boolean) {
        if (!enabled) return
        vibrateWaveform(
            timings = longArrayOf(0L, 30L, 34L, 52L),
            amplitudes = intArrayOf(0, 175, 0, 245)
        )
        val notes = if (isLong) {
            listOf(
                ToneNote(freqHz = 783.99, durationMs = 85, gain = 0.34),  // G5
                ToneNote(freqHz = 1174.66, durationMs = 120, gain = 0.38), // D6
                ToneNote(freqHz = 1567.98, durationMs = 210, gain = 0.30)  // G6
            )
        } else {
            listOf(
                ToneNote(freqHz = 659.25, durationMs = 85, gain = 0.34),  // E5
                ToneNote(freqHz = 987.77, durationMs = 120, gain = 0.36), // B5
                ToneNote(freqHz = 1318.51, durationMs = 200, gain = 0.28) // E6
            )
        }
        playSequence(notes, overlapRatio = 0.45)
    }

    /** Joyful victory haptic pulse + celebratory emerald chime when closing a trade in profit or hitting TP2. */
    fun playTradeProfitCelebration() {
        if (!enabled) return
        vibrateWaveform(
            timings = longArrayOf(0L, 28L, 40L, 42L, 46L, 76L),
            amplitudes = intArrayOf(0, 150, 0, 200, 0, 255)
        )
        playSequence(
            listOf(
                ToneNote(freqHz = 523.25, durationMs = 80, gain = 0.30),  // C5
                ToneNote(freqHz = 783.99, durationMs = 85, gain = 0.34),  // G5
                ToneNote(freqHz = 1046.50, durationMs = 95, gain = 0.38), // C6
                ToneNote(freqHz = 1318.51, durationMs = 115, gain = 0.36), // E6
                ToneNote(freqHz = 1567.98, durationMs = 280, gain = 0.32)  // G6
            ),
            overlapRatio = 0.5
        )
    }

    /** Soft muted haptic thud + gentle descending chime when a trade closes at a loss or stop-loss. */
    fun playTradeStopOut() {
        if (!enabled) return
        vibrateOneShot(durationMs = 28L, amplitude = 110)
        playSequence(
            listOf(
                ToneNote(freqHz = 523.25, durationMs = 110, gain = 0.24), // C5
                ToneNote(freqHz = 392.00, durationMs = 190, gain = 0.22)  // G4
            ),
            overlapRatio = 0.3
        )
    }

    /** Mechanical lock haptic + crisp two-tone shield ping when moving SL to breakeven. */
    fun playBreakevenLock() {
        if (!enabled) return
        vibrateWaveform(
            timings = longArrayOf(0L, 16L, 22L, 24L),
            amplitudes = intArrayOf(0, 140, 0, 190)
        )
        playSequence(
            listOf(
                ToneNote(freqHz = 880.00, durationMs = 70, gain = 0.26),  // A5
                ToneNote(freqHz = 1318.51, durationMs = 150, gain = 0.30) // E6
            ),
            overlapRatio = 0.35
        )
    }

    /** Light confirmation chime + click haptic for QR card save/share or AI scan complete. */
    fun playConfirmationChime() {
        if (!enabled) return
        vibrateOneShot(durationMs = 18L, amplitude = 145)
        playSequence(
            listOf(
                ToneNote(freqHz = 698.46, durationMs = 70, gain = 0.26),  // F5
                ToneNote(freqHz = 1046.50, durationMs = 160, gain = 0.30) // C6
            ),
            overlapRatio = 0.4
        )
    }

    private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        } catch (_: Exception) {
            // Safe fallback on emulators or devices without haptic motors
        }
    }

    private fun vibrateWaveform(timings: LongArray, amplitudes: IntArray) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (v.hasAmplitudeControl()) {
                    v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    v.vibrate(VibrationEffect.createWaveform(timings, -1))
                }
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(timings, -1)
            }
        } catch (_: Exception) {
            // Safe fallback
        }
    }

    private data class ToneNote(
        val freqHz: Double,
        val durationMs: Int,
        val gain: Double
    )

    private fun playSequence(notes: List<ToneNote>, overlapRatio: Double = 0.4) {
        if (notes.isEmpty()) return
        scope.launch {
            try {
                // Pre-mix overlapping harmonic notes into one smooth PCM buffer
                val startOffsets = IntArray(notes.size)
                var cursor = 0
                var totalSamples = 0
                notes.forEachIndexed { idx, note ->
                    val lenSamples = (SAMPLE_RATE * note.durationMs) / 1000
                    startOffsets[idx] = cursor
                    totalSamples = maxOf(totalSamples, cursor + lenSamples)
                    cursor += (lenSamples * (1.0 - overlapRatio)).toInt().coerceAtLeast(1)
                }

                val mix = DoubleArray(totalSamples)
                notes.forEachIndexed { idx, note ->
                    val start = startOffsets[idx]
                    val len = (SAMPLE_RATE * note.durationMs) / 1000
                    val attackSamples = (SAMPLE_RATE * 0.008).toInt().coerceAtLeast(1)
                    for (i in 0 until len) {
                        val t = i.toDouble() / SAMPLE_RATE
                        val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
                        val decay = exp(-5.2 * (i.toDouble() / len))
                        val env = attack * decay
                        // Warm bell timbre: fundamental + soft 2nd & 3rd harmonics
                        val wave = sin(2.0 * PI * note.freqHz * t) * 0.72 +
                            sin(2.0 * PI * note.freqHz * 2.0 * t) * 0.20 +
                            sin(2.0 * PI * note.freqHz * 3.0 * t) * 0.08
                        mix[start + i] += wave * env * note.gain
                    }
                }

                val pcm = ShortArray(totalSamples) { i ->
                    (mix[i].coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
                }
                val byteCount = pcm.size * 2
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(byteCount)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(byteCount, minBuf))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val playMs = (totalSamples * 1000L) / SAMPLE_RATE + 140L
                delay(playMs)
                try {
                    track.stop()
                } catch (_: Exception) {
                }
                track.release()
            } catch (_: Exception) {
                // Gracefully ignore audio errors on headless/muted devices
            }
        }
    }
}
