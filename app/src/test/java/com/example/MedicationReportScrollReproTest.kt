package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.data.MedicationIntakeLogEntity
import com.example.data.MedicationIntakeStatus
import com.example.data.MedicationPlanEntity
import com.example.data.MedicationProfileEntity
import com.example.ui.screens.MedicationScreen
import com.example.ui.theme.PocketPodTheme
import com.example.viewmodel.MedicationTab
import com.example.viewmodel.MedicationUiState
import java.util.Calendar
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MedicationReportScrollReproTest {

  @get:Rule val composeRule = createComposeRule()

  private fun now() = System.currentTimeMillis()

  @Test
  fun reportTab_swipeUp_doesNotCrash() {
    val now = now()
    val profile = MedicationProfileEntity(id = 1L, name = "东哥", conditions = "高血压", createdAtMillis = now - 10L * 86_400_000L)
    val plans =
      listOf(
        MedicationPlanEntity(
          id = 1L,
          profileId = 1L,
          name = "降压药",
          dosageText = "1 片",
          timesCsv = "08:00,20:00",
          remainingStock = 6,
          createdAtMillis = now - 10L * 86_400_000L,
        ),
        MedicationPlanEntity(
          id = 2L,
          profileId = 1L,
          name = "二甲双胍",
          dosageText = "0.5g",
          timesCsv = "08:00,12:00,20:00",
          remainingStock = 60,
          createdAtMillis = now - 5L * 86_400_000L,
        ),
      )
    val logs = mutableListOf<MedicationIntakeLogEntity>()
    val cal = Calendar.getInstance()
    var logId = 1L
    for (dayOffset in 0..9) {
      val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -dayOffset) }
      val dateKey =
        String.format(
          java.util.Locale.US,
          "%04d-%02d-%02d",
          c.get(Calendar.YEAR),
          c.get(Calendar.MONTH) + 1,
          c.get(Calendar.DAY_OF_MONTH),
        )
      for (plan in plans) {
        for (t in plan.reminderTimes) {
          logs +=
            MedicationIntakeLogEntity(
              id = logId++,
              profileId = 1L,
              planId = plan.id,
              planNameSnapshot = plan.name,
              dosageSnapshot = plan.dosageText,
              dateKey = dateKey,
              scheduledTimeText = t,
              statusName = if (logId % 5L == 0L) MedicationIntakeStatus.SKIPPED.name else MedicationIntakeStatus.TAKEN.name,
              takenAtMillis = now - dayOffset * 86_400_000L,
            )
        }
      }
    }

    val state =
      MedicationUiState(
        activeTab = MedicationTab.REPORT,
        profiles = listOf(profile),
        selectedProfileId = profile.id,
        plans = plans,
        logs = logs,
      )

    composeRule.setContent {
      PocketPodTheme {
        MedicationScreen(
          state = state,
          onSelectTab = {},
          onSelectProfile = {},
          onSaveProfile = { _, _, _, _, _, _ -> },
          onDeleteProfile = {},
          onSavePlan = {},
          onTogglePlanEnabled = { _, _ -> },
          onRestockPlan = { _, _ -> },
          onDeletePlan = {},
          onRecordDose = { _, _, _, _ -> },
          onUndoDoseLog = {},
          onDeleteLog = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("med_report_list").performTouchInput { swipeUp() }
    composeRule.waitForIdle()
  }
}
