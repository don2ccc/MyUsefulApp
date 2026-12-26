package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class ScheduledDoseItem(
  val plan: MedicationPlanEntity,
  val dateKey: String,
  val scheduledTimeText: String,
  val scheduledAtMillis: Long,
  val log: MedicationIntakeLogEntity?,
  val status: DoseDisplayStatus,
)

data class DailyAdherencePoint(
  val dateKey: String,
  val shortLabel: String,
  val takenCount: Int,
  val expectedCount: Int,
  val ratePercent: Int,
)

data class MedicationAdherenceRow(
  val plan: MedicationPlanEntity,
  val takenCount: Int,
  val expectedCount: Int,
  val ratePercent: Int,
  val isLowStock: Boolean,
  val estimatedDaysLeft: Int?,
)

data class MedicationReportSnapshot(
  val windowDays: Int,
  val totalExpected: Int,
  val totalTaken: Int,
  val totalSkipped: Int,
  val totalMissed: Int,
  val adherencePercent: Int,
  val streakDays: Int,
  val dailyPoints: List<DailyAdherencePoint>,
  val byMedication: List<MedicationAdherenceRow>,
)

object MedicationAnalytics {
  private const val DUE_WINDOW_BEFORE_MIN = 15
  private const val DUE_WINDOW_AFTER_MIN = 45
  private const val LOW_STOCK_DAYS_THRESHOLD = 7

