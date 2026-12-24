package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.PodPreferencesRepository
import com.example.life.LifeBarDimension
import com.example.life.LifeProgressMath
import kotlin.math.roundToInt

class LifeProgressWidgetProvider : AppWidgetProvider() {

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    for (widgetId in appWidgetIds) {
      updateSingleWidget(context, appWidgetManager, widgetId)
    }
  }

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    if (
      intent.action == Intent.ACTION_DATE_CHANGED ||
        intent.action == Intent.ACTION_TIME_CHANGED ||
        intent.action == Intent.ACTION_TIMEZONE_CHANGED
    ) {
      updateAllWidgets(context)
    }
  }

  companion object {
    const val EXTRA_OPEN_SCREEN = "extra_open_screen"
    const val TARGET_LIFE_PROGRESS = "LIFE_PROGRESS"

    fun updateAllWidgets(context: Context) {
      val manager = AppWidgetManager.getInstance(context)
      val ids = manager.getAppWidgetIds(ComponentName(context, LifeProgressWidgetProvider::class.java))
      if (ids.isNotEmpty()) {
        for (id in ids) {
          updateSingleWidget(context, manager, id)
        }
      }
    }

    private fun updateSingleWidget(
      context: Context,
      manager: AppWidgetManager,
      widgetId: Int,
    ) {
      val config = PodPreferencesRepository.loadWidgetLifeConfig(context)
      val snapshot =
        LifeProgressMath.computeSnapshot(
          birthYear = config.birthYear,
          birthMonth = config.birthMonth,
          birthDay = config.birthDay,
          expectedLifespanYears = config.expectedLifespanYears,
        )

      val views = RemoteViews(context.packageName, R.layout.widget_life_progress)
      val isDark = config.widgetDarkTheme
      val primaryTextColor = if (isDark) Color.WHITE else Color.parseColor("#111111")

      views.setInt(
        R.id.widget_root,
        "setBackgroundResource",
        if (isDark) R.drawable.widget_life_bg_dark else R.drawable.widget_life_bg_light,
      )

      val showToday = config.widgetDimension == LifeBarDimension.ALL || config.widgetDimension == LifeBarDimension.TODAY
      val showYear = config.widgetDimension == LifeBarDimension.ALL || config.widgetDimension == LifeBarDimension.YEAR
      val showLife = config.widgetDimension == LifeBarDimension.ALL || config.widgetDimension == LifeBarDimension.LIFE

      views.setViewVisibility(R.id.row_today, if (showToday) View.VISIBLE else View.GONE)
      views.setViewVisibility(R.id.row_year, if (showYear) View.VISIBLE else View.GONE)
      views.setViewVisibility(R.id.row_life, if (showLife) View.VISIBLE else View.GONE)

      // Update Today row
      views.setTextViewText(R.id.label_today, "TODAY · 今日  ${snapshot.todayRemainingText}")
      views.setTextViewText(R.id.pct_today, snapshot.todayPercentText)
      views.setTextColor(R.id.label_today, primaryTextColor)
      views.setTextColor(R.id.pct_today, primaryTextColor)
      val todayProgressInt = (snapshot.todayProgress * 1000f).roundToInt().coerceIn(0, 1000)
      views.setViewVisibility(R.id.bar_today_light, if (isDark) View.GONE else View.VISIBLE)
      views.setViewVisibility(R.id.bar_today_dark, if (isDark) View.VISIBLE else View.GONE)
      views.setProgressBar(R.id.bar_today_light, 1000, todayProgressInt, false)
      views.setProgressBar(R.id.bar_today_dark, 1000, todayProgressInt, false)

      // Update Year row
      views.setTextViewText(R.id.label_year, "YEAR · 今年  ${snapshot.yearDayIndex}/${snapshot.yearTotalDays}d")
      views.setTextViewText(R.id.pct_year, snapshot.yearPercentText)
      views.setTextColor(R.id.label_year, primaryTextColor)
      views.setTextColor(R.id.pct_year, primaryTextColor)
      val yearProgressInt = (snapshot.yearProgress * 1000f).roundToInt().coerceIn(0, 1000)
      views.setViewVisibility(R.id.bar_year_light, if (isDark) View.GONE else View.VISIBLE)
      views.setViewVisibility(R.id.bar_year_dark, if (isDark) View.VISIBLE else View.GONE)
      views.setProgressBar(R.id.bar_year_light, 1000, yearProgressInt, false)
      views.setProgressBar(R.id.bar_year_dark, 1000, yearProgressInt, false)

      // Update Life row
      views.setTextViewText(R.id.label_life, "LIFE · 人生  ${snapshot.completedYearsCount}/${snapshot.expectedLifespanYears}岁")
      views.setTextViewText(R.id.pct_life, snapshot.lifePercentText)
      views.setTextColor(R.id.label_life, primaryTextColor)
      views.setTextColor(R.id.pct_life, primaryTextColor)
      val lifeProgressInt = (snapshot.lifeProgress * 1000f).roundToInt().coerceIn(0, 1000)
      views.setViewVisibility(R.id.bar_life_light, if (isDark) View.GONE else View.VISIBLE)
      views.setViewVisibility(R.id.bar_life_dark, if (isDark) View.VISIBLE else View.GONE)
      views.setProgressBar(R.id.bar_life_light, 1000, lifeProgressInt, false)
      views.setProgressBar(R.id.bar_life_dark, 1000, lifeProgressInt, false)

      // Open Life Progress screen directly when tapped
      val launchIntent =
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
          putExtra(EXTRA_OPEN_SCREEN, TARGET_LIFE_PROGRESS)
        }
      val pendingIntent =
        PendingIntent.getActivity(
          context,
          108,
          launchIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
      views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

      manager.updateAppWidget(widgetId, views)
    }
  }
}
