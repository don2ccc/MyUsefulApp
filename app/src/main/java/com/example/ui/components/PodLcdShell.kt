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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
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
import com.example.data.CareDueStatus
import com.example.data.DoseDisplayStatus
import com.example.data.FreshnessStatus
import com.example.data.LoveCareMath
import com.example.data.MedicationAnalytics
import com.example.data.PantryMath
import com.example.data.PodSettingsState
import com.example.life.LifeProgressMath
import com.example.sensors.OutdoorTelemetryState
import com.example.ui.screens.MonochromeLifeBarCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.ShellFinish
import com.example.ui.theme.TabularSmallStyle
import com.example.update.AppUpdateUiState
import com.example.viewmodel.HealthBranch
import com.example.viewmodel.HomeViewMode
import com.example.viewmodel.OutdoorPage
import com.example.viewmodel.PantryBranch
import com.example.viewmodel.PodMainUiState
import com.example.viewmodel.PodScreen
import java.util.Locale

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
  hasUpdateBadge: Boolean = false,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val palette = LocalPodPalette.current
  val focusManager = LocalFocusManager.current

  // Seamless pure sheet container matching the minimalist home & category pages
  Column(
    modifier = modifier.fillMaxSize().background(palette.lcdBackground),
  ) {
    if (showBackButton) {
      Column(modifier = Modifier.fillMaxWidth().background(palette.lcdBackground)) {
        Box(
          modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier.width(38.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(palette.lcdDivider),
          )
        }
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } }
              .padding(horizontal = 6.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TactileBackCircleButton(onClick = onBackClick)

          Column(
            modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = screenTitle,
              style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
              color = palette.lcdTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val subStatus =
              when {
                isGpsLocked -> "GPS 信号已锁定 · $screenBadge"
                isMetronomeActive -> "节拍器运行中 · $screenBadge"
                isTimerActive -> "计时进行中 · $screenBadge"
                else -> screenBadge
              }
            Text(
              text = subStatus,
              fontFamily = JetBrainsMonoFamily,
              fontSize = 10.5.sp,
              color = if (isGpsLocked) palette.accentPrimary else palette.lcdTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          if (showSettingsButton) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.size(48.dp)
                  .clip(CircleShape)
                  .clickable(onClick = onSettingsClick)
                  .testTag("lcd_settings_button"),
            ) {
              Box {
                Icon(
                  imageVector = Icons.Rounded.Settings,
                  contentDescription = "机身设置",
                  tint = palette.lcdTextSecondary,
                  modifier = Modifier.size(22.dp),
                )
                if (hasUpdateBadge) {
                  Box(
                    modifier =
                      Modifier.align(Alignment.TopEnd)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(palette.accentDanger),
                  )
                }
              }
            }
          } else {
            Spacer(Modifier.size(48.dp))
          }
        }
        androidx.compose.material3.HorizontalDivider(
          color = palette.lcdDivider,
          thickness = 0.8.dp,
        )
      }
    }

    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      content()
    }
  }
}

private enum class HomeToolCategory(val label: String) {
  ALL("全部"),
  HEALTH("健康"),
  PANTRY("食库"),
  OUTDOOR("户外"),
  RHYTHM("律动"),
  MEASURE("测量"),
  GARAGE("车库"),
  SOCIAL("社交"),
  LIFE("人生"),
  TRANSFER("快传"),
}

