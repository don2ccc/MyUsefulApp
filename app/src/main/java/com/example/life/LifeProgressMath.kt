package com.example.life

import java.util.Calendar
import java.util.Locale

enum class LifeBarDimension(val label: String, val code: String) {
  TODAY("今日", "TODAY"),
  YEAR("今年", "YEAR"),
  LIFE("人生", "LIFE"),
  ALL("三合一", "ALL"),
}

data class LifeProgressSnapshot(
  val todayProgress: Float,
  val todayPercentText: String,
  val todayRemainingText: String,
  val yearProgress: Float,
  val yearPercentText: String,
  val yearDayIndex: Int,
  val yearTotalDays: Int,
  val yearRemainingDays: Int,
  val lifeProgress: Float,
  val lifePercentText: String,
  val livedYearsExact: Double,
  val livedDays: Long,
  val totalDays: Long,
  val remainingDays: Long,
  val livedWeeks: Long,
  val totalWeeks: Long,
  val completedYearsCount: Int,
  val expectedLifespanYears: Int,
)

object LifeProgressMath {

  fun computeSnapshot(
    birthYear: Int,
    birthMonth: Int,
    birthDay: Int,
    expectedLifespanYears: Int,
    nowMillis: Long = System.currentTimeMillis(),
  ): LifeProgressSnapshot {
    val safeLifespan = expectedLifespanYears.coerceIn(30, 120)
    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }

    // 1. Today progress [00:00:00, next 00:00:00)
    val startOfDay = (nowCal.clone() as Calendar).apply {
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val startOfNextDay = (startOfDay.clone() as Calendar).apply {
      add(Calendar.DAY_OF_YEAR, 1)
    }
    val dayDurationMs = (startOfNextDay.timeInMillis - startOfDay.timeInMillis).coerceAtLeast(1L)
    val dayElapsedMs = (nowMillis - startOfDay.timeInMillis).coerceIn(0L, dayDurationMs)
    val todayFraction = (dayElapsedMs.toDouble() / dayDurationMs.toDouble()).toFloat().coerceIn(0f, 1f)
    val todayRemainingMinutes = ((dayDurationMs - dayElapsedMs) / 60_000L).coerceAtLeast(0L)
    val remHours = todayRemainingMinutes / 60L
    val remMins = todayRemainingMinutes % 60L
    val todayRemainingText = "余 ${remHours}h ${String.format(Locale.US, "%02d", remMins)}m"

    // 2. Year progress [Jan 1 00:00, next Jan 1 00:00)
    val currentYear = nowCal.get(Calendar.YEAR)
    val startOfYear = Calendar.getInstance().apply {
      clear()
      set(currentYear, Calendar.JANUARY, 1, 0, 0, 0)
    }
    val startOfNextYear = Calendar.getInstance().apply {
      clear()
      set(currentYear + 1, Calendar.JANUARY, 1, 0, 0, 0)
    }
    val yearDurationMs = (startOfNextYear.timeInMillis - startOfYear.timeInMillis).coerceAtLeast(1L)
    val yearElapsedMs = (nowMillis - startOfYear.timeInMillis).coerceIn(0L, yearDurationMs)
    val yearFraction = (yearElapsedMs.toDouble() / yearDurationMs.toDouble()).toFloat().coerceIn(0f, 1f)
    val yearTotalDays = startOfYear.getActualMaximum(Calendar.DAY_OF_YEAR)
    val yearDayIndex = nowCal.get(Calendar.DAY_OF_YEAR).coerceIn(1, yearTotalDays)
    val yearRemainingDays = (yearTotalDays - yearDayIndex).coerceAtLeast(0)

    // 3. Life progress [birthDate, birthDate + expectedLifespanYears)
    val safeMonth = birthMonth.coerceIn(1, 12)
    val monthProbe = Calendar.getInstance().apply {
      clear()
      set(birthYear.coerceIn(1900, 2100), safeMonth - 1, 1)
    }
    val maxDayInBirthMonth = monthProbe.getActualMaximum(Calendar.DAY_OF_MONTH)
    val safeDay = birthDay.coerceIn(1, maxDayInBirthMonth)

    val birthCal = Calendar.getInstance().apply {
      clear()
      set(birthYear.coerceIn(1900, 2100), safeMonth - 1, safeDay, 0, 0, 0)
    }
    val targetEndCal = Calendar.getInstance().apply {
      clear()
      set(birthYear.coerceIn(1900, 2100) + safeLifespan, safeMonth - 1, safeDay, 0, 0, 0)
    }

    val msPerDay = 86_400_000.0
    val totalLifeMs = (targetEndCal.timeInMillis - birthCal.timeInMillis).coerceAtLeast(1L)
    val elapsedLifeMs = (nowMillis - birthCal.timeInMillis).coerceIn(0L, totalLifeMs)
    val lifeFraction = (elapsedLifeMs.toDouble() / totalLifeMs.toDouble()).toFloat().coerceIn(0f, 1f)

    val livedDays = (elapsedLifeMs / msPerDay).toLong().coerceAtLeast(0L)
    val totalDays = (totalLifeMs / msPerDay).toLong().coerceAtLeast(1L)
    val remainingDays = (totalDays - livedDays).coerceAtLeast(0L)
    val livedWeeks = livedDays / 7L
    val totalWeeks = totalDays / 7L
    val livedYearsExact = (elapsedLifeMs.toDouble() / totalLifeMs.toDouble()) * safeLifespan
    val completedYearsCount = livedYearsExact.toInt().coerceIn(0, safeLifespan)

    return LifeProgressSnapshot(
      todayProgress = todayFraction,
      todayPercentText = formatPercent(todayFraction, 2),
      todayRemainingText = todayRemainingText,
      yearProgress = yearFraction,
      yearPercentText = formatPercent(yearFraction, 2),
      yearDayIndex = yearDayIndex,
      yearTotalDays = yearTotalDays,
      yearRemainingDays = yearRemainingDays,
      lifeProgress = lifeFraction,
      lifePercentText = formatPercent(lifeFraction, 2),
      livedYearsExact = livedYearsExact,
      livedDays = livedDays,
      totalDays = totalDays,
      remainingDays = remainingDays,
      livedWeeks = livedWeeks,
      totalWeeks = totalWeeks,
      completedYearsCount = completedYearsCount,
      expectedLifespanYears = safeLifespan,
    )
  }

  fun formatPercent(fraction: Float, decimals: Int = 2): String {
    val pct = (fraction.coerceIn(0f, 1f) * 100f)
    return String.format(Locale.US, "%.${decimals}f%%", pct)
  }
}
