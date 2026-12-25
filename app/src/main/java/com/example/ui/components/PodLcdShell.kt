package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Radar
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiChatUiState
import com.example.ai.AiProviderType
import com.example.data.PodSettingsState
import com.example.life.LifeProgressMath
import com.example.sensors.OutdoorTelemetryState
import com.example.ui.screens.MonochromeLifeBarCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.ShellFinish
import com.example.ui.theme.TabularSmallStyle
import com.example.viewmodel.PodMainUiState
import com.example.viewmodel.PodScreen

@Composable
fun LcdBezelContainer(
  screenTitle: String,
  screenBadge: String,
  showBackButton: Boolean,
  onBackClick: () -> Unit,
  showSettingsButton: Boolean,
  onSettingsClick: () -> Unit,
  isMetronomeActive: Boolean,
  isTimerActive: Boolean,
  isGpsLocked: Boolean,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val palette = LocalPodPalette.current
  val focusManager = LocalFocusManager.current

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
      // Clean Top Header Bar (No redundant phone clock or fake battery)
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .background(palette.lcdSurface)
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } }
            .padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (showBackButton) {
          IconButton(
            onClick = onBackClick,
            modifier = Modifier.testTag("lcd_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "返回主菜单",
              tint = palette.accentPrimary,
              modifier = Modifier.size(20.dp),
            )
          }
        } else {
          Box(
            modifier =
              Modifier.padding(start = 6.dp, end = 10.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(palette.accentPrimary)
          )
        }

        Text(
          text = screenTitle,
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp, fontWeight = FontWeight.Bold),
          color = palette.lcdTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )

        // Live hardware status indicators + Top-Right Settings Action
        Row(
          horizontalArrangement = Arrangement.spacedBy(4.dp),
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
          if (showSettingsButton) {
            IconButton(
              onClick = onSettingsClick,
              modifier = Modifier.testTag("lcd_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "机身设置",
                tint = palette.lcdTextSecondary,
                modifier = Modifier.size(20.dp),
              )
            }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PodMainMenuScreen(
  uiState: PodMainUiState,
  outdoorState: OutdoorTelemetryState,
  settings: PodSettingsState,
  onSelectIndex: (Int) -> Unit,
  onOpenScreen: (PodScreen) -> Unit,
  onUpdateMotto: (String) -> Unit,
) {
  val palette = LocalPodPalette.current
  val haptics = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val focusRequester = remember { FocusRequester() }

  var isEditingMotto by remember { mutableStateOf(false) }
  var mottoDraft by remember(settings.homeMotto) {
    mutableStateOf(
      TextFieldValue(
        text = settings.homeMotto,
        selection = TextRange(settings.homeMotto.length),
      )
    )
  }
  var hasGainedFocus by remember { mutableStateOf(false) }
  var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
  var mottoCardBounds by remember { mutableStateOf<Rect?>(null) }

  fun commitEdit() {
    if (!isEditingMotto) return
    onUpdateMotto(mottoDraft.text)
    isEditingMotto = false
    hasGainedFocus = false
    keyboardController?.hide()
    focusManager.clearFocus()
  }

  LaunchedEffect(isEditingMotto) {
    if (isEditingMotto) {
      hasGainedFocus = false
      focusRequester.requestFocus()
      keyboardController?.show()
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      if (isEditingMotto) {
        onUpdateMotto(mottoDraft.text)
      }
    }
  }

  BackHandler(enabled = isEditingMotto) {
    commitEdit()
  }

  val mottoBorderColor by animateColorAsState(
    targetValue = if (isEditingMotto) palette.accentPrimary else Color.Transparent,
    animationSpec = tween(180),
    label = "mottoBorder",
  )

  Box(
    modifier =
      Modifier.fillMaxSize()
        .onGloballyPositioned { rootCoords = it }
        .pointerInput(isEditingMotto) {
          if (!isEditingMotto) return@pointerInput
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val tapInWindow = rootCoords?.localToWindow(down.position)
            val bounds = mottoCardBounds
            if (tapInWindow != null && (bounds == null || !bounds.contains(tapInWindow))) {
              down.consume()
              commitEdit()
            }
          }
        }
  ) {
    Column(
      modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Clean Personal Motto Card: Long-press to edit inline, tap anywhere else to save
      Surface(
        color = palette.lcdSurface,
        shape = RoundedCornerShape(18.dp),
        modifier =
          Modifier.fillMaxWidth()
            .onGloballyPositioned { mottoCardBounds = it.boundsInWindow() }
            .clip(RoundedCornerShape(18.dp))
            .border(1.5.dp, mottoBorderColor, RoundedCornerShape(18.dp))
            .then(
              if (!isEditingMotto) {
                Modifier.combinedClickable(
                  onClick = {},
                  onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    mottoDraft =
                      TextFieldValue(
                        text = settings.homeMotto,
                        selection = TextRange(settings.homeMotto.length),
                      )
                    isEditingMotto = true
                  },
                )
              } else {
                Modifier
              }
            )
            .testTag("home_motto_card"),
      ) {
        Box(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
          contentAlignment = Alignment.CenterStart,
        ) {
          val mottoStyle =
            MaterialTheme.typography.headlineMedium.copy(
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold,
              color = palette.lcdTextPrimary,
            )

          if (isEditingMotto) {
            BasicTextField(
              value = mottoDraft,
              onValueChange = { updated ->
                if (updated.text.length <= 40) {
                  mottoDraft = updated
                }
              },
              textStyle = mottoStyle,
              cursorBrush = SolidColor(palette.accentPrimary),
              maxLines = 2,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
              keyboardActions = KeyboardActions(onDone = { commitEdit() }),
              decorationBox = { innerTextField ->
                Box(modifier = Modifier.fillMaxWidth()) {
                  if (mottoDraft.text.isEmpty()) {
                    Text(
                      text = PodSettingsState.DEFAULT_HOME_MOTTO,
                      style = mottoStyle.copy(color = palette.lcdTextSecondary.copy(alpha = 0.5f)),
                    )
                  }
                  innerTextField()
                }
              },
              modifier =
                Modifier.fillMaxWidth()
                  .focusRequester(focusRequester)
                  .onFocusChanged { focusState ->
                    if (focusState.isFocused) {
                      hasGainedFocus = true
                    } else if (hasGainedFocus && isEditingMotto) {
                      commitEdit()
                    }
                  }
                  .testTag("motto_input"),
            )
          } else {
            Text(
              text = settings.homeMotto,
              style = mottoStyle,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      // Optional Pinned Minimalist Monochrome Life Progress Bar
      val lifeSnapshot =
        remember(
          settings.lifeConfig.birthYear,
          settings.lifeConfig.birthMonth,
          settings.lifeConfig.birthDay,
          settings.lifeConfig.expectedLifespanYears,
        ) {
          LifeProgressMath.computeSnapshot(
            birthYear = settings.lifeConfig.birthYear,
            birthMonth = settings.lifeConfig.birthMonth,
            birthDay = settings.lifeConfig.birthDay,
            expectedLifespanYears = settings.lifeConfig.expectedLifespanYears,
          )
        }

      if (settings.lifeConfig.pinOnHome) {
        MonochromeLifeBarCard(
          config = settings.lifeConfig,
          snapshot = lifeSnapshot,
          onClickCard = { onOpenScreen(PodScreen.LIFE_PROGRESS) },
          modifier = Modifier.fillMaxWidth().testTag("home_pinned_life_bar"),
        )
      }

      // 8 Core Tools in Balanced 4x2 Bento Grid (Settings lives in Top-Right Header)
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
        badgeText = if (uiState.workout.isRunning || uiState.health.isRunning) "训练进行中 ▶" else "4 项工具",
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

    // 05: Magnetic Field Detector & 06: Car Care
    val selectedCar = uiState.carCare.selectedVehicle
    val carBadge =
      if (selectedCar == null) {
        "建立档案"
      } else {
        "${selectedCar.name} · ${selectedCar.currentOdometerKm}km"
      }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      BentoMenuCard(
        title = "磁场探测",
        subtitle = "钢筋 · 线圈波形",
        code = "05 · MAGNET",
        icon = Icons.Rounded.Radar,
        accentColor = palette.accentWarning,
        badgeText = "ΔµT 波形",
        onClick = { onOpenScreen(PodScreen.MAGNET_DETECTOR) },
        modifier = Modifier.weight(1f).testTag("menu_magnet_card"),
      )

      BentoMenuCard(
        title = "爱车养护",
        subtitle = "维保记录 · 到期雷达",
        code = "06 · GARAGE",
        icon = Icons.Rounded.DirectionsCar,
        accentColor = Color(0xFF4F7B8E),
        badgeText = carBadge,
        onClick = { onOpenScreen(PodScreen.CAR_CARE) },
        modifier = Modifier.weight(1f).testTag("menu_car_care_card"),
      )
    }

      // 07: Social Party & 08: Life Progress (Balanced 4th Bento Row)
      val partyColor = Color(0xFFA66B6B) // Muted Morandi Rose-Terracotta
      val lifeColor = if (palette.isDarkLcd) Color(0xFFD4D4D8) else Color(0xFF18181B) // Minimalist Obsidian Ink
      val lifeSummarySnapshot =
        remember(
          settings.lifeConfig.birthYear,
          settings.lifeConfig.birthMonth,
          settings.lifeConfig.birthDay,
          settings.lifeConfig.expectedLifespanYears,
        ) {
          LifeProgressMath.computeSnapshot(
            birthYear = settings.lifeConfig.birthYear,
            birthMonth = settings.lifeConfig.birthMonth,
            birthDay = settings.lifeConfig.birthDay,
            expectedLifespanYears = settings.lifeConfig.expectedLifespanYears,
          )
        }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BentoMenuCard(
          title = "社交场合",
          subtitle = "弹幕 · 骰子 · 转瓶 · 炸弹",
          code = "07 · PARTY",
          icon = Icons.Rounded.Casino,
          accentColor = partyColor,
          badgeText = "4 项工具",
          onClick = { onOpenScreen(PodScreen.SOCIAL_PARTY) },
          modifier = Modifier.weight(1f).testTag("menu_social_party_card"),
        )

        BentoMenuCard(
          title = "人生进度",
          subtitle = "今日 · 今年 · 寿命刻度",
          code = "08 · LIFE",
          icon = Icons.Rounded.HourglassTop,
          accentColor = lifeColor,
          badgeText = "已过 ${lifeSummarySnapshot.lifePercentText}",
          onClick = { onOpenScreen(PodScreen.LIFE_PROGRESS) },
          modifier = Modifier.weight(1f).testTag("menu_life_progress_card"),
        )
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
  aiState: AiChatUiState,
  onSelectIndex: (Int) -> Unit,
  onSetShellFinish: (ShellFinish) -> Unit,
  onToggleClickSound: () -> Unit,
  onToggleHaptics: () -> Unit,
  onAdjustA4: (Int) -> Unit,
  onSaveAiConfig: (AiProviderType, String, String, String?) -> Unit,
  onClearAiKey: () -> Unit,
  onTestAiConnection: () -> Unit,
) {
  val palette = LocalPodPalette.current
  var showAiConfigDialog by remember { mutableStateOf(false) }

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

    // 4: AI Assistant & Encrypted Key Vault (Opens modal popup on tap)
    AiSettingsEntryRow(
      selected = selectedIndex == 4,
      aiState = aiState,
      onClick = {
        showAiConfigDialog = true
      },
    )
  }

  if (showAiConfigDialog) {
    AiConfigDialog(
      aiState = aiState,
      onDismiss = { showAiConfigDialog = false },
      onSaveAiConfig = onSaveAiConfig,
      onClearApiKey = onClearAiKey,
      onTestConnection = onTestAiConnection,
    )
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
