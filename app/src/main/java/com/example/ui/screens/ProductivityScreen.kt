package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularDisplayStyle
import com.example.ui.theme.TabularMediumStyle
import com.example.ui.theme.TabularSmallStyle
import com.example.viewmodel.FocusTimerUiState
import com.example.viewmodel.ProductivitySubMode
import com.example.viewmodel.WorkoutEditField
import com.example.viewmodel.WorkoutPhase
import com.example.viewmodel.WorkoutTimerUiState
import java.util.Locale

@Composable
fun ProductivityScreen(
  subMode: ProductivitySubMode,
  workout: WorkoutTimerUiState,
  focus: FocusTimerUiState,
  onSelectSubMode: (ProductivitySubMode) -> Unit,
  onSelectWorkoutField: (WorkoutEditField) -> Unit,
  onAdjustWorkoutField: (Int) -> Unit,
  onApplyWorkoutPreset: (Int, Int, Int) -> Unit,
  onToggleWorkout: () -> Unit,
  onResetWorkout: () -> Unit,
  onSetFocusMinutes: (Int) -> Unit,
  onToggleFocus: () -> Unit,
  onResetFocus: () -> Unit,
) {
  val palette = LocalPodPalette.current

  Column(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
    // Sub-mode switcher (48.dp touch height)
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .height(48.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(palette.lcdSurface)
          .padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      ProductivitySubMode.entries.forEach { mode ->
        val selected = mode == subMode
        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxSize()
              .clip(RoundedCornerShape(9.dp))
              .background(if (selected) palette.accentPrimary else Color.Transparent)
              .clickable { onSelectSubMode(mode) }
              .testTag("prod_tab_${mode.name.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = mode.label,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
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

    Spacer(modifier = Modifier.height(8.dp))

    when (subMode) {
      ProductivitySubMode.WORKOUT ->
        WorkoutIntervalPane(
          state = workout,
          onSelectField = onSelectWorkoutField,
          onAdjustField = onAdjustWorkoutField,
          onApplyPreset = onApplyWorkoutPreset,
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
    }
  }
}

@Composable
private fun WorkoutIntervalPane(
  state: WorkoutTimerUiState,
  onSelectField: (WorkoutEditField) -> Unit,
  onAdjustField: (Int) -> Unit,
  onApplyPreset: (Int, Int, Int) -> Unit,
  onToggle: () -> Unit,
  onReset: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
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
    // Quick presets row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      PresetChip("HIIT 45/15", state.workSeconds == 45 && state.restSeconds == 15) {
        onApplyPreset(45, 15, 6)
      }
      PresetChip("Tabata 20/10", state.workSeconds == 20 && state.restSeconds == 10) {
        onApplyPreset(20, 10, 8)
      }
      PresetChip("组间休息 90s", state.workSeconds == 60 && state.restSeconds == 90) {
        onApplyPreset(60, 90, 5)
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

          Text(
            text = "累计运动 ${formatMinSec(state.totalElapsedSeconds)}",
            style = TabularSmallStyle,
            color = palette.lcdTextSecondary,
          )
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
