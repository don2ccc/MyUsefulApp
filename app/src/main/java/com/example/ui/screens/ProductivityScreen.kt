package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WorkoutPlan
import com.example.data.WorkoutRecord
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularDisplayStyle
import com.example.ui.theme.TabularMediumStyle
import com.example.ui.theme.TabularSmallStyle
import com.example.viewmodel.FocusTimerUiState
import com.example.viewmodel.HealthRhythmPhase
import com.example.viewmodel.HealthTimerUiState
import com.example.viewmodel.ProductivitySubMode
import com.example.viewmodel.ProductivityTab
import com.example.viewmodel.WorkoutEditField
import com.example.viewmodel.WorkoutPhase
import com.example.viewmodel.WorkoutTimerUiState
import java.util.Locale

private enum class UnifiedWorkoutDestination(
  val label: String,
  val icon: ImageVector,
) {
  INTERVAL("间歇", Icons.Rounded.FitnessCenter),
  RHYTHM("律动", Icons.Rounded.SelfImprovement),
  FOCUS("专注", Icons.Rounded.Timer),
  HISTORY("记录", Icons.Rounded.History),
}

@Composable
fun ProductivityScreen(
  tab: ProductivityTab,
  subMode: ProductivitySubMode,
  workout: WorkoutTimerUiState,
  focus: FocusTimerUiState,
  health: HealthTimerUiState,
  onSelectTab: (ProductivityTab) -> Unit,
  onSelectSubMode: (ProductivitySubMode) -> Unit,
  onSelectWorkoutField: (WorkoutEditField) -> Unit,
  onAdjustWorkoutField: (Int) -> Unit,
  onAdjustSpecificField: (WorkoutEditField, Int) -> Unit,
  onApplyWorkoutPreset: (Int, Int, Int) -> Unit,
  onApplyWorkoutPlan: (WorkoutPlan) -> Unit,
  onSaveWorkoutPlan: (String) -> Unit,
  onDeleteWorkoutPlan: (String) -> Unit,
  onClearWorkoutHistory: () -> Unit,
  onToggleWorkout: () -> Unit,
  onResetWorkout: () -> Unit,
  onSetFocusMinutes: (Int) -> Unit,
  onToggleFocus: () -> Unit,
  onResetFocus: () -> Unit,
  onToggleHealth: () -> Unit,
  onResetHealth: () -> Unit,
) {
  val palette = LocalPodPalette.current

  val activeDestination =
    when {
      tab == ProductivityTab.HEALTH -> UnifiedWorkoutDestination.RHYTHM
      subMode == ProductivitySubMode.WORKOUT -> UnifiedWorkoutDestination.INTERVAL
      subMode == ProductivitySubMode.FOCUS -> UnifiedWorkoutDestination.FOCUS
      else -> UnifiedWorkoutDestination.HISTORY
    }

  Column(
    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Single Unified 4-Destination Segmented Bar (eliminates nested double tab bars)
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        UnifiedWorkoutDestination.entries.forEach { dest ->
          val selected = dest == activeDestination
          val showRunningDot =
            when (dest) {
              UnifiedWorkoutDestination.INTERVAL -> workout.isRunning
              UnifiedWorkoutDestination.RHYTHM -> health.isRunning
              UnifiedWorkoutDestination.FOCUS -> focus.isRunning
              UnifiedWorkoutDestination.HISTORY -> false
            }
          val tag =
            when (dest) {
              UnifiedWorkoutDestination.INTERVAL -> "prod_tab_workout"
              UnifiedWorkoutDestination.RHYTHM -> "prod_maintab_health"
              UnifiedWorkoutDestination.FOCUS -> "prod_tab_focus"
              UnifiedWorkoutDestination.HISTORY -> "prod_tab_history"
            }

          Box(
            modifier =
              Modifier.weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) palette.accentPrimary else Color.Transparent)
                .clickable {
                  when (dest) {
                    UnifiedWorkoutDestination.INTERVAL -> {
                      onSelectTab(ProductivityTab.TIMER)
                      onSelectSubMode(ProductivitySubMode.WORKOUT)
                    }
                    UnifiedWorkoutDestination.RHYTHM -> {
                      onSelectTab(ProductivityTab.HEALTH)
                    }
                    UnifiedWorkoutDestination.FOCUS -> {
                      onSelectTab(ProductivityTab.TIMER)
                      onSelectSubMode(ProductivitySubMode.FOCUS)
                    }
                    UnifiedWorkoutDestination.HISTORY -> {
                      onSelectTab(ProductivityTab.TIMER)
                      onSelectSubMode(ProductivitySubMode.HISTORY)
                    }
                  }
                }
                .testTag(tag),
            contentAlignment = Alignment.Center,
          ) {
            val contentColor =
              if (selected) {
                if (palette.isDarkLcd) palette.lcdBackground else palette.lcdSurfaceElevated
              } else {
                palette.lcdTextSecondary
              }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Box(contentAlignment = Alignment.TopEnd) {
                Icon(
                  imageVector = dest.icon,
                  contentDescription = dest.label,
                  tint = contentColor,
                  modifier = Modifier.size(16.dp),
                )
                if (showRunningDot && !selected) {
                  Box(
                    modifier =
                      Modifier.size(6.dp)
                        .clip(CircleShape)
                        .background(palette.accentPositive)
                  )
                }
              }
              Text(
                text = dest.label,
                style = MaterialTheme.typography.labelMedium.copy(
                  fontSize = 12.5.sp,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = contentColor,
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    // Active Tool Workspace
    AnimatedContent(
      targetState = activeDestination,
      transitionSpec = {
        fadeIn(animationSpec = tween(160)) togetherWith fadeOut(animationSpec = tween(120))
      },
      modifier = Modifier.weight(1f).fillMaxWidth(),
      label = "workoutDestinationTransition",
    ) { dest ->
      when (dest) {
        UnifiedWorkoutDestination.INTERVAL ->
          WorkoutIntervalPane(
            state = workout,
            onSelectField = onSelectWorkoutField,
            onAdjustSpecificField = onAdjustSpecificField,
            onApplyPlan = onApplyWorkoutPlan,
            onSavePlan = onSaveWorkoutPlan,
            onDeletePlan = onDeleteWorkoutPlan,
            onToggle = onToggleWorkout,
            onReset = onResetWorkout,
            modifier = Modifier.fillMaxSize(),
          )
        UnifiedWorkoutDestination.RHYTHM ->
          HealthRhythmPane(
            state = health,
            onToggle = onToggleHealth,
            onReset = onResetHealth,
            modifier = Modifier.fillMaxSize(),
          )
        UnifiedWorkoutDestination.FOCUS ->
          FocusCountdownPane(
            state = focus,
            onSetMinutes = onSetFocusMinutes,
            onToggle = onToggleFocus,
            onReset = onResetFocus,
            modifier = Modifier.fillMaxSize(),
          )
        UnifiedWorkoutDestination.HISTORY ->
          WorkoutHistoryPane(
            records = workout.workoutRecords,
            onClearHistory = onClearWorkoutHistory,
            modifier = Modifier.fillMaxSize(),
          )
      }
    }
  }
}

@Composable
private fun WorkoutIntervalPane(
  state: WorkoutTimerUiState,
  onSelectField: (WorkoutEditField) -> Unit,
  onAdjustSpecificField: (WorkoutEditField, Int) -> Unit,
  onApplyPlan: (WorkoutPlan) -> Unit,
  onSavePlan: (String) -> Unit,
  onDeletePlan: (String) -> Unit,
  onToggle: () -> Unit,
  onReset: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  var showSaveDialog by remember { mutableStateOf(false) }

  if (showSaveDialog) {
    SavePlanDialog(
      defaultName = "训练 ${state.workSeconds}s/${state.restSeconds}s × ${state.totalRounds}组",
      onDismiss = { showSaveDialog = false },
      onConfirm = { name ->
        onSavePlan(name)
        showSaveDialog = false
      },
    )
  }

  val phaseColor by animateColorAsState(
    targetValue =
      when (state.phase) {
        WorkoutPhase.WORK -> palette.accentPrimary
        WorkoutPhase.REST -> palette.accentPositive
        WorkoutPhase.PREP -> palette.accentWarning
        WorkoutPhase.COMPLETED -> palette.accentSecondary
        WorkoutPhase.IDLE -> palette.accentPrimary
      },
    animationSpec = tween(220),
    label = "workoutPhaseColor",
  )

  val phaseMax =
    when (state.phase) {
      WorkoutPhase.WORK -> state.workSeconds.coerceAtLeast(1)
      WorkoutPhase.REST -> state.restSeconds.coerceAtLeast(1)
      WorkoutPhase.PREP -> 3
      else -> state.workSeconds.coerceAtLeast(1)
    }
  val targetProgress = (state.remainingSeconds.toFloat() / phaseMax.toFloat()).coerceIn(0f, 1f)
  val animatedProgress by animateFloatAsState(
    targetValue = targetProgress,
    animationSpec = tween(260),
    label = "workoutRingSweep",
  )

  val totalPlannedSeconds =
    (state.workSeconds * state.totalRounds) +
      (state.restSeconds * (state.totalRounds - 1).coerceAtLeast(0))

  val allPlans = remember(state.customPlans) {
    WorkoutPlan.BUILT_IN_PLANS + state.customPlans
  }

  Column(
    modifier = modifier.verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // 1. Preset Chips + Save Action Shelf
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      LazyRow(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(allPlans, key = { it.id }) { plan ->
          val isSelected =
            state.workSeconds == plan.workSeconds &&
              state.restSeconds == plan.restSeconds &&
              state.totalRounds == plan.totalRounds

          PlanChip(
            plan = plan,
            isSelected = isSelected,
            onSelect = { onApplyPlan(plan) },
            onDelete = if (plan.isCustom) { { onDeletePlan(plan.id) } } else null,
          )
        }
      }

      if (state.phase == WorkoutPhase.IDLE) {
        Surface(
          color = palette.accentPrimary.copy(alpha = 0.14f),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.35f)),
          modifier =
            Modifier.height(48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { showSaveDialog = true }
              .testTag("workout_save_plan"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = "保存方案",
              tint = palette.accentPrimary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "保存",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = palette.accentPrimary,
            )
          }
        }
      }
    }

    // 2. Hero Circular Progress Ring Card
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(20.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier.size(176.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 10.dp.toPx()
            drawArc(
              color = palette.lcdDivider,
              startAngle = -90f,
              sweepAngle = 360f,
              useCenter = false,
              style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
              color = phaseColor,
              startAngle = -90f,
              sweepAngle = 360f * animatedProgress,
              useCenter = false,
              style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
          }

          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Box(
              modifier =
                Modifier.clip(RoundedCornerShape(999.dp))
                  .background(phaseColor.copy(alpha = 0.14f))
                  .padding(horizontal = 10.dp, vertical = 2.dp)
            ) {
              Text(
                text = state.phase.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = phaseColor,
              )
            }
            Text(
              text = formatMinSec(state.remainingSeconds),
              style = TabularDisplayStyle.copy(fontSize = 40.sp, fontWeight = FontWeight.Bold),
              color = palette.lcdTextPrimary,
            )
            Text(
              text = "第 ${state.currentRound} / ${state.totalRounds} 组",
              style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
              color = palette.lcdTextSecondary,
            )
          }
        }

        HorizontalDivider(color = palette.lcdDivider, thickness = 1.dp)

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "当前方案",
              style = MaterialTheme.typography.labelSmall,
              color = palette.lcdTextSecondary,
            )
            Text(
              text = state.currentPlanName,
              style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
              color = palette.lcdTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = if (state.phase == WorkoutPhase.IDLE) "预计总时长" else "已进行",
              style = MaterialTheme.typography.labelSmall,
              color = palette.lcdTextSecondary,
            )
            Text(
              text =
                if (state.phase == WorkoutPhase.IDLE) formatMinSec(totalPlannedSeconds)
                else formatMinSec(state.totalElapsedSeconds),
              style = TabularMediumStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
              color = palette.accentPrimary,
            )
          }
        }
      }
    }

    // 3. Inline Parameter Steppers (shown cleanly when IDLE)
    AnimatedVisibility(
      visible = state.phase == WorkoutPhase.IDLE,
      enter = fadeIn() + expandVertically(),
      exit = fadeOut() + shrinkVertically(),
    ) {
      Surface(
        color = palette.lcdSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, palette.lcdDivider),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          InlineStepperRow(
            label = "锻炼时长",
            subtitle = "每组高强度时间",
            valueText = "${state.workSeconds} 秒",
            selected = state.editField == WorkoutEditField.WORK,
            onRowClick = { onSelectField(WorkoutEditField.WORK) },
            onDecrement = { onAdjustSpecificField(WorkoutEditField.WORK, -1) },
            onIncrement = { onAdjustSpecificField(WorkoutEditField.WORK, 1) },
            minusTag = "workout_work_minus",
            plusTag = "workout_work_plus",
          )
          HorizontalDivider(color = palette.lcdDivider.copy(alpha = 0.65f))
          InlineStepperRow(
            label = "休息间隔",
            subtitle = "组间恢复缓冲",
            valueText = "${state.restSeconds} 秒",
            selected = state.editField == WorkoutEditField.REST,
            onRowClick = { onSelectField(WorkoutEditField.REST) },
            onDecrement = { onAdjustSpecificField(WorkoutEditField.REST, -1) },
            onIncrement = { onAdjustSpecificField(WorkoutEditField.REST, 1) },
            minusTag = "workout_rest_minus",
            plusTag = "workout_rest_plus",
          )
          HorizontalDivider(color = palette.lcdDivider.copy(alpha = 0.65f))
          InlineStepperRow(
            label = "循环组数",
            subtitle = "总计完成轮次",
            valueText = "${state.totalRounds} 组",
            selected = state.editField == WorkoutEditField.ROUNDS,
            onRowClick = { onSelectField(WorkoutEditField.ROUNDS) },
            onDecrement = { onAdjustSpecificField(WorkoutEditField.ROUNDS, -1) },
            onIncrement = { onAdjustSpecificField(WorkoutEditField.ROUNDS, 1) },
            minusTag = "workout_rounds_minus",
            plusTag = "workout_rounds_plus",
          )
        }
      }
    }

    // 4. Unified Action Dock
    TimerActionDock(
      isRunning = state.isRunning,
      primaryLabel =
        when {
          state.isRunning -> "暂停训练"
          state.phase == WorkoutPhase.IDLE -> "开始训练"
          state.phase == WorkoutPhase.COMPLETED -> "再来一轮"
          else -> "继续训练"
        },
      accentColor = if (state.isRunning) palette.accentDanger else palette.accentPrimary,
      onReset = onReset,
      onToggle = onToggle,
      resetTag = "workout_reset",
      toggleTag = "workout_toggle",
      resetContentDesc = "重置锻炼计时",
    )
  }
}

