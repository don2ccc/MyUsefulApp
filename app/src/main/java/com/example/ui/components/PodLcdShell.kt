package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PodSettingsState
import com.example.sensors.OutdoorTelemetryState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.ShellFinish
import com.example.ui.theme.TabularSmallStyle
import com.example.viewmodel.PodMainUiState
import com.example.viewmodel.PodScreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun LcdBezelContainer(
  screenTitle: String,
  screenBadge: String,
  showBackButton: Boolean,
  onBackClick: () -> Unit,
  isMetronomeActive: Boolean,
  isTimerActive: Boolean,
  isGpsLocked: Boolean,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val palette = LocalPodPalette.current
  var clockText by remember { mutableStateOf(currentClockString()) }

  LaunchedEffect(Unit) {
    while (true) {
      clockText = currentClockString()
      delay(15_000L)
    }
  }

  // Outer recessed dark glass bezel
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(22.dp))
        .background(
          Brush.verticalGradient(listOf(palette.bezelOuter, palette.bezelInner))
        )
        .border(1.dp, palette.shellHighlight.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
        .padding(6.dp)
  ) {
    // Inner Backlit LCD Surface
    Column(
      modifier =
        Modifier.fillMaxSize()
          .clip(RoundedCornerShape(16.dp))
          .background(palette.lcdBackground)
          .drawBehind {
            // Subtle LCD glass diagonal reflection sheen
            drawLine(
              color = Color.White.copy(alpha = if (palette.isDarkLcd) 0.03f else 0.16f),
              start = Offset(0f, size.height * 0.18f),
              end = Offset(size.width * 0.45f, 0f),
              strokeWidth = 48.dp.toPx(),
            )
          }
    ) {
      // Classic iPod Top Status Bar
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .background(palette.lcdSurface)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (showBackButton) {
          IconButton(
            onClick = onBackClick,
            modifier = Modifier.size(28.dp).testTag("lcd_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "返回主菜单",
              tint = palette.accentPrimary,
              modifier = Modifier.size(18.dp),
            )
          }
          Spacer(modifier = Modifier.width(4.dp))
        } else {
          Box(
            modifier =
              Modifier.padding(start = 4.dp, end = 8.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(palette.accentPrimary)
          )
        }

        Text(
          text = screenTitle,
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
          color = palette.lcdTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )

        // Live hardware status indicators
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (isMetronomeActive) {
            StatusPill(text = "BPM", color = palette.accentPrimary)
          }
          if (isTimerActive) {
            StatusPill(text = "RUN", color = palette.accentSecondary)
          }
          if (isGpsLocked) {
            StatusPill(text = "GPS", color = palette.accentPositive)
          }
          Text(
            text = clockText,
            style = TabularSmallStyle,
            color = palette.lcdTextSecondary,
          )
          // Mini retro battery glyph
          Row(
            modifier =
              Modifier.border(1.dp, palette.lcdTextSecondary.copy(alpha = 0.6f), RoundedCornerShape(3.dp))
                .padding(2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.width(12.dp)
                  .height(6.dp)
                  .clip(RoundedCornerShape(1.dp))
                  .background(palette.accentPositive)
            )
          }
        }
      }

      HorizontalDivider(color = palette.lcdDivider, thickness = 1.dp)

      // Screen content area
      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        content()
      }
    }
  }
}

@Composable
private fun StatusPill(text: String, color: Color) {
  Box(
    modifier =
      Modifier.clip(RoundedCornerShape(4.dp))
        .background(color.copy(alpha = 0.18f))
        .padding(horizontal = 5.dp, vertical = 1.dp)
  ) {
    Text(
      text = text,
      fontFamily = JetBrainsMonoFamily,
      fontSize = 9.5.sp,
      fontWeight = FontWeight.SemiBold,
      color = color,
    )
  }
}

