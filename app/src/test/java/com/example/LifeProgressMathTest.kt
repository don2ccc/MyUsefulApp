package com.example

import com.example.life.LifeProgressMath
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeProgressMathTest {

  @Test
  fun todayProgress_noonIsHalfDay() {
    val cal = Calendar.getInstance().apply {
      clear()
      set(2026, Calendar.JUNE, 15, 12, 0, 0)
    }
    val snap =
      LifeProgressMath.computeSnapshot(
        birthYear = 1996,
        birthMonth = 6,
        birthDay = 15,
        expectedLifespanYears = 80,
        nowMillis = cal.timeInMillis,
      )
    assertEquals(0.5f, snap.todayProgress, 0.005f)
    assertEquals("50.00%", snap.todayPercentText)
  }

  @Test
  fun yearProgress_handlesLeapAndNonLeapYearsAccurately() {
    val leapCal = Calendar.getInstance().apply {
      clear()
      set(2024, Calendar.DECEMBER, 31, 0, 0, 0)
    }
    val leapSnap =
      LifeProgressMath.computeSnapshot(
        birthYear = 1996,
        birthMonth = 6,
        birthDay = 15,
        expectedLifespanYears = 80,
        nowMillis = leapCal.timeInMillis,
      )
    assertEquals(366, leapSnap.yearTotalDays)
    assertEquals(366, leapSnap.yearDayIndex)
    assertTrue(leapSnap.yearProgress > 0.99f)

    val regularCal = Calendar.getInstance().apply {
      clear()
      set(2026, Calendar.JANUARY, 1, 0, 0, 0)
    }
    val regularSnap =
      LifeProgressMath.computeSnapshot(
        birthYear = 1996,
        birthMonth = 6,
        birthDay = 15,
        expectedLifespanYears = 80,
        nowMillis = regularCal.timeInMillis,
      )
    assertEquals(365, regularSnap.yearTotalDays)
    assertEquals(1, regularSnap.yearDayIndex)
    assertEquals(0f, regularSnap.yearProgress, 0.0001f)
  }

  @Test
  fun lifeProgress_midpointMatchesHalfLifespan() {
    val cal = Calendar.getInstance().apply {
      clear()
      set(2036, Calendar.JUNE, 15, 0, 0, 0)
    }
    val snap =
      LifeProgressMath.computeSnapshot(
        birthYear = 1996,
        birthMonth = 6,
        birthDay = 15,
        expectedLifespanYears = 80,
        nowMillis = cal.timeInMillis,
      )
    assertEquals(0.5f, snap.lifeProgress, 0.01f)
    assertEquals(40, snap.completedYearsCount)
    assertEquals(80, snap.expectedLifespanYears)
  }

  @Test
  fun lifeProgress_clampsOutOfBoundsDatesSafely() {
    val futureBirth = Calendar.getInstance().apply {
      clear()
      set(2020, Calendar.JANUARY, 1, 0, 0, 0)
    }
    val snap =
      LifeProgressMath.computeSnapshot(
        birthYear = 2025,
        birthMonth = 2,
        birthDay = 31, // clamped to Feb 28 safely
        expectedLifespanYears = 80,
        nowMillis = futureBirth.timeInMillis,
      )
    assertEquals(0f, snap.lifeProgress, 0.0001f)
    assertEquals(0L, snap.livedDays)
    assertEquals(0, snap.completedYearsCount)
  }
}
