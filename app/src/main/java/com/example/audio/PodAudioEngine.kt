package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

enum class TimerCue {
  COUNTDOWN_TICK,
  WORK_START,
  REST_START,
  COMPLETE,
}

class PodAudioEngine {
  private val sampleRate = 44100
  private val clickDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val wheelClickBuffer: ShortArray = buildClickSample(freq = 2100.0, ms = 5, amp = 0.28)
  private val metroAccentBuffer: ShortArray = buildWoodblockSample(freq = 1320.0, ms = 38, amp = 0.78)
  private val metroBeatBuffer: ShortArray = buildWoodblockSample(freq = 880.0, ms = 30, amp = 0.52)

  private var clickTrack: AudioTrack? = null
  private var metroTrack: AudioTrack? = null
  private var geigerTrack: AudioTrack? = null
  private var toneJob: Job? = null

  fun playWheelClick() {
    scope.launch(clickDispatcher) {
      runCatching {
        val track =
          clickTrack?.takeIf { it.state == AudioTrack.STATE_INITIALIZED }
            ?: createStaticTrack(wheelClickBuffer.size).also { clickTrack = it }
        if (track.state == AudioTrack.STATE_INITIALIZED) {
          track.pause()
          track.flush()
          track.write(wheelClickBuffer, 0, wheelClickBuffer.size)
          track.setPlaybackHeadPosition(0)
          track.play()
        }
      }
    }
  }

  fun playMetronomeTick(accent: Boolean) {
    scope.launch(clickDispatcher) {
      runCatching {
        val samples = if (accent) metroAccentBuffer else metroBeatBuffer
        val maxSamples = maxOf(metroAccentBuffer.size, metroBeatBuffer.size)
        val track =
          metroTrack?.takeIf { it.state == AudioTrack.STATE_INITIALIZED }
            ?: createStaticTrack(maxSamples).also { metroTrack = it }
        if (track.state == AudioTrack.STATE_INITIALIZED) {
          track.pause()
          track.flush()
          track.write(samples, 0, samples.size)
          track.setPlaybackHeadPosition(0)
          track.play()
        }
      }
    }
  }

  fun playGeigerTick(intensity: Float) {
    val clamped = intensity.coerceIn(0f, 1f)
    val freq = 1080.0 + clamped * 820.0
    val amp = 0.24 + clamped * 0.24
    val samples = buildClickSample(freq = freq, ms = 7, amp = amp)
    scope.launch(clickDispatcher) {
      runCatching {
        val track =
          geigerTrack?.takeIf { it.state == AudioTrack.STATE_INITIALIZED }
            ?: createStaticTrack(samples.size).also { geigerTrack = it }
        if (track.state == AudioTrack.STATE_INITIALIZED) {
          track.pause()
          track.flush()
          track.write(samples, 0, samples.size)
          track.setPlaybackHeadPosition(0)
          track.play()
        }
      }
    }
  }

  fun playPluckedString(freqHz: Double) {
    toneJob?.cancel()
    toneJob =
      scope.launch {
        val durationSec = 1.45
        val totalSamples = (sampleRate * durationSec).toInt()
        val samples = synthesizeKarplusStrong(freqHz, totalSamples)
        playStreamBuffer(samples)
      }
  }

  fun playTimerCue(cue: TimerCue) {
    toneJob?.cancel()
    toneJob =
      scope.launch {
        val samples =
          when (cue) {
            TimerCue.COUNTDOWN_TICK -> buildToneSequence(listOf(880.0 to 60), gapMs = 0, amp = 0.45)
            // WORK_START: Bright, energetic ascending beep (C5 -> E5 -> C6)
            TimerCue.WORK_START ->
              buildToneSequence(listOf(523.25 to 80, 659.25 to 80, 1046.50 to 160), gapMs = 20, amp = 0.68)
            // REST_START: Soothing, gentle descending tone (G5 -> D5 -> A4)
            TimerCue.REST_START ->
              buildToneSequence(listOf(783.99 to 100, 587.33 to 100, 440.00 to 160), gapMs = 25, amp = 0.52)
            // COMPLETE: Celebratory victorious fanfare
            TimerCue.COMPLETE ->
              buildToneSequence(
                listOf(523.25 to 100, 659.25 to 100, 783.99 to 100, 1046.50 to 120, 1318.51 to 240),
                gapMs = 25,
                amp = 0.68,
              )
          }
        playStreamBuffer(samples)
      }
  }

  fun playDiceKnock(pitchShift: Float = 1.0f) {
    scope.launch(clickDispatcher) {
      runCatching {
        val freq = (620.0 * pitchShift).coerceIn(380.0, 1100.0)
        val samples = buildWoodblockSample(freq = freq, ms = 24, amp = 0.56)
        val track = createStaticTrack(samples.size)
        if (track.state == AudioTrack.STATE_INITIALIZED) {
          track.write(samples, 0, samples.size)
          track.play()
          Thread.sleep(45)
        }
        runCatching { track.stop(); track.release() }
      }
    }
  }

  fun playBombBoom() {
    toneJob?.cancel()
    toneJob =
      scope.launch {
        val samples =
          buildToneSequence(
            listOf(330.0 to 70, 220.0 to 90, 130.0 to 240),
            gapMs = 15,
            amp = 0.72,
          )
        playStreamBuffer(samples)
      }
  }

