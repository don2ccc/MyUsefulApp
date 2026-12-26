package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.CareItemEntity
import com.example.data.CareRecordEntity
import com.example.data.DoseDisplayStatus
import com.example.data.MedicationAnalytics
import com.example.data.MedicationIntakeLogEntity
import com.example.data.MedicationIntakeStatus
import com.example.data.MedicationPlanEntity
import com.example.data.MedicationProfileEntity
import com.example.data.ScheduledDoseItem
import com.example.medication.MedicationReminderScheduler
import com.example.ui.components.RecessedInstrumentWell
import com.example.ui.components.TactileButton
import com.example.ui.components.TactileCard
import com.example.ui.components.TactileChip
import com.example.ui.components.TactileIconBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularDisplayStyle
import com.example.ui.theme.TabularSmallStyle
import com.example.viewmodel.HealthBranch
import com.example.viewmodel.MedicationTab
import com.example.viewmodel.MedicationUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MedicationScreen(
  state: MedicationUiState,
  onSelectBranch: (HealthBranch) -> Unit = {},
  onSelectTab: (MedicationTab) -> Unit,
  onSelectProfile: (Long) -> Unit,
  onSaveProfile: (id: Long, name: String, relation: String, conditions: String, allergyNote: String, doctorNote: String) -> Unit,
  onDeleteProfile: (Long) -> Unit,
  onSavePlan: (MedicationPlanEntity) -> Unit,
  onTogglePlanEnabled: (planId: Long, enabled: Boolean) -> Unit,
  onRestockPlan: (planId: Long, delta: Int) -> Unit,
  onDeletePlan: (Long) -> Unit,
  onRecordDose: (MedicationPlanEntity, String, String, MedicationIntakeStatus) -> Unit,
  onUndoDoseLog: (MedicationIntakeLogEntity) -> Unit,
  onDeleteLog: (Long) -> Unit,
  onSaveCareItem: (CareItemEntity) -> Unit = {},
  onToggleCareItemEnabled: (itemId: Long, enabled: Boolean) -> Unit = { _, _ -> },
  onDeleteCareItem: (Long) -> Unit = {},
  onRecordCareCheckIn: (CareItemEntity, String, String?) -> Unit = { _, _, _ -> },
  onDeleteCareRecord: (CareRecordEntity) -> Unit = {},
) {
  val context = LocalContext.current
  val palette = LocalPodPalette.current
  val selectedProfile = state.selectedProfile

  var hasNotifPermission by remember {
    mutableStateOf(MedicationReminderScheduler.hasNotificationPermission(context))
  }
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasNotifPermission = MedicationReminderScheduler.hasNotificationPermission(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val notifPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotifPermission = granted && MedicationReminderScheduler.hasNotificationPermission(context)
    }

  val requestNotifPermission: () -> Unit = {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      hasNotifPermission = MedicationReminderScheduler.hasNotificationPermission(context)
    }
  }

  var showAddProfileDialog by remember { mutableStateOf(false) }
  var editingProfile by remember { mutableStateOf<MedicationProfileEntity?>(null) }
  var showAddPlanDialog by remember { mutableStateOf(false) }
  var editingPlan by remember { mutableStateOf<MedicationPlanEntity?>(null) }
  var reportWindowDays by remember { mutableIntStateOf(7) }

  if (showAddProfileDialog || editingProfile != null) {
    MedicationProfileDialog(
      initialProfile = editingProfile,
      onDismiss = {
        showAddProfileDialog = false
        editingProfile = null
      },
      onSave = onSaveProfile,
      onDelete = if (editingProfile != null) onDeleteProfile else null,
    )
  }

  if ((showAddPlanDialog || editingPlan != null) && selectedProfile != null) {
    MedicationPlanDialog(
      profileId = selectedProfile.id,
      defaultCondition = selectedProfile.conditionList.firstOrNull() ?: "高血压",
      initialPlan = editingPlan,
      onDismiss = {
        showAddPlanDialog = false
        editingPlan = null
      },
      onSave = { plan ->
        onSavePlan(plan)
        if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          requestNotifPermission()
        }
      },
      onDelete = if (editingPlan != null) onDeletePlan else null,
    )
  }

  Column(
    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    HealthBranchSwitcher(
      activeBranch = state.activeBranch,
      onSelectBranch = onSelectBranch,
    )

    AnimatedContent(
      targetState = state.activeBranch,
      transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
      label = "healthBranchTransition",
      modifier = Modifier.weight(1f).fillMaxWidth(),
    ) { branch ->
      when (branch) {
        HealthBranch.LOVE_CARE ->
          LoveCareBranchContent(
            items = state.careItems,
            records = state.careRecords,
            hasNotifPermission = hasNotifPermission,
            onRequestNotifPermission = requestNotifPermission,
            onSaveItem = onSaveCareItem,
            onToggleItemEnabled = onToggleCareItemEnabled,
            onDeleteItem = onDeleteCareItem,
            onRecordCheckIn = onRecordCareCheckIn,
            onDeleteRecord = onDeleteCareRecord,
          )

        HealthBranch.MEDICATION -> {
          if (selectedProfile == null) {
            MedicationEmptyOnboarding(
              onCreateProfile = { showAddProfileDialog = true },
            )
          } else {
            val profilePlans = remember(state.plans, selectedProfile.id) {
              state.plans.filter { it.profileId == selectedProfile.id }
            }
            val profileLogs = remember(state.logs, selectedProfile.id) {
              state.logs.filter { it.profileId == selectedProfile.id }
            }

            val nowMillis = System.currentTimeMillis()
            val todaySchedule = remember(profilePlans, profileLogs) {
              MedicationAnalytics.buildDaySchedule(profilePlans, profileLogs, nowMillis)
            }
            val nextDose = remember(profilePlans, profileLogs) {
              MedicationAnalytics.findNextUpcomingDose(profilePlans, profileLogs, nowMillis)
            }
            val weekReport = remember(profilePlans, profileLogs) {
              MedicationAnalytics.computeAdherenceReport(profilePlans, profileLogs, windowDays = 7, nowMillis = nowMillis)
            }

            Column(
              modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              // Profile switcher + quick add medication button
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      LazyRow(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(state.profiles, key = { it.id }) { profile ->
          val active = profile.id == selectedProfile.id
          TactileChip(
            label = profile.name,
            selected = active,
            onClick = { onSelectProfile(profile.id) },
            modifier = Modifier.testTag("med_profile_chip_${profile.id}"),
          )
        }
        item {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(48.dp)
                .clip(CircleShape)
                .background(palette.surfaceRecessed)
                .border(1.dp, palette.lcdDivider, CircleShape)
                .clickable { showAddProfileDialog = true }
                .testTag("med_add_profile_chip"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = "新增健康档案",
              tint = palette.lcdTextPrimary,
              modifier = Modifier.size(19.dp),
            )
          }
        }
      }

      TactileButton(
        label = "添药",
        icon = Icons.Rounded.Add,
        onClick = { showAddPlanDialog = true },
        faceColor = palette.accentPrimary,
        lipColor = palette.primaryLip,
        contentColor = Color.White,
        height = 48.dp,
        cornerRadius = 14.dp,
        lipHeight = 3.dp,
        modifier = Modifier.width(88.dp).testTag("med_add_plan_button"),
      )
    }

    // Compact Hero Dashboard Card
    MedicationHeroCard(
      profile = selectedProfile,
      todaySchedule = todaySchedule,
      nextDose = nextDose,
      streakDays = weekReport.streakDays,
      hasNotifPermission = hasNotifPermission,
      onRequestNotifPermission = requestNotifPermission,
      onEditProfile = { editingProfile = selectedProfile },
    )

    // 3-Tab Recessed Switcher
    RecessedInstrumentWell(
      cornerRadius = 14.dp,
      modifier = Modifier.fillMaxWidth().padding(0.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        MedicationTab.entries.forEach { tab ->
          val selected = state.activeTab == tab
          Box(
            modifier =
              Modifier.weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .then(
                  if (selected) {
                    Modifier.background(palette.primaryLip).padding(bottom = 2.dp)
                  } else Modifier
                )
                .clickable { onSelectTab(tab) }
                .testTag("med_tab_${tab.name.lowercase()}"),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.fillMaxSize()
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (selected) palette.accentPrimary else Color.Transparent),
            ) {
              Text(
                text = tab.label,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) Color.White else palette.lcdTextSecondary,
              )
            }
          }
        }
      }
    }

    AnimatedContent(
      targetState = state.activeTab,
      transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
      label = "medicationTabTransition",
      modifier = Modifier.weight(1f).fillMaxWidth(),
    ) { activeTab ->
      when (activeTab) {
        MedicationTab.TODAY ->
          MedicationTodayTab(
            schedule = todaySchedule,
            hasPlans = profilePlans.isNotEmpty(),
            onAddPlan = { showAddPlanDialog = true },
            onRecordDose = onRecordDose,
            onUndoDoseLog = onUndoDoseLog,
          )

        MedicationTab.REPORT ->
          MedicationReportTab(
            plans = profilePlans,
            logs = profileLogs,
            windowDays = reportWindowDays,
            onSelectWindow = { reportWindowDays = it },
            onDeleteLog = onDeleteLog,
          )

        MedicationTab.PROFILE ->
          MedicationProfileAndPlansTab(
            profile = selectedProfile,
            plans = profilePlans,
            onEditProfile = { editingProfile = selectedProfile },
            onAddPlan = { showAddPlanDialog = true },
            onEditPlan = { editingPlan = it },
            onTogglePlanEnabled = onTogglePlanEnabled,
            onRestockPlan = onRestockPlan,
            onDeletePlan = onDeletePlan,
          )
      }
    }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HealthBranchSwitcher(
  activeBranch: HealthBranch,
  onSelectBranch: (HealthBranch) -> Unit,
) {
  val palette = LocalPodPalette.current
  RecessedInstrumentWell(
    cornerRadius = 15.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      HealthBranch.entries.forEach { branch ->
        val selected = activeBranch == branch
        val isLove = branch == HealthBranch.LOVE_CARE
        val faceColor =
          when {
            !selected -> Color.Transparent
            isLove -> palette.accentWarning
            else -> palette.accentPrimary
          }
        val lipColor =
          when {
            !selected -> Color.Transparent
            isLove -> palette.tertiaryLip
            else -> palette.primaryLip
          }
        Box(
          modifier =
            Modifier.weight(1f)
              .height(48.dp)
              .clip(RoundedCornerShape(11.dp))
              .then(
                if (selected) {
                  Modifier.background(lipColor).padding(bottom = 2.5.dp)
                } else Modifier
              )
              .clickable { onSelectBranch(branch) }
              .testTag(
                if (isLove) "health_branch_love_care" else "health_branch_medication"
              ),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            modifier =
              Modifier.fillMaxSize()
                .clip(RoundedCornerShape(11.dp))
                .background(faceColor),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = if (isLove) Icons.Rounded.Favorite else Icons.Rounded.Medication,
              contentDescription = null,
              tint = if (selected) Color.White else palette.lcdTextSecondary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = branch.label,
              fontSize = 13.sp,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
              color = if (selected) Color.White else palette.lcdTextSecondary,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MedicationEmptyOnboarding(onCreateProfile: () -> Unit) {
  val palette = LocalPodPalette.current
  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 18.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    TactileIconBadge(
      icon = Icons.Rounded.Medication,
      faceColor = palette.secondaryContainer,
      lipColor = palette.secondaryLip,
      iconTint = palette.accentPositive,
      size = 64.dp,
      cornerRadius = 20.dp,
      iconSize = 32.dp,
    )
    Spacer(Modifier.height(14.dp))
    Text(
      text = "建立你的用药守护档案",
      style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
      color = palette.lcdTextPrimary,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = "专为高血压、糖尿病等长期慢病管理设计：按时弹出通知提醒，一键打卡记录，自动生成依从率趋势报表。",
      style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
      color = palette.lcdTextSecondary,
    )
    Spacer(Modifier.height(18.dp))

    TactileCard(
      shape = RoundedCornerShape(20.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        MedHintRow(Icons.Rounded.Person, "个人 / 家人档案", "支持管理本人及长辈的健康状况、过敏史与医嘱备注")
        MedHintRow(Icons.Rounded.Alarm, "准点通知与稍后提醒", "通知栏可直接点击「已服用」或「稍后 15 分钟」")
        MedHintRow(Icons.Rounded.Assessment, "7 / 30 天依从率报表", "可视化追踪连续达标天数、漏服情况与余药预警")
      }
    }

    Spacer(Modifier.height(18.dp))
    TactileButton(
      label = "建立第一份档案",
      icon = Icons.Rounded.Add,
      onClick = onCreateProfile,
      faceColor = palette.accentPrimary,
      lipColor = palette.primaryLip,
      contentColor = Color.White,
      height = 50.dp,
      modifier = Modifier.fillMaxWidth().testTag("med_create_first_profile_button"),
    )
    Spacer(Modifier.height(10.dp))
    Text(
      text = "所有数据仅保存在本机 · 本工具不构成医疗诊断或处方建议",
      fontSize = 11.sp,
      color = palette.lcdTextSecondary,
    )
  }
}

@Composable
private fun MedHintRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
) {
  val palette = LocalPodPalette.current
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    TactileIconBadge(
      icon = icon,
      faceColor = palette.surfaceRecessed,
      lipColor = palette.lipNeutral,
      iconTint = palette.accentPrimary,
      size = 38.dp,
      cornerRadius = 11.dp,
      iconSize = 19.dp,
    )
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
      Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = palette.lcdTextPrimary)
      Text(subtitle, fontSize = 11.5.sp, color = palette.lcdTextSecondary, lineHeight = 16.sp)
    }
  }
}