@Composable
fun PodMainMenuScreen(
  uiState: PodMainUiState,
  outdoorState: OutdoorTelemetryState,
  settings: PodSettingsState,
  onSelectIndex: (Int) -> Unit,
  onOpenScreen: (PodScreen) -> Unit,
) {
  val palette = LocalPodPalette.current

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Welcome Banner Card
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "POCKETPOD · 智能实用工具",
            style = MaterialTheme.typography.labelSmall,
            color = palette.accentPrimary,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "欢迎使用 PocketPod",
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
            color = palette.lcdTextPrimary,
          )
        }
        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(8.dp))
              .background(palette.accentPrimary.copy(alpha = 0.16f))
              .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          Text(
            text = "v2.6 PRO",
            style = TabularSmallStyle.copy(fontWeight = FontWeight.Bold),
            color = palette.accentPrimary,
          )
        }
      }
    }

    // 2x2 Bento Cards Grid
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      // 01: Music
      BentoMenuCard(
        title = "音乐助手",
        subtitle = "调音器 & 节拍器",
        code = "01 · MUSIC",
        icon = Icons.Rounded.MusicNote,
        accentColor = palette.accentPrimary,
        badgeText = if (uiState.metronome.isPlaying) "BPM ${uiState.metronome.bpm} ▶" else "A4=${settings.a4ReferenceHz}Hz",
        onClick = { onOpenScreen(PodScreen.MUSIC_STUDIO) },
        modifier = Modifier.weight(1f),
      )

      // 02: Outdoor
      BentoMenuCard(
        title = "户外助手",
        subtitle = "GNSS · 海拔 · 航点",
        code = "02 · FIELD",
        icon = Icons.Rounded.Explore,
        accentColor = palette.accentPositive,
        badgeText = if (outdoorState.hasLocationFix) "定位已锁定" else "GNSS 待机",
        onClick = { onOpenScreen(PodScreen.OUTDOOR_LAB) },
        modifier = Modifier.weight(1f),
      )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      // 03: Workout
      BentoMenuCard(
        title = "锻炼助手",
        subtitle = "间歇 · 律动 · 专注",
        code = "03 · WORKOUT",
        icon = Icons.Rounded.FitnessCenter,
        accentColor = palette.accentSecondary,
        badgeText = if (uiState.workout.isRunning || uiState.health.isRunning) "训练进行中 ▶" else "2分钟律动",
        onClick = { onOpenScreen(PodScreen.PRODUCTIVITY) },
        modifier = Modifier.weight(1f),
      )

      // 04: AR Measure
      BentoMenuCard(
        title = "AR 测距仪",
        subtitle = "平面测距 · 垂直层高",
        code = "04 · MEASURE",
        icon = Icons.Rounded.Straighten,
        accentColor = Color(0xFF0284C7),
        badgeText = "ARCore 3D",
        onClick = { onOpenScreen(PodScreen.AR_MEASURE) },
        modifier = Modifier.weight(1f),
      )
    }

    // 05: Settings full-width bar
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(16.dp),
      modifier =
        Modifier.fillMaxWidth()
          .testTag("menu_settings_card")
          .clickable { onOpenScreen(PodScreen.SETTINGS) },
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(36.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(palette.lcdTextPrimary.copy(alpha = 0.10f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = null,
            tint = palette.lcdTextPrimary,
            modifier = Modifier.size(18.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "机身设置",
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
            color = palette.lcdTextPrimary,
          )
          Text(
            text = "外壳材质 · 按键音效 · 震动 · 基准音高",
            style = MaterialTheme.typography.labelSmall,
            color = palette.lcdTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(6.dp))
              .background(palette.accentPrimary.copy(alpha = 0.12f))
              .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          Text(
            text = settings.shellFinish.label,
            style = TabularSmallStyle.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
            color = palette.accentPrimary,
          )
        }
      }
    }
  }
}

@Composable
private fun BentoMenuCard(
  title: String,
  subtitle: String,
  code: String,
  icon: ImageVector,
  accentColor: Color,
  badgeText: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  Surface(
    color = palette.lcdSurface,
    shape = RoundedCornerShape(16.dp),
    modifier = modifier.height(130.dp).clickable(onClick = onClick),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(34.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(accentColor.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(18.dp),
          )
        }
        Text(
          text = code,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
          color = palette.lcdTextSecondary,
        )
      }

      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
          color = palette.lcdTextPrimary,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = palette.lcdTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Box(
        modifier =
          Modifier.clip(RoundedCornerShape(6.dp))
            .background(accentColor.copy(alpha = 0.12f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
      ) {
        Text(
          text = badgeText,
          style = TabularSmallStyle.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
          color = accentColor,
        )
      }
    }
  }
}

