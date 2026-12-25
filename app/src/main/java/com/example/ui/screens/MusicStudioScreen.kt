package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.audio.MusicTheory
import com.example.ui.components.RecessedInstrumentWell
import com.example.ui.components.TactileButton
import com.example.ui.components.TactileCard
import com.example.ui.components.TactileChip
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularDisplayStyle
import com.example.ui.theme.TabularSmallStyle
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin
import com.example.viewmodel.MetronomeUiState
import com.example.viewmodel.MusicSubMode
import com.example.viewmodel.TimeSignature
import com.example.viewmodel.TunerInstrument
import com.example.viewmodel.TunerUiState
import java.util.Locale
import kotlin.math.abs

@Composable
fun MusicStudioScreen(
  subMode: MusicSubMode,
  tunerState: TunerUiState,
  metronomeState: MetronomeUiState,
  a4RefHz: Int,
  onSelectSubMode: (MusicSubMode) -> Unit,
  onSelectInstrument: (TunerInstrument) -> Unit,
  onSelectString: (Int) -> Unit,
  onPluckSelected: () -> Unit,
  onMicPermissionChanged: (Boolean) -> Unit,
  onToggleMic: () -> Unit,
  onAdjustBpm: (Int) -> Unit,
  onSelectTimeSignature: (TimeSignature) -> Unit,
  onToggleMetronome: () -> Unit,
  onTapTempo: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val context = LocalContext.current

  LaunchedEffect(Unit) {
    val granted =
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    if (granted && !tunerState.hasMicPermission) {
      onMicPermissionChanged(true)
    }
  }

  Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 6.dp)) {
    // Recessed segmented switcher matching Stitch mockup (48dp touch height)
    RecessedInstrumentWell(
      cornerRadius = 999.dp,
      modifier = Modifier.fillMaxWidth().height(48.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxSize().padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        MusicSubMode.entries.forEach { mode ->
          val selected = mode == subMode
          Box(
            modifier =
              Modifier.weight(1f)
                .fillMaxSize()
                .clip(RoundedCornerShape(999.dp))
                .background(if (selected) palette.lipNeutral else Color.Transparent)
                .padding(bottom = if (selected) 2.dp else 0.dp)
                .clickable { onSelectSubMode(mode) }
                .testTag("music_tab_${mode.name.lowercase()}"),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .clip(RoundedCornerShape(999.dp))
                  .background(if (selected) palette.lcdSurface else Color.Transparent),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = mode.label,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontSize = 13.sp,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) palette.lcdTextPrimary else palette.lcdTextSecondary,
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    when (subMode) {
      MusicSubMode.TUNER ->
        TunerPane(
          state = tunerState,
          a4RefHz = a4RefHz,
          onSelectInstrument = onSelectInstrument,
          onSelectString = onSelectString,
          onPluckSelected = onPluckSelected,
          onMicPermissionChanged = onMicPermissionChanged,
          onToggleMic = onToggleMic,
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )
      MusicSubMode.METRONOME ->
        MetronomePane(
          state = metronomeState,
          onAdjustBpm = onAdjustBpm,
          onSelectTimeSignature = onSelectTimeSignature,
          onToggleMetronome = onToggleMetronome,
          onTapTempo = onTapTempo,
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )
    }
  }
}

@Composable
private fun TunerPane(
  state: TunerUiState,
  a4RefHz: Int,
  onSelectInstrument: (TunerInstrument) -> Unit,
  onSelectString: (Int) -> Unit,
  onPluckSelected: () -> Unit,
  onMicPermissionChanged: (Boolean) -> Unit,
  onToggleMic: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  val micLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      onMicPermissionChanged(granted)
    }

  val activeCents = state.targetStringCents ?: state.reading.centsOffset
  val isConfident = state.reading.isConfident
  val isInTune = isConfident && abs(activeCents) <= 5f
  val animatedCents by
    animateFloatAsState(
      targetValue = if (isConfident) activeCents else 0f,
      animationSpec = spring(dampingRatio = 0.7f, stiffness = 260f),
      label = "centsNeedle",
    )
  val statusColor by
    animateColorAsState(
      targetValue =
        when {
          !isConfident -> palette.lcdTextSecondary
          isInTune -> palette.accentPositive
          abs(activeCents) <= 15f -> palette.accentWarning
          else -> palette.accentDanger
        },
      label = "tunerColor",
    )

  Column(
    modifier = modifier.verticalScroll(rememberScrollState()).padding(bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Tactile instrument preset chips (dark active pill)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      TunerInstrument.entries.forEach { inst ->
        val selected = inst == state.instrument
        TactileChip(
          label = inst.label,
          selected = selected,
          onClick = { onSelectInstrument(inst) },
          modifier = Modifier.weight(1f).testTag("tuner_inst_${inst.name.lowercase()}"),
        )
      }
    }

    // Main Pitch & Arch Cents Gauge Tactile Card
    TactileCard(modifier = Modifier.fillMaxWidth()) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Acid-Mint Tuned Status Pill + Mic Toggle
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(999.dp))
                .background(
                  when {
                    isInTune -> palette.secondaryContainer
                    isConfident -> palette.tertiaryContainer
                    else -> palette.surfaceRecessed
                  }
                )
                .padding(horizontal = 11.dp, vertical = 5.dp),
          ) {
            Text(
              text =
                when {
                  !isConfident -> "准备收音 · A4=${a4RefHz}Hz"
                  isInTune -> "音准已校准 · 0¢"
                  activeCents < 0 -> String.format(Locale.US, "偏低 %.0f¢ · 请拧紧", activeCents)
                  else -> String.format(Locale.US, "偏高 +%.0f¢ · 请微松", activeCents)
                },
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color =
                when {
                  isInTune -> palette.accentSecondary
                  isConfident -> palette.accentWarning
                  else -> palette.lcdTextSecondary
                },
            )
          }

          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(48.dp)
                .clickable {
                  if (state.hasMicPermission) onToggleMic()
                  else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
                .testTag("tuner_mic_button"),
          ) {
            Box(
              modifier =
                Modifier.size(38.dp)
                  .clip(CircleShape)
                  .background(if (state.isMicListening) palette.limeLip else palette.lipNeutral)
                  .padding(bottom = 2.5.dp),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.matchParentSize()
                    .clip(CircleShape)
                    .background(if (state.isMicListening) palette.limeAccent else palette.lcdSurfaceElevated),
              ) {
                Icon(
                  imageVector = if (state.isMicListening) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                  contentDescription = "麦克风监听开关",
                  tint = if (state.isMicListening) palette.limeOnColor else palette.lcdTextSecondary,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        // Semicircular Stitch Arch Gauge
        Box(
          modifier = Modifier.fillMaxWidth().height(126.dp),
          contentAlignment = Alignment.BottomCenter,
        ) {
          Canvas(modifier = Modifier.fillMaxWidth().height(118.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h - 8.dp.toPx()
            val radius = (minOf(w / 2f - 28.dp.toPx(), h - 18.dp.toPx())).coerceAtLeast(40f)

            // Recessed gray arch track
            drawArc(
              color = palette.surfaceRecessed,
              startAngle = 180f,
              sweepAngle = 180f,
              useCenter = false,
              topLeft = Offset(cx - radius, cy - radius),
              size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
              style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
            )

            // Center sweet-spot highlight arc (-5¢..+5¢)
            drawArc(
              color = palette.accentSecondary,
              startAngle = 264f,
              sweepAngle = 12f,
              useCenter = false,
              topLeft = Offset(cx - radius, cy - radius),
              size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
              style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
            )

            // Needle line driven by cents (-50..+50 maps to 180..360 deg)
            val norm = (animatedCents.coerceIn(-50f, 50f) + 50f) / 100f
            val angleDeg = 180f + (norm * 180f)
            val rad = Math.toRadians(angleDeg.toDouble())
            val tipX = cx + (cos(rad) * (radius - 2.dp.toPx())).toFloat()
            val tipY = cy + (sin(rad) * (radius - 2.dp.toPx())).toFloat()
            drawLine(
              color = if (isConfident) statusColor else palette.inverseSurface,
              start = Offset(cx, cy),
              end = Offset(tipX, tipY),
              strokeWidth = 3.dp.toPx(),
              cap = StrokeCap.Round,
            )
            drawCircle(
              color = palette.inverseSurface,
              radius = 6.dp.toPx(),
              center = Offset(cx, cy),
            )
            drawCircle(
              color = if (isInTune) palette.accentSecondary else palette.accentPrimary,
              radius = 2.5.dp.toPx(),
              center = Offset(cx, cy),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("-50", style = TabularSmallStyle, color = palette.lcdTextSecondary)
            Text("+50", style = TabularSmallStyle, color = palette.lcdTextSecondary)
          }
        }

        // Bold Centered Note & Frequency Readout
        val displayNote =
          if (isConfident) {
            "${state.reading.noteName}${state.reading.octave ?: ""}"
          } else {
            state.selectedString?.let { "${it.noteName}${it.octave}" } ?: "--"
          }
        val freqLabel =
          if (isConfident && state.reading.frequencyHz != null) {
            String.format(Locale.US, "%.1f Hz", state.reading.frequencyHz)
          } else {
            state.selectedString?.let {
              String.format(Locale.US, "%.1f Hz", it.frequency(a4RefHz))
            } ?: "A4=${a4RefHz}Hz"
          }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = displayNote,
            style = TabularDisplayStyle.copy(fontSize = 36.sp, fontWeight = FontWeight.ExtraBold),
            color = if (isConfident) statusColor else palette.lcdTextPrimary,
          )
          Text(
            text = freqLabel,
            style = TabularSmallStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = palette.lcdTextSecondary,
          )
        }

        // 3 Tactile Calibration Pills
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          val flatActive = isConfident && activeCents < -5f
          val sharpActive = isConfident && activeCents > 5f
          CalibrationMiniPill(label = "偏低", active = flatActive, activeColor = palette.accentWarning)
          CalibrationMiniPill(label = "准确 0¢", active = isInTune || !isConfident, activeColor = palette.inverseSurface)
          CalibrationMiniPill(label = "偏高", active = sharpActive, activeColor = palette.accentWarning)
        }
      }
    }

    // Tactile String Keycaps (Electric Cobalt when selected, physical bottom lip)
    if (state.activeStrings.isNotEmpty()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "手动选弦",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = palette.lcdTextPrimary,
        )
        Text(
          text = "点击试听基准音",
          style = MaterialTheme.typography.labelSmall,
          color = palette.lcdTextSecondary,
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        state.activeStrings.forEachIndexed { idx, str ->
          val selected = idx == state.selectedStringIndex
          Box(
            modifier =
              Modifier.weight(1f)
                .height(66.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) palette.primaryLip else palette.lipNeutral)
                .padding(bottom = 3.5.dp)
                .clickable { onSelectString(idx) }
                .testTag("tuner_string_$idx"),
          ) {
            Column(
              modifier =
                Modifier.fillMaxSize()
                  .clip(RoundedCornerShape(14.dp))
                  .background(if (selected) palette.accentPrimary else palette.lcdSurface)
                  .border(
                    1.dp,
                    if (selected) palette.accentPrimary else palette.lcdDivider,
                    RoundedCornerShape(14.dp),
                  ),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Text(
                text = "${str.number}弦",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (selected) Color.White.copy(alpha = 0.8f) else palette.lcdTextSecondary,
              )
              Text(
                text = "${str.noteName}${str.octave}",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = if (selected) Color.White else palette.lcdTextPrimary,
              )
            }
          }
        }
      }
    } else {
      TactileButton(
        label = "播放 A4 ($a4RefHz Hz) 标准参考音",
        icon = Icons.Rounded.VolumeUp,
        onClick = onPluckSelected,
        modifier = Modifier.fillMaxWidth().testTag("tuner_play_a4"),
      )
    }
  }
}

