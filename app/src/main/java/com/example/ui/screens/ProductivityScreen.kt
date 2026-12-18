package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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

  Column(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
    // Top Main Category Tabs: [ 效率计时 ] [ 健康训练 ]
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .height(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(palette.lcdSurface)
          .padding(3.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      ProductivityTab.entries.forEach { item ->
        val selected = item == tab
        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxSize()
              .clip(RoundedCornerShape(9.dp))
              .background(if (selected) palette.accentPrimary else Color.Transparent)
              .clickable { onSelectTab(item) }
              .testTag("prod_maintab_${item.name.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = if (item == ProductivityTab.TIMER) Icons.Rounded.Timer else Icons.Rounded.SelfImprovement,
              contentDescription = null,
              tint =
                if (selected) {
                  if (palette.isDarkLcd) palette.lcdBackground else palette.lcdSurfaceElevated
                } else {
                  palette.lcdTextSecondary
                },
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = item.label,
              style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
              color =
                if (selected) {
                  if (palette.isDarkLcd) palette.lcdBackground else palette.lcdSurfaceElevated
                } else {
                  palette.lcdTextSecondary
                },
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    when (tab) {
      ProductivityTab.TIMER -> {
        // Sub-mode switcher (40.dp touch height)
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .height(38.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(palette.lcdSurface.copy(alpha = 0.6f))
              .padding(3.dp),
          horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          ProductivitySubMode.entries.forEach { mode ->
            val selected = mode == subMode
            Box(
              modifier =
                Modifier.weight(1f)
                  .fillMaxSize()
                  .clip(RoundedCornerShape(7.dp))
                  .background(if (selected) palette.accentSecondary.copy(alpha = 0.25f) else Color.Transparent)
                  .border(
                    width = 1.dp,
                    color = if (selected) palette.accentSecondary else Color.Transparent,
                    shape = RoundedCornerShape(7.dp),
                  )
                  .clickable { onSelectSubMode(mode) }
                  .testTag("prod_tab_${mode.name.lowercase()}"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = mode.label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal),
                color = if (selected) palette.accentSecondary else palette.lcdTextSecondary,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        when (subMode) {
          ProductivitySubMode.WORKOUT ->
            WorkoutIntervalPane(
              state = workout,
              onSelectField = onSelectWorkoutField,
              onAdjustField = onAdjustWorkoutField,
              onApplyPlan = onApplyWorkoutPlan,
              onSavePlan = onSaveWorkoutPlan,
              onDeletePlan = onDeleteWorkoutPlan,
              onToggle = onToggleWorkout,
              onReset = onResetWorkout,
              modifier = Modifier.weight(1f).fillMaxWidth(),
            )
          ProductivitySubMode.FOCUS ->
            FocusCountdownPane(
              state = focus,
              onSetMinutes = onSetFocusMinutes,
              onToggle = onToggleFocus,
              onReset = onResetFocus,
              modifier = Modifier.weight(1f).fillMaxWidth(),
            )
          ProductivitySubMode.HISTORY ->
            WorkoutHistoryPane(
              records = workout.workoutRecords,
              onClearHistory = onClearWorkoutHistory,
              modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
      }
      ProductivityTab.HEALTH -> {
        HealthRhythmPane(
          state = health,
          onToggle = onToggleHealth,
          onReset = onResetHealth,
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )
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

  // Progress from 0.0 to 1.0 (0s -> 120s)
  val elapsedSec = (120 - state.remainingSeconds).coerceIn(0, 120)
  val progress = (elapsedSec.toFloat() / 120f).coerceIn(0f, 1f)

  // Animated ring scale and color: Squeeze shrinks inward (0.65), Relax expands back out (1.0)
  val ringScale by animateFloatAsState(
    targetValue =
      when (state.phase) {
        HealthRhythmPhase.SQUEEZE -> 0.65f // Contracting / Shrinking
        HealthRhythmPhase.RELAX -> 1.0f    // Relaxing / Restoring to full size
        HealthRhythmPhase.COMPLETED -> 1.0f
        HealthRhythmPhase.IDLE -> 1.0f
      },
    animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
    label = "ringScaleAnimation",
  )

  val phaseColor by animateColorAsState(
    targetValue =
      when (state.phase) {
        HealthRhythmPhase.SQUEEZE -> Color(0xFFFF5722) // Energetic Warm Coral
        HealthRhythmPhase.RELAX -> Color(0xFF00B0FF) // Soft Cool Cyan
        HealthRhythmPhase.COMPLETED -> Color(0xFFFFC107) // Victorious Gold
        HealthRhythmPhase.IDLE -> palette.accentPrimary
      },
    label = "healthPhaseColor",
  )

  // Dynamic Rainbow Gradient Brush for progress bar: Cool Cyan -> Violet -> Warm Gold/Coral
  val rainbowColors = remember {
    listOf(
      Color(0xFF00B4DB), // Electric Cyan
      Color(0xFF0083B0), // Deep Teal
      Color(0xFF7F00FF), // Bright Violet
      Color(0xFFE100FF), // Magenta
      Color(0xFFFF416C), // Coral Rose
      Color(0xFFFF4B2B), // Warm Orange
      Color(0xFFFFD700), // Golden Amber
    )
  }
  val gradientBrush = remember { Brush.horizontalGradient(rainbowColors) }

  Column(
    modifier = modifier.verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Header & Stage Banner Card
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.Favorite, contentDescription = null, tint = phaseColor, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "2分钟健康律动锻炼",
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
            color = palette.lcdTextPrimary,
          )
        }
        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(6.dp))
              .background(phaseColor.copy(alpha = 0.16f))
              .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
          Text(
            text = if (state.isRunning) "阶段: ${state.currentStageName}" else "随时随地",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = phaseColor,
          )
        }
      }
    }

    // Main Interactive Ring & Rhythm Display
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Pulsating Circle Ring Visualizer (Shrinks on contraction, expands on relaxation)
        Box(
          modifier = Modifier.size(125.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            val radius = (size.minDimension / 2 - stroke) * ringScale
            drawCircle(
              color = palette.lcdDivider,
              radius = size.minDimension / 2 - stroke,
              style = Stroke(width = stroke),
            )
            drawCircle(
              color = phaseColor,
              radius = radius.coerceAtLeast(10f),
              style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
          }

          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              imageVector = if (state.phase == HealthRhythmPhase.SQUEEZE) Icons.Rounded.SelfImprovement else Icons.Rounded.Favorite,
              contentDescription = null,
              tint = phaseColor,
              modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = if (state.isRunning) "${state.actionRemainingSeconds}s" else formatMinSec(state.remainingSeconds),
              style = TabularDisplayStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
              color = phaseColor,
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Dynamic Motivational Banner Text
        Surface(
          color = palette.lcdSurfaceElevated,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = state.motivationalText,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
            color = palette.lcdTextPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          )
        }
      }
    }

        Spacer(modifier = Modifier.height(10.dp))

        // Dynamic Motivational Banner Text
        Surface(
          color = palette.lcdSurfaceElevated,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = state.motivationalText,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
            color = palette.lcdTextPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          )
        }
      }
    }

    // Colorful Gradient Progress Bar (0s to 120s)
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "锻炼进度 (${(progress * 100).toInt()}%)",
            style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
            color = palette.lcdTextSecondary,
          )
          Text(
            text = "剩余 ${formatMinSec(state.remainingSeconds)}",
            style = TabularSmallStyle.copy(fontWeight = FontWeight.Bold),
            color = palette.accentPrimary,
          )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Multi-Color Gradient Bar Track
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(12.dp)
              .clip(RoundedCornerShape(6.dp))
              .background(palette.lcdDivider)
        ) {
          if (progress > 0f) {
            Box(
              modifier =
                Modifier.fillMaxWidth(progress)
                  .height(12.dp)
                  .clip(RoundedCornerShape(6.dp))
                  .background(gradientBrush)
            )
          }
        }
      }
    }

    // Controls: Reset / Start-Pause
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier =
          Modifier.size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.lcdSurfaceElevated)
            .border(1.dp, palette.lcdDivider, RoundedCornerShape(12.dp))
            .clickable(onClick = onReset)
            .testTag("health_reset"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Rounded.Refresh, contentDescription = "重置律动训练", tint = palette.lcdTextPrimary, modifier = Modifier.size(20.dp))
      }

      Button(
        onClick = onToggle,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = if (state.isRunning) palette.accentDanger else palette.accentPrimary,
            contentColor = if (palette.isDarkLcd) palette.lcdBackground else palette.lcdSurfaceElevated,
          ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(1f).height(48.dp).testTag("health_toggle"),
      ) {
        Icon(
          imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text =
            when {
              state.isRunning -> "暂停律动"
              state.isCompleted -> "重新开始 2分钟训练"
              else -> "开始 2分钟健康律动"
            },
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
        )
      }
    }
  }
}

