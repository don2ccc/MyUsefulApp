package com.example.medication

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.CareItemEntity
import com.example.data.MedicationAnalytics
import com.example.data.MedicationPlanEntity
import com.example.widget.LifeProgressWidgetProvider
import java.util.Calendar

object MedicationReminderScheduler {
  const val CHANNEL_ID = "medication_reminders"
  const val CARE_CHANNEL_ID = "love_care_reminders"
  const val TARGET_MEDICATION_CARE = "MEDICATION_CARE"
  const val EXTRA_HEALTH_BRANCH = "extra_health_branch"
  const val BRANCH_LOVE_CARE = "LOVE_CARE"

  const val ACTION_REMIND = "com.example.action.MED_REMIND"
  const val ACTION_MARK_TAKEN = "com.example.action.MED_MARK_TAKEN"
  const val ACTION_SNOOZE = "com.example.action.MED_SNOOZE"

  const val ACTION_CARE_REMIND = "com.example.action.CARE_REMIND"
  const val ACTION_CARE_SNOOZE = "com.example.action.CARE_SNOOZE"

  const val EXTRA_PLAN_ID = "extra_med_plan_id"
  const val EXTRA_CARE_ITEM_ID = "extra_care_item_id"
  const val EXTRA_DATE_KEY = "extra_med_date_key"
  const val EXTRA_TIME_TEXT = "extra_med_time_text"
  const val EXTRA_NOTIF_ID = "extra_med_notif_id"

  private const val SNOOZE_MINUTES = 15
  private const val CARE_SNOOZE_MINUTES = 120

  fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(NotificationManager::class.java) ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.med_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description = context.getString(R.string.med_channel_desc)
            enableVibration(true)
            enableLights(true)
          }
        manager.createNotificationChannel(channel)
      }
      if (manager.getNotificationChannel(CARE_CHANNEL_ID) == null) {
        val careChannel =
          NotificationChannel(
            CARE_CHANNEL_ID,
            context.getString(R.string.care_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description = context.getString(R.string.care_channel_desc)
            enableVibration(true)
            enableLights(true)
          }
        manager.createNotificationChannel(careChannel)
      }
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!granted) return false
    }
    return NotificationManagerCompat.from(context).areNotificationsEnabled()
  }

  fun notificationIdFor(planId: Long, timeText: String): Int =
    (planId.hashCode() * 31 + timeText.hashCode()) and 0x7FFF_FFFF

  private fun alarmRequestCode(planId: Long): Int =
    (10_000 + (planId and 0x0FFF_FFFF).toInt())

  private fun snoozeRequestCode(planId: Long, timeText: String): Int =
    (200_000 + ((planId.hashCode() * 17 + timeText.hashCode()) and 0x00FF_FFFF))

  fun scheduleNextReminder(context: Context, plan: MedicationPlanEntity, nowMillis: Long = System.currentTimeMillis()) {
    val appContext = context.applicationContext
    val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return

    // Always cancel previous trigger for this plan first
    cancelPlanReminder(appContext, plan.id)

    if (!plan.isEnabled) return
    val nextTriggerAt = MedicationAnalytics.computeNextTriggerMillis(plan, nowMillis) ?: return

    val triggerCal = Calendar.getInstance().apply { timeInMillis = nextTriggerAt }
    val dateKey = MedicationAnalytics.dateKeyOf(nextTriggerAt)
    val timeText =
      MedicationAnalytics.formatTimeHm(
        triggerCal.get(Calendar.HOUR_OF_DAY),
        triggerCal.get(Calendar.MINUTE),
      )

    val intent =
      Intent(appContext, MedicationReminderReceiver::class.java).apply {
        action = ACTION_REMIND
        putExtra(EXTRA_PLAN_ID, plan.id)
        putExtra(EXTRA_DATE_KEY, dateKey)
        putExtra(EXTRA_TIME_TEXT, timeText)
      }

    val pending =
      PendingIntent.getBroadcast(
        appContext,
        alarmRequestCode(plan.id),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    scheduleAlarmSafely(alarmManager, nextTriggerAt, pending)
  }

  fun scheduleSnoozeReminder(
    context: Context,
    planId: Long,
    dateKey: String,
    timeText: String,
    minutes: Int = SNOOZE_MINUTES,
  ) {
    val appContext = context.applicationContext
    val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
    val triggerAt = System.currentTimeMillis() + minutes * 60_000L

    val intent =
      Intent(appContext, MedicationReminderReceiver::class.java).apply {
        action = ACTION_REMIND
        putExtra(EXTRA_PLAN_ID, planId)
        putExtra(EXTRA_DATE_KEY, dateKey)
        putExtra(EXTRA_TIME_TEXT, timeText)
      }

    val pending =
      PendingIntent.getBroadcast(
        appContext,
        snoozeRequestCode(planId, timeText),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    scheduleAlarmSafely(alarmManager, triggerAt, pending)
  }

  fun cancelPlanReminder(context: Context, planId: Long) {
    val appContext = context.applicationContext
    val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
    val intent =
      Intent(appContext, MedicationReminderReceiver::class.java).apply {
        action = ACTION_REMIND
      }
    val pending =
      PendingIntent.getBroadcast(
        appContext,
        alarmRequestCode(planId),
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
      )
    if (pending != null) {
      runCatching { alarmManager.cancel(pending) }
      pending.cancel()
    }
  }

  fun showDoseNotification(
    context: Context,
    plan: MedicationPlanEntity,
    profileName: String,
    dateKey: String,
    timeText: String,
  ) {
    if (!hasNotificationPermission(context)) return
    ensureNotificationChannel(context)

    val notifId = notificationIdFor(plan.id, timeText)

    val openAppIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(LifeProgressWidgetProvider.EXTRA_OPEN_SCREEN, TARGET_MEDICATION_CARE)
      }
    val openPending =
      PendingIntent.getActivity(
        context,
        notifId,
        openAppIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val markTakenIntent =
      Intent(context, MedicationReminderReceiver::class.java).apply {
        action = ACTION_MARK_TAKEN
        putExtra(EXTRA_PLAN_ID, plan.id)
        putExtra(EXTRA_DATE_KEY, dateKey)
        putExtra(EXTRA_TIME_TEXT, timeText)
        putExtra(EXTRA_NOTIF_ID, notifId)
      }
    val markTakenPending =
      PendingIntent.getBroadcast(
        context,
        notifId + 1,
        markTakenIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val snoozeIntent =
      Intent(context, MedicationReminderReceiver::class.java).apply {
        action = ACTION_SNOOZE
        putExtra(EXTRA_PLAN_ID, plan.id)
        putExtra(EXTRA_DATE_KEY, dateKey)
        putExtra(EXTRA_TIME_TEXT, timeText)
        putExtra(EXTRA_NOTIF_ID, notifId)
      }
    val snoozePending =
      PendingIntent.getBroadcast(
        context,
        notifId + 2,
        snoozeIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val body = "$profileName · ${plan.dosageText} · ${plan.mealTiming.label}（$timeText）"

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle("该吃药了 · ${plan.name}")
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setAutoCancel(true)
        .setContentIntent(openPending)
        .addAction(0, "已服用", markTakenPending)
        .addAction(0, "稍后 15 分钟", snoozePending)
        .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(notifId, notification)
    }
  }

  // --- Love Care Periodic Reminders ---

  private fun careAlarmRequestCode(itemId: Long): Int =
    (50_000 + (itemId and 0x0FFF_FFFF).toInt())

  private fun careSnoozeRequestCode(itemId: Long): Int =
    (350_000 + (itemId and 0x0FFF_FFFF).toInt())

  private fun careNotificationIdFor(itemId: Long): Int =
    (500_000 + (itemId.hashCode() and 0x00FF_FFFF))

  fun scheduleCareReminder(context: Context, item: CareItemEntity) {
    val appContext = context.applicationContext
    val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
    cancelCareReminder(appContext, item.id)
    if (!item.isEnabled) return
    val triggerAt = item.nextDueAtMillis
    if (triggerAt <= System.currentTimeMillis() + 5_000L) return

    val intent =
      Intent(appContext, MedicationReminderReceiver::class.java).apply {
        action = ACTION_CARE_REMIND
        putExtra(EXTRA_CARE_ITEM_ID, item.id)
      }
    val pending =
      PendingIntent.getBroadcast(
        appContext,
        careAlarmRequestCode(item.id),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    scheduleAlarmSafely(alarmManager, triggerAt, pending)
  }

  fun scheduleCareSnooze(context: Context, itemId: Long, minutes: Int = CARE_SNOOZE_MINUTES) {
    val appContext = context.applicationContext
    val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
    val triggerAt = System.currentTimeMillis() + minutes * 60_000L
    val intent =
      Intent(appContext, MedicationReminderReceiver::class.java).apply {
        action = ACTION_CARE_REMIND
        putExtra(EXTRA_CARE_ITEM_ID, itemId)
      }
    val pending =
      PendingIntent.getBroadcast(
        appContext,
        careSnoozeRequestCode(itemId),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    scheduleAlarmSafely(alarmManager, triggerAt, pending)
  }

  fun cancelCareReminder(context: Context, itemId: Long) {
    val appContext = context.applicationContext
    val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
    val intent =
      Intent(appContext, MedicationReminderReceiver::class.java).apply {
        action = ACTION_CARE_REMIND
      }
    val pending =
      PendingIntent.getBroadcast(
        appContext,
        careAlarmRequestCode(itemId),
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
      )
    if (pending != null) {
      runCatching { alarmManager.cancel(pending) }
      pending.cancel()
    }
  }

  fun showCareNotification(context: Context, item: CareItemEntity) {
    if (!hasNotificationPermission(context)) return
    ensureNotificationChannel(context)

    val notifId = careNotificationIdFor(item.id)
    val openAppIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(LifeProgressWidgetProvider.EXTRA_OPEN_SCREEN, TARGET_MEDICATION_CARE)
        putExtra(EXTRA_HEALTH_BRANCH, BRANCH_LOVE_CARE)
      }
    val openPending =
      PendingIntent.getActivity(
        context,
        notifId,
        openAppIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val snoozeIntent =
      Intent(context, MedicationReminderReceiver::class.java).apply {
        action = ACTION_CARE_SNOOZE
        putExtra(EXTRA_CARE_ITEM_ID, item.id)
        putExtra(EXTRA_NOTIF_ID, notifId)
      }
    val snoozePending =
      PendingIntent.getBroadcast(
        context,
        notifId + 1,
        snoozeIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val body = "${item.personName} · 每 ${item.intervalDays} 天一次（${item.reminderTimeText}），点击打开拍照记录"
    val notification =
      NotificationCompat.Builder(context, CARE_CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle("爱心关爱 · ${item.title}")
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setAutoCancel(true)
        .setContentIntent(openPending)
        .addAction(0, "稍后 2 小时", snoozePending)
        .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(notifId, notification)
    }
  }

  private fun scheduleAlarmSafely(
    alarmManager: AlarmManager,
    triggerAtMillis: Long,
    pendingIntent: PendingIntent,
  ) {
    val canExact =
      Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
    runCatching {
      if (canExact) {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
      } else {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
      }
    }.onFailure {
      runCatching {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
      }
    }
  }
}