private data class HomeToolItem(
  val id: String,
  val screen: PodScreen,
  val title: String,
  val subtitle: String,
  val badgeText: String,
  val category: HomeToolCategory,
  val icon: ImageVector,
  val badgeFace: Color,
  val badgeLip: Color,
  val badgeTint: Color,
  val accentTextColor: Color,
  val testTag: String? = null,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PodMainMenuScreen(
  uiState: PodMainUiState,
  outdoorState: OutdoorTelemetryState,
  settings: PodSettingsState,
  onSelectIndex: (Int) -> Unit,
  onOpenScreen: (PodScreen) -> Unit,
  onUpdateMotto: (String) -> Unit,
  onOpenOutdoorPage: (OutdoorPage) -> Unit = { onOpenScreen(PodScreen.OUTDOOR_LAB) },
  onOpenHealthBranch: (HealthBranch) -> Unit = { onOpenScreen(PodScreen.MEDICATION_CARE) },
  onOpenPantryBranch: (PantryBranch) -> Unit = { onOpenScreen(PodScreen.PANTRY_CARE) },
  onOpenAiWithPrompt: (String?) -> Unit = {},
  onOpenAiVoice: () -> Unit = {},
  onSelectHomeMode: (HomeViewMode) -> Unit = {},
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

  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf(HomeToolCategory.ALL) }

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

  BackHandler(enabled = isEditingMotto) { commitEdit() }

  val mottoBorderColor by animateColorAsState(
    targetValue = if (isEditingMotto) palette.accentPrimary else Color.Transparent,
    animationSpec = tween(180),
    label = "mottoBorder",
  )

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

  val selectedCar = uiState.carCare.selectedVehicle
  val carBadge =
    if (selectedCar == null) "建立档案"
    else "${selectedCar.name} · ${selectedCar.currentOdometerKm}km"

  val medProfile = uiState.medication.selectedProfile
  val medBadge =
    remember(
      medProfile,
      uiState.medication.plans,
      uiState.medication.logs,
      uiState.medication.careItems,
    ) {
      val medToday =
        if (medProfile != null) {
          val plans = uiState.medication.plans.filter { it.profileId == medProfile.id }
          val logs = uiState.medication.logs.filter { it.profileId == medProfile.id }
          MedicationAnalytics.buildDaySchedule(plans, logs)
        } else {
          emptyList()
        }
      val careItems = uiState.medication.careItems.filter { it.isEnabled }
      val careDueCount =
        careItems.count {
          val status = LoveCareMath.dueStatusOf(it)
          status == CareDueStatus.OVERDUE || status == CareDueStatus.DUE_TODAY
        }
      when {
        medToday.isNotEmpty() ->
          "今日 ${medToday.count { it.status == DoseDisplayStatus.TAKEN }}/${medToday.size}"
        careDueCount > 0 -> "关爱待办 $careDueCount"
        careItems.isNotEmpty() -> "关爱 ${careItems.size} 项"
        medProfile != null -> "待添药"
        else -> "建立档案"
      }
    }

  val pantryItems = uiState.pantry.items
  val pantryRecipes = uiState.pantry.recipes
  val pantryBadge =
    remember(pantryItems, pantryRecipes) {
      val overview = PantryMath.computeOverview(pantryItems)
      when {
        overview.expiredCount > 0 -> "过期 ${overview.expiredCount} 件"
        overview.expiringSoonCount > 0 -> "临期 ${overview.expiringSoonCount} 件"
        pantryItems.isNotEmpty() || pantryRecipes.isNotEmpty() ->
          "存 ${pantryItems.size} · 谱 ${pantryRecipes.size}"
        else -> "语音录食材"
      }
    }

  val allTools =
    listOf(
      HomeToolItem(
        id = "music",
        screen = PodScreen.MUSIC_STUDIO,
        title = "音乐助手",
        subtitle = "调音器 · 节拍器",
        badgeText = if (uiState.metronome.isPlaying) "${uiState.metronome.bpm} BPM" else "A4=${settings.a4ReferenceHz}Hz",
        category = HomeToolCategory.RHYTHM,
        icon = Icons.Rounded.MusicNote,
        badgeFace = palette.accentPrimary,
        badgeLip = palette.primaryLip,
        badgeTint = Color.White,
        accentTextColor = palette.accentPrimary,
      ),
      HomeToolItem(
        id = "outdoor",
        screen = PodScreen.OUTDOOR_LAB,
        title = "户外助手",
        subtitle = "罗盘 · 海拔 · 航点",
        badgeText = if (outdoorState.hasLocationFix) "已锁定" else "GNSS 待机",
        category = HomeToolCategory.OUTDOOR,
        icon = Icons.Rounded.Explore,
        badgeFace = palette.secondaryContainer,
        badgeLip = if (palette.isDarkLcd) palette.secondaryLip else Color(0xFF6CC9BF),
        badgeTint = if (palette.isDarkLcd) palette.accentSecondary else palette.accentSecondary,
        accentTextColor = palette.accentSecondary,
      ),
      HomeToolItem(
        id = "workout",
        screen = PodScreen.PRODUCTIVITY,
        title = "锻炼助手",
        subtitle = "间歇 · 律动 · 专注",
        badgeText = if (uiState.workout.isRunning || uiState.health.isRunning) "运行中" else "4 项工具",
        category = HomeToolCategory.RHYTHM,
        icon = Icons.Rounded.FitnessCenter,
        badgeFace = palette.tertiaryContainer,
        badgeLip = if (palette.isDarkLcd) palette.tertiaryLip else Color(0xFFE7CA7E),
        badgeTint = palette.accentWarning,
        accentTextColor = palette.accentWarning,
      ),
      HomeToolItem(
        id = "ar",
        screen = PodScreen.AR_MEASURE,
        title = "AR 测距仪",
        subtitle = "平面测距 · 层高",
        badgeText = "ARCore 3D",
        category = HomeToolCategory.MEASURE,
        icon = Icons.Rounded.Straighten,
        badgeFace = if (palette.isDarkLcd) Color(0xFF0F766E) else palette.accentSecondary,
        badgeLip = palette.secondaryLip,
        badgeTint = Color.White,
        accentTextColor = palette.accentSecondary,
      ),
      HomeToolItem(
        id = "magnet",
        screen = PodScreen.MAGNET_DETECTOR,
        title = "磁场探测",
        subtitle = "钢筋 · 线圈波形",
        badgeText = "ΔµT 波形",
        category = HomeToolCategory.MEASURE,
        icon = Icons.Rounded.Radar,
        badgeFace = palette.inverseSurface,
        badgeLip = palette.inverseLip,
        badgeTint = palette.onInverseSurface,
        accentTextColor = palette.lcdTextSecondary,
        testTag = "menu_magnet_card",
      ),
      HomeToolItem(
        id = "car",
        screen = PodScreen.CAR_CARE,
        title = "爱车养护",
        subtitle = "维保记录 · 雷达",
        badgeText = carBadge,
        category = HomeToolCategory.GARAGE,
        icon = Icons.Rounded.DirectionsCar,
        badgeFace = palette.primaryContainer,
        badgeLip = palette.primaryLip,
        badgeTint = Color.White,
        accentTextColor = palette.accentPrimary,
        testTag = "menu_car_care_card",
      ),
      HomeToolItem(
        id = "medication",
        screen = PodScreen.MEDICATION_CARE,
        title = "健康助手",
        subtitle = "用药守护 · 爱心关爱",
        badgeText = medBadge,
        category = HomeToolCategory.HEALTH,
        icon = Icons.Rounded.Medication,
        badgeFace = palette.secondaryContainer,
        badgeLip = palette.secondaryLip,
        badgeTint = palette.accentPositive,
        accentTextColor = palette.accentPositive,
        testTag = "menu_medication_care_card",
      ),
      HomeToolItem(
        id = "pantry",
        screen = PodScreen.PANTRY_CARE,
        title = "家庭食库",
        subtitle = "冰箱物资 · 菜谱本",
        badgeText = pantryBadge,
        category = HomeToolCategory.PANTRY,
        icon = Icons.Rounded.Kitchen,
        badgeFace =
          when {
            pantryBadge.startsWith("过期") -> palette.accentDanger
            pantryBadge.startsWith("临期") -> palette.tertiaryContainer
            else -> palette.secondaryContainer
          },
        badgeLip =
          when {
            pantryBadge.startsWith("过期") -> Color(0xFF7A1414)
            pantryBadge.startsWith("临期") -> palette.tertiaryLip
            else -> palette.secondaryLip
          },
        badgeTint =
          when {
            pantryBadge.startsWith("过期") -> Color.White
            pantryBadge.startsWith("临期") -> palette.accentWarning
            else -> palette.accentSecondary
          },
        accentTextColor =
          when {
            pantryBadge.startsWith("过期") -> palette.accentDanger
            pantryBadge.startsWith("临期") -> palette.accentWarning
            else -> palette.accentSecondary
          },
        testTag = "menu_pantry_care_card",
      ),
      HomeToolItem(
        id = "social",
        screen = PodScreen.SOCIAL_PARTY,
        title = "社交场合",
        subtitle = "弹幕 · 骰子 · 炸弹",
        badgeText = "4 项工具",
        category = HomeToolCategory.SOCIAL,
        icon = Icons.Rounded.Casino,
        badgeFace = palette.inverseSurface,
        badgeLip = palette.inverseLip,
        badgeTint = palette.onInverseSurface,
        accentTextColor = palette.lcdTextPrimary,
        testTag = "menu_social_party_card",
      ),
      HomeToolItem(
        id = "life",
        screen = PodScreen.LIFE_PROGRESS,
        title = "人生进度",
        subtitle = "年份矩阵 · 刻度",
        badgeText = lifeSnapshot.lifePercentText,
        category = HomeToolCategory.LIFE,
        icon = Icons.Rounded.HourglassTop,
        badgeFace = palette.accentWarning,
        badgeLip = palette.tertiaryLip,
        badgeTint = Color.White,
        accentTextColor = palette.accentWarning,
        testTag = "menu_life_progress_card",
      ),
      HomeToolItem(
        id = "lan_transfer",
        screen = PodScreen.LAN_TRANSFER,
        title = "口袋快传",
        subtitle = "扫码直连 · 零流量",
        badgeText =
          when {
            uiState.lanTransfer.isServerRunning -> "通道开启"
            uiState.lanTransfer.transfers.isNotEmpty() -> "已传 ${uiState.lanTransfer.transfers.size}"
            else -> "局域网秒传"
          },
        category = HomeToolCategory.TRANSFER,
        icon = Icons.Rounded.SwapHoriz,
        badgeFace = if (uiState.lanTransfer.isServerRunning) palette.limeAccent else palette.accentPrimary,
        badgeLip = if (uiState.lanTransfer.isServerRunning) palette.limeLip else palette.primaryLip,
        badgeTint = if (uiState.lanTransfer.isServerRunning) palette.limeOnColor else Color.White,
        accentTextColor = if (uiState.lanTransfer.isServerRunning) palette.accentPositive else palette.accentPrimary,
        testTag = "menu_lan_transfer_card",
      ),
    )

  val filteredTools =
    remember(allTools, searchQuery, selectedCategory) {
      val q = searchQuery.trim().lowercase()
      allTools.filter { item ->
        val catOk = selectedCategory == HomeToolCategory.ALL || item.category == selectedCategory
        val qOk =
          q.isEmpty() ||
            item.title.lowercase().contains(q) ||
            item.subtitle.lowercase().contains(q) ||
            item.badgeText.lowercase().contains(q)
        catOk && qOk
      }
    }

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
        },
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp)
          .padding(top = 12.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // 1. Editorial Brand Header + Long-Press Motto (NO pencil icon) + Lime GPS Status Pill + Settings
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(
          modifier =
            Modifier.weight(1f)
              .onGloballyPositioned { mottoCardBounds = it.boundsInWindow() }
              .clip(RoundedCornerShape(12.dp))
              .border(1.5.dp, mottoBorderColor, RoundedCornerShape(12.dp))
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
              .padding(vertical = 2.dp, horizontal = 2.dp)
              .testTag("home_motto_card"),
        ) {
          Text(
            text = "Marmot Kit",
            style = MaterialTheme.typography.headlineMedium.copy(
              fontSize = 26.sp,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = (-0.5).sp,
            ),
            color = palette.lcdTextPrimary,
          )
          val mottoStyle =
            MaterialTheme.typography.bodySmall.copy(
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Medium,
              color = palette.lcdTextSecondary,
            )
          if (isEditingMotto) {
            BasicTextField(
              value = mottoDraft,
              onValueChange = { updated ->
                if (updated.text.length <= 40) mottoDraft = updated
              },
              textStyle = mottoStyle.copy(color = palette.lcdTextPrimary),
              cursorBrush = SolidColor(palette.accentPrimary),
              maxLines = 2,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
              keyboardActions = KeyboardActions(onDone = { commitEdit() }),
              decorationBox = { innerTextField ->
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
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
                  .onFocusChanged { fs ->
                    if (fs.isFocused) hasGainedFocus = true
                    else if (hasGainedFocus && isEditingMotto) commitEdit()
                  }
                  .testTag("motto_input"),
            )
          } else {
            Text(
              text = "${settings.homeMotto} · ${allTools.size} 项就绪",
              style = mottoStyle,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          // GPS Status Pill — Lime ONLY when actively locked! Cool recessed pill when standby.
          val gpsLocked = outdoorState.hasLocationFix
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(999.dp))
                .background(if (gpsLocked) palette.limeLip else palette.lipNeutral)
                .padding(bottom = 2.dp)
                .clickable { onOpenOutdoorPage(OutdoorPage.TELEMETRY) },
          ) {
            Row(
              modifier =
                Modifier.clip(RoundedCornerShape(999.dp))
                  .background(if (gpsLocked) palette.limeAccent else palette.surfaceRecessed)
                  .padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.GpsFixed,
                contentDescription = null,
                tint = if (gpsLocked) palette.limeOnColor else palette.lcdTextSecondary,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text =
                  if (gpsLocked) {
                    val acc = outdoorState.accuracyMeters?.let { String.format(Locale.US, "%.0fm", it) } ?: "OK"
                    "GPS $acc"
                  } else {
                    "GPS 待机"
                  },
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (gpsLocked) palette.limeOnColor else palette.lcdTextSecondary,
              )
            }
          }

          IconButton(
            onClick = { onOpenScreen(PodScreen.SETTINGS) },
            modifier = Modifier.testTag("lcd_settings_button"),
          ) {
            Box {
              Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "机身设置",
                tint = palette.lcdTextSecondary,
                modifier = Modifier.size(21.dp),
              )
              if (uiState.appUpdate.hasUpdateBadge) {
                Box(
                  modifier =
                    Modifier.align(Alignment.TopEnd)
                      .size(8.dp)
                      .clip(CircleShape)
                      .background(palette.accentDanger),
                )
              }
            }
          }
        }
      }

      // 2. Recessed Search Well
      RecessedInstrumentWell(
        cornerRadius = 999.dp,
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = palette.lcdTextSecondary,
            modifier = Modifier.size(18.dp),
          )
          BasicTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it.take(30) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
              fontSize = 13.5.sp,
              color = palette.lcdTextPrimary,
            ),
            cursorBrush = SolidColor(palette.accentPrimary),
            decorationBox = { inner ->
              Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                if (searchQuery.isEmpty()) {
                  Text(
                    text = "搜索工具、坐标或保养记录…",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                    color = palette.lcdTextSecondary,
                  )
                }
                inner()
              }
            },
            modifier = Modifier.weight(1f).testTag("home_search_input"),
          )
          if (searchQuery.isNotEmpty()) {
            IconButton(
              onClick = { searchQuery = "" },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "清除搜索",
                tint = palette.lcdTextSecondary,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }

      // 3. Dynamic View: TODAY (Editorial Bento Dashboard) vs TOOLS (Categorized Full Matrix)
      val showTodayMode = uiState.homeViewMode == HomeViewMode.TODAY && searchQuery.isBlank()
      if (showTodayMode) {
        HomeTodayDashboard(
          uiState = uiState,
          outdoorState = outdoorState,
          settings = settings,
          lifeSnapshot = lifeSnapshot,
          toolCount = allTools.size,
          onOpenScreen = onOpenScreen,
          onOpenOutdoorPage = onOpenOutdoorPage,
          onOpenHealthBranch = onOpenHealthBranch,
          onOpenPantryBranch = onOpenPantryBranch,
          onOpenAiWithPrompt = onOpenAiWithPrompt,
          onOpenAiVoice = onOpenAiVoice,
          onSwitchToTools = { onSelectHomeMode(HomeViewMode.TOOLS) },
        )
      } else {
        // Tactile Filter Chip Bar (Dark Active Pill)
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          contentPadding = PaddingValues(vertical = 2.dp),
        ) {
          items(HomeToolCategory.entries) { cat ->
            TactileChip(
              label = cat.label,
              selected = selectedCategory == cat,
              onClick = { selectedCategory = cat },
            )
          }
        }

        // Disciplined Color-Domain 2-Column Tactile Tool Grid
        if (filteredTools.isEmpty()) {
          TactileCard(modifier = Modifier.fillMaxWidth()) {
            Box(
              modifier = Modifier.fillMaxWidth().padding(24.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "没有找到匹配「$searchQuery」的工具",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.lcdTextSecondary,
              )
            }
          }
        } else {
          filteredTools.chunked(2).forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              rowItems.forEach { item ->
                StitchToolCard(
                  item = item,
                  onClick = { onOpenScreen(item.screen) },
                  modifier =
                    Modifier.weight(1f).then(
                      if (item.testTag != null) Modifier.testTag(item.testTag) else Modifier
                    ),
                )
              }
              if (rowItems.size == 1) {
                Spacer(Modifier.weight(1f))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StitchToolCard(
  item: HomeToolItem,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  TactileCard(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    lipHeight = 3.dp,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().height(126.dp).padding(12.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        TactileIconBadge(
          icon = item.icon,
          faceColor = item.badgeFace,
          lipColor = item.badgeLip,
          iconTint = item.badgeTint,
          size = 40.dp,
          cornerRadius = 12.dp,
          iconSize = 20.dp,
        )
        Text(
          text = item.badgeText,
          fontFamily = JetBrainsMonoFamily,
          fontSize = 10.sp,
          fontWeight = FontWeight.SemiBold,
          color = item.accentTextColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(top = 4.dp),
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = item.title,
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
          color = palette.lcdTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = item.subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = palette.lcdTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

private fun cardinalLabel(deg: Float): String {
  val normalized = ((deg % 360f) + 360f) % 360f
  val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
  return dirs[((normalized + 22.5f) / 45f).toInt() % 8]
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
  onSavePrivacyLockConfig: (Boolean, com.example.security.PrivacyAuthMode, com.example.security.PrivacyLockTimeout, Boolean) -> Unit = { _, _, _, _ -> },
  onSavePrivacyPasscode: (String) -> Unit = {},
  onClearPrivacyPasscode: () -> Unit = {},
  onVerifyPrivacyPasscode: suspend (String) -> Boolean = { false },
  onSetAuthPromptInFlight: (Boolean) -> Unit = {},
  onLockNow: () -> Unit = {},
  appUpdateState: AppUpdateUiState = AppUpdateUiState(),
  onCheckUpdateNow: () -> Unit = {},
  onSetUpdateAutoCheck: (Boolean) -> Unit = {},
  onSaveUpdateRepoSlug: (String) -> Unit = {},
  onClearSkippedUpdateTag: () -> Unit = {},
  onShowUpdateAvailableDialog: () -> Unit = {},
) {
  val palette = LocalPodPalette.current
  var showAiConfigDialog by remember { mutableStateOf(false) }
  var showPrivacyDialog by remember { mutableStateOf(false) }
  var showUpdateDialog by remember { mutableStateOf(false) }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp)
        .padding(top = 8.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = "外观与偏好设置 · 点按即可切换",
      style = MaterialTheme.typography.labelSmall,
      color = palette.lcdTextSecondary,
    )

    SettingRowCard(
      selected = selectedIndex == 0,
      title = "主题配色方案",
      value = "${settings.shellFinish.label} · ${settings.shellFinish.subtitle}",
      icon = Icons.Rounded.Tune,
      badgeFace = palette.limeAccent,
      badgeLip = palette.limeLip,
      badgeTint = palette.limeOnColor,
      onClick = {
        onSelectIndex(0)
        val all = ShellFinish.entries
        val next = all[(all.indexOf(settings.shellFinish) + 1) % all.size]
        onSetShellFinish(next)
      },
    )

    SettingRowCard(
      selected = selectedIndex == 1,
      title = "提示与按键音效",
      value = if (settings.wheelClickSound) "已开启" else "已静音",
      icon = Icons.Rounded.GraphicEq,
      badgeFace = palette.secondaryContainer,
      badgeLip = if (palette.isDarkLcd) palette.secondaryLip else Color(0xFF6CC9BF),
      badgeTint = palette.accentSecondary,
      onClick = {
        onSelectIndex(1)
        onToggleClickSound()
      },
    )

    SettingRowCard(
      selected = selectedIndex == 2,
      title = "触觉震动反馈",
      value = if (settings.hapticsEnabled) "已开启" else "已关闭",
      icon = Icons.Rounded.Timer,
      badgeFace = palette.limeAccent,
      badgeLip = palette.limeLip,
      badgeTint = palette.limeOnColor,
      onClick = {
        onSelectIndex(2)
        onToggleHaptics()
      },
    )

    TactileCard(
      onClick = { onSelectIndex(3) },
      borderColor = if (selectedIndex == 3) palette.accentPrimary else palette.lcdDivider,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "调音基准音高 A4",
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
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
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          IconButton(
            onClick = { onAdjustA4(-1) },
            modifier = Modifier.testTag("a4_minus_button"),
          ) {
            Text("−", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.accentPrimary)
          }
          RecessedInstrumentWell(cornerRadius = 8.dp) {
            Text(
              text = "${settings.a4ReferenceHz} Hz",
              style = TabularSmallStyle.copy(fontWeight = FontWeight.Bold),
              color = palette.lcdTextPrimary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          IconButton(
            onClick = { onAdjustA4(1) },
            modifier = Modifier.testTag("a4_plus_button"),
          ) {
            Text("+", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.accentPrimary)
          }
        }
      }
    }

    AiSettingsEntryRow(
      selected = selectedIndex == 4,
      aiState = aiState,
      onClick = { showAiConfigDialog = true },
    )

    PrivacySettingsEntryRow(
      selected = selectedIndex == 5,
      config = settings.privacyLock,
      onClick = {
        onSelectIndex(5)
        showPrivacyDialog = true
      },
    )

    AppUpdateEntryRow(
      selected = selectedIndex == 6,
      config = settings.appUpdate,
      updateState = appUpdateState,
      onClick = {
        onSelectIndex(6)
        showUpdateDialog = true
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

  if (showPrivacyDialog) {
    PrivacySettingsDialog(
      config = settings.privacyLock,
      onDismiss = { showPrivacyDialog = false },
      onUpdateConfig = onSavePrivacyLockConfig,
      onSavePasscode = onSavePrivacyPasscode,
      onClearPasscode = onClearPrivacyPasscode,
      onVerifyPin = onVerifyPrivacyPasscode,
      onSetPromptInFlight = onSetAuthPromptInFlight,
      onLockNow = onLockNow,
    )
  }

  if (showUpdateDialog) {
    AppUpdateSettingsDialog(
      config = settings.appUpdate,
      updateState = appUpdateState,
      onDismiss = { showUpdateDialog = false },
      onCheckNow = onCheckUpdateNow,
      onSetAutoCheck = onSetUpdateAutoCheck,
      onSaveRepoSlug = onSaveUpdateRepoSlug,
      onClearSkippedTag = onClearSkippedUpdateTag,
      onShowAvailableDialog = onShowUpdateAvailableDialog,
    )
  }
}

@Composable
private fun SettingRowCard(
  selected: Boolean,
  title: String,
  value: String,
  icon: ImageVector,
  badgeFace: Color,
  badgeLip: Color,
  badgeTint: Color,
  onClick: () -> Unit,
) {
  val palette = LocalPodPalette.current
  TactileCard(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    borderColor = if (selected) palette.accentPrimary else palette.lcdDivider,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TactileIconBadge(
        icon = icon,
        faceColor = badgeFace,
        lipColor = badgeLip,
        iconTint = badgeTint,
        size = 34.dp,
        cornerRadius = 10.dp,
        iconSize = 18.dp,
      )
      Spacer(modifier = Modifier.width(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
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
}