@Composable
private fun InlineStepperRow(
  label: String,
  subtitle: String,
  valueText: String,
  selected: Boolean,
  onRowClick: () -> Unit,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  minusTag: String,
  plusTag: String,
) {
  val palette = LocalPodPalette.current
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onRowClick)
        .padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
        color = if (selected) palette.accentPrimary else palette.lcdTextPrimary,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = palette.lcdTextSecondary,
      )
    }

    Text(
      text = valueText,
      style = TabularMediumStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
      color = palette.lcdTextPrimary,
    )

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      Surface(
        color = palette.lcdSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, palette.lcdDivider),
        modifier =
          Modifier.size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onDecrement)
            .testTag(minusTag),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.Remove,
            contentDescription = "减少$label",
            tint = palette.lcdTextPrimary,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Surface(
        color = palette.lcdSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, palette.lcdDivider),
        modifier =
          Modifier.size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onIncrement)
            .testTag(plusTag),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = "增加$label",
            tint = palette.accentPrimary,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun HealthRhythmPane(
  state: HealthTimerUiState,
  onToggle: () -> Unit,
  onReset: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current

  val elapsedSec = (120 - state.remainingSeconds).coerceIn(0, 120)
  val progress = (elapsedSec.toFloat() / 120f).coerceIn(0f, 1f)

  // Shrink inward when contracting (0.54f), restore smoothly to full original size when relaxing/idle/done (1.0f)
  val ringScale by animateFloatAsState(
    targetValue =
      when (state.phase) {
        HealthRhythmPhase.SQUEEZE -> 0.54f
        HealthRhythmPhase.RELAX,
        HealthRhythmPhase.COMPLETED,
        HealthRhythmPhase.IDLE -> 1.0f
      },
    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
    label = "ringScaleAnimation",
  )

  val phaseColor by animateColorAsState(
    targetValue =
      when (state.phase) {
        HealthRhythmPhase.SQUEEZE -> Color(0xFFE85D3F)   // Warm Coral: contract
        HealthRhythmPhase.RELAX -> Color(0xFF1EA8C6)     // Cool Cyan-Teal: relax
        HealthRhythmPhase.COMPLETED -> Color(0xFF3E9E6B) // Soft Emerald: completed
        HealthRhythmPhase.IDLE -> palette.accentPrimary
      },
    animationSpec = tween(durationMillis = 360),
    label = "healthPhaseColor",
  )

  val rainbowColors = remember {
    listOf(
      Color(0xFF00B4DB),
      Color(0xFF0083B0),
      Color(0xFF7F00FF),
      Color(0xFFE100FF),
      Color(0xFFFF416C),
      Color(0xFFFF4B2B),
      Color(0xFFFFD700),
    )
  }
  val gradientBrush = remember { Brush.horizontalGradient(rainbowColors) }

  Column(
    modifier = modifier.verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Clean Header Summary
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier =
              Modifier.size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(phaseColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Favorite,
              contentDescription = null,
              tint = phaseColor,
              modifier = Modifier.size(18.dp),
            )
          }
          Column {
            Text(
              text = "2 分钟律动训练",
              style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Bold),
              color = palette.lcdTextPrimary,
            )
            Text(
              text = "跟随圆环缩放与色彩节律",
              style = MaterialTheme.typography.labelSmall,
              color = palette.lcdTextSecondary,
            )
          }
        }
        Text(
          text = formatMinSec(state.remainingSeconds),
          style = TabularMediumStyle.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
          color = phaseColor,
        )
      }
    }

    // 2. Pure Visual Circle Visualizer Centerpiece (No redundant phase text labels)
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(22.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier.size(176.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 11.dp.toPx()
            val maxRadius = size.minDimension / 2f - stroke
            val activeRadius = (maxRadius * ringScale).coerceAtLeast(18.dp.toPx())

            drawCircle(
              color = palette.lcdDivider.copy(alpha = 0.7f),
              radius = maxRadius,
              style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
              color = phaseColor.copy(alpha = if (state.phase == HealthRhythmPhase.SQUEEZE) 0.18f else 0.10f),
              radius = activeRadius,
            )
            drawCircle(
              color = phaseColor,
              radius = activeRadius,
              style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
          }

          Text(
            text =
              if (state.isRunning) "${state.actionRemainingSeconds}s"
              else formatMinSec(state.remainingSeconds),
            style = TabularDisplayStyle.copy(fontSize = 30.sp, fontWeight = FontWeight.Bold),
            color = phaseColor,
          )
        }
      }
    }

    // 3. Colorful Gradient Progress Bar
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "训练总进度 ${(progress * 100).toInt()}%",
            style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
            color = palette.lcdTextSecondary,
          )
          Text(
            text = "${elapsedSec}s / 120s",
            style = TabularSmallStyle.copy(fontWeight = FontWeight.Bold),
            color = palette.accentPrimary,
          )
        }

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(10.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(palette.lcdDivider)
        ) {
          if (progress > 0f) {
            Box(
              modifier =
                Modifier.fillMaxWidth(progress)
                  .height(10.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .background(gradientBrush)
            )
          }
        }
      }
    }

    // 4. Unified Action Dock
    TimerActionDock(
      isRunning = state.isRunning,
      primaryLabel =
        when {
          state.isRunning -> "暂停"
          state.isCompleted -> "再来一次"
          else -> "开始训练"
        },
      accentColor = if (state.isRunning) palette.accentDanger else palette.accentPrimary,
      onReset = onReset,
      onToggle = onToggle,
      resetTag = "health_reset",
      toggleTag = "health_toggle",
      resetContentDesc = "重置律动训练",
    )
  }
}

