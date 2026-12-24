package com.example.sensors

import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.math.sqrt

enum class MagneticAlertLevel(val label: String) {
  NORMAL("环境正常"),
  ELEVATED("轻微扰动"),
  STRONG("磁场异常"),
  PEAK("强磁 / 金属峰值"),
}

data class MagneticSampleAnalysis(
  val totalUt: Float,
  val deltaUt: Float,
  val acJitterUt: Float,
  val alertLevel: MagneticAlertLevel,
)

object MagneticFieldMath {
  fun computeMagnitude(bx: Float, by: Float, bz: Float): Float {
    val sq = bx * bx + by * by + bz * bz
    if (!sq.isFinite() || sq < 0f) return 0f
    return sqrt(sq)
  }

  fun computeBaselineDelta(totalUt: Float, baselineUt: Float): Float {
    val diff = abs(totalUt - baselineUt)
    return if (diff.isFinite()) diff else 0f
  }

  /**
   * Computes standard deviation of recent magnitude samples to highlight 50/60Hz AC current
   * or active coil jitter even when total magnitude delta is moderate.
   */
  fun computeAcJitter(recentMagnitudes: List<Float>): Float {
    if (recentMagnitudes.size < 3) return 0f
    var sum = 0f
    for (v in recentMagnitudes) {
      sum += v
    }
    val mean = sum / recentMagnitudes.size
    var varianceSum = 0f
    for (v in recentMagnitudes) {
      val d = v - mean
      varianceSum += d * d
    }
    val std = sqrt(varianceSum / recentMagnitudes.size)
    return if (std.isFinite()) std else 0f
  }

  fun classifyAlertLevel(deltaUt: Float, thresholdUt: Float): MagneticAlertLevel {
    val safeThreshold = thresholdUt.coerceAtLeast(5f)
    return when {
      deltaUt >= safeThreshold * 2.5f -> MagneticAlertLevel.PEAK
      deltaUt >= safeThreshold -> MagneticAlertLevel.STRONG
      deltaUt >= safeThreshold * 0.5f -> MagneticAlertLevel.ELEVATED
      else -> MagneticAlertLevel.NORMAL
    }
  }

  /**
   * Maps magnetic anomaly delta relative to threshold into a Geiger-counter tick interval (ms).
   * Returns null when anomaly is below alert onset (0.5x threshold).
   */
  fun computeGeigerIntervalMs(deltaUt: Float, thresholdUt: Float): Long? {
    val safeThreshold = thresholdUt.coerceAtLeast(5f)
    val onset = safeThreshold * 0.5f
    if (deltaUt < onset) return null
    val normalized = ((deltaUt - onset) / (safeThreshold * 3.0f)).coerceIn(0f, 1f)
    return (520f - normalized * (520f - 85f)).roundToLong().coerceIn(85L, 520L)
  }

  fun analyzeSample(
    bx: Float,
    by: Float,
    bz: Float,
    baselineUt: Float,
    thresholdUt: Float,
    recentWindow: List<Float>,
  ): MagneticSampleAnalysis {
    val total = computeMagnitude(bx, by, bz)
    val delta = computeBaselineDelta(total, baselineUt)
    val jitter = computeAcJitter(recentWindow + total)
    val level = classifyAlertLevel(delta, thresholdUt)
    return MagneticSampleAnalysis(
      totalUt = total,
      deltaUt = delta,
      acJitterUt = jitter,
      alertLevel = level,
    )
  }
}
