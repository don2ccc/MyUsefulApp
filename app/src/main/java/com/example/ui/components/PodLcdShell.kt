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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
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
import com.example.viewmodel.WorkoutPhase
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
        .padding(8.dp)
  ) {
    // Inner Backlit LCD Surface
    Column(
      modifier =
        Modifier.fillMaxSize()
          .clip(RoundedCornerShape(15.dp))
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
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (showBackButton) {
          IconButton(
            onClick = onBackClick,
            modifier = Modifier.testTag("lcd_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "返回菜单",
              tint = palette.accentPrimary,
              modifier = Modifier.size(18.dp),
            )
          }
        } else {
          Box(
            modifier =
              Modifier.padding(start = 4.dp, end = 8.dp)
                .size(7.dp)
                .clip(CircleShape)
                .background(palette.accentPrimary)
          )
        }

        Text(
          text = screenTitle,
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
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
      fontSize = 9.sp,
      fontWeight = FontWeight.SemiBold,
      color = color,
    )
  }
}

private data class MainMenuEntry(
  val title: String,
  val subtitle: String,
  val code: String,
  val icon: ImageVector,
  val target: PodScreen,
)

@Composable
fun PodMainMenuScreen(
  uiState: PodMainUiState,
  outdoorState: OutdoorTelemetryState,
  settings: PodSettingsState,
  onSelectIndex: (Int) -> Unit,
  onOpenScreen: (PodScreen) -> Unit,
) {
  val palette = LocalPodPalette.current
  val entries = remember {
    listOf(
      MainMenuEntry("音乐助手", "吉他 / 尤克里里调音与节拍器", "01 · MUSIC", Icons.Rounded.MusicNote, PodScreen.MUSIC_STUDIO),
      MainMenuEntry("户外助手", "经纬度 · 海拔气压 · 指南针", "02 · FIELD", Icons.Rounded.Explore, PodScreen.OUTDOOR_LAB),
      MainMenuEntry("锻炼助手", "间歇倒计时 · 健康律动 · 专注倒计时", "03 · WORKOUT", Icons.Rounded.FitnessCenter, PodScreen.PRODUCTIVITY),
      MainMenuEntry("机身设置", "外观材质 · 滚轮音效 · 基准音", "04 · SETUP", Icons.Rounded.Settings, PodScreen.SETTINGS),
    )
  }
  val highlighted = entries.getOrElse(uiState.mainMenuIndex) { entries.first() }

  // Classic iPod Classic Split-View Menu!
  Row(modifier = Modifier.fillMaxSize()) {
    // Left Column: Scrollable Menu List
    Column(
      modifier =
        Modifier.weight(0.54f)
          .fillMaxHeight()
          .padding(vertical = 8.dp, horizontal = 8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      entries.forEachIndexed { idx, entry ->
        val isSelected = idx == uiState.mainMenuIndex
        val bgColor by
          animateColorAsState(
            targetValue = if (isSelected) palette.accentPrimary else Color.Transparent,
            animationSpec = tween(160),
            label = "menuBg",
          )
        val fgColor =
          if (isSelected) {
            if (palette.isDarkLcd) palette.lcdBackground else palette.lcdSurfaceElevated
          } else {
            palette.lcdTextPrimary
          }

        Row(
          modifier =
            Modifier.fillMaxWidth()
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .background(bgColor)
              .clickable {
                if (isSelected) onOpenScreen(entry.target) else {
                  onSelectIndex(idx)
                  onOpenScreen(entry.target)
                }
              }
              .padding(horizontal = 10.dp)
              .testTag("main_menu_item_$idx"),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = entry.icon,
            contentDescription = null,
            tint = if (isSelected) fgColor else palette.accentPrimary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = entry.title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          if (isSelected) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = null,
              tint = fgColor,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }

    // Vertical subtle divider
    Box(
      modifier =
        Modifier.width(1.dp)
          .fillMaxHeight()
          .padding(vertical = 10.dp)
          .background(palette.lcdDivider)
    )

    // Right Column: Live Editorial Preview Pane
    Column(
      modifier =
        Modifier.weight(0.46f)
          .fillMaxHeight()
          .background(palette.lcdSurface.copy(alpha = 0.45f))
          .padding(12.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = highlighted.code,
          style = MaterialTheme.typography.labelSmall,
          color = palette.accentPrimary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
          modifier =
            Modifier.size(40.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(palette.accentPrimary.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = highlighted.icon,
            contentDescription = null,
            tint = palette.accentPrimary,
            modifier = Modifier.size(22.dp),
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = highlighted.title,
          style = MaterialTheme.typography.headlineMedium.copy(fontSize = 19.sp),
          color = palette.lcdTextPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = highlighted.subtitle,
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
          color = palette.lcdTextSecondary,
        )
      }

      // Live summary snippet for the selected tool
      Surface(
        color = palette.lcdSurfaceElevated.copy(alpha = 0.85f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().clickable { onOpenScreen(highlighted.target) },
      ) {
        Column(modifier = Modifier.padding(9.dp)) {
          when (highlighted.target) {
            PodScreen.MUSIC_STUDIO -> {
              Text(
                text = "A4=${settings.a4ReferenceHz}Hz · ${uiState.metronome.bpm} BPM",
                style = TabularSmallStyle,
                color = palette.lcdTextPrimary,
              )
              Text(
                text = if (uiState.metronome.isPlaying) "节拍器运行中" else "点击或按中键进入",
                style = MaterialTheme.typography.labelSmall,
                color = palette.accentSecondary,
              )
            }
            PodScreen.OUTDOOR_LAB -> {
              val altText =
                outdoorState.gpsAltitudeMeters?.let { String.format(Locale.US, "%.0fm", it) }
                  ?: outdoorState.baroAltitudeMeters?.let { String.format(Locale.US, "%.0fm", it) }
                  ?: "-- m"
              Text(
                text = "ALT $altText · SAT ${outdoorState.satellitesUsed}",
                style = TabularSmallStyle,
                color = palette.lcdTextPrimary,
              )
              Text(
                text = if (outdoorState.hasLocationFix) "已锁定坐标" else "待获取 GNSS 定位",
                style = MaterialTheme.typography.labelSmall,
                color = palette.accentPositive,
              )
            }
            PodScreen.PRODUCTIVITY -> {
              val w = uiState.workout
              Text(
                text = "${w.workSeconds}s / ${w.restSeconds}s × ${w.totalRounds}组",
                style = TabularSmallStyle,
                color = palette.lcdTextPrimary,
              )
              Text(
                text =
                  if (w.phase != WorkoutPhase.IDLE) w.phase.label
                  else "专注 ${uiState.focus.durationMinutes} 分钟",
                style = MaterialTheme.typography.labelSmall,
                color = palette.accentPrimary,
              )
            }
            PodScreen.SETTINGS, PodScreen.MAIN_MENU -> {
              Text(
                text = settings.shellFinish.label.uppercase(),
                style = TabularSmallStyle,
                color = palette.lcdTextPrimary,
              )
              Text(
                text = if (settings.wheelClickSound) "机械拨盘音已开启" else "静音拨盘",
                style = MaterialTheme.typography.labelSmall,
                color = palette.lcdTextSecondary,
              )
            }
          }
        }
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
      text = "DEVICE CONFIGURATION · 滚轮或点击切换",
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
      title = "Click Wheel 机械音",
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
      title = "触觉刻度震动",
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
