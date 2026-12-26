package com.example.medication

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.MedicationDatabase
import com.example.data.MedicationIntakeStatus
import com.example.data.MedicationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MedicationReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val appContext = context.applicationContext
    val action = intent.action ?: return
    val pendingResult = goAsync()

    CoroutineScope(Dispatchers.IO).launch {
      try {
        val repo = MedicationRepository(MedicationDatabase.getInstance(appContext).medicationDao())
        when (action) {
          Intent.ACTION_BOOT_COMPLETED -> {
            repo.getEnabledPlans().forEach { plan ->
              MedicationReminderScheduler.scheduleNextReminder(appContext, plan)
            }
          }

          MedicationReminderScheduler.ACTION_REMIND -> {
            val planId = intent.getLongExtra(MedicationReminderScheduler.EXTRA_PLAN_ID, -1L)
            val dateKey = intent.getStringExtra(MedicationReminderScheduler.EXTRA_DATE_KEY).orEmpty()
            val timeText = intent.getStringExtra(MedicationReminderScheduler.EXTRA_TIME_TEXT).orEmpty()
            if (planId <= 0L) return@launch

            val plan = repo.getPlanById(planId) ?: return@launch
            if (!plan.isEnabled) return@launch
            val profileName = repo.getProfileById(plan.profileId)?.name ?: "本人"

            MedicationReminderScheduler.showDoseNotification(
              context = appContext,
              plan = plan,
              profileName = profileName,
              dateKey = dateKey,
              timeText = timeText,
            )
            // Schedule the subsequent dose right away so reminders keep firing reliably
            MedicationReminderScheduler.scheduleNextReminder(appContext, plan)
          }

          MedicationReminderScheduler.ACTION_MARK_TAKEN -> {
            val planId = intent.getLongExtra(MedicationReminderScheduler.EXTRA_PLAN_ID, -1L)
            val dateKey = intent.getStringExtra(MedicationReminderScheduler.EXTRA_DATE_KEY).orEmpty()
            val timeText = intent.getStringExtra(MedicationReminderScheduler.EXTRA_TIME_TEXT).orEmpty()
            val notifId = intent.getIntExtra(MedicationReminderScheduler.EXTRA_NOTIF_ID, -1)

            if (notifId >= 0) {
              NotificationManagerCompat.from(appContext).cancel(notifId)
            }
            if (planId > 0L && dateKey.isNotBlank() && timeText.isNotBlank()) {
              val plan = repo.getPlanById(planId)
              if (plan != null) {
                repo.recordDose(
                  plan = plan,
                  dateKey = dateKey,
                  scheduledTimeText = timeText,
                  status = MedicationIntakeStatus.TAKEN,
                  note = "通知栏打卡",
                )
              }
            }
          }

          MedicationReminderScheduler.ACTION_SNOOZE -> {
            val planId = intent.getLongExtra(MedicationReminderScheduler.EXTRA_PLAN_ID, -1L)
            val dateKey = intent.getStringExtra(MedicationReminderScheduler.EXTRA_DATE_KEY).orEmpty()
            val timeText = intent.getStringExtra(MedicationReminderScheduler.EXTRA_TIME_TEXT).orEmpty()
            val notifId = intent.getIntExtra(MedicationReminderScheduler.EXTRA_NOTIF_ID, -1)

            if (notifId >= 0) {
              NotificationManagerCompat.from(appContext).cancel(notifId)
            }
            if (planId > 0L && dateKey.isNotBlank() && timeText.isNotBlank()) {
              MedicationReminderScheduler.scheduleSnoozeReminder(
                context = appContext,
                planId = planId,
                dateKey = dateKey,
                timeText = timeText,
              )
            }
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