@Composable
private fun MedicationHeroCard(
  profile: MedicationProfileEntity,
  todaySchedule: List<ScheduledDoseItem>,
  nextDose: ScheduledDoseItem?,
  streakDays: Int,
  hasNotifPermission: Boolean,
  onRequestNotifPermission: () -> Unit,
  onEditProfile: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val takenCount = todaySchedule.count { it.status == DoseDisplayStatus.TAKEN }
  val totalCount = todaySchedule.size
  val progress = if (totalCount > 0) (takenCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f

  TactileCard(
    shape = RoundedCornerShape(20.dp),
    lipHeight = 3.dp,
    modifier = Modifier.fillMaxWidth().testTag("med_hero_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "今日服药进度 · ${profile.relation}",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.lcdTextSecondary,
          )
          Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = if (totalCount > 0) "$takenCount / $totalCount" else "—",
              style = TabularDisplayStyle.copy(fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold),
              color = palette.lcdTextPrimary,
            )
            Text(
              text = if (totalCount > 0) "次已服" else "暂无今日计划",
              fontSize = 12.sp,
              color = palette.lcdTextSecondary,
              modifier = Modifier.padding(bottom = 4.dp),
            )
          }
        }

        Column(
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          // Streak pill in Fluorescent Lime
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(999.dp))
                .background(palette.limeAccent)
                .border(1.dp, palette.limeLip.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
          ) {
            Text(
              text = "连续 $streakDays 天",
              fontFamily = JetBrainsMonoFamily,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = palette.limeOnColor,
            )
          }

          // Notification permission pill
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(999.dp))
                .background(
                  if (hasNotifPermission) palette.secondaryContainer.copy(alpha = 0.65f)
                  else palette.tertiaryContainer
                )
                .clickable(enabled = !hasNotifPermission, onClick = onRequestNotifPermission)
                .padding(horizontal = 9.dp, vertical = 4.dp)
                .testTag("med_notif_status_pill"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = if (hasNotifPermission) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                contentDescription = null,
                tint = if (hasNotifPermission) palette.accentPositive else palette.accentWarning,
                modifier = Modifier.size(12.dp),
              )
              Text(
                text = if (hasNotifPermission) "提醒已开" else "点此开通知",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (hasNotifPermission) palette.accentPositive else palette.accentWarning,
              )
            }
          }
        }
      }

      // Recessed tactile progress bar
      RecessedInstrumentWell(
        cornerRadius = 999.dp,
        modifier = Modifier.fillMaxWidth().height(10.dp),
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth(progress)
              .height(10.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(
                if (totalCount > 0 && takenCount == totalCount) palette.accentPositive
                else palette.accentPrimary
              ),
        )
      }

      // Bottom strip: next dose + condition tags
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f).padding(end = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = if (nextDose != null) Icons.Rounded.Schedule else Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = if (nextDose?.status == DoseDisplayStatus.OVERDUE) palette.accentWarning else palette.accentPositive,
            modifier = Modifier.size(15.dp),
          )
          Text(
            text =
              when {
                totalCount > 0 && takenCount == totalCount -> "今日全部按时完成，保持得好！"
                nextDose != null -> "下次 ${nextDose.scheduledTimeText} · ${nextDose.plan.name}"
                else -> "点击右上角「添药」设置提醒"
              },
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = palette.lcdTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (profile.conditionList.isNotEmpty()) {
          Text(
            text = profile.conditionList.take(2).joinToString(" · "),
            fontSize = 10.5.sp,
            color = palette.lcdTextSecondary,
            maxLines = 1,
            modifier = Modifier.clickable(onClick = onEditProfile),
          )
        }
      }
    }
  }
}

