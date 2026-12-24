package com.example

import com.example.sensors.MagneticAlertLevel
import com.example.sensors.MagneticFieldMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MagneticFieldMathTest {

  @Test
  fun magnitudeAndBaselineDelta_areAccurate() {
    val mag = MagneticFieldMath.computeMagnitude(30f, 40f, 0f)
    assertEquals(50f, mag, 1e-4f)

    val delta = MagneticFieldMath.computeBaselineDelta(totalUt = 82.5f, baselineUt = 47.5f)
    assertEquals(35f, delta, 1e-4f)
  }

  @Test
  fun acJitter_distinguishesSteadyFromOscillatingField() {
    val steady = listOf(48.0f, 48.0f, 48.0f, 48.0f, 48.0f)
    assertEquals(0f, MagneticFieldMath.computeAcJitter(steady), 1e-4f)

    val oscillating = listOf(44f, 52f, 44f, 52f, 44f, 52f)
    val jitter = MagneticFieldMath.computeAcJitter(oscillating)
    assertEquals(4.0f, jitter, 1e-3f)
  }

  @Test
  fun alertClassificationAndGeigerIntervals_scaleMonotonically() {
    assertEquals(MagneticAlertLevel.NORMAL, MagneticFieldMath.classifyAlertLevel(5f, 25f))
    assertEquals(MagneticAlertLevel.ELEVATED, MagneticFieldMath.classifyAlertLevel(15f, 25f))
    assertEquals(MagneticAlertLevel.STRONG, MagneticFieldMath.classifyAlertLevel(30f, 25f))
    assertEquals(MagneticAlertLevel.PEAK, MagneticFieldMath.classifyAlertLevel(70f, 25f))

    assertNull(MagneticFieldMath.computeGeigerIntervalMs(10f, 25f))
    val slow = MagneticFieldMath.computeGeigerIntervalMs(15f, 25f)
    val fast = MagneticFieldMath.computeGeigerIntervalMs(85f, 25f)
    assertNotNull(slow)
    assertNotNull(fast)
    assertTrue(fast!! < slow!!)
  }
}