@Composable
private fun FocusCountdownPane(
  state: FocusTimerUiState,
  onSetMinutes: (Int) -> Unit,
  onToggle: () -> Unit,
  onReset: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  val totalSec = (state.durationMinutes * 60).coerceAtLeast(1)
  val targetProgress = (state.remainingSeconds.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
  val animatedProgress by animateFloatAsState(
    targetValue = targetProgress,
    animationSpec = tween(250),
    label = "focusProgress",
  )
  val activeColor = if (state.isCompleted) palette.accentPositive else palette.accentSecondary

  Column(
    modifier = modifier.verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Quick Duration Presets
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf(5, 15, 25, 45).forEach { mins ->
        PresetChip("${mins}m", state.durationMinutes == mins && !state.isRunning) {
          onSetMinutes(mins)
        }
      }
    }

    // 2. Hero Circular Focus Timer Card
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(22.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier = Modifier.size(188.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 10.dp.toPx()
            drawArc(
              color = palette.lcdDivider,
              startAngle = -90f,
              sweepAngle = 360f,
              useCenter = false,
              style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
              color = activeColor,
              startAngle = -90f,
              sweepAngle = 360f * animatedProgress,
              useCenter = false,
              style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
          }

          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Box(
              modifier =
                Modifier.clip(RoundedCornerShape(999.dp))
                  .background(activeColor.copy(alpha = 0.14f))
                  .padding(horizontal = 10.dp, vertical = 2.dp)
            ) {
              Text(
                text =
                  when {
                    state.isCompleted -> "专注完成"
                    state.isRunning -> "深度专注中"
                    else -> "专注待机"
                  },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = activeColor,
              )
            }
            Text(
              text = formatMinSec(state.remainingSeconds),
              style = TabularDisplayStyle.copy(fontSize = 42.sp, fontWeight = FontWeight.Bold),
              color = if (state.isCompleted) palette.accentPositive else palette.lcdTextPrimary,
            )
            Text(
              text = "目标 ${state.durationMinutes} 分钟",
              style = TabularSmallStyle,
              color = palette.lcdTextSecondary,
            )
          }
        }

        // Direct -1 / +1 minute adjustment when idle
        AnimatedVisibility(
          visible = !state.isRunning,
          enter = fadeIn() + expandVertically(),
          exit = fadeOut() + shrinkVertically(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              color = palette.lcdSurfaceElevated,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, palette.lcdDivider),
              modifier =
                Modifier.height(48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onSetMinutes(state.durationMinutes - 1) }
                  .testTag("focus_minus_min"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(Icons.Rounded.Remove, contentDescription = "减少1分钟", tint = palette.lcdTextPrimary, modifier = Modifier.size(16.dp))
                Text("-1m", style = TabularSmallStyle.copy(fontWeight = FontWeight.Bold), color = palette.lcdTextPrimary)
              }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
              text = "${state.durationMinutes} 分钟",
              style = TabularMediumStyle.copy(fontWeight = FontWeight.Bold),
              color = palette.lcdTextPrimary,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Surface(
              color = palette.lcdSurfaceElevated,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, palette.lcdDivider),
              modifier =
                Modifier.height(48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onSetMinutes(state.durationMinutes + 1) }
                  .testTag("focus_plus_min"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = "增加1分钟", tint = activeColor, modifier = Modifier.size(16.dp))
                Text("+1m", style = TabularSmallStyle.copy(fontWeight = FontWeight.Bold), color = activeColor)
              }
            }
          }
        }
      }
    }

    // 3. Unified Action Dock
    TimerActionDock(
      isRunning = state.isRunning,
      primaryLabel =
        when {
          state.isRunning -> "暂停专注"
          state.isCompleted -> "再来一次"
          else -> "开始专注"
        },
      accentColor = if (state.isRunning) palette.accentDanger else activeColor,
      onReset = onReset,
      onToggle = onToggle,
      resetTag = "focus_reset",
      toggleTag = "focus_toggle",
      resetContentDesc = "重置专注倒计时",
    )
  }
}

