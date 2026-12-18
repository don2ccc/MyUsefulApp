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
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularDisplayStyle
import com.example.ui.theme.TabularSmallStyle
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

  Column(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
    // Sub-mode switcher (48.dp min height target)
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .height(48.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(palette.lcdSurface)
          .padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      MusicSubMode.entries.forEach { mode ->
        val selected = mode == subMode
        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxSize()
              .clip(RoundedCornerShape(9.dp))
              .background(if (selected) palette.accentPrimary else Color.Transparent)
              .clickable { onSelectSubMode(mode) }
              .testTag("music_tab_${mode.name.lowercase()}"),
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
    modifier = modifier.verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Instrument preset chips (48.dp touch height)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      TunerInstrument.entries.forEach { inst ->
        val selected = inst == state.instrument
        Box(
          modifier =
            Modifier.weight(1f)
              .height(48.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(if (selected) palette.lcdSurfaceElevated else palette.lcdSurface)
              .border(
                1.dp,
                if (selected) palette.accentPrimary else palette.lcdDivider,
                RoundedCornerShape(10.dp),
              )
              .clickable { onSelectInstrument(inst) }
              .testTag("tuner_inst_${inst.name.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = inst.label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
            color = if (selected) palette.accentPrimary else palette.lcdTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    // Main pitch & cents meter card
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.Bottom) {
            val displayNote =
              if (isConfident) {
                "${state.reading.noteName}${state.reading.octave ?: ""}"
              } else {
                state.selectedString?.let { "${it.noteName}${it.octave}" } ?: "--"
              }
            Text(
              text = displayNote,
              style = TabularDisplayStyle.copy(fontSize = 34.sp),
              color = if (isConfident) statusColor else palette.lcdTextPrimary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            val freqLabel =
              if (isConfident && state.reading.frequencyHz != null) {
                String.format(Locale.US, "%.1f Hz", state.reading.frequencyHz)
              } else {
                state.selectedString?.let {
                  String.format(Locale.US, "目标 %.1f Hz", it.frequency(a4RefHz))
                } ?: "A4=${a4RefHz}Hz"
              }
            Text(
              text = freqLabel,
              style = TabularSmallStyle,
              color = palette.lcdTextSecondary,
              modifier = Modifier.padding(bottom = 6.dp),
            )
          }

          // Mic / Listen pill (48.dp touch height)
          Box(
            modifier =
              Modifier.height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                  if (state.isMicListening) palette.accentSecondary.copy(alpha = 0.2f)
                  else palette.lcdSurfaceElevated
                )
                .border(
                  1.dp,
                  if (state.isMicListening) palette.accentSecondary else palette.lcdDivider,
                  RoundedCornerShape(10.dp),
                )
                .clickable {
                  if (state.hasMicPermission) {
                    onToggleMic()
                  } else {
                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                  }
                }
                .padding(horizontal = 12.dp)
                .testTag("tuner_mic_button"),
            contentAlignment = Alignment.Center,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = if (state.isMicListening) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                contentDescription = "麦克风监听开关",
                tint = if (state.isMicListening) palette.accentSecondary else palette.lcdTextSecondary,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text =
                  when {
                    state.isMicListening -> "收音中"
                    state.hasMicPermission -> "开启收音"
                    else -> "授权麦克风"
                  },
                style = MaterialTheme.typography.labelMedium,
                color = if (state.isMicListening) palette.accentSecondary else palette.lcdTextPrimary,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Precision Linear Strobe / Cents Gauge
        Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
          val w = size.width
          val h = size.height
          val cy = h / 2f
          val pad = 12.dp.toPx()
          val trackW = w - pad * 2f

          // Center sweet-spot highlight (-5¢ to +5¢)
          val sweetW = trackW * 0.1f
          drawLine(
            color = palette.accentPositive.copy(alpha = 0.28f),
            start = Offset(w / 2f - sweetW / 2f, cy),
            end = Offset(w / 2f + sweetW / 2f, cy),
            strokeWidth = 10.dp.toPx(),
            cap = StrokeCap.Round,
          )

          // Tick marks (-50 to +50 every 10 cents)
          for (c in -50..50 step 10) {
            val x = pad + trackW * ((c + 50f) / 100f)
            val tickH = if (c == 0) 14.dp.toPx() else if (c % 20 == 0) 9.dp.toPx() else 5.dp.toPx()
            drawLine(
              color = if (c == 0) palette.accentPositive else palette.lcdDivider,
              start = Offset(x, cy - tickH),
              end = Offset(x, cy + tickH),
              strokeWidth = if (c == 0) 2.5.dp.toPx() else 1.5.dp.toPx(),
              cap = StrokeCap.Round,
            )
          }

          // Needle indicator
          val norm = ((animatedCents.coerceIn(-50f, 50f) + 50f) / 100f)
          val needleX = pad + trackW * norm
          drawCircle(
            color = statusColor,
            radius = 7.dp.toPx(),
            center = Offset(needleX, cy),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("偏低 -50¢", style = TabularSmallStyle, color = palette.lcdTextSecondary)
          Text(
            text =
              when {
                !isConfident -> "拨弦或点击下方琴弦听参考音"
                isInTune -> "音准完美 · IN TUNE"
                activeCents < 0 -> String.format(Locale.US, "偏低 %.0f¢ · 请拧紧", activeCents)
                else -> String.format(Locale.US, "偏高 +%.0f¢ · 请微松", activeCents)
              },
            style = MaterialTheme.typography.labelMedium,
            color = statusColor,
          )
          Text("+50¢ 偏高", style = TabularSmallStyle, color = palette.lcdTextSecondary)
        }
      }
    }

    // String Pegs (Standard Guitar 6 strings or Ukulele 4 strings)
    if (state.activeStrings.isNotEmpty()) {
      Text(
        text = "参考琴弦 (点击或按轮盘中键发声 · 旋转轮盘切换)",
        style = MaterialTheme.typography.labelSmall,
        color = palette.lcdTextSecondary,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        state.activeStrings.forEachIndexed { idx, str ->
          val selected = idx == state.selectedStringIndex
          Column(
            modifier =
              Modifier.weight(1f)
                .height(54.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                  if (selected) palette.accentPrimary.copy(alpha = 0.2f)
                  else palette.lcdSurface
                )
                .border(
                  1.dp,
                  if (selected) palette.accentPrimary else palette.lcdDivider,
                  RoundedCornerShape(10.dp),
                )
                .clickable { onSelectString(idx) }
                .testTag("tuner_string_$idx"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Text(
              text = "${str.noteName}${str.octave}",
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 14.sp,
              color = if (selected) palette.accentPrimary else palette.lcdTextPrimary,
            )
            Text(
              text = "${str.number}弦",
              style = MaterialTheme.typography.labelSmall,
              color = palette.lcdTextSecondary,
            )
          }
        }
      }
    } else {
      // Chromatic mode: Reference A4 tone trigger
      Button(
        onClick = onPluckSelected,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = palette.lcdSurfaceElevated,
            contentColor = palette.accentPrimary,
          ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("tuner_play_a4"),
      ) {
        Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("播放 A4 (${a4RefHz} Hz) 标准参考音", style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp))
      }
    }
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
