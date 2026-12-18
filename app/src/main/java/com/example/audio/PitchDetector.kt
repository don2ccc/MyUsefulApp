package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive

data class PitchReading(
  val frequencyHz: Double?,
  val noteName: String,
  val octave: Int?,
  val centsOffset: Float,
  val signalLevel: Float,
  val isConfident: Boolean,
)

object MusicTheory {
  private val NOTE_NAMES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

  data class InstrumentString(
    val number: Int,
    val label: String,
    val noteName: String,
    val octave: Int,
    val midi: Int,
  ) {
    fun frequency(a4RefHz: Int): Double = a4RefHz * 2.0.pow((midi - 69) / 12.0)
  }

  // Standard Guitar (6th to 1st string: E2 A2 D3 G3 B3 E4)
  val GUITAR_STANDARD =
    listOf(
      InstrumentString(6, "6 · E2", "E", 2, 40),
      InstrumentString(5, "5 · A2", "A", 2, 45),
      InstrumentString(4, "4 · D3", "D", 3, 50),
      InstrumentString(3, "3 · G3", "G", 3, 55),
      InstrumentString(2, "2 · B3", "B", 3, 59),
      InstrumentString(1, "1 · E4", "E", 4, 64),
    )

  // Standard Ukulele (4th to 1st string: G4 C4 E4 A4)
  val UKULELE_STANDARD =
    listOf(
      InstrumentString(4, "4 · G4", "G", 4, 67),
      InstrumentString(3, "3 · C4", "C", 4, 60),
      InstrumentString(2, "2 · E4", "E", 4, 64),
      InstrumentString(1, "1 · A4", "A", 4, 69),
    )

  fun analyzeFrequency(freqHz: Double, a4RefHz: Int): Triple<String, Int, Float> {
    val midiExact = 69.0 + 12.0 * log2(freqHz / a4RefHz.toDouble())
    val nearestMidi = midiExact.roundToInt()
    val cents = ((midiExact - nearestMidi) * 100.0).toFloat().coerceIn(-50f, 50f)
    val noteIndex = ((nearestMidi % 12) + 12) % 12
    val octave = (nearestMidi / 12) - 1
    return Triple(NOTE_NAMES[noteIndex], octave, cents)
  }

  fun centsBetween(detectedHz: Double, targetHz: Double): Float {
    return (1200.0 * log2(detectedHz / targetHz)).toFloat().coerceIn(-50f, 50f)
  }

  fun findNearestString(freqHz: Double, strings: List<InstrumentString>, a4RefHz: Int): InstrumentString? {
    return strings.minByOrNull { abs(1200.0 * log2(freqHz / it.frequency(a4RefHz))) }
  }
}

class PitchDetector {
  private val sampleRate = 44100
  private val windowSize = 4096

  @SuppressLint("MissingPermission")
  fun observePitch(a4RefProvider: () -> Int): Flow<PitchReading> =
    flow {
      val minBuf =
        AudioRecord.getMinBufferSize(
          sampleRate,
          AudioFormat.CHANNEL_IN_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
        )
      val bufferSize = maxOf(minBuf, windowSize * 2)
      val recorder =
        AudioRecord(
          MediaRecorder.AudioSource.MIC,
          sampleRate,
          AudioFormat.CHANNEL_IN_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
          bufferSize,
        )

      if (recorder.state != AudioRecord.STATE_INITIALIZED) {
        recorder.release()
        return@flow
      }

      val shortBuf = ShortArray(windowSize)
      val floatBuf = FloatArray(windowSize)

      try {
        recorder.startRecording()
        while (currentCoroutineContext().isActive) {
          val read = recorder.read(shortBuf, 0, windowSize)
          if (read > 0) {
            var sumSq = 0.0
            for (i in 0 until read) {
              val v = shortBuf[i] / 32768f
              floatBuf[i] = v
              sumSq += v * v
            }
            val rms = sqrt(sumSq / read).toFloat()
            val signalLevel = (rms * 6.5f).coerceIn(0f, 1f)

            if (rms < 0.012f || read < windowSize) {
              emit(
                PitchReading(
                  frequencyHz = null,
                  noteName = "--",
                  octave = null,
                  centsOffset = 0f,
                  signalLevel = signalLevel,
                  isConfident = false,
                )
              )
            } else {
              val detectedHz = detectYinPitch(floatBuf, sampleRate)
              if (detectedHz != null && detectedHz in 55.0..1200.0) {
                val (note, oct, cents) = MusicTheory.analyzeFrequency(detectedHz, a4RefProvider())
                emit(
                  PitchReading(
                    frequencyHz = detectedHz,
                    noteName = note,
                    octave = oct,
                    centsOffset = cents,
                    signalLevel = signalLevel,
                    isConfident = true,
                  )
                )
              } else {
                emit(
                  PitchReading(
                    frequencyHz = null,
                    noteName = "--",
                    octave = null,
                    centsOffset = 0f,
                    signalLevel = signalLevel,
                    isConfident = false,
                  )
                )
              }
            }
          }
        }
      } finally {
        runCatching { recorder.stop() }
        runCatching { recorder.release() }
      }
    }.flowOn(Dispatchers.Default)

  private fun detectYinPitch(buffer: FloatArray, sampleRate: Int): Double? {
    val halfSize = buffer.size / 2
    val minTau = (sampleRate / 1100.0).toInt().coerceAtLeast(16)
    val maxTau = (sampleRate / 60.0).toInt().coerceAtMost(halfSize - 1)
    if (maxTau <= minTau) return null

    val diff = FloatArray(maxTau + 1)
    for (tau in 1..maxTau) {
      var sum = 0f
      for (i in 0 until halfSize) {
        val delta = buffer[i] - buffer[i + tau]
        sum += delta * delta
      }
      diff[tau] = sum
    }

    val cmnd = FloatArray(maxTau + 1)
    cmnd[0] = 1f
    var runningSum = 0f
    for (tau in 1..maxTau) {
      runningSum += diff[tau]
      cmnd[tau] = if (runningSum > 0f) diff[tau] * tau / runningSum else 1f
    }

    val threshold = 0.16f
    var bestTau = -1
    var tau = minTau
    while (tau <= maxTau) {
      if (cmnd[tau] < threshold) {
        while (tau + 1 <= maxTau && cmnd[tau + 1] < cmnd[tau]) {
          tau++
        }
        bestTau = tau
        break
      }
      tau++
    }

    if (bestTau == -1) return null

    // Parabolic interpolation for sub-sample accuracy
    val refinedTau =
      if (bestTau in (minTau + 1) until maxTau) {
        val s0 = cmnd[bestTau - 1]
        val s1 = cmnd[bestTau]
        val s2 = cmnd[bestTau + 1]
        val denom = 2f * (2f * s1 - s2 - s0)
        if (abs(denom) > 1e-6f) bestTau + (s2 - s0) / denom else bestTau.toFloat()
      } else {
        bestTau.toFloat()
      }

    return if (refinedTau > 0f) sampleRate.toDouble() / refinedTau else null
  }
}
