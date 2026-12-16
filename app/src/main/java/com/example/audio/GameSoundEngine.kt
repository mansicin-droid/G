package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

class GameSoundEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var isMuted: Boolean = false

    fun playJump() {
        if (isMuted) return
        playToneSweep(startHz = 320.0, endHz = 740.0, durationMs = 130, volume = 0.25f)
    }

    fun playCoin() {
        if (isMuted) return
        scope.launch {
            playSingleTone(987.77, 70, 0.24f)
            playSingleTone(1318.51, 140, 0.24f)
        }
    }

    fun playBlockBump() {
        if (isMuted) return
        playToneSweep(startHz = 220.0, endHz = 140.0, durationMs = 95, volume = 0.28f)
    }

    fun playStomp() {
        if (isMuted) return
        playToneSweep(startHz = 520.0, endHz = 180.0, durationMs = 120, volume = 0.28f)
    }

    fun playPowerUp() {
        if (isMuted) return
        scope.launch {
            val notes = listOf(523.25, 659.25, 783.99, 1046.50, 1318.51)
            for (n in notes) {
                playSingleTone(n, 70, 0.24f)
            }
        }
    }

    fun playHurt() {
        if (isMuted) return
        playToneSweep(startHz = 360.0, endHz = 110.0, durationMs = 240, volume = 0.30f)
    }

    fun playVictory() {
        if (isMuted) return
        scope.launch {
            val melody = listOf(
                523.25 to 110,
                659.25 to 110,
                783.99 to 110,
                1046.50 to 260,
                783.99 to 110,
                1046.50 to 360
            )
            for ((freq, dur) in melody) {
                playSingleTone(freq, dur, 0.25f)
            }
        }
    }

    fun playGameOver() {
        if (isMuted) return
        scope.launch {
            val notes = listOf(392.0 to 180, 349.23 to 180, 329.63 to 180, 261.63 to 360)
            for ((freq, dur) in notes) {
                playSingleTone(freq, dur, 0.25f)
            }
        }
    }

    fun playPunchSwing() {
        if (isMuted) return
        playToneSweep(startHz = 440.0, endHz = 180.0, durationMs = 75, volume = 0.20f)
    }

    fun playPunchHit(heavy: Boolean) {
        if (isMuted) return
        if (heavy) {
            playToneSweep(startHz = 210.0, endHz = 62.0, durationMs = 180, volume = 0.38f)
        } else {
            playToneSweep(startHz = 280.0, endHz = 95.0, durationMs = 110, volume = 0.30f)
        }
    }

    fun playBoxingBell() {
        if (isMuted) return
        scope.launch {
            playSingleTone(880.0, 140, 0.28f)
            playSingleTone(1320.0, 280, 0.24f)
        }
    }

    private fun playToneSweep(startHz: Double, endHz: Double, durationMs: Int, volume: Float) {
        scope.launch {
            val sampleRate = 22050
            val count = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / count
                val freq = startHz + (endHz - startHz) * t
                val env = (1.0 - t * 0.7)
                phase += 2.0 * PI * freq / sampleRate
                val sample = sin(phase) * env * volume * Short.MAX_VALUE
                buffer[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            writePcm(sampleRate, buffer)
        }
    }

    private fun playSingleTone(hz: Double, durationMs: Int, volume: Float) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs) / 1000
        val buffer = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val env = if (t > 0.75) (1.0 - t) / 0.25 else 1.0
            val sample = sin(2.0 * PI * hz * i / sampleRate) * env * volume * Short.MAX_VALUE
            buffer[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writePcm(sampleRate, buffer)
    }

    private fun writePcm(sampleRate: Int, samples: ShortArray) {
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val byteCount = samples.size * 2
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
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(maxOf(minBuf, byteCount))
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L) / sampleRate + 20L)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Audio device unavailable in headless tests
        }
    }
}
