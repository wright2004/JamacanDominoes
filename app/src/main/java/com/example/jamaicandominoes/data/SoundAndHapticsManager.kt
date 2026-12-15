package com.example.jamaicandominoes.data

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
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesizes authentic percussive wooden domino sounds procedurally into PCM AudioTrack
 * (zero external binary assets required) paired with crisp Android haptics.
 */
class SoundAndHapticsManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val clackPcm: ShortArray by lazy { synthesizeClack() }
    private val slamPcm: ShortArray by lazy { synthesizeSlam() }
    private val knockPcm: ShortArray by lazy { synthesizeKnock() }
    private val drawPcm: ShortArray by lazy { synthesizeDraw() }
    private val winPcm: ShortArray by lazy { synthesizeWinChime() }

    private fun vibrator(): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun playTileClack(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (soundEnabled) playPcm(clackPcm)
        if (hapticsEnabled) vibrate(durationMs = 18L, amplitude = 110)
    }

    fun playTableSlam(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (soundEnabled) playPcm(slamPcm)
        if (hapticsEnabled) {
            runCatching {
                val vib = vibrator() ?: return
                val pattern = longArrayOf(0, 55, 25, 25)
                val amps = intArrayOf(0, 255, 0, 140)
                vib.vibrate(VibrationEffect.createWaveform(pattern, amps, -1))
            }
        }
    }

    fun playKnockPass(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (soundEnabled) playPcm(knockPcm)
        if (hapticsEnabled) {
            runCatching {
                val vib = vibrator() ?: return
                val pattern = longArrayOf(0, 22, 90, 22)
                val amps = intArrayOf(0, 150, 0, 150)
                vib.vibrate(VibrationEffect.createWaveform(pattern, amps, -1))
            }
        }
    }

    fun playBankDraw(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (soundEnabled) playPcm(drawPcm)
        if (hapticsEnabled) vibrate(durationMs = 12L, amplitude = 70)
    }

    fun playWinFanfare(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (soundEnabled) playPcm(winPcm)
        if (hapticsEnabled) {
            runCatching {
                val vib = vibrator() ?: return
                val pattern = longArrayOf(0, 40, 60, 40, 60, 90)
                val amps = intArrayOf(0, 160, 0, 200, 0, 255)
                vib.vibrate(VibrationEffect.createWaveform(pattern, amps, -1))
            }
        }
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        runCatching {
            val vib = vibrator() ?: return
            vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
        }
    }

    private fun playPcm(samples: ShortArray) {
        scope.launch {
            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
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
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(samples, 0, samples.size)
                track.play()
                val durationMs = (samples.size * 1000L / SAMPLE_RATE) + 40L
                kotlinx.coroutines.delay(durationMs)
                track.stop()
                track.release()
            }
        }
    }

    /** Crisp ivory-on-wood domino clack (~70ms). */
    private fun synthesizeClack(): ShortArray {
        val count = (SAMPLE_RATE * 0.075).toInt()
        val rng = Random(101)
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val click = sin(2.0 * PI * 1450.0 * t) * exp(-t * 95.0) * 0.55
            val wood = sin(2.0 * PI * 420.0 * t) * exp(-t * 55.0) * 0.45
            val transient = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 220.0) * 0.35
            ((click + wood + transient).coerceIn(-1.0, 1.0) * 26000.0).toInt().toShort()
        }
    }

    /** Iconic Jamaican heavy wooden table SLAM (~190ms). */
    private fun synthesizeSlam(): ShortArray {
        val count = (SAMPLE_RATE * 0.19).toInt()
        val rng = Random(202)
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val thump = sin(2.0 * PI * 115.0 * t) * exp(-t * 24.0) * 0.85
            val tableBody = sin(2.0 * PI * 265.0 * t) * exp(-t * 36.0) * 0.50
            val ivoryCrack = sin(2.0 * PI * 1750.0 * t) * exp(-t * 140.0) * 0.45
            val slapNoise = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 110.0) * 0.55
            ((thump + tableBody + ivoryCrack + slapNoise).coerceIn(-1.0, 1.0) * 32000.0).toInt().toShort()
        }
    }

    /** Distinct double wood-table KNOCK for Pass (~300ms). */
    private fun synthesizeKnock(): ShortArray {
        val count = (SAMPLE_RATE * 0.30).toInt()
        val secondStart = (SAMPLE_RATE * 0.135).toInt()
        return ShortArray(count) { i ->
            var v = 0.0
            val t1 = i.toDouble() / SAMPLE_RATE
            v += (sin(2.0 * PI * 270.0 * t1) * 0.72 + sin(2.0 * PI * 650.0 * t1) * 0.42) * exp(-t1 * 52.0)
            if (i >= secondStart) {
                val t2 = (i - secondStart).toDouble() / SAMPLE_RATE
                v += (sin(2.0 * PI * 295.0 * t2) * 0.75 + sin(2.0 * PI * 690.0 * t2) * 0.45) * exp(-t2 * 52.0)
            }
            (v.coerceIn(-1.0, 1.0) * 30500.0).toInt().toShort()
        }
    }

    /** Subtle tile slide/pick sound for drawing from the Bank (~65ms). */
    private fun synthesizeDraw(): ShortArray {
        val count = (SAMPLE_RATE * 0.065).toInt()
        val rng = Random(303)
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = sin(PI * (i.toDouble() / count))
            val hiss = (rng.nextDouble() * 2.0 - 1.0) * 0.22 * env
            val tap = sin(2.0 * PI * 980.0 * t) * exp(-t * 90.0) * 0.28
            ((hiss + tap).coerceIn(-1.0, 1.0) * 20000.0).toInt().toShort()
        }
    }

    /** Warm upbeat triad chime for Domino / Match Victory (~420ms). */
    private fun synthesizeWinChime(): ShortArray {
        val count = (SAMPLE_RATE * 0.42).toInt()
        val notes = listOf(523.25 to 0.0, 659.25 to 0.09, 783.99 to 0.18, 1046.50 to 0.26)
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            var v = 0.0
            for ((freq, start) in notes) {
                if (t >= start) {
                    val dt = t - start
                    v += sin(2.0 * PI * freq * dt) * exp(-dt * 9.5) * 0.32
                }
            }
            (v.coerceIn(-1.0, 1.0) * 26000.0).toInt().toShort()
        }
    }

    private companion object {
        const val SAMPLE_RATE = 22050
    }
}
