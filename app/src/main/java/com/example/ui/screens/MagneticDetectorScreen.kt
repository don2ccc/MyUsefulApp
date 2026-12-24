package com.example.ui.screens

import android.hardware.SensorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.sensors.MagneticAlertLevel
import com.example.sensors.MagneticDetectorState
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularDisplayStyle
import com.example.ui.theme.TabularMediumStyle
import com.example.ui.theme.TabularSmallStyle
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MagneticDetectorScreen(
  state: MagneticDetectorState,
  onCalibrateBaseline: () -> Unit,
  onResetPeak: () -> Unit,
  onThresholdChange: (Float) -> Unit,
  onToggleAudio: () -> Unit,
  onToggleHaptic: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current

  if (!state.hasSensor) {
    Column(
      modifier = modifier.fillMaxSize().padding(20.dp),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        color = palette.lcdSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, palette.lcdDivider),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(22.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(56.dp)
                .clip(CircleShape)
                .background(palette.accentSecondary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = palette.accentSecondary,
              modifier = Modifier.size(28.dp),
            )
          }
          Text(
            text = stringResource(R.string.mag_no_sensor_title),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),
            color = palette.lcdTextPrimary,
            textAlign = TextAlign.Center,
          )
          Text(
            text = stringResource(R.string.mag_no_sensor_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.lcdTextSecondary,
            textAlign = TextAlign.Center,
          )
        }
      }
    }
    return
  }

  val statusColor by animateColorAsState(
    targetValue =
      when (state.alertLevel) {
        MagneticAlertLevel.NORMAL -> palette.accentPositive
        MagneticAlertLevel.ELEVATED -> palette.accentWarning
        MagneticAlertLevel.STRONG -> palette.accentSecondary
        MagneticAlertLevel.PEAK -> palette.accentDanger
      },
    animationSpec = tween(200),
    label = "magStatusColor",
  )

  val maxGaugeUt = (state.thresholdUt * 3.2f).coerceAtLeast(60f)
  val targetSweepFraction = (state.deltaUt / maxGaugeUt).coerceIn(0f, 1f)
  val animatedFraction by animateFloatAsState(
    targetValue = targetSweepFraction,
    animationSpec = tween(110),
    label = "magSweep",
  )

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // 1. Engineering Safety & Placement Tip
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Info,
          contentDescription = null,
          tint = palette.accentPrimary,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = stringResource(R.string.mag_safety_tip),
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
          color = palette.lcdTextSecondary,
        )
      }
    }

    if (state.sensorAccuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) {
      Surface(
        color = palette.accentWarning.copy(alpha = 0.14f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, palette.accentWarning.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = stringResource(R.string.mag_accuracy_hint),
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
          color = palette.accentWarning,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
      }
    }

    // 2. Hero Gauge + Delta Readout Card
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(18.dp),
      border = BorderStroke(1.dp, if (state.alertLevel == MagneticAlertLevel.PEAK) statusColor.copy(alpha = 0.55f) else palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Radar,
              contentDescription = null,
              tint = statusColor,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "相对突变 ΔµT",
              style = MaterialTheme.typography.labelMedium,
              color = palette.lcdTextSecondary,
            )
          }

          Surface(
            color = statusColor.copy(alpha = 0.16f),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.testTag("mag_alert_badge"),
          ) {
            Text(
              text = if (state.isCalibrating) stringResource(R.string.mag_calibrating) else state.alertLevel.label,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = statusColor,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }

        // Precision Arc Meter + Center Digital Readout
        Box(
          modifier = Modifier.fillMaxWidth().height(150.dp),
          contentAlignment = Alignment.Center,
        ) {
          val trackColor = palette.lcdDivider
          val thresholdAngleRatio = (state.thresholdUt / maxGaugeUt).coerceIn(0f, 1f)
          val accentWarning = palette.accentWarning

          Canvas(modifier = Modifier.size(210.dp, 136.dp)) {
            val strokePx = 12.dp.toPx()
            val arcDiameter = size.width - strokePx
            val topLeft = Offset(strokePx / 2f, strokePx / 2f + 4.dp.toPx())
            val arcSize = Size(arcDiameter, arcDiameter)
            val startAngle = 180f
            val totalSweep = 180f

            // Background arc
            drawArc(
              color = trackColor,
              startAngle = startAngle,
              sweepAngle = totalSweep,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // Active fill arc
            if (animatedFraction > 0.005f) {
              drawArc(
                color = statusColor,
                startAngle = startAngle,
                sweepAngle = totalSweep * animatedFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
              )
            }

            // Threshold tick mark along arc
            val thresholdDeg = startAngle + totalSweep * thresholdAngleRatio
            val rad = Math.toRadians(thresholdDeg.toDouble())
            val radius = arcDiameter / 2f
            val cx = topLeft.x + radius
            val cy = topLeft.y + radius
            val innerR = radius - strokePx * 0.85f
            val outerR = radius + strokePx * 0.85f
            drawLine(
              color = accentWarning,
              start = Offset(
                (cx + innerR * cos(rad)).toFloat(),
                (cy + innerR * sin(rad)).toFloat(),
              ),
              end = Offset(
                (cx + outerR * cos(rad)).toFloat(),
                (cy + outerR * sin(rad)).toFloat(),
              ),
              strokeWidth = 2.5.dp.toPx(),
              cap = StrokeCap.Round,
            )
          }

          Column(
            modifier = Modifier.padding(top = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = String.format(Locale.US, "%.1f", state.deltaUt),
              style = TabularDisplayStyle.copy(fontSize = 36.sp, fontWeight = FontWeight.Bold),
              color = palette.lcdTextPrimary,
              modifier = Modifier.testTag("mag_delta_readout"),
            )
            Text(
              text = "µT 异常偏移",
              style = MaterialTheme.typography.labelSmall,
              color = palette.lcdTextSecondary,
            )
          }
        }

        // 4 Telemetry Mini Cards
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TelemetryMiniStat(
            label = "总磁场",
            value = String.format(Locale.US, "%.1f µT", state.totalUt),
            modifier = Modifier.weight(1f),
          )
          TelemetryMiniStat(
            label = "基准",
            value = String.format(Locale.US, "%.1f µT", state.baselineUt),
            modifier = Modifier.weight(1f),
          )
          TelemetryMiniStat(
            label = "AC 抖动",
            value = String.format(Locale.US, "%.1f µT", state.acJitterUt),
            highlight = state.acJitterUt >= 1.8f,
            highlightColor = palette.accentWarning,
            modifier = Modifier.weight(1f),
          )
          TelemetryMiniStat(
            label = "峰值",
            value = String.format(Locale.US, "%.1f µT", state.peakDeltaUt),
            highlight = state.peakDeltaUt >= state.thresholdUt,
            highlightColor = palette.accentDanger,
            modifier = Modifier.weight(1f),
          )
        }

        if (state.acJitterUt >= 1.8f) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(palette.accentWarning.copy(alpha = 0.14f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.ElectricBolt,
              contentDescription = null,
              tint = palette.accentWarning,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "检测到高频交变扰动，附近可能存在通电线缆、变压器或工作中的电子元件",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
              color = palette.accentWarning,
            )
          }
        }
      }
    }

    // 3. Real-Time Oscilloscope Waveform + 3-Axis Readout
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(18.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "实时磁场波形 (ΔµT)",
            style = MaterialTheme.typography.labelMedium,
            color = palette.lcdTextSecondary,
          )
          Text(
            text = "虚线 = 报警阈值 ${state.thresholdUt.toInt()} µT",
            style = TabularSmallStyle.copy(fontSize = 10.5.sp),
            color = palette.accentWarning,
          )
        }

        val gridColor = palette.lcdDivider
        val thresholdColor = palette.accentWarning
        val samples = state.waveformDeltaUt
        val peakInWindow = (samples.maxOrNull() ?: 0f).coerceAtLeast(state.thresholdUt * 1.35f)

        Canvas(
          modifier =
            Modifier.fillMaxWidth()
              .height(104.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(palette.lcdBackground.copy(alpha = 0.7f))
              .padding(vertical = 6.dp),
        ) {
          // Horizontal reference grid lines
          for (i in 1..3) {
            val y = size.height * (i / 4f)
            drawLine(
              color = gridColor.copy(alpha = 0.55f),
              start = Offset(0f, y),
              end = Offset(size.width, y),
              strokeWidth = 1.dp.toPx(),
            )
          }

          // Threshold dashed line
          val threshRatio = (state.thresholdUt / peakInWindow).coerceIn(0f, 1f)
          val threshY = size.height * (1f - threshRatio)
          drawLine(
            color = thresholdColor.copy(alpha = 0.85f),
            start = Offset(0f, threshY),
            end = Offset(size.width, threshY),
            strokeWidth = 1.4.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
          )

          if (samples.size >= 2) {
            val linePath = Path()
            val fillPath = Path()
            val count = samples.size
            val dx = size.width / (count - 1).coerceAtLeast(1)

            samples.forEachIndexed { idx, value ->
              val x = idx * dx
              val norm = (value / peakInWindow).coerceIn(0f, 1f)
              val y = size.height * (1f - norm)
              if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
              } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
              }
              if (idx == count - 1) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
              }
            }

            drawPath(
              path = fillPath,
              brush =
                Brush.verticalGradient(
                  listOf(statusColor.copy(alpha = 0.30f), statusColor.copy(alpha = 0.02f))
                ),
            )
            drawPath(
              path = linePath,
              color = statusColor,
              style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
          }
        }

        // 3-Axis XYZ breakdown
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AxisChip(axis = "X", valueUt = state.bx, modifier = Modifier.weight(1f))
          AxisChip(axis = "Y", valueUt = state.by, modifier = Modifier.weight(1f))
          AxisChip(axis = "Z", valueUt = state.bz, modifier = Modifier.weight(1f))
        }
      }
    }

    // 4. Calibration, Threshold & Geiger Feedback Controls
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(18.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onCalibrateBaseline,
            colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary),
            modifier = Modifier.weight(1.3f).height(48.dp).testTag("mag_calibrate_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.CenterFocusStrong,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.mag_calibrate),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          OutlinedButton(
            onClick = onResetPeak,
            modifier = Modifier.weight(1f).height(48.dp).testTag("mag_reset_peak_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.mag_reset_peak),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "报警触发阈值",
              style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
              color = palette.lcdTextPrimary,
            )
            Text(
              text = "${state.thresholdUt.toInt()} µT",
              style = TabularMediumStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
              color = palette.accentPrimary,
            )
          }
          Slider(
            value = state.thresholdUt,
            onValueChange = onThresholdChange,
            valueRange = 10f..120f,
            colors =
              SliderDefaults.colors(
                thumbColor = palette.accentPrimary,
                activeTrackColor = palette.accentPrimary,
                inactiveTrackColor = palette.lcdDivider,
              ),
            modifier = Modifier.testTag("mag_threshold_slider"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FeedbackToggleChip(
            label = stringResource(R.string.mag_audio_cue),
            enabled = state.audioFeedbackEnabled,
            icon = if (state.audioFeedbackEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
            onClick = onToggleAudio,
            modifier = Modifier.weight(1f).testTag("mag_audio_toggle"),
          )
          FeedbackToggleChip(
            label = stringResource(R.string.mag_haptic_cue),
            enabled = state.hapticFeedbackEnabled,
            icon = Icons.Rounded.Vibration,
            onClick = onToggleHaptic,
            modifier = Modifier.weight(1f).testTag("mag_haptic_toggle"),
          )
        }
      }
    }
  }
}