@Composable
fun PodSettingsScreen(
  selectedIndex: Int,
  settings: PodSettingsState,
  onSelectIndex: (Int) -> Unit,
  onSetShellFinish: (ShellFinish) -> Unit,
  onToggleClickSound: () -> Unit,
  onToggleHaptics: () -> Unit,
  onAdjustA4: (Int) -> Unit,
) {
  val palette = LocalPodPalette.current
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = "DEVICE CONFIGURATION · 点击或长按切换",
      style = MaterialTheme.typography.labelSmall,
      color = palette.lcdTextSecondary,
    )

    // 0: Shell Finish
    SettingRowCard(
      selected = selectedIndex == 0,
      title = "机身材质外壳",
      value = settings.shellFinish.subtitle,
      icon = Icons.Rounded.Tune,
      onClick = {
        onSelectIndex(0)
        val all = ShellFinish.entries
        val next = all[(all.indexOf(settings.shellFinish) + 1) % all.size]
        onSetShellFinish(next)
      },
    )

    // 1: Wheel Click Audio
    SettingRowCard(
      selected = selectedIndex == 1,
      title = "提示与按键音效",
      value = if (settings.wheelClickSound) "已开启" else "已静音",
      icon = Icons.Rounded.GraphicEq,
      onClick = {
        onSelectIndex(1)
        onToggleClickSound()
      },
    )

    // 2: Haptics
    SettingRowCard(
      selected = selectedIndex == 2,
      title = "触觉震动反馈",
      value = if (settings.hapticsEnabled) "已开启" else "已关闭",
      icon = Icons.Rounded.Timer,
      onClick = {
        onSelectIndex(2)
        onToggleHaptics()
      },
    )

    // 3: A4 Reference Pitch
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(
            if (selectedIndex == 3) palette.accentPrimary.copy(alpha = 0.16f)
            else palette.lcdSurface
          )
          .border(
            1.dp,
            if (selectedIndex == 3) palette.accentPrimary else palette.lcdDivider,
            RoundedCornerShape(12.dp),
          )
          .clickable { onSelectIndex(3) }
          .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "调音基准音高 A4",
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
          color = palette.lcdTextPrimary,
        )
        Text(
          text = "标准 440 Hz (432–446 Hz)",
          style = MaterialTheme.typography.labelSmall,
          color = palette.lcdTextSecondary,
        )
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        IconButton(
          onClick = { onAdjustA4(-1) },
          modifier = Modifier.testTag("a4_minus_button"),
        ) {
          Text("−", style = MaterialTheme.typography.titleMedium, color = palette.accentPrimary)
        }
        Text(
          text = "${settings.a4ReferenceHz} Hz",
          style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
          color = palette.lcdTextPrimary,
        )
        IconButton(
          onClick = { onAdjustA4(1) },
          modifier = Modifier.testTag("a4_plus_button"),
        ) {
          Text("+", style = MaterialTheme.typography.titleMedium, color = palette.accentPrimary)
        }
      }
    }
  }
}

@Composable
private fun SettingRowCard(
  selected: Boolean,
  title: String,
  value: String,
  icon: ImageVector,
  onClick: () -> Unit,
) {
  val palette = LocalPodPalette.current
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(if (selected) palette.accentPrimary.copy(alpha = 0.16f) else palette.lcdSurface)
        .border(
          1.dp,
          if (selected) palette.accentPrimary else palette.lcdDivider,
          RoundedCornerShape(12.dp),
        )
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (selected) palette.accentPrimary else palette.lcdTextSecondary,
      modifier = Modifier.size(18.dp),
    )
    Spacer(modifier = Modifier.width(10.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
      color = palette.lcdTextPrimary,
      modifier = Modifier.weight(1f),
    )
    Text(
      text = value,
      style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
      color = palette.accentPrimary,
    )
  }
}

private fun currentClockString(): String {
  return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}
