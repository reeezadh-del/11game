package com.example.game.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin

/**
 * Lightweight zero-asset procedural retro-synth & engine sound synthesizer.
 * Runs safely on a background thread and gracefully degrades if audio hardware is unavailable.
 */
class ViceSoundEngine {
    @Volatile private var running = false
    @Volatile private var enabled = false
    @Volatile private var speedNorm = 0f
    @Volatile private var nitroActive = false
    @Volatile private var wantedActive = false
    @Volatile private var radioStationId = 0

    private var workerThread: Thread? = null

    fun updateState(
        isEnabled: Boolean,
        speedKmh: Int,
        isNitro: Boolean,
        hasWanted: Boolean,
        stationId: Int
    ) {
        enabled = isEnabled
        speedNorm = (speedKmh / 240f).coerceIn(0f, 1f)
        nitroActive = isNitro
        wantedActive = hasWanted
        radioStationId = stationId
    }

    fun start() {
        if (running) return
        running = true
        workerThread = thread(isDaemon = true, name = "ViceAudioSynth") {
            val sampleRate = 22050
            val bufSamples = 1024
            val buffer = ShortArray(bufSamples)
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(bufSamples * 2)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()

                var phaseEngine = 0.0
                var phaseBass = 0.0
                var phaseSiren = 0.0
                var tSec = 0.0
                val dt = 1.0 / sampleRate
                val bassNotes = doubleArrayOf(55.0, 55.0, 65.41, 73.42, 82.41, 73.42, 65.41, 61.74)

                while (running) {
                    if (!enabled) {
                        buffer.fill(0)
                        track.write(buffer, 0, buffer.size)
                        Thread.sleep(40)
                        continue
                    }

                    val engineFreq = 46.0 + speedNorm * 135.0 + (if (nitroActive) 48.0 else 0.0)
                    for (i in buffer.indices) {
                        tSec += dt
                        phaseEngine += 2.0 * PI * engineFreq * dt
                        val engineWave = (sin(phaseEngine) * 0.55 + sin(phaseEngine * 2.0) * 0.25) * 0.14

                        // Synthwave radio bass pulse (stations 0..2, 3 = off)
                        var radioWave = 0.0
                        if (radioStationId in 0..2) {
                            val stepRate = when (radioStationId) {
                                0 -> 4.0
                                1 -> 2.8
                                else -> 5.0
                            }
                            val stepIdx = ((tSec * stepRate).toInt()) % bassNotes.size
                            val freq = bassNotes[stepIdx] * (if (radioStationId == 1) 1.25 else 1.0)
                            phaseBass += 2.0 * PI * freq * dt
                            val gate = 1.0 - ((tSec * stepRate) % 1.0) * 0.65
                            radioWave = sin(phaseBass) * 0.11 * gate
                        }

                        var sirenWave = 0.0
                        if (wantedActive) {
                            val sirenFreq = 640.0 + 220.0 * sin(2.0 * PI * 1.8 * tSec)
                            phaseSiren += 2.0 * PI * sirenFreq * dt
                            sirenWave = sin(phaseSiren) * 0.07
                        }

                        val mixed = ((engineWave + radioWave + sirenWave) * 32767.0).toInt().coerceIn(-32000, 32000)
                        buffer[i] = mixed.toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                }
            } catch (_: Throwable) {
                // Gracefully silent if emulator audio sink is unavailable
            } finally {
                runCatching { track?.stop() }
                runCatching { track?.release() }
            }
        }
    }

    fun stop() {
        running = false
        workerThread = null
    }
}