@Composable
private fun CalibrationMiniPill(
  label: String,
  active: Boolean,
  activeColor: Color,
) {
  val palette = LocalPodPalette.current
  Box(
    modifier =
      Modifier.clip(RoundedCornerShape(999.dp))
        .background(if (active) activeColor else palette.surfaceRecessed)
        .padding(horizontal = 12.dp, vertical = 5.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      color = if (active) Color.White else palette.lcdTextSecondary,
    )
  }
}

@Composable
private fun MetronomePane(
  state: MetronomeUiState,
  onAdjustBpm: (Int) -> Unit,
  onSelectTimeSignature: (TimeSignature) -> Unit,
  onToggleMetronome: () -> Unit,
  onTapTempo: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  val tempoName =
    when (state.bpm) {
      in 40..59 -> "Largo · 广板"
      in 60..75 -> "Adagio · 柔板"
      in 76..107 -> "Andante · 行板"
      in 108..119 -> "Moderato · 中板"
      in 120..155 -> "Allegro · 快板"
      else -> "Presto · 急板"
    }

  Column(
    modifier = modifier.verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // BPM + Visual Beat Pips Card
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = tempoName,
            style = MaterialTheme.typography.labelMedium,
            color = palette.accentSecondary,
          )
          Text(
            text = "旋转轮盘调速",
            style = MaterialTheme.typography.labelSmall,
            color = palette.lcdTextSecondary,
          )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          // -5 BPM
          Box(
            modifier =
              Modifier.size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.lcdSurfaceElevated)
                .border(1.dp, palette.lcdDivider, RoundedCornerShape(12.dp))
                .clickable { onAdjustBpm(-5) }
                .testTag("metro_minus_5"),
            contentAlignment = Alignment.Center,
          ) {
            Text("−5", style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold), color = palette.lcdTextPrimary)
          }

          Row(verticalAlignment = Alignment.Bottom) {
            Text(
              text = "${state.bpm}",
              style = TabularDisplayStyle.copy(fontSize = 44.sp),
              color = palette.lcdTextPrimary,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "BPM",
              style = MaterialTheme.typography.labelMedium,
              color = palette.accentPrimary,
              modifier = Modifier.padding(bottom = 8.dp),
            )
          }

          // +5 BPM
          Box(
            modifier =
              Modifier.size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.lcdSurfaceElevated)
                .border(1.dp, palette.lcdDivider, RoundedCornerShape(12.dp))
                .clickable { onAdjustBpm(5) }
                .testTag("metro_plus_5"),
            contentAlignment = Alignment.Center,
          ) {
            Text("+5", style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold), color = palette.lcdTextPrimary)
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Beat LED Pips
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          for (b in 0 until state.timeSignature.beats) {
            val isActive = state.isPlaying && state.currentBeat == b
            val isAccent = b == 0
            val pipColor =
              when {
                isActive && isAccent -> palette.accentPrimary
                isActive -> palette.accentSecondary
                else -> palette.lcdDivider
              }
            Box(
              modifier =
                Modifier.size(if (isAccent) 16.dp else 13.dp)
                  .clip(CircleShape)
                  .background(pipColor)
            )
          }
        }
      }
    }

    // Time Signature row (48.dp height)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      TimeSignature.entries.forEach { sig ->
        val selected = sig == state.timeSignature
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
              .clickable { onSelectTimeSignature(sig) }
              .testTag("metro_sig_${sig.name}"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = sig.label,
            style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
            color = if (selected) palette.accentPrimary else palette.lcdTextPrimary,
          )
        }
      }
    }

    // Action row: Start/Pause + Tap Tempo
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Button(
        onClick = onToggleMetronome,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = if (state.isPlaying) palette.accentDanger else palette.accentPrimary,
            contentColor = if (palette.isDarkLcd) palette.lcdBackground else palette.lcdSurfaceElevated,
          ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(1.4f).height(48.dp).testTag("metro_play_toggle"),
      ) {
        Icon(
          imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (state.isPlaying) "停止节拍" else "开始打拍",
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
        )
      }

      Button(
        onClick = onTapTempo,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = palette.lcdSurfaceElevated,
            contentColor = palette.lcdTextPrimary,
          ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(1f).height(48.dp).testTag("metro_tap_tempo"),
      ) {
        Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("测速 TAP", style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp))
      }
    }
  }
}