@Composable
private fun WorkoutHistoryPane(
  records: List<WorkoutRecord>,
  onClearHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  var showClearConfirm by remember { mutableStateOf(false) }

  if (showClearConfirm) {
    AlertDialog(
      onDismissRequest = { showClearConfirm = false },
      title = { Text("清空训练记录", style = MaterialTheme.typography.titleMedium) },
      text = { Text("确定要清除所有已记录的锻炼完成历史吗？", style = MaterialTheme.typography.bodyMedium) },
      confirmButton = {
        TextButton(
          onClick = {
            onClearHistory()
            showClearConfirm = false
          }
        ) {
          Text("确认清空", color = palette.accentDanger)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirm = false }) {
          Text("取消")
        }
      },
    )
  }

  val totalTimeSec = records.sumOf { it.totalElapsedSeconds }
  val totalTimeMin = totalTimeSec / 60

  Column(
    modifier = modifier.verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // 2-Column Summary Header Card
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(18.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "完成次数",
            style = MaterialTheme.typography.labelSmall,
            color = palette.lcdTextSecondary,
          )
          Text(
            text = "${records.size} 次",
            style = TabularDisplayStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
            color = palette.accentPrimary,
          )
        }
        Box(
          modifier = Modifier.width(1.dp).height(34.dp).background(palette.lcdDivider)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "累计训练",
            style = MaterialTheme.typography.labelSmall,
            color = palette.lcdTextSecondary,
          )
          Text(
            text = if (totalTimeMin > 0) "${totalTimeMin} 分钟" else "${totalTimeSec} 秒",
            style = TabularDisplayStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
            color = palette.lcdTextPrimary,
          )
        }
        if (records.isNotEmpty()) {
          IconButton(
            onClick = { showClearConfirm = true },
            modifier = Modifier.testTag("history_clear_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Delete,
              contentDescription = "清空记录",
              tint = palette.accentDanger,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }

    if (records.isEmpty()) {
      Surface(
        color = palette.lcdSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, palette.lcdDivider),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp, horizontal = 20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier =
              Modifier.size(52.dp)
                .clip(CircleShape)
                .background(palette.accentPrimary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.FitnessCenter,
              contentDescription = null,
              tint = palette.accentPrimary,
              modifier = Modifier.size(26.dp),
            )
          }
          Text(
            text = "暂无锻炼记录",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.lcdTextPrimary,
          )
          Text(
            text = "每次完整结束一套间歇训练，系统会自动为你保存打卡记录。",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.lcdTextSecondary,
          )
        }
      }
    } else {
      records.forEach { record ->
        Surface(
          color = palette.lcdSurface,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, palette.lcdDivider),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(
                  modifier =
                    Modifier.clip(RoundedCornerShape(6.dp))
                      .background(palette.accentPositive.copy(alpha = 0.14f))
                      .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                  Text(
                    text = record.formattedDate(),
                    style = TabularSmallStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    color = palette.accentPositive,
                  )
                }
                Text(
                  text = record.planName,
                  style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                  color = palette.lcdTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = "${record.totalRounds} 组 · 锻炼 ${record.workSeconds}s / 休息 ${record.restSeconds}s",
                style = TabularSmallStyle,
                color = palette.lcdTextSecondary,
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = record.formattedElapsed(),
              style = TabularMediumStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
              color = palette.accentPrimary,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TimerActionDock(
  isRunning: Boolean,
  primaryLabel: String,
  accentColor: Color,
  onReset: () -> Unit,
  onToggle: () -> Unit,
  resetTag: String,
  toggleTag: String,
  resetContentDesc: String,
) {
  val palette = LocalPodPalette.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      color = palette.lcdSurfaceElevated,
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier =
        Modifier.size(52.dp)
          .clip(RoundedCornerShape(14.dp))
          .clickable(onClick = onReset)
          .testTag(resetTag),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = resetContentDesc,
          tint = palette.lcdTextPrimary,
          modifier = Modifier.size(22.dp),
        )
      }
    }

    Button(
      onClick = onToggle,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = accentColor,
          contentColor = if (palette.isDarkLcd) palette.lcdBackground else palette.lcdSurfaceElevated,
        ),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.weight(1f).height(52.dp).testTag(toggleTag),
    ) {
      Icon(
        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
        contentDescription = null,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = primaryLabel,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
      )
    }
  }
}

