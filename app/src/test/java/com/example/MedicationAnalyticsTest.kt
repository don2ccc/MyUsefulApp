package com.example

import com.example.data.DoseDisplayStatus
import com.example.data.MedicationAnalytics
import com.example.data.MedicationIntakeLogEntity
import com.example.data.MedicationIntakeStatus
import com.example.data.MedicationPlanEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class MedicationAnalyticsTest {

  private fun calMillis(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long =
    Calendar.getInstance().apply {
      set(year, monthZeroBased, day, hour, minute, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

  @Test
  fun buildDaySchedule_classifiesAllStatusesCorrectly() {
    val now = calMillis(2026, Calendar.DECEMBER, 25, 12, 0)
    val createdAt = calMillis(2026, Calendar.DECEMBER, 20, 8, 0)
    val todayKey = MedicationAnalytics.dateKeyOf(now)

    val plan =
      MedicationPlanEntity(
        id = 1L,
        profileId = 1L,
        name = "氨氯地平",
        dosageText = "5mg",
        timesCsv = "08:00,10:00,12:10,20:00",
        daysOfWeekCsv = "1,2,3,4,5,6,7",
        createdAtMillis = createdAt,
      )

    val logs =
      listOf(
        MedicationIntakeLogEntity(
          id = 1L,
          profileId = 1L,
          planId = 1L,
          planNameSnapshot = "氨氯地平",
          dosageSnapshot = "5mg",
          dateKey = todayKey,
          scheduledTimeText = "08:00",
          statusName = MedicationIntakeStatus.TAKEN.name,
          takenAtMillis = calMillis(2026, Calendar.DECEMBER, 25, 8, 5),
        ),
      )

    val schedule = MedicationAnalytics.buildDaySchedule(listOf(plan), logs, nowMillis = now)
    assertEquals(4, schedule.size)
    assertEquals(DoseDisplayStatus.TAKEN, schedule[0].status)     // 08:00 taken
    assertEquals(DoseDisplayStatus.OVERDUE, schedule[1].status)   // 10:00 overdue (>45m past)
    assertEquals(DoseDisplayStatus.DUE_NOW, schedule[2].status)   // 12:10 within -15/+45m window
    assertEquals(DoseDisplayStatus.UPCOMING, schedule[3].status)  // 20:00 future
  }

  @Test
  fun computeAdherenceReport_calculatesRateStreakAndLowStock() {
    val now = calMillis(2026, Calendar.DECEMBER, 25, 21, 0)
    val createdAt = calMillis(2026, Calendar.DECEMBER, 23, 7, 0) // 3 active days: 23, 24, 25

    val plan =
      MedicationPlanEntity(
        id = 2L,
        profileId = 1L,
        name = "二甲双胍",
        dosageText = "0.5g",
        timesCsv = "08:00,20:00",
        daysOfWeekCsv = "1,2,3,4,5,6,7",
        remainingStock = 10, // 2/day => 5 days left (<= 7 => low stock)
        createdAtMillis = createdAt,
      )

    val d23 = MedicationAnalytics.dateKeyOf(calMillis(2026, Calendar.DECEMBER, 23, 12, 0))
    val d24 = MedicationAnalytics.dateKeyOf(calMillis(2026, Calendar.DECEMBER, 24, 12, 0))
    val d25 = MedicationAnalytics.dateKeyOf(calMillis(2026, Calendar.DECEMBER, 25, 12, 0))

    val logs =
      listOf(
        // Day 23: 1/2 (missed 20:00)
        logFor(plan, d23, "08:00", MedicationIntakeStatus.TAKEN),
        // Day 24: 2/2
        logFor(plan, d24, "08:00", MedicationIntakeStatus.TAKEN),
        logFor(plan, d24, "20:00", MedicationIntakeStatus.TAKEN),
        // Day 25: 2/2
        logFor(plan, d25, "08:00", MedicationIntakeStatus.TAKEN),
        logFor(plan, d25, "20:00", MedicationIntakeStatus.TAKEN),
      )

    val report = MedicationAnalytics.computeAdherenceReport(listOf(plan), logs, windowDays = 7, nowMillis = now)
    assertEquals(6, report.totalExpected)
    assertEquals(5, report.totalTaken)
    assertEquals(1, report.totalMissed)
    assertEquals(83, report.adherencePercent) // round(5/6 * 100) = 83
    assertEquals(2, report.streakDays) // Day 24 and Day 25 both 100%

    val medRow = report.byMedication.first()
    assertTrue(medRow.isLowStock)
    assertEquals(5, medRow.estimatedDaysLeft)
  }

  @Test
  fun computeNextTriggerMillis_skipsPastTimeAndPicksNextMatchingDay() {
    // 2026-12-25 is a Friday (ISO day 5) at 10:00
    val now = calMillis(2026, Calendar.DECEMBER, 25, 10, 0)
    val plan =
      MedicationPlanEntity(
        id = 3L,
        profileId = 1L,
        name = "维D",
        timesCsv = "08:00",
        daysOfWeekCsv = "5,7", // Fri & Sun only
        createdAtMillis = now,
      )

    val trigger = MedicationAnalytics.computeNextTriggerMillis(plan, nowMillis = now)
    assertNotNull(trigger)
    val cal = Calendar.getInstance().apply { timeInMillis = trigger!! }
    assertEquals(Calendar.SUNDAY, cal.get(Calendar.DAY_OF_WEEK))
    assertEquals(27, cal.get(Calendar.DAY_OF_MONTH))
    assertEquals(8, cal.get(Calendar.HOUR_OF_DAY))
  }

  private fun logFor(
    plan: MedicationPlanEntity,
    dateKey: String,
    timeText: String,
    status: MedicationIntakeStatus,
  ) = MedicationIntakeLogEntity(
    profileId = plan.profileId,
    planId = plan.id,
    planNameSnapshot = plan.name,
    dosageSnapshot = plan.dosageText,
    dateKey = dateKey,
    scheduledTimeText = timeText,
    statusName = status.name,
    takenAtMillis = System.currentTimeMillis(),
  )
}