@Composable
private fun MedicationTodayTab(
  schedule: List<ScheduledDoseItem>,
  hasPlans: Boolean,
  onAddPlan: () -> Unit,
  onRecordDose: (MedicationPlanEntity, String, String, MedicationIntakeStatus) -> Unit,
  onUndoDoseLog: (MedicationIntakeLogEntity) -> Unit,
) {
  val palette = LocalPodPalette.current
  val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.US) }

  if (schedule.isEmpty()) {
    Column(
      modifier = Modifier.fillMaxSize().padding(16.dp),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      TactileIconBadge(
        icon = Icons.Rounded.Medication,
        faceColor = palette.surfaceRecessed,
        lipColor = palette.lipNeutral,
        iconTint = palette.accentPrimary,
        size = 52.dp,
        cornerRadius = 16.dp,
      )
      Spacer(Modifier.height(10.dp))
      Text(
        text = if (hasPlans) "今天没有待服药计划" else "还没有添加用药计划",
        fontSize = 14.5.sp,
        fontWeight = FontWeight.Bold,
        color = palette.lcdTextPrimary,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = if (hasPlans) "已启用的药品未安排在今天，或处于暂停状态。" else "点击下方按钮添加药品名称、剂量与每日提醒时间。",
        fontSize = 12.sp,
        color = palette.lcdTextSecondary,
      )
      if (!hasPlans) {
        Spacer(Modifier.height(14.dp))
        TactileButton(
          label = "添加第一种药物",
          icon = Icons.Rounded.Add,
          onClick = onAddPlan,
          modifier = Modifier.width(180.dp).testTag("med_today_add_button"),
        )
      }
    }
    return
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    items(
      items = schedule,
      key = { "${it.plan.id}_${it.dateKey}_${it.scheduledTimeText}" },
    ) { item ->
      val borderColor =
        when (item.status) {
          DoseDisplayStatus.DUE_NOW -> palette.limeLip
          DoseDisplayStatus.OVERDUE -> palette.accentWarning.copy(alpha = 0.7f)
          DoseDisplayStatus.TAKEN -> palette.accentPositive.copy(alpha = 0.45f)
          else -> palette.lcdDivider
        }
      val statusBg =
        when (item.status) {
          DoseDisplayStatus.DUE_NOW -> palette.limeAccent
          DoseDisplayStatus.OVERDUE -> palette.tertiaryContainer
          DoseDisplayStatus.TAKEN -> palette.secondaryContainer.copy(alpha = 0.72f)
          DoseDisplayStatus.SKIPPED -> palette.surfaceRecessed
          DoseDisplayStatus.UPCOMING -> palette.surfaceRecessed
        }
      val statusFg =
        when (item.status) {
          DoseDisplayStatus.DUE_NOW -> palette.limeOnColor
          DoseDisplayStatus.OVERDUE -> palette.accentWarning
          DoseDisplayStatus.TAKEN -> palette.accentPositive
          DoseDisplayStatus.SKIPPED -> palette.lcdTextSecondary
          DoseDisplayStatus.UPCOMING -> palette.lcdTextSecondary
        }

      TactileCard(
        shape = RoundedCornerShape(18.dp),
        borderColor = borderColor,
        lipHeight = 2.5.dp,
        modifier = Modifier.fillMaxWidth().testTag("med_dose_card_${item.plan.id}_${item.scheduledTimeText}"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            // Time tile inside recessed well
            RecessedInstrumentWell(
              cornerRadius = 12.dp,
              modifier = Modifier.width(66.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = item.scheduledTimeText,
                  style = TabularSmallStyle.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Bold),
                  color =
                    when (item.status) {
                      DoseDisplayStatus.OVERDUE -> palette.accentWarning
                      DoseDisplayStatus.TAKEN -> palette.accentPositive
                      else -> palette.lcdTextPrimary
                    },
                )
                Text(
                  text = item.plan.mealTiming.shortLabel,
                  fontSize = 10.sp,
                  color = palette.lcdTextSecondary,
                )
              }
            }

            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = item.plan.name,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold,
                  color = palette.lcdTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f, fill = false),
                )
                Box(
                  modifier =
                    Modifier.clip(RoundedCornerShape(6.dp))
                      .background(statusBg)
                      .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                  Text(
                    text = item.status.label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusFg,
                  )
                }
              }

              Text(
                text = "${item.plan.dosageText} · ${item.plan.conditionTag}",
                fontSize = 12.sp,
                color = palette.lcdTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )

              if (item.status == DoseDisplayStatus.TAKEN && item.log != null) {
                Text(
                  text = "已记录 · 实服 ${timeFmt.format(Date(item.log.takenAtMillis))}",
                  fontSize = 11.sp,
                  color = palette.accentPositive,
                  fontWeight = FontWeight.Medium,
                )
              } else if (item.plan.notes.isNotBlank()) {
                Text(
                  text = item.plan.notes,
                  fontSize = 11.sp,
                  color = palette.lcdTextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }

          // Action Row with 48dp minimum touch targets
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            when (item.status) {
              DoseDisplayStatus.TAKEN, DoseDisplayStatus.SKIPPED -> {
                if (item.log != null) {
                  TactileButton(
                    label = "撤销",
                    icon = Icons.Rounded.Undo,
                    onClick = { onUndoDoseLog(item.log) },
                    faceColor = palette.surfaceRecessed,
                    lipColor = palette.lipNeutral,
                    contentColor = palette.lcdTextPrimary,
                    height = 48.dp,
                    lipHeight = 2.dp,
                    modifier = Modifier.weight(1f),
                  )
                }
                if (item.status == DoseDisplayStatus.SKIPPED) {
                  TactileButton(
                    label = "改为已服",
                    icon = Icons.Rounded.Check,
                    onClick = {
                      onRecordDose(item.plan, item.dateKey, item.scheduledTimeText, MedicationIntakeStatus.TAKEN)
                    },
                    height = 48.dp,
                    lipHeight = 2.5.dp,
                    modifier = Modifier.weight(1f),
                  )
                }
              }

              else -> {
                TactileButton(
                  label = if (item.status == DoseDisplayStatus.OVERDUE) "补记服用" else "已服用",
                  icon = Icons.Rounded.Check,
                  onClick = {
                    onRecordDose(item.plan, item.dateKey, item.scheduledTimeText, MedicationIntakeStatus.TAKEN)
                  },
                  faceColor = if (item.status == DoseDisplayStatus.OVERDUE) palette.accentWarning else palette.accentPrimary,
                  lipColor = if (item.status == DoseDisplayStatus.OVERDUE) palette.tertiaryLip else palette.primaryLip,
                  contentColor = Color.White,
                  height = 48.dp,
                  lipHeight = 3.dp,
                  modifier = Modifier.weight(1f).testTag("med_take_btn_${item.plan.id}_${item.scheduledTimeText}"),
                )
                TactileButton(
                  label = "跳过",
                  onClick = {
                    onRecordDose(item.plan, item.dateKey, item.scheduledTimeText, MedicationIntakeStatus.SKIPPED)
                  },
                  faceColor = palette.surfaceRecessed,
                  lipColor = palette.lipNeutral,
                  contentColor = palette.lcdTextSecondary,
                  height = 48.dp,
                  lipHeight = 2.dp,
                  modifier = Modifier.width(84.dp),
                )
              }
            }
          }
        }
      }
    }

    item {
      Text(
        text = "提醒：请严格遵医嘱调整剂量或停药，本工具仅用于时间提醒与服药记录。",
        fontSize = 11.sp,
        color = palette.lcdTextSecondary,
        modifier = Modifier.padding(top = 4.dp, bottom = 78.dp),
      )
    }
  }
}