@Composable
private fun WorkoutIntervalPane(
  state: WorkoutTimerUiState,
  onSelectField: (WorkoutEditField) -> Unit,
  onAdjustField: (Int) -> Unit,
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

  val phaseColor by
    animateColorAsState(
      targetValue =
        when (state.phase) {
          WorkoutPhase.WORK -> palette.accentPrimary
          WorkoutPhase.REST -> palette.accentPositive
          WorkoutPhase.PREP -> palette.accentWarning
          WorkoutPhase.COMPLETED -> palette.accentSecondary
          WorkoutPhase.IDLE -> palette.lcdTextPrimary
        },
      label = "workoutPhaseColor",
    )

  val phaseMax =
    when (state.phase) {
      WorkoutPhase.WORK -> state.workSeconds.coerceAtLeast(1)
      WorkoutPhase.REST -> state.restSeconds.coerceAtLeast(1)
      WorkoutPhase.PREP -> 3
      else -> state.workSeconds.coerceAtLeast(1)
    }
  val progress = (state.remainingSeconds.toFloat() / phaseMax.toFloat()).coerceIn(0f, 1f)

  Column(
    modifier = modifier.verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Header for presets & custom plans
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "预设与自定义计划",
        style = MaterialTheme.typography.labelMedium,
        color = palette.lcdTextSecondary,
      )
      if (state.phase == WorkoutPhase.IDLE) {
        Row(
          modifier =
            Modifier.clip(RoundedCornerShape(6.dp))
              .background(palette.accentPrimary.copy(alpha = 0.15f))
              .clickable { showSaveDialog = true }
              .padding(horizontal = 8.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = "保存当前方案",
            tint = palette.accentPrimary,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text = "保存当前方案",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.accentPrimary,
          )
        }
      }
    }

    val allPlans = remember(state.customPlans) {
      WorkoutPlan.BUILT_IN_PLANS + state.customPlans
    }

    LazyRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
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

    // Active Timer Display Card
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Circular Ring Timer
        Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 7.dp.toPx()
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
              sweepAngle = 360f * progress,
              useCenter = false,
              style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
          }
          Icon(
            imageVector = Icons.Rounded.FitnessCenter,
            contentDescription = null,
            tint = phaseColor,
            modifier = Modifier.size(26.dp),
          )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.clip(RoundedCornerShape(6.dp))
                  .background(phaseColor.copy(alpha = 0.16f))
                  .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
              Text(
                text = state.phase.label,
                style = MaterialTheme.typography.labelMedium,
                color = phaseColor,
              )
            }
            Text(
              text = "第 ${state.currentRound}/${state.totalRounds} 组",
              style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
              color = palette.lcdTextSecondary,
            )
          }

          Spacer(modifier = Modifier.height(4.dp))

          Text(
            text = formatMinSec(state.remainingSeconds),
            style = TabularDisplayStyle.copy(fontSize = 40.sp),
            color = phaseColor,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "方案: ${state.currentPlanName}",
              style = TabularSmallStyle,
              color = palette.accentPrimary,
            )
            Text(
              text = "累计 ${formatMinSec(state.totalElapsedSeconds)}",
              style = TabularSmallStyle,
              color = palette.lcdTextSecondary,
            )
          }
        }
      }
    }

    // Config Fields (clickable for Click Wheel dialing when idle)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      WorkoutFieldCard(
        label = "锻炼",
        value = "${state.workSeconds}s",
        selected = state.editField == WorkoutEditField.WORK && state.phase == WorkoutPhase.IDLE,
        enabled = state.phase == WorkoutPhase.IDLE,
        onClick = { onSelectField(WorkoutEditField.WORK) },
        modifier = Modifier.weight(1f),
      )
      WorkoutFieldCard(
        label = "休息",
        value = "${state.restSeconds}s",
        selected = state.editField == WorkoutEditField.REST && state.phase == WorkoutPhase.IDLE,
        enabled = state.phase == WorkoutPhase.IDLE,
        onClick = { onSelectField(WorkoutEditField.REST) },
        modifier = Modifier.weight(1f),
      )
      WorkoutFieldCard(
        label = "组数",
        value = "${state.totalRounds}组",
        selected = state.editField == WorkoutEditField.ROUNDS && state.phase == WorkoutPhase.IDLE,
        enabled = state.phase == WorkoutPhase.IDLE,
        onClick = { onSelectField(WorkoutEditField.ROUNDS) },
        modifier = Modifier.weight(1f),
      )
    }

    // Controls: - / Start-Pause / Reset / +
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (state.phase == WorkoutPhase.IDLE) {
        Box(
          modifier =
            Modifier.size(48.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(palette.lcdSurfaceElevated)
              .border(1.dp, palette.lcdDivider, RoundedCornerShape(12.dp))
              .clickable { onAdjustField(-1) }
              .testTag("workout_minus"),
          contentAlignment = Alignment.Center,
        ) {
          Text("−", style = MaterialTheme.typography.titleMedium, color = palette.lcdTextPrimary)
        }
      } else {
        Box(
          modifier =
            Modifier.size(48.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(palette.lcdSurfaceElevated)
              .border(1.dp, palette.lcdDivider, RoundedCornerShape(12.dp))
              .clickable(onClick = onReset)
              .testTag("workout_reset"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = "重置锻炼计时", tint = palette.lcdTextPrimary, modifier = Modifier.size(20.dp))
        }
      }

      Button(
        onClick = onToggle,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = if (state.isRunning) palette.accentDanger else palette.accentPrimary,
            contentColor = if (palette.isDarkLcd) palette.lcdBackground else palette.lcdSurfaceElevated,
          ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(1f).height(48.dp).testTag("workout_toggle"),
      ) {
        Icon(
          imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text =
            when {
              state.isRunning -> "暂停计时"
              state.phase == WorkoutPhase.IDLE -> "开始锻炼 (▶❚❚)"
              state.phase == WorkoutPhase.COMPLETED -> "再来一轮"
              else -> "继续锻炼"
            },
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
        )
      }

      if (state.phase == WorkoutPhase.IDLE) {
        Box(
          modifier =
            Modifier.size(48.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(palette.lcdSurfaceElevated)
              .border(1.dp, palette.lcdDivider, RoundedCornerShape(12.dp))
              .clickable { onAdjustField(1) }
              .testTag("workout_plus"),
          contentAlignment = Alignment.Center,
        ) {
          Text("+", style = MaterialTheme.typography.titleMedium, color = palette.lcdTextPrimary)
        }
      }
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
  Row(
    modifier =
      Modifier.height(38.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(if (isSelected) palette.accentPrimary.copy(alpha = 0.22f) else palette.lcdSurface)
        .border(
          1.dp,
          if (isSelected) palette.accentPrimary else palette.lcdDivider,
          RoundedCornerShape(10.dp),
        )
        .clickable(onClick = onSelect)
        .padding(horizontal = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (plan.isCustom) {
      Icon(
        imageVector = Icons.Rounded.Bookmark,
        contentDescription = null,
        tint = if (isSelected) palette.accentPrimary else palette.accentSecondary,
        modifier = Modifier.size(13.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
    }
    Text(
      text = plan.name,
      style = TabularSmallStyle.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
      color = if (isSelected) palette.accentPrimary else palette.lcdTextPrimary,
    )
    if (onDelete != null) {
      Spacer(modifier = Modifier.width(4.dp))
      Box(
        modifier =
          Modifier.size(18.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onDelete),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = "删除计划",
          tint = palette.lcdTextSecondary,
          modifier = Modifier.size(12.dp),
        )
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
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Summary Card
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.History, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "训练历史统计",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = palette.lcdTextPrimary,
            )
            Text(
              text = "共完成 ${records.size} 次 · 累计运动 ${totalTimeMin} 分钟",
              style = TabularSmallStyle,
              color = palette.lcdTextSecondary,
            )
          }
        }
        if (records.isNotEmpty()) {
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(6.dp))
                .background(palette.accentDanger.copy(alpha = 0.12f))
                .clickable { showClearConfirm = true }
                .padding(horizontal = 8.dp, vertical = 4.dp)
          ) {
            Icon(
              imageVector = Icons.Rounded.Delete,
              contentDescription = "清空记录",
              tint = palette.accentDanger,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }

    if (records.isEmpty()) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.lcdSurface),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = palette.lcdTextSecondary, modifier = Modifier.size(32.dp))
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "暂无锻炼记录",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.lcdTextPrimary,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "每次完成一整套训练，就会自动为你记录哦！",
            style = MaterialTheme.typography.labelSmall,
            color = palette.lcdTextSecondary,
          )
        }
      }
    } else {
      records.forEach { record ->
        Surface(
          color = palette.lcdSurface,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier =
                    Modifier.clip(RoundedCornerShape(4.dp))
                      .background(palette.accentPositive.copy(alpha = 0.16f))
                      .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                  Text(
                    text = record.formattedDate(),
                    style = TabularSmallStyle.copy(fontSize = 11.sp),
                    color = palette.accentPositive,
                  )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = record.planName,
                  style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                  color = palette.lcdTextPrimary,
                )
              }
              Spacer(modifier = Modifier.height(3.dp))
              Text(
                text = "${record.totalRounds}组 · 锻炼 ${record.workSeconds}s / 休息 ${record.restSeconds}s",
                style = TabularSmallStyle,
                color = palette.lcdTextSecondary,
              )
            }
            Text(
              text = record.formattedElapsed(),
              style = TabularMediumStyle.copy(fontWeight = FontWeight.Bold),
              color = palette.accentPrimary,
            )
          }
        }
      }
    }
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
  val progress = (state.remainingSeconds.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)

  Column(
    modifier = modifier.verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Quick minute presets
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      listOf(5, 15, 25, 45).forEach { mins ->
        PresetChip("${mins}m", state.durationMinutes == mins && !state.isRunning) {
          onSetMinutes(mins)
        }
      }
    }

    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Timer, contentDescription = null, tint = palette.accentSecondary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                when {
                  state.isCompleted -> "专注完成"
                  state.isRunning -> "深度专注中"
                  else -> "旋转轮盘设定分钟"
                },
              style = MaterialTheme.typography.labelMedium,
              color = if (state.isCompleted) palette.accentPositive else palette.accentSecondary,
            )
          }
          Text(
            text = "${state.durationMinutes} MIN",
            style = TabularSmallStyle,
            color = palette.lcdTextSecondary,
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
          text = formatMinSec(state.remainingSeconds),
          style = TabularDisplayStyle.copy(fontSize = 46.sp),
          color = if (state.isCompleted) palette.accentPositive else palette.lcdTextPrimary,
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Sleek horizontal progress bar
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(8.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(palette.lcdDivider)
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth(progress)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (state.isCompleted) palette.accentPositive else palette.accentSecondary)
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier =
          Modifier.size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.lcdSurfaceElevated)
            .border(1.dp, palette.lcdDivider, RoundedCornerShape(12.dp))
            .clickable(onClick = onReset)
            .testTag("focus_reset"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Rounded.Refresh, contentDescription = "重置专注倒计时", tint = palette.lcdTextPrimary, modifier = Modifier.size(20.dp))
      }

      Button(
        onClick = onToggle,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = if (state.isRunning) palette.accentDanger else palette.accentSecondary,
            contentColor = if (palette.isDarkLcd) palette.lcdBackground else palette.lcdSurfaceElevated,
          ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(1f).height(48.dp).testTag("focus_toggle"),
      ) {
        Icon(
          imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (state.isRunning) "暂停倒计时" else "开始专注",
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
        )
      }
    }
  }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.PresetChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val palette = LocalPodPalette.current
  Box(
    modifier =
      Modifier.weight(1f)
        .height(48.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(if (selected) palette.accentPrimary.copy(alpha = 0.2f) else palette.lcdSurface)
        .border(
          1.dp,
          if (selected) palette.accentPrimary else palette.lcdDivider,
          RoundedCornerShape(10.dp),
        )
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
      color = if (selected) palette.accentPrimary else palette.lcdTextSecondary,
    )
  }
}

@Composable
private fun WorkoutFieldCard(
  label: String,
  value: String,
  selected: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  Column(
    modifier =
      modifier
        .height(54.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(if (selected) palette.accentPrimary.copy(alpha = 0.16f) else palette.lcdSurface)
        .border(
          1.dp,
          if (selected) palette.accentPrimary else palette.lcdDivider,
          RoundedCornerShape(10.dp),
        )
        .clickable(enabled = enabled, onClick = onClick),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = if (selected) palette.accentPrimary else palette.lcdTextSecondary,
    )
    Text(
      text = value,
      style = TabularMediumStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
      color = palette.lcdTextPrimary,
    )
  }
}

private fun formatMinSec(totalSeconds: Int): String {
  val safe = totalSeconds.coerceAtLeast(0)
  val m = safe / 60
  val s = safe % 60
  return String.format(Locale.US, "%02d:%02d", m, s)
}
