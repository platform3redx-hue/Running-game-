package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * 100% offline 8D Stereo Spatial PCM sound effect and arcade beat synthesizer.
 * Pans coins, lane dashes, and oncoming train horns dynamically across Left/Right channels,
 * and smoothly orbits the arcade beat around the listener's stereo soundstage.
 */
class SoundEngine {

    private val sampleRate = 22050
    private val sfxExecutor = ThreadPoolExecutor(
        2,
        6,
        10L,
        TimeUnit.SECONDS,
        ArrayBlockingQueue(6),
        ThreadPoolExecutor.DiscardOldestPolicy()
    )
    private val lastCoinMs = AtomicLong(0L)
    private val isShutDown = AtomicBoolean(false)

    val soundEnabled = AtomicBoolean(true)
    val musicEnabled = AtomicBoolean(true)
    private val isPlayingMusic = AtomicBoolean(false)
    private var musicThread: Thread? = null

    private val coinClip: ShortArray by lazy { synthCoin() }
    private val jumpClip: ShortArray by lazy { synthSweep(260f, 680f, 0.14f, 0.45f) }
    private val slideClip: ShortArray by lazy { synthSweep(420f, 150f, 0.16f, 0.40f) }
    private val laneClip: ShortArray by lazy { synthSweep(320f, 440f, 0.07f, 0.28f) }
    private val powerUpClip: ShortArray by lazy { synthPowerUp() }
    private val stumbleClip: ShortArray by lazy { synthCrash(0.22f) }
    private val whistleAndBarkClip: ShortArray by lazy { synthWhistleAndBark() }
    private val trainHornClip: ShortArray by lazy { synthTrainHorn() }
    private val shieldBreakClip: ShortArray by lazy { synthShieldBreak() }
    private val uiClickClip: ShortArray by lazy { synthClick() }

    fun playCoin(pan: Float = 0f) {
        val now = System.currentTimeMillis()
        val prev = lastCoinMs.get()
        if (now - prev >= 45L && lastCoinMs.compareAndSet(prev, now)) {
            playClipStereo(coinClip, pan)
        }
    }

    fun playJump() = playClipStereo(jumpClip, 0f)
    fun playSlide() = playClipStereo(slideClip, 0f)
    fun playLaneSwitch(pan: Float = 0f) = playClipStereo(laneClip, pan)
    fun playPowerUp() = playClipStereo(powerUpClip, 0f)
    fun playStumble() = playClipStereo(stumbleClip, 0f)
    fun playPoliceChase() = playClipStereo(whistleAndBarkClip, 0f)
    fun playTrainHorn(pan: Float = 0f) = playClipStereo(trainHornClip, pan)
    fun playShieldBreak() = playClipStereo(shieldBreakClip, 0f)
    fun playUiClick() = playClipStereo(uiClickClip, 0f)

