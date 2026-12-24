package com.example.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class MagneticDetectorState(
  val hasSensor: Boolean = true,
  val isScanning: Boolean = false,
  val isCalibrating: Boolean = false,
  val sensorAccuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_HIGH,
  val bx: Float = 0f,
  val by: Float = 0f,
  val bz: Float = 0f,
  val totalUt: Float = 0f,
  val baselineUt: Float = 45f,
  val deltaUt: Float = 0f,
  val peakDeltaUt: Float = 0f,
  val acJitterUt: Float = 0f,
  val thresholdUt: Float = 25f,
  val alertLevel: MagneticAlertLevel = MagneticAlertLevel.NORMAL,
  val waveformDeltaUt: List<Float> = emptyList(),
  val audioFeedbackEnabled: Boolean = true,
  val hapticFeedbackEnabled: Boolean = true,
)

class MagneticDetectorManager(context: Context) {
  private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
  private val magnetSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

  private val _state = MutableStateFlow(MagneticDetectorState(hasSensor = magnetSensor != null))
  val state: StateFlow<MagneticDetectorState> = _state.asStateFlow()

  private var isListening = false
  private val recentMagnitudes = ArrayDeque<Float>(20)
  private val waveformBuffer = ArrayDeque<Float>(WAVEFORM_CAPACITY)
  private val calibrationSamples = mutableListOf<Float>()
  private var needsAutoBaseline = true
  private var isCalibratingInternal = false

  private val listener =
    object : SensorEventListener {
      override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_MAGNETIC_FIELD) return
        val bx = event.values[0]
        val by = event.values[1]
        val bz = event.values[2]
        val total = MagneticFieldMath.computeMagnitude(bx, by, bz)

        if (needsAutoBaseline || isCalibratingInternal) {
          calibrationSamples.add(total)
          if (calibrationSamples.size >= CALIBRATION_SAMPLE_COUNT) {
            val avg = calibrationSamples.average().toFloat()
            calibrationSamples.clear()
            needsAutoBaseline = false
            isCalibratingInternal = false
            recentMagnitudes.clear()
            waveformBuffer.clear()
            _state.update {
              it.copy(
                baselineUt = avg,
                peakDeltaUt = 0f,
                isCalibrating = false,
                bx = bx,
                by = by,
                bz = bz,
                totalUt = total,
                deltaUt = 0f,
                acJitterUt = 0f,
                alertLevel = MagneticAlertLevel.NORMAL,
                waveformDeltaUt = emptyList(),
              )
            }
          } else {
            _state.update {
              it.copy(
                isCalibrating = true,
                bx = bx,
                by = by,
                bz = bz,
                totalUt = total,
              )
            }
          }
          return
        }

        val currentState = _state.value
        val analysis =
          MagneticFieldMath.analyzeSample(
            bx = bx,
            by = by,
            bz = bz,
            baselineUt = currentState.baselineUt,
            thresholdUt = currentState.thresholdUt,
            recentWindow = recentMagnitudes.toList(),
          )

        if (recentMagnitudes.size >= JITTER_WINDOW_SIZE) {
          recentMagnitudes.removeFirst()
        }
        recentMagnitudes.addLast(total)

        if (waveformBuffer.size >= WAVEFORM_CAPACITY) {
          waveformBuffer.removeFirst()
        }
        waveformBuffer.addLast(analysis.deltaUt)

        val nextPeak = maxOf(currentState.peakDeltaUt, analysis.deltaUt)
        _state.update {
          it.copy(
            isCalibrating = false,
            bx = bx,
            by = by,
            bz = bz,
            totalUt = analysis.totalUt,
            deltaUt = analysis.deltaUt,
            peakDeltaUt = nextPeak,
            acJitterUt = analysis.acJitterUt,
            alertLevel = analysis.alertLevel,
            waveformDeltaUt = waveformBuffer.toList(),
          )
        }
      }

      override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        _state.update { it.copy(sensorAccuracy = accuracy) }
      }
    }

  fun startScanning() {
    val sensor = magnetSensor ?: run {
      _state.update { it.copy(hasSensor = false, isScanning = false) }
      return
    }
    if (isListening) return
    isListening = sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
    _state.update { it.copy(hasSensor = true, isScanning = isListening) }
  }

  fun stopScanning() {
    if (!isListening) return
    sensorManager.unregisterListener(listener)
    isListening = false
    _state.update { it.copy(isScanning = false, isCalibrating = false) }
  }

  fun calibrateBaseline() {
    calibrationSamples.clear()
    isCalibratingInternal = true
    _state.update { it.copy(isCalibrating = true, peakDeltaUt = 0f) }
  }

  fun resetPeak() {
    _state.update { it.copy(peakDeltaUt = it.deltaUt) }
  }

  fun setThresholdUt(value: Float) {
    val clamped = value.coerceIn(10f, 120f)
    _state.update { st ->
      st.copy(
        thresholdUt = clamped,
        alertLevel = MagneticFieldMath.classifyAlertLevel(st.deltaUt, clamped),
      )
    }
  }

  fun toggleAudioFeedback() {
    _state.update { it.copy(audioFeedbackEnabled = !it.audioFeedbackEnabled) }
  }

  fun toggleHapticFeedback() {
    _state.update { it.copy(hapticFeedbackEnabled = !it.hapticFeedbackEnabled) }
  }

  companion object {
    private const val CALIBRATION_SAMPLE_COUNT = 12
    private const val JITTER_WINDOW_SIZE = 16
    private const val WAVEFORM_CAPACITY = 90
  }
}
