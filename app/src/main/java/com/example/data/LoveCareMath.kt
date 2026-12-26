package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class CareDueStatus(val label: String) {
  OVERDUE("已逾期"),
  DUE_TODAY("今日待办"),
  UPCOMING("未到期"),
}

object LoveCareMath {
  private const val MILLIS_PER_DAY = 86_400_000L

  fun startOfDayMillis(millis: Long): Long =
    Calendar.getInstance().apply {
      timeInMillis = millis
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

  /**
   * Computes the next reminder timestamp `intervalDays` days after `fromMillis` at `reminderTimeText`.
   */
  fun computeNextDueMillis(
    intervalDays: Int,
    reminderTimeText: String,
    fromMillis: Long = System.currentTimeMillis(),
  ): Long {
    val safeInterval = intervalDays.coerceIn(1, 365)
    val (hour, minute) = MedicationAnalytics.parseTimeHm(reminderTimeText) ?: (20 to 0)
    return Calendar.getInstance().apply {
      timeInMillis = fromMillis
      add(Calendar.DAY_OF_YEAR, safeInterval)
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }

  /**
   * Computes the initial trigger time when creating a new care item.
   * If `startToday` is true and today's reminder time hasn't passed yet, schedules today;
   * otherwise schedules `intervalDays` days out.
   */
  fun computeInitialNextDueMillis(
    intervalDays: Int,
    reminderTimeText: String,
    startToday: Boolean = true,
    nowMillis: Long = System.currentTimeMillis(),
  ): Long {
    if (startToday) {
      val (hour, minute) = MedicationAnalytics.parseTimeHm(reminderTimeText) ?: (20 to 0)
      val todayCandidate =
        Calendar.getInstance().apply {
          timeInMillis = nowMillis
          set(Calendar.HOUR_OF_DAY, hour)
          set(Calendar.MINUTE, minute)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }.timeInMillis
      if (todayCandidate > nowMillis + 60_000L) {
        return todayCandidate
      }
    }
    return computeNextDueMillis(intervalDays, reminderTimeText, nowMillis)
  }

  fun dueStatusOf(item: CareItemEntity, nowMillis: Long = System.currentTimeMillis()): CareDueStatus {
    val todayStart = startOfDayMillis(nowMillis)
    val dueDayStart = startOfDayMillis(item.nextDueAtMillis)
    return when {
      dueDayStart < todayStart -> CareDueStatus.OVERDUE
      dueDayStart == todayStart -> CareDueStatus.DUE_TODAY
      else -> CareDueStatus.UPCOMING
    }
  }

  fun daysDifferenceFromToday(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): Int {
    val diff = startOfDayMillis(targetMillis) - startOfDayMillis(nowMillis)
    return (diff / MILLIS_PER_DAY).toInt()
  }

  fun formatRelativeDue(item: CareItemEntity, nowMillis: Long = System.currentTimeMillis()): String {
    val daysDiff = daysDifferenceFromToday(item.nextDueAtMillis, nowMillis)
    val datePart = SimpleDateFormat("M/d", Locale.US).format(Date(item.nextDueAtMillis))
    return when {
      daysDiff < 0 -> "已逾期 ${-daysDiff} 天（$datePart）"
      daysDiff == 0 -> "今天 ${item.reminderTimeText}"
      daysDiff == 1 -> "明天 ${item.reminderTimeText}"
      else -> "$daysDiff 天后 · $datePart ${item.reminderTimeText}"
    }
  }

  fun formatShortDateTime(millis: Long): String =
    SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date(millis))
}
