package com.stellarorion.strategy.audio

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
import kotlin.math.sin
import kotlin.random.Random

class NativeSoundEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    var soundEnabled: Boolean = true
    var hapticsEnabled: Boolean = true

    fun playClick() {
        vibrate(14)
        if (!soundEnabled) return
        playTone(startFreq = 620.0, endFreq = 240.0, durationMs = 45, volume = 0.25)
    }

    fun playTurnEnd() {
        vibrate(25)
        if (!soundEnabled) return
        scope.launch {
            playToneSync(300.0, 420.0, 90, 0.3)
            playToneSync(450.0, 620.0, 120, 0.3)
        }
    }

    fun playLaser() {
        vibrate(30)
        if (!soundEnabled) return
        playTone(startFreq = 920.0, endFreq = 160.0, durationMs = 140, volume = 0.35)
    }

    fun playExplosion() {
        vibrate(55)
        if (!soundEnabled) return
        scope.launch {
            val sampleRate = 22050
            val numSamples = (sampleRate * 0.28).toInt()
            val pcm = ShortArray(numSamples)
            for (i in 0 until numSamples) {
                val envelope = 1.0 - (i.toDouble() / numSamples)
                val noise = (Random.nextDouble() * 2.0 - 1.0)
                pcm[i] = (noise * envelope * Short.MAX_VALUE * 0.35).toInt().toShort()
            }
            writeAudioTrack(pcm, sampleRate)
        }
    }

    fun playVictory() {
        vibrate(70)
        if (!soundEnabled) return
        scope.launch {
            val notes = listOf(261.63, 329.63, 392.00, 523.25)
            for (freq in notes) {
                playToneSync(freq, freq, 130, 0.3)
            }
        }
    }

    /** #37: Espionage stinger - absteigende geheimnisvolle Tonalitaet. */
    fun playEspionage() {
        vibrate(20)
        if (!soundEnabled) return
        scope.launch {
            val notes = listOf(493.88, 415.30, 369.99)
            for (freq in notes) playToneSync(freq, freq * 0.94, 110, 0.26)
        }
    }

    /** #37: Senate chime - feierliche Quarte. */
    fun playSenate() {
        vibrate(25)
        if (!soundEnabled) return
        scope.launch {
            playToneSync(392.0, 392.0, 140, 0.28)
            playToneSync(523.25, 523.25, 200, 0.28)
        }
    }

    /** #37: Crisis alarm - zweitonige Sirene mit Vibration. */
    fun playAlarm() {
        vibrate(80)
        if (!soundEnabled) return
        scope.launch {
            repeat(3) {
                playToneSync(740.0, 520.0, 160, 0.32)
                playToneSync(520.0, 740.0, 160, 0.32)
            }
        }
    }

    /** #37-Rest: pro-Kategorie-Jingle bei Kampagnenstart. */
    fun playRaceTheme(category: String) {
        vibrate(40)
        if (!soundEnabled) return
        scope.launch {
            when (category) {
                "BIOLOGICAL" -> {
                    // Organisch: pentatonisch aufsteigend
                    for (f in listOf(261.63, 293.66, 329.63, 392.0, 440.0)) playToneSync(f, f, 120, 0.26)
                }
                "MECHANICAL" -> {
                    // Metallisch: reine Quinten
                    for (f in listOf(220.0, 330.0, 440.0, 330.0, 220.0)) playToneSync(f, f, 100, 0.28)
                }
                else -> {
                    // Semi-Mech: Moll-Terzen
                    for (f in listOf(293.66, 349.23, 440.0, 349.23)) playToneSync(f, f, 110, 0.26)
                }
            }
        }
    }

    /** #37: Discovery sparkle - aufsteigendes Arpeggio (Artefakte/Anomalien). */
    fun playDiscovery() {
        vibrate(20)
        if (!soundEnabled) return
        scope.launch {
            val notes = listOf(523.25, 659.25, 783.99, 1046.5)
            for (freq in notes) playToneSync(freq, freq, 90, 0.22)
        }
    }

    private fun vibrate(ms: Long) {
        if (!hapticsEnabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(ms)
            }
        } catch (_: Exception) {
        }
    }

    private fun playTone(startFreq: Double, endFreq: Double, durationMs: Int, volume: Double) {
        scope.launch {
            playToneSync(startFreq, endFreq, durationMs, volume)
        }
    }

    private suspend fun playToneSync(startFreq: Double, endFreq: Double, durationMs: Int, volume: Double) {
        val sampleRate = 22050
        val numSamples = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(1)
        val pcm = ShortArray(numSamples)
        var phase = 0.0
        for (i in 0 until numSamples) {
            val progress = i.toDouble() / numSamples
            val freq = startFreq + (endFreq - startFreq) * progress
            val envelope = (1.0 - progress)
            phase += 2.0 * PI * freq / sampleRate
            pcm[i] = (sin(phase) * envelope * Short.MAX_VALUE * volume).toInt().toShort()
        }
        writeAudioTrack(pcm, sampleRate)
    }

    private suspend fun writeAudioTrack(pcm: ShortArray, sampleRate: Int) {
        try {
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
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            delay((pcm.size * 1000L / sampleRate) + 30L)
            track.release()
        } catch (_: Exception) {
        }
    }
}