  fun release() {
    toneJob?.cancel()
    runCatching {
      clickTrack?.stop()
      clickTrack?.release()
      metroTrack?.stop()
      metroTrack?.release()
      geigerTrack?.stop()
      geigerTrack?.release()
    }
    clickTrack = null
    metroTrack = null
    geigerTrack = null
    scope.cancel()
    clickDispatcher.close()
  }

  private fun createStaticTrack(sampleCount: Int): AudioTrack {
    return AudioTrack.Builder()
      .setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_MEDIA)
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
      .setBufferSizeInBytes(sampleCount * 2)
      .setTransferMode(AudioTrack.MODE_STATIC)
      .build()
  }

  private fun playStreamBuffer(samples: ShortArray) {
    val minBuffer =
      AudioTrack.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
      )
    val track =
      AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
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
        .setBufferSizeInBytes(maxOf(minBuffer, 4096))
        .setTransferMode(AudioTrack.MODE_STREAM)
        .build()

    try {
      if (track.state != AudioTrack.STATE_INITIALIZED) return
      track.play()
      var offset = 0
      val chunkSize = 2048
      while (offset < samples.size) {
        val toWrite = minOf(chunkSize, samples.size - offset)
        val written = track.write(samples, offset, toWrite)
        if (written <= 0) break
        offset += written
      }
      track.stop()
    } catch (_: Throwable) {
      // Safe fallback if playback interrupted
    } finally {
      runCatching { track.release() }
    }
  }

  private fun buildClickSample(freq: Double, ms: Int, amp: Double): ShortArray {
    val n = (sampleRate * ms / 1000.0).roundToInt().coerceAtLeast(32)
    return ShortArray(n) { i ->
      val t = i.toDouble() / sampleRate
      val env = exp(-i.toDouble() / (n * 0.28))
      val wave = sin(2.0 * PI * freq * t) + 0.4 * sin(2.0 * PI * freq * 1.9 * t)
      (wave * env * amp * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
  }

  private fun buildWoodblockSample(freq: Double, ms: Int, amp: Double): ShortArray {
    val n = (sampleRate * ms / 1000.0).roundToInt()
    return ShortArray(n) { i ->
      val t = i.toDouble() / sampleRate
      val attack = (i / 18.0).coerceAtMost(1.0)
      val decay = exp(-i.toDouble() / (n * 0.24))
      val body =
        sin(2.0 * PI * freq * t) +
          0.45 * sin(2.0 * PI * freq * 2.52 * t) +
          0.2 * sin(2.0 * PI * freq * 4.1 * t)
      (body * 0.65 * attack * decay * amp * Short.MAX_VALUE)
        .toInt()
        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
        .toShort()
    }
  }

  private fun synthesizeKarplusStrong(freqHz: Double, totalSamples: Int): ShortArray {
    val period = (sampleRate / freqHz).roundToInt().coerceIn(20, 2000)
    val ring = DoubleArray(period)
    val rng = Random(freqHz.toInt())
    // Warm pluck excitation: blend noise with fundamental sine
    for (i in 0 until period) {
      val noise = rng.nextDouble(-1.0, 1.0)
      val sine = sin(2.0 * PI * i / period)
      ring[i] = 0.65 * noise + 0.35 * sine
    }
    val out = ShortArray(totalSamples)
    val damping = if (freqHz < 150.0) 0.9972 else 0.9955
    var idx = 0
    for (i in 0 until totalSamples) {
      val current = ring[idx]
      val next = ring[(idx + 1) % period]
      ring[idx] = damping * 0.5 * (current + next)
      idx = (idx + 1) % period

      val fadeOut =
        if (i > totalSamples - 4000) (totalSamples - i) / 4000.0 else 1.0
      val sample = (current * 0.75 * fadeOut * Short.MAX_VALUE).toInt()
      out[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun buildToneSequence(
    notes: List<Pair<Double, Int>>,
    gapMs: Int,
    amp: Double,
  ): ShortArray {
    val gapSamples = (sampleRate * gapMs / 1000.0).roundToInt()
    val chunks = mutableListOf<ShortArray>()
    notes.forEachIndexed { idx, (freq, durMs) ->
      val len = (sampleRate * durMs / 1000.0).roundToInt()
      val arr = ShortArray(len) { i ->
        val t = i.toDouble() / sampleRate
        val fadeIn = (i / 140.0).coerceAtMost(1.0)
        val fadeOut = ((len - i) / 360.0).coerceAtMost(1.0)
        val wave = sin(2.0 * PI * freq * t) + 0.25 * sin(2.0 * PI * freq * 2.0 * t)
        (wave * 0.8 * fadeIn * fadeOut * amp * Short.MAX_VALUE)
          .toInt()
          .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
          .toShort()
      }
      chunks.add(arr)
      if (idx < notes.lastIndex && gapSamples > 0) {
        chunks.add(ShortArray(gapSamples))
      }
    }
    val total = chunks.sumOf { it.size }
    val out = ShortArray(total)
    var pos = 0
    for (c in chunks) {
      c.copyInto(out, pos)
      pos += c.size
    }
    return out
  }
}