@Composable
private fun MedicationProfileAndPlansTab(
  profile: MedicationProfileEntity,
  plans: List<MedicationPlanEntity>,
  onEditProfile: () -> Unit,
  onAddPlan: () -> Unit,
  onEditPlan: (MedicationPlanEntity) -> Unit,
  onTogglePlanEnabled: (Long, Boolean) -> Unit,
  onRestockPlan: (Long, Int) -> Unit,
  onDeletePlan: (Long) -> Unit,
) {
  val palette = LocalPodPalette.current
  val dayLabels = listOf("一", "二", "三", "四", "五", "六", "日")

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Health Profile Card
    item {
      TactileCard(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              TactileIconBadge(
                icon = Icons.Rounded.Person,
                faceColor = palette.secondaryContainer,
                lipColor = palette.secondaryLip,
                iconTint = palette.accentPositive,
                size = 40.dp,
                cornerRadius = 12.dp,
              )
              Column {
                Text(
                  text = "${profile.name} · ${profile.relation}",
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold,
                  color = palette.lcdTextPrimary,
                )
                Text(
                  text = "共 ${plans.size} 项用药计划",
                  fontSize = 11.5.sp,
                  color = palette.lcdTextSecondary,
                )
              }
            }
            IconButton(
              onClick = onEditProfile,
              modifier = Modifier.testTag("med_edit_profile_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "编辑健康档案",
                tint = palette.accentPrimary,
                modifier = Modifier.size(20.dp),
              )
            }
          }

          if (profile.conditionList.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(profile.conditionList) { tag ->
                Box(
                  modifier =
                    Modifier.clip(RoundedCornerShape(8.dp))
                      .background(palette.surfaceRecessed)
                      .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                  Text(tag, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.lcdTextPrimary)
                }
              }
            }
          }

          if (profile.allergyNote.isNotBlank()) {
            Text(
              text = "过敏提示：${profile.allergyNote}",
              fontSize = 11.5.sp,
              color = palette.accentWarning,
              fontWeight = FontWeight.Medium,
            )
          }
          if (profile.doctorNote.isNotBlank()) {
            Text(
              text = "医嘱备忘：${profile.doctorNote}",
              fontSize = 11.5.sp,
              color = palette.lcdTextSecondary,
            )
          }
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "长期用药方案 (${plans.size})",
          fontSize = 13.5.sp,
          fontWeight = FontWeight.Bold,
          color = palette.lcdTextPrimary,
        )
        TactileChip(
          label = "+ 新增药品",
          selected = false,
          onClick = onAddPlan,
        )
      }
    }

    if (plans.isEmpty()) {
      item {
        RecessedInstrumentWell(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text("暂无用药计划", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = palette.lcdTextPrimary)
            Text("添加后将按设定时间发送系统通知提醒。", fontSize = 11.5.sp, color = palette.lcdTextSecondary)
          }
        }
      }
    } else {
      items(plans, key = { it.id }) { plan ->
        TactileCard(
          shape = RoundedCornerShape(18.dp),
          lipHeight = 2.5.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              TactileIconBadge(
                icon = Icons.Rounded.Medication,
                faceColor = if (plan.isEnabled) palette.primaryContainer else palette.surfaceRecessed,
                lipColor = if (plan.isEnabled) palette.primaryLip else palette.lipNeutral,
                iconTint = if (plan.isEnabled) Color.White else palette.lcdTextSecondary,
                size = 38.dp,
                cornerRadius = 11.dp,
                iconSize = 19.dp,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = plan.name,
                  fontSize = 14.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = palette.lcdTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${plan.dosageText} · ${plan.mealTiming.label} · ${plan.conditionTag}",
                  fontSize = 11.5.sp,
                  color = palette.lcdTextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Switch(
                checked = plan.isEnabled,
                onCheckedChange = { onTogglePlanEnabled(plan.id, it) },
                colors =
                  SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = palette.accentPrimary,
                  ),
                modifier = Modifier.testTag("med_plan_switch_${plan.id}"),
              )
            }

            // Reminder times chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(plan.reminderTimes) { timeText ->
                Box(
                  modifier =
                    Modifier.clip(RoundedCornerShape(8.dp))
                      .background(palette.surfaceRecessed)
                      .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                  Text(
                    text = timeText,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accentPrimary,
                  )
                }
              }
              item {
                val daysText =
                  if (plan.activeDays.size == 7) "每天"
                  else plan.activeDays.sorted().joinToString("·") { dayLabels.getOrElse(it - 1) { "" } }
                Box(
                  modifier =
                    Modifier.clip(RoundedCornerShape(8.dp))
                      .background(palette.surfaceRecessed)
                      .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                  Text(daysText, fontSize = 11.sp, color = palette.lcdTextSecondary)
                }
              }
            }

            // Stock + Edit/Delete footer
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                val stock = plan.remainingStock
                if (stock != null) {
                  val low = stock <= 7 * plan.reminderTimes.size.coerceAtLeast(1)
                  Icon(
                    imageVector = if (low) Icons.Rounded.WarningAmber else Icons.Rounded.Inventory2,
                    contentDescription = null,
                    tint = if (low) palette.accentWarning else palette.lcdTextSecondary,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = "余量 $stock",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (low) palette.accentWarning else palette.lcdTextSecondary,
                  )
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                      Modifier.height(48.dp)
                        .clickable { onRestockPlan(plan.id, 30) }
                        .padding(horizontal = 6.dp),
                  ) {
                    Box(
                      modifier =
                        Modifier.clip(RoundedCornerShape(6.dp))
                          .background(palette.secondaryContainer.copy(alpha = 0.7f))
                          .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                      Text("+30", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = palette.accentPositive)
                    }
                  }
                } else {
                  Icon(
                    imageVector = Icons.Rounded.Restaurant,
                    contentDescription = null,
                    tint = palette.lcdTextSecondary,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(plan.mealTiming.label, fontSize = 11.5.sp, color = palette.lcdTextSecondary)
                }
              }

              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onEditPlan(plan) }) {
                  Icon(Icons.Rounded.Edit, contentDescription = "编辑药品", tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { onDeletePlan(plan.id) }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除药品", tint = palette.lcdTextSecondary, modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }
      }
    }

    item { Spacer(Modifier.height(78.dp)) }
  }
}
