package com.example

import com.example.ar.ArMeasureMath
import com.example.ar.ArPoint3D
import com.example.ar.MeasureUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ArMeasureMathTest {

  @Test
  fun euclideanDistance3D_isAccurate() {
    val a = ArPoint3D(1f, 2f, -3f)
    val b = ArPoint3D(4f, 6f, -3f) // 3-4-0 -> 5.0m
    assertEquals(5.0f, ArMeasureMath.computeDistanceMeters(a, b, lockVertical = false), 1e-5f)

    val c = ArPoint3D(0f, 0f, 0f)
    val d = ArPoint3D(1f, 2f, 2f) // sqrt(1+4+4) = 3.0m
    assertEquals(3.0f, ArMeasureMath.computeDistanceMeters(c, d, lockVertical = false), 1e-5f)
  }

  @Test
  fun verticalLock_alignsXZToStartPointAndMeasuresOnlyY() {
    val start = ArPoint3D(1.25f, 0.10f, -2.40f)
    val candidate = ArPoint3D(3.80f, 2.95f, -0.50f)

    val resolved = ArMeasureMath.resolveTargetPoint(start, candidate, lockVertical = true)
    assertEquals(1.25f, resolved.x, 1e-5f)
    assertEquals(2.95f, resolved.y, 1e-5f)
    assertEquals(-2.40f, resolved.z, 1e-5f)

    val verticalDistance = ArMeasureMath.computeDistanceMeters(start, candidate, lockVertical = true)
    assertEquals(2.85f, verticalDistance, 1e-5f)
  }

  @Test
  fun formatDistance_switchesMetricUnitsAndConvertsImperialAccurately() {
    assertEquals("42.5 cm", ArMeasureMath.formatDistance(0.425f, MeasureUnit.METRIC))
    assertEquals("2.85 m", ArMeasureMath.formatDistance(2.85f, MeasureUnit.METRIC))
    assertEquals("10.0 in", ArMeasureMath.formatDistance(0.254f, MeasureUnit.IMPERIAL))
    assertEquals("3 ft 3.4 in", ArMeasureMath.formatDistance(1.0f, MeasureUnit.IMPERIAL))
    assertEquals("1 ft 0.0 in", ArMeasureMath.formatDistance(0.3048f, MeasureUnit.IMPERIAL))
  }

  @Test
  fun projectWorldToScreen_handlesFrontAndBehindCameraPoints() {
    // Simple perspective-like matrix where w = -z, x_ndc = x / -z, y_ndc = y / -z
    val vp = floatArrayOf(
      1f, 0f, 0f, 0f,
      0f, 1f, 0f, 0f,
      0f, 0f, -1f, -1f,
      0f, 0f, 0f, 0f,
    )

    val center = ArMeasureMath.projectWorldToScreen(
      worldPoint = ArPoint3D(0f, 0f, -2f),
      viewProjectionMatrix = vp,
      viewportWidth = 1000f,
      viewportHeight = 2000f,
    )
    assertNotNull(center)
    assertEquals(500f, center!!.x, 1e-3f)
    assertEquals(1000f, center.y, 1e-3f)

    val behind = ArMeasureMath.projectWorldToScreen(
      worldPoint = ArPoint3D(0f, 0f, 2f),
      viewProjectionMatrix = vp,
      viewportWidth = 1000f,
      viewportHeight = 2000f,
    )
    assertNull(behind)
  }
}