@Composable
private fun PlanChip(
  plan: WorkoutPlan,
  isSelected: Boolean,
  onSelect: () -> Unit,
  onDelete: (() -> Unit)?,
) {
  val palette = LocalPodPalette.current
  Surface(
    color = if (isSelected) palette.accentPrimary.copy(alpha = 0.16f) else palette.lcdSurface,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, if (isSelected) palette.accentPrimary else palette.lcdDivider),
    modifier =
      Modifier.height(48.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onSelect),
  ) {
    Row(
      modifier = Modifier.padding(start = 12.dp, end = if (onDelete != null) 4.dp else 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (plan.isCustom) {
        Icon(
          imageVector = Icons.Rounded.Bookmark,
          contentDescription = null,
          tint = if (isSelected) palette.accentPrimary else palette.accentSecondary,
          modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
      }
      Text(
        text = plan.name,
        style = TabularSmallStyle.copy(fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
        color = if (isSelected) palette.accentPrimary else palette.lcdTextPrimary,
      )
      if (onDelete != null) {
        IconButton(onClick = onDelete) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "删除计划",
            tint = palette.lcdTextSecondary,
            modifier = Modifier.size(15.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun SavePlanDialog(
  defaultName: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var nameText by remember { mutableStateOf(defaultName) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("保存训练计划", style = MaterialTheme.typography.titleMedium) },
    text = {
      Column {
        Text("为当前的锻炼方案命名：", style = MaterialTheme.typography.bodySmall)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
          value = nameText,
          onValueChange = { nameText = it },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      TextButton(onClick = { onConfirm(nameText) }) {
        Text("保存")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("取消")
      }
    },
  )
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.PresetChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val palette = LocalPodPalette.current
  Surface(
    color = if (selected) palette.accentSecondary.copy(alpha = 0.16f) else palette.lcdSurface,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, if (selected) palette.accentSecondary else palette.lcdDivider),
    modifier =
      Modifier.weight(1f)
        .height(48.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = label,
        style = TabularSmallStyle.copy(fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold),
        color = if (selected) palette.accentSecondary else palette.lcdTextSecondary,
      )
    }
  }
}

private fun formatMinSec(totalSeconds: Int): String {
  val safe = totalSeconds.coerceAtLeast(0)
  val m = safe / 60
  val s = safe % 60
  return String.format(Locale.US, "%02d:%02d", m, s)
}
