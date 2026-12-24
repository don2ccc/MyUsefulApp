package com.example.ar

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class MeasureUnit(val shortLabel: String, val toggleLabel: String) {
  METRIC("m / cm", "公制 m/cm"),
  IMPERIAL("ft / in", "英制 ft/in"),
}

data class ArPoint3D(
  val x: Float,
  val y: Float,
  val z: Float,
) {
  fun distanceTo(other: ArPoint3D): Float {
    val dx = other.x - x
    val dy = other.y - y
    val dz = other.z - z
    return sqrt(dx * dx + dy * dy + dz * dz)
  }

  fun midpointTo(other: ArPoint3D): ArPoint3D {
    return ArPoint3D(
      x = (x + other.x) * 0.5f,
      y = (y + other.y) * 0.5f,
      z = (z + other.z) * 0.5f,
    )
  }
}

data class ScreenPoint2D(
  val x: Float,
  val y: Float,
)

data class ArSegmentRecord(
  val id: Long,
  val start: ArPoint3D,
  val end: ArPoint3D,
  val isVerticalLocked: Boolean,
) {
  val distanceMeters: Float
    get() = start.distanceTo(end)

  val midpoint: ArPoint3D
    get() = start.midpointTo(end)
}

object ArMeasureMath {
  private const val METERS_PER_INCH = 0.0254f
  private const val INCHES_PER_FOOT = 12f

  /**
   * When vertical height lock is enabled and a start point A exists, aligns X and Z
   * of the target point B to point A so only vertical Y-axis height difference is measured.
   */
  fun resolveTargetPoint(
    startPoint: ArPoint3D?,
    candidatePoint: ArPoint3D,
    lockVertical: Boolean,
  ): ArPoint3D {
    if (!lockVertical || startPoint == null) {
      return candidatePoint
    }
    return ArPoint3D(
      x = startPoint.x,
      y = candidatePoint.y,
      z = startPoint.z,
    )
  }

  fun computeDistanceMeters(
    start: ArPoint3D,
    end: ArPoint3D,
    lockVertical: Boolean = false,
  ): Float {
    val resolvedEnd = resolveTargetPoint(start, end, lockVertical)
    return if (lockVertical) {
      abs(resolvedEnd.y - start.y)
    } else {
      start.distanceTo(resolvedEnd)
    }
  }

  fun formatDistance(distanceMeters: Float, unit: MeasureUnit): String {
    val safeMeters = if (distanceMeters.isFinite() && distanceMeters > 0f) distanceMeters else 0f
    return when (unit) {
      MeasureUnit.METRIC -> {
        if (safeMeters < 1.0f) {
          val cm = safeMeters * 100f
          String.format(Locale.US, "%.1f cm", cm)
        } else {
          String.format(Locale.US, "%.2f m", safeMeters)
        }
      }
      MeasureUnit.IMPERIAL -> {
        val totalInches = safeMeters / METERS_PER_INCH
        if (totalInches < INCHES_PER_FOOT) {
          String.format(Locale.US, "%.1f in", totalInches)
        } else {
          var feet = (totalInches / INCHES_PER_FOOT).toInt()
          var tenthsOfInch = ((totalInches - feet * INCHES_PER_FOOT) * 10f).roundToInt()
          if (tenthsOfInch >= 120) {
            feet += 1
            tenthsOfInch = 0
          }
          val inches = tenthsOfInch / 10f
          String.format(Locale.US, "%d ft %.1f in", feet, inches)
        }
      }
    }
  }

  /**
   * Multiplies two 4x4 column-major OpenGL matrices: result = lhs * rhs.
   */
  fun multiplyMat4ColumnMajor(lhs: FloatArray, rhs: FloatArray): FloatArray {
    require(lhs.size >= 16 && rhs.size >= 16) { "Matrices must have at least 16 floats" }
    val out = FloatArray(16)
    for (col in 0 until 4) {
      val cOffset = col * 4
      for (row in 0 until 4) {
        out[cOffset + row] =
          lhs[row] * rhs[cOffset] +
            lhs[4 + row] * rhs[cOffset + 1] +
            lhs[8 + row] * rhs[cOffset + 2] +
            lhs[12 + row] * rhs[cOffset + 3]
      }
    }
    return out
  }

  /**
   * Projects a 3D world-space coordinate into 2D screen pixel coordinates using a 4x4 column-major
   * View-Projection matrix. Returns null if the point lies behind the camera plane.
   */
  fun projectWorldToScreen(
    worldPoint: ArPoint3D,
    viewProjectionMatrix: FloatArray,
    viewportWidth: Float,
    viewportHeight: Float,
  ): ScreenPoint2D? {
    if (viewProjectionMatrix.size < 16 || viewportWidth <= 0f || viewportHeight <= 0f) {
      return null
    }
    val x = worldPoint.x
    val y = worldPoint.y
    val z = worldPoint.z

    val clipX =
      viewProjectionMatrix[0] * x +
        viewProjectionMatrix[4] * y +
        viewProjectionMatrix[8] * z +
        viewProjectionMatrix[12]
    val clipY =
      viewProjectionMatrix[1] * x +
        viewProjectionMatrix[5] * y +
        viewProjectionMatrix[9] * z +
        viewProjectionMatrix[13]
    val clipW =
      viewProjectionMatrix[3] * x +
        viewProjectionMatrix[7] * y +
        viewProjectionMatrix[11] * z +
        viewProjectionMatrix[15]

    if (clipW <= 0.001f || !clipW.isFinite()) {
      return null
    }

    val ndcX = clipX / clipW
    val ndcY = clipY / clipW

    val screenX = (ndcX + 1f) * 0.5f * viewportWidth
    val screenY = (1f - ndcY) * 0.5f * viewportHeight
    if (!screenX.isFinite() || !screenY.isFinite()) {
      return null
    }
    return ScreenPoint2D(screenX, screenY)
  }
}