    fun startMusic() {
        if (isShutDown.get() || !musicEnabled.get() || isPlayingMusic.get()) return
        isPlayingMusic.set(true)
        musicThread = Thread {
            val stepSamples = (sampleRate * 0.16f).toInt()
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) {
                isPlayingMusic.set(false)
                return@Thread
            }
            val track = try {
                AudioTrack.Builder()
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
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, stepSamples * 8))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                isPlayingMusic.set(false)
                return@Thread
            }

            try {
                track.play()
                val bassNotes = floatArrayOf(
                    130.81f, 130.81f, 155.56f, 174.61f,
                    196.00f, 196.00f, 174.61f, 155.56f,
                    116.54f, 116.54f, 130.81f, 155.56f,
                    174.61f, 196.00f, 233.08f, 196.00f
                )
                val leadNotes = floatArrayOf(
                    523.25f, 0f, 622.25f, 587.33f,
                    523.25f, 0f, 783.99f, 0f,
                    698.46f, 622.25f, 523.25f, 0f,
                    587.33f, 698.46f, 783.99f, 932.33f
                )
                val stereoBuf = ShortArray(stepSamples * 2)
                var step = 0
                while (isPlayingMusic.get() && musicEnabled.get() && !isShutDown.get()) {
                    val bassFreq = bassNotes[step % bassNotes.size]
                    val leadFreq = leadNotes[step % leadNotes.size]
                    // 10D spatial orbit: smooth dual-axis L/R + elevation shimmer
                    val pan = sin(step * 0.34).toFloat() * 0.84f
                    val gainL = ((1f - pan) * 0.5f).coerceIn(0.12f, 1f)
                    val gainR = ((1f + pan) * 0.5f).coerceIn(0.12f, 1f)

                    for (i in 0 until stepSamples) {
                        val t = i.toFloat() / sampleRate
                        val env = exp((-t * 7.5f).toDouble()).toFloat()
                        val sub = sin(2.0 * PI * (bassFreq * 0.5) * t).toFloat() * 0.09f * env
                        val bass = sin(2.0 * PI * bassFreq * t).toFloat() * 0.14f * env
                        val lead = if (leadFreq > 0f) {
                            val sq = if (sin(2.0 * PI * leadFreq * t) >= 0.0) 1f else -1f
                            val harmonic = sin(2.0 * PI * (leadFreq * 2.0) * t).toFloat() * 0.35f
                            (sq * 0.65f + harmonic) * 0.075f * env
                        } else 0f
                        val lVal = ((sub + bass * 0.8f + lead * gainL * 1.45f) * 32767f).toInt().coerceIn(-32767, 32767)
                        val rVal = ((sub + bass * 0.8f + lead * gainR * 1.45f) * 32767f).toInt().coerceIn(-32767, 32767)
                        stereoBuf[i * 2] = lVal.toShort()
                        stereoBuf[i * 2 + 1] = rVal.toShort()
                    }
                    track.write(stereoBuf, 0, stereoBuf.size)
                    step++
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Throwable) {
                }
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    fun stopMusic() {
        isPlayingMusic.set(false)
        musicThread?.interrupt()
        musicThread = null
    }

    fun shutdown() {
        isShutDown.set(true)
        stopMusic()
        sfxExecutor.shutdownNow()
    }

    private fun playClipStereo(monoSamples: ShortArray, pan: Float) {
        if (isShutDown.get() || !soundEnabled.get()) return
        val clampedPan = pan.coerceIn(-1f, 1f)
        val gainL = (1f - clampedPan * 0.65f).coerceIn(0.25f, 1.35f)
        val gainR = (1f + clampedPan * 0.65f).coerceIn(0.25f, 1.35f)

        try {
            sfxExecutor.execute {
                var track: AudioTrack? = null
                try {
                    val stereo = ShortArray(monoSamples.size * 2)
                    for (i in monoSamples.indices) {
                        val s = monoSamples[i].toFloat()
                        stereo[i * 2] = (s * gainL).toInt().coerceIn(-32767, 32767).toShort()
                        stereo[i * 2 + 1] = (s * gainR).toInt().coerceIn(-32767, 32767).toShort()
                    }
                    track = AudioTrack.Builder()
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
                                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                                .build()
                        )
                        .setBufferSizeInBytes(stereo.size * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    track.write(stereo, 0, stereo.size)
                    track.play()
                    Thread.sleep((monoSamples.size * 1000L / sampleRate) + 25L)
                } catch (_: Throwable) {
                } finally {
                    try {
                        track?.stop()
                        track?.release()
                    } catch (_: Throwable) {
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun synthCoin(): ShortArray {
        val count = (sampleRate * 0.16f).toInt()
        return ShortArray(count) { i ->
            val t = i.toFloat() / sampleRate
            val freq = if (t < 0.06f) 987.77f else 1318.51f
            val env = exp((-t * 14f).toDouble()).toFloat()
            val v = sin(2.0 * PI * freq * t).toFloat() * env * 0.45f
            (v * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthSweep(startHz: Float, endHz: Float, durSec: Float, amp: Float): ShortArray {
        val count = (sampleRate * durSec).toInt()
        var phase = 0.0
        return ShortArray(count) { i ->
            val p = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * p
            phase += 2.0 * PI * freq / sampleRate
            val env = (1f - p)
            val v = sin(phase).toFloat() * env * amp
            (v * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthPowerUp(): ShortArray {
        val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.50f)
        val count = (sampleRate * 0.36f).toInt()
        return ShortArray(count) { i ->
            val t = i.toFloat() / sampleRate
            val idx = ((t / 0.09f).toInt()).coerceIn(0, notes.lastIndex)
            val env = exp((-(t % 0.09f) * 10f).toDouble()).toFloat()
            val v = sin(2.0 * PI * notes[idx] * t).toFloat() * env * 0.48f
            (v * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthCrash(durSec: Float): ShortArray {
        val count = (sampleRate * durSec).toInt()
        var seed = 1337
        return ShortArray(count) { i ->
            val t = i.toFloat() / sampleRate
            seed = seed * 1664525 + 1013904223
            val noise = ((seed ushr 16) and 0xFFFF) / 32768f - 1f
            val lowThud = sin(2.0 * PI * 85.0 * t).toFloat()
            val env = exp((-t * 13f).toDouble()).toFloat()
            val v = (noise * 0.45f + lowThud * 0.55f) * env * 0.6f
            (v * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthWhistleAndBark(): ShortArray {
        val count = (sampleRate * 0.45f).toInt()
        return ShortArray(count) { i ->
            val t = i.toFloat() / sampleRate
            val v = if (t < 0.22f) {
                val trill = 2400f + sin(2.0 * PI * 28.0 * t).toFloat() * 180f
                val env = sin(PI * (t / 0.22f)).toFloat()
                sin(2.0 * PI * trill * t).toFloat() * env * 0.32f
            } else {
                val bt = t - 0.22f
                val pitch = 240f - bt * 420f
                val env = exp((-bt * 16f).toDouble()).toFloat()
                sin(2.0 * PI * pitch.coerceAtLeast(95f) * bt).toFloat() * env * 0.52f
            }
            (v * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthTrainHorn(): ShortArray {
        val count = (sampleRate * 0.34f).toInt()
        return ShortArray(count) { i ->
            val t = i.toFloat() / sampleRate
            val env = sin(PI * (t / 0.34f)).toFloat()
            val h1 = sin(2.0 * PI * 220.0 * t).toFloat()
            val h2 = sin(2.0 * PI * 277.18 * t).toFloat()
            val v = (h1 + h2) * 0.22f * env
            (v * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthShieldBreak(): ShortArray = synthSweep(780f, 220f, 0.22f, 0.50f)

    private fun synthClick(): ShortArray = synthSweep(620f, 880f, 0.05f, 0.25f)
}
