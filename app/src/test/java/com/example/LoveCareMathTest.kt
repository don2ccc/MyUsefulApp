package com.example

import com.example.data.CareCategory
import com.example.data.CareDueStatus
import com.example.data.CareItemEntity
import com.example.data.LoveCareMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class LoveCareMathTest {

  private fun millisAt(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long =
    Calendar.getInstance().apply {
      set(year, monthZeroBased, day, hour, minute, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

  @Test
  fun computeNextDueMillis_addsExactIntervalDaysAndSetsTime() {
    val from = millisAt(2026, Calendar.DECEMBER, 20, 14, 30)
    val next = LoveCareMath.computeNextDueMillis(intervalDays = 3, reminderTimeText = "20:00", fromMillis = from)

    val cal = Calendar.getInstance().apply { timeInMillis = next }
    assertEquals(2026, cal.get(Calendar.YEAR))
    assertEquals(Calendar.DECEMBER, cal.get(Calendar.MONTH))
    assertEquals(23, cal.get(Calendar.DAY_OF_MONTH))
    assertEquals(20, cal.get(Calendar.HOUR_OF_DAY))
    assertEquals(0, cal.get(Calendar.MINUTE))
    assertEquals(0, cal.get(Calendar.SECOND))
  }

  @Test
  fun computeInitialNextDueMillis_schedulesTodayWhenFuture() {
    val now = millisAt(2026, Calendar.DECEMBER, 20, 10, 0)
    val next =
      LoveCareMath.computeInitialNextDueMillis(
        intervalDays = 3,
        reminderTimeText = "20:00",
        startToday = true,
        nowMillis = now,
      )
    val expected = millisAt(2026, Calendar.DECEMBER, 20, 20, 0)
    assertEquals(expected, next)
  }

  @Test
  fun computeInitialNextDueMillis_schedulesIntervalAheadWhenTodayTimePassed() {
    val now = millisAt(2026, Calendar.DECEMBER, 20, 21, 0)
    val next =
      LoveCareMath.computeInitialNextDueMillis(
        intervalDays = 3,
        reminderTimeText = "20:00",
        startToday = true,
        nowMillis = now,
      )
    val expected = millisAt(2026, Calendar.DECEMBER, 23, 20, 0)
    assertEquals(expected, next)
  }

  @Test
  fun computeInitialNextDueMillis_respectsStartTodayFalse() {
    val now = millisAt(2026, Calendar.DECEMBER, 20, 8, 0)
    val next =
      LoveCareMath.computeInitialNextDueMillis(
        intervalDays = 3,
        reminderTimeText = "20:00",
        startToday = false,
        nowMillis = now,
      )
    val expected = millisAt(2026, Calendar.DECEMBER, 23, 20, 0)
    assertEquals(expected, next)
  }

  @Test
  fun dueStatusOf_andRelativeLabel_reflectOverdueTodayAndUpcoming() {
    val now = millisAt(2026, Calendar.DECEMBER, 20, 12, 0)
    val base =
      CareItemEntity(
        id = 1L,
        title = "牙齿矫正调节",
        personName = "孩子",
        categoryName = CareCategory.ORTHODONTIC.name,
        intervalDays = 3,
        reminderTimeText = "20:00",
        nextDueAtMillis = now,
      )

    val overdueItem = base.copy(nextDueAtMillis = millisAt(2026, Calendar.DECEMBER, 18, 20, 0))
    assertEquals(CareDueStatus.OVERDUE, LoveCareMath.dueStatusOf(overdueItem, now))
    assertTrue(LoveCareMath.formatRelativeDue(overdueItem, now).contains("已逾期 2 天"))

    val todayItem = base.copy(nextDueAtMillis = millisAt(2026, Calendar.DECEMBER, 20, 20, 0))
    assertEquals(CareDueStatus.DUE_TODAY, LoveCareMath.dueStatusOf(todayItem, now))
    assertEquals("今天 20:00", LoveCareMath.formatRelativeDue(todayItem, now))

    val tomorrowItem = base.copy(nextDueAtMillis = millisAt(2026, Calendar.DECEMBER, 21, 20, 0))
    assertEquals(CareDueStatus.UPCOMING, LoveCareMath.dueStatusOf(tomorrowItem, now))
    assertEquals("明天 20:00", LoveCareMath.formatRelativeDue(tomorrowItem, now))

    val laterItem = base.copy(nextDueAtMillis = millisAt(2026, Calendar.DECEMBER, 23, 20, 0))
    assertEquals(CareDueStatus.UPCOMING, LoveCareMath.dueStatusOf(laterItem, now))
    assertTrue(LoveCareMath.formatRelativeDue(laterItem, now).startsWith("3 天后"))
  }
}