@Composable
private fun TelemetryMiniStat(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
  highlight: Boolean = false,
  highlightColor: Color = Color.Unspecified,
) {
  val palette = LocalPodPalette.current
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(10.dp))
        .background(palette.lcdBackground.copy(alpha = 0.75f))
        .padding(horizontal = 6.dp, vertical = 7.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
      color = palette.lcdTextSecondary,
      maxLines = 1,
    )
    Text(
      text = value,
      style = TabularSmallStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
      color = if (highlight) highlightColor else palette.lcdTextPrimary,
      maxLines = 1,
    )
  }
}

@Composable
private fun AxisChip(
  axis: String,
  valueUt: Float,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(8.dp))
        .background(palette.lcdBackground.copy(alpha = 0.7f))
        .padding(horizontal = 8.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = axis,
      style = TabularSmallStyle.copy(fontWeight = FontWeight.Bold),
      color = palette.accentPrimary,
    )
    Text(
      text = String.format(Locale.US, "%+.1f", valueUt),
      style = TabularSmallStyle.copy(fontSize = 11.5.sp),
      color = palette.lcdTextPrimary,
    )
  }
}

@Composable
private fun FeedbackToggleChip(
  label: String,
  enabled: Boolean,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  Surface(
    color = if (enabled) palette.accentPrimary.copy(alpha = 0.14f) else palette.lcdBackground,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, if (enabled) palette.accentPrimary.copy(alpha = 0.45f) else palette.lcdDivider),
    modifier =
      modifier
        .height(48.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (enabled) palette.accentPrimary else palette.lcdTextSecondary,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = if (enabled) palette.accentPrimary else palette.lcdTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