  fun dateKeyOf(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))

  fun shortDayLabelOf(millis: Long): String =
    SimpleDateFormat("M/d", Locale.US).format(Date(millis))

  fun isoDayOfWeek(calendar: Calendar): Int {
    return when (calendar.get(Calendar.DAY_OF_WEEK)) {
      Calendar.MONDAY -> 1
      Calendar.TUESDAY -> 2
      Calendar.WEDNESDAY -> 3
      Calendar.THURSDAY -> 4
      Calendar.FRIDAY -> 5
      Calendar.SATURDAY -> 6
      Calendar.SUNDAY -> 7
      else -> 1
    }
  }

  fun parseTimeHm(timeText: String): Pair<Int, Int>? {
    val parts = timeText.trim().split(':')
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val min = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || min !in 0..59) return null
    return hour to min
  }

  fun formatTimeHm(hour: Int, minute: Int): String =
    String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

  fun scheduledMillisFor(dateCal: Calendar, timeText: String): Long? {
    val (hour, minute) = parseTimeHm(timeText) ?: return null
    val cal =
      (dateCal.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    return cal.timeInMillis
  }

  fun buildDaySchedule(
    plans: List<MedicationPlanEntity>,
    logs: List<MedicationIntakeLogEntity>,
    nowMillis: Long = System.currentTimeMillis(),
    dayOffsetFromToday: Int = 0,
  ): List<ScheduledDoseItem> {
    val dayCal =
      Calendar.getInstance().apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_YEAR, dayOffsetFromToday)
      }
    val dateKey = dateKeyOf(dayCal.timeInMillis)
    val weekday = isoDayOfWeek(dayCal)
    val logIndex =
      logs.filter { it.dateKey == dateKey }
        .associateBy { "${it.planId}|${it.scheduledTimeText}" }

    val items = mutableListOf<ScheduledDoseItem>()
    for (plan in plans) {
      if (!plan.isEnabled) continue
      if (weekday !in plan.activeDays) continue
      for (timeText in plan.reminderTimes) {
        val scheduledAt = scheduledMillisFor(dayCal, timeText) ?: continue
        val log = logIndex["${plan.id}|$timeText"]
        val status =
          when {
            log?.status == MedicationIntakeStatus.TAKEN -> DoseDisplayStatus.TAKEN
            log?.status == MedicationIntakeStatus.SKIPPED -> DoseDisplayStatus.SKIPPED
            nowMillis > scheduledAt + DUE_WINDOW_AFTER_MIN * 60_000L -> DoseDisplayStatus.OVERDUE
            nowMillis >= scheduledAt - DUE_WINDOW_BEFORE_MIN * 60_000L -> DoseDisplayStatus.DUE_NOW
            else -> DoseDisplayStatus.UPCOMING
          }
        items.add(
          ScheduledDoseItem(
            plan = plan,
            dateKey = dateKey,
            scheduledTimeText = timeText,
            scheduledAtMillis = scheduledAt,
            log = log,
            status = status,
          )
        )
      }
    }

    return items.sortedWith(
      compareBy<ScheduledDoseItem> { it.scheduledAtMillis }.thenBy { it.plan.name }
    )
  }

  fun findNextUpcomingDose(
    plans: List<MedicationPlanEntity>,
    logs: List<MedicationIntakeLogEntity>,
    nowMillis: Long = System.currentTimeMillis(),
  ): ScheduledDoseItem? {
    val today = buildDaySchedule(plans, logs, nowMillis, dayOffsetFromToday = 0)
    val activeToday =
      today.firstOrNull {
        it.status == DoseDisplayStatus.DUE_NOW || it.status == DoseDisplayStatus.UPCOMING
      }
    if (activeToday != null) return activeToday

    val overdueToday = today.firstOrNull { it.status == DoseDisplayStatus.OVERDUE }
    if (overdueToday != null) return overdueToday

    // Look ahead up to 7 days for next scheduled occurrence
    for (offset in 1..7) {
      val future = buildDaySchedule(plans, logs, nowMillis, dayOffsetFromToday = offset)
      if (future.isNotEmpty()) return future.first()
    }
    return null
  }

  fun computeNextTriggerMillis(
    plan: MedicationPlanEntity,
    nowMillis: Long = System.currentTimeMillis(),
    skipBufferMillis: Long = 15_000L,
  ): Long? {
    if (!plan.isEnabled) return null
    val times = plan.reminderTimes
    if (times.isEmpty()) return null
    val activeDays = plan.activeDays

    val baseCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    var earliest: Long? = null

    for (dayOffset in 0..8) {
      val cal = (baseCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
      if (isoDayOfWeek(cal) !in activeDays) continue
      for (timeText in times) {
        val candidate = scheduledMillisFor(cal, timeText) ?: continue
        if (candidate > nowMillis + skipBufferMillis) {
          if (earliest == null || candidate < earliest) {
            earliest = candidate
          }
        }
      }
      if (earliest != null) return earliest
    }
    return null
  }

  fun computeAdherenceReport(
    plans: List<MedicationPlanEntity>,
    logs: List<MedicationIntakeLogEntity>,
    windowDays: Int = 7,
    nowMillis: Long = System.currentTimeMillis(),
  ): MedicationReportSnapshot {
    val safeWindow = windowDays.coerceIn(1, 90)
    val enabledPlans = plans.filter { it.isEnabled }
    val logsByKey = logs.associateBy { "${it.planId}|${it.dateKey}|${it.scheduledTimeText}" }

    val dailyPoints = mutableListOf<DailyAdherencePoint>()
    var totalExpected = 0
    var totalTaken = 0
    var totalSkipped = 0
    var totalMissed = 0

    val perPlanExpected = mutableMapOf<Long, Int>()
    val perPlanTaken = mutableMapOf<Long, Int>()

    val baseCal = Calendar.getInstance().apply { timeInMillis = nowMillis }

    // Count from oldest day to today
    for (offset in (safeWindow - 1) downTo 0) {
      val cal = (baseCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
      val dateKey = dateKeyOf(cal.timeInMillis)
      val weekday = isoDayOfWeek(cal)
      val dayStart =
        (cal.clone() as Calendar).apply {
          set(Calendar.HOUR_OF_DAY, 0)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }.timeInMillis

      var dayExpected = 0
      var dayTaken = 0

      for (plan in enabledPlans) {
        // Don't penalize days strictly before the medication plan was created (unless logs already exist)
        val planCreatedDayStart = startOfDayMillis(plan.createdAtMillis)
        val hasLogOnDay = logs.any { it.planId == plan.id && it.dateKey == dateKey }
        if (dayStart < planCreatedDayStart && !hasLogOnDay) continue
        if (weekday !in plan.activeDays) continue

        for (timeText in plan.reminderTimes) {
          val scheduledAt = scheduledMillisFor(cal, timeText) ?: continue
          val log = logsByKey["${plan.id}|$dateKey|$timeText"]
          val isTodayFuture = offset == 0 && scheduledAt > nowMillis && log == null
          if (isTodayFuture) continue

          dayExpected++
          totalExpected++
          perPlanExpected[plan.id] = (perPlanExpected[plan.id] ?: 0) + 1

          when (log?.status) {
            MedicationIntakeStatus.TAKEN -> {
              dayTaken++
              totalTaken++
              perPlanTaken[plan.id] = (perPlanTaken[plan.id] ?: 0) + 1
            }
            MedicationIntakeStatus.SKIPPED -> totalSkipped++
            null -> totalMissed++
          }
        }
      }

      val dayRate = if (dayExpected > 0) ((dayTaken * 100f) / dayExpected).roundToInt() else 0
      dailyPoints.add(
        DailyAdherencePoint(
          dateKey = dateKey,
          shortLabel = shortDayLabelOf(cal.timeInMillis),
          takenCount = dayTaken,
          expectedCount = dayExpected,
          ratePercent = dayRate,
        )
      )
    }

    val overallRate =
      if (totalExpected > 0) ((totalTaken * 100f) / totalExpected).roundToInt() else 0

    val streakDays = computePerfectStreakDays(enabledPlans, logs, nowMillis)

    val byMedication =
      plans.map { plan ->
        val exp = perPlanExpected[plan.id] ?: 0
        val tak = perPlanTaken[plan.id] ?: 0
        val rate = if (exp > 0) ((tak * 100f) / exp).roundToInt() else 0
        val dosesPerWeek = (plan.reminderTimes.size * plan.activeDays.size).coerceAtLeast(0)
        val estDaysLeft =
          if (plan.remainingStock != null && dosesPerWeek > 0) {
            val avgPerDay = dosesPerWeek / 7.0
            (plan.remainingStock / avgPerDay).toInt().coerceAtLeast(0)
          } else null
        MedicationAdherenceRow(
          plan = plan,
          takenCount = tak,
          expectedCount = exp,
          ratePercent = rate,
          isLowStock = estDaysLeft != null && estDaysLeft <= LOW_STOCK_DAYS_THRESHOLD,
          estimatedDaysLeft = estDaysLeft,
        )
      }.sortedWith(
        compareBy<MedicationAdherenceRow> { !it.plan.isEnabled }
          .thenBy { if (it.isLowStock) 0 else 1 }
          .thenBy { it.ratePercent }
      )

    return MedicationReportSnapshot(
      windowDays = safeWindow,
      totalExpected = totalExpected,
      totalTaken = totalTaken,
      totalSkipped = totalSkipped,
      totalMissed = totalMissed,
      adherencePercent = overallRate,
      streakDays = streakDays,
      dailyPoints = dailyPoints,
      byMedication = byMedication,
    )
  }

  private fun computePerfectStreakDays(
    enabledPlans: List<MedicationPlanEntity>,
    logs: List<MedicationIntakeLogEntity>,
    nowMillis: Long,
  ): Int {
    if (enabledPlans.isEmpty()) return 0
    val logsByKey = logs.associateBy { "${it.planId}|${it.dateKey}|${it.scheduledTimeText}" }
    val baseCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    var streak = 0

    for (offset in 0..60) {
      val cal = (baseCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
      val dateKey = dateKeyOf(cal.timeInMillis)
      val weekday = isoDayOfWeek(cal)
      val dayStart = startOfDayMillis(cal.timeInMillis)

      var expected = 0
      var taken = 0

      for (plan in enabledPlans) {
        val createdDayStart = startOfDayMillis(plan.createdAtMillis)
        val hasLogOnDay = logs.any { it.planId == plan.id && it.dateKey == dateKey }
        if (dayStart < createdDayStart && !hasLogOnDay) continue
        if (weekday !in plan.activeDays) continue
        for (timeText in plan.reminderTimes) {
          val scheduledAt = scheduledMillisFor(cal, timeText) ?: continue
          val log = logsByKey["${plan.id}|$dateKey|$timeText"]
          if (offset == 0 && scheduledAt > nowMillis && log == null) continue
          expected++
          if (log?.status == MedicationIntakeStatus.TAKEN) taken++
        }
      }

      if (expected == 0) {
        if (offset == 0) continue else break
      }
      if (taken == expected) {
        streak++
      } else {
        // Don't break the streak if today is still in progress and nothing was missed yet
        break
      }
    }
    return streak
  }

  private fun startOfDayMillis(millis: Long): Long =
    Calendar.getInstance().apply {
      timeInMillis = millis
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
