package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CareDueStatus
import com.example.data.DoseDisplayStatus
import com.example.data.LoveCareMath
import com.example.data.MedicationAnalytics
import com.example.data.PantryMath
import com.example.data.PodSettingsState
import com.example.life.LifeProgressMath
import com.example.sensors.OutdoorTelemetryState
import com.example.ui.theme.LocalPodPalette
import com.example.viewmodel.HealthBranch
import com.example.viewmodel.MusicSubMode
import com.example.viewmodel.OutdoorPage
import com.example.viewmodel.PantryBranch
import com.example.viewmodel.PodMainUiState
import com.example.viewmodel.PodScreen
import com.example.viewmodel.ProductivitySubMode
import com.example.viewmodel.ProductivityTab
import com.example.viewmodel.SocialPartyTab

private enum class HomeCategoryId(
  val title: String,
  val mascotRole: String,
  val mascotTagline: String,
  val mascotDrawable: Int,
  val bannerBgLight: Color,
  val bannerBgDark: Color,
) {
  LIFE_HEALTH(
    title = "生活与健康",
    mascotRole = "土拨鼠小厨",
    mascotTagline = "今天吃点什么？顺便查查提醒",
    mascotDrawable = R.drawable.img_marmot_chef,
    bannerBgLight = Color(0xFFFCF4EE),
    bannerBgDark = Color(0xFF28201C),
  ),
  OUTDOOR_AUTO(
    title = "出行与户外",
    mascotRole = "户外探险家",
    mascotTagline = "背上行囊，先看看北在哪儿",
    mascotDrawable = R.drawable.img_marmot_explorer,
    bannerBgLight = Color(0xFFEFF6F4),
    bannerBgDark = Color(0xFF1A2623),
  ),
  RHYTHM_LIFE(
    title = "效率与律动",
    mascotRole = "律动小教练",
    mascotTagline = "稳住节拍，专注当下这一刻",
    mascotDrawable = R.drawable.img_marmot_coach,
    bannerBgLight = Color(0xFFF1F5FC),
    bannerBgDark = Color(0xFF1B2230),
  ),
  MEASURE_TRANSFER(
    title = "测量与快传",
    mascotRole = "测量小特工",
    mascotTagline = "量准尺寸，面对面极速传文件",
    mascotDrawable = R.drawable.img_marmot_engineer,
    bannerBgLight = Color(0xFFF2F4F8),
    bannerBgDark = Color(0xFF1E222A),
  ),
  SOCIAL_PARTY(
    title = "聚会与娱乐",
    mascotRole = "派对主持人",
    mascotTagline = "热场交给我，一起玩起来吧",
    mascotDrawable = R.drawable.img_marmot_party,
    bannerBgLight = Color(0xFFF6F2FA),
    bannerBgDark = Color(0xFF241E2B),
  ),
}

private data class HomeSubToolEntry(
  val id: String,
  val category: HomeCategoryId,
  val title: String,
  val subtitle: String,
  val keywords: String,
  val icon: ImageVector,
  val iconTint: Color,
  val onOpen: () -> Unit,
  val testTag: String? = null,
)

private data class HomeCategoryEntry(
  val id: HomeCategoryId,
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val iconTint: Color,
  val subTools: List<HomeSubToolEntry>,
  val testTag: String,
)

private data class QuickShortcutPill(
  val id: String,
  val label: String,
  val icon: ImageVector,
  val iconTint: Color,
  val labelTint: Color? = null,
  val onClick: () -> Unit,
  val testTag: String,
)

/**
 * Clean, airy sheet-style home experience inspired by modern navigation launchers:
 * - Marmot Agent mascot centered right above the soft pill search & voice bar
 * - One horizontal row of high-frequency rounded-pill quick shortcuts
 * - Single-column hairline-divided category rows with refined sky-blue subtitles
 * - Two-level drill-down: Category -> Sub-tool list -> Tool screen
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MarmotMinimalHomeScreen(
  uiState: PodMainUiState,
  outdoorState: OutdoorTelemetryState,
  settings: PodSettingsState,
  onOpenScreen: (PodScreen) -> Unit,
  onUpdateMotto: (String) -> Unit,
  onOpenOutdoorPage: (OutdoorPage) -> Unit,
  onOpenHealthBranch: (HealthBranch) -> Unit,
  onOpenPantryBranch: (PantryBranch) -> Unit,
  onOpenMusicSubMode: (MusicSubMode) -> Unit,
  onOpenProductivity: (ProductivityTab, ProductivitySubMode) -> Unit,
  onOpenSocialTab: (SocialPartyTab) -> Unit,
  onOpenAiWithPrompt: (String?) -> Unit,
  onOpenAiVoice: () -> Unit,
  activeCategoryName: String? = null,
  onSelectCategoryName: (String?) -> Unit = {},
) {
  val palette = LocalPodPalette.current
  val haptics = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val focusRequester = remember { FocusRequester() }

  // Driven directly by the unified theme palette so Level 1 -> Level 2 -> Level 3 stay cohesive
  val linkBlue = palette.accentPrimary
  val pillSurface = palette.surfaceRecessed
  val hairline = palette.lcdDivider
  val sheetSurface = palette.lcdBackground
  val chipBorder = palette.lcdDivider

  val healthTint = if (palette.isDarkLcd) Color(0xFFF09489) else Color(0xFFD16A5E)
  val pantryTint = if (palette.isDarkLcd) Color(0xFFE5B869) else Color(0xFFBA7A2E)
  val outdoorTint = if (palette.isDarkLcd) Color(0xFF6EC4B8) else Color(0xFF2E7D73)
  val rhythmTint = if (palette.isDarkLcd) Color(0xFF9EB4F2) else Color(0xFF4764A8)
  val measureTint = if (palette.isDarkLcd) Color(0xFFB5BAC7) else Color(0xFF4B5566)
  val socialTint = if (palette.isDarkLcd) Color(0xFFB9A2EC) else Color(0xFF6B539B)

  val selectedCategoryId = activeCategoryName?.let { name ->
    HomeCategoryId.entries.firstOrNull { it.name == name }
  }

  var searchQuery by remember { mutableStateOf("") }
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
  var mottoBounds by remember { mutableStateOf<Rect?>(null) }

  fun commitMottoEdit() {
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
      if (isEditingMotto) onUpdateMotto(mottoDraft.text)
    }
  }

  BackHandler(enabled = isEditingMotto) { commitMottoEdit() }
  BackHandler(enabled = !isEditingMotto && searchQuery.isNotEmpty()) { searchQuery = "" }
  BackHandler(enabled = !isEditingMotto && searchQuery.isEmpty() && selectedCategoryId != null) {
    onSelectCategoryName(null)
  }

  // Live lightweight summaries for clean blue subtitles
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

  val medSummary =
    remember(
      uiState.medication.selectedProfile,
      uiState.medication.plans,
      uiState.medication.logs,
      uiState.medication.careItems,
    ) {
      val profile = uiState.medication.selectedProfile
      val todayList =
        if (profile != null) {
          MedicationAnalytics.buildDaySchedule(
            uiState.medication.plans.filter { it.profileId == profile.id },
            uiState.medication.logs.filter { it.profileId == profile.id },
          )
        } else emptyList()
      val taken = todayList.count { it.status == DoseDisplayStatus.TAKEN }
      val pending = todayList.size - taken
      val careDue =
        uiState.medication.careItems.count {
          it.isEnabled && LoveCareMath.dueStatusOf(it).let { st ->
            st == CareDueStatus.OVERDUE || st == CareDueStatus.DUE_TODAY
          }
        }
      Triple(todayList.size, pending, careDue)
    }

  val pantryOverview =
    remember(uiState.pantry.items, uiState.pantry.recipes) {
      PantryMath.computeOverview(uiState.pantry.items)
    }

  val selectedCar = uiState.carCare.selectedVehicle

  val categories =
    remember(
      uiState.metronome.isPlaying,
      uiState.metronome.bpm,
      settings.a4ReferenceHz,
      outdoorState.hasLocationFix,
      uiState.locationWaypoints.size,
      selectedCar,
      medSummary,
      pantryOverview,
      uiState.pantry.items.size,
      uiState.pantry.recipes.size,
      lifeSnapshot.lifePercentText,
      uiState.lanTransfer.isServerRunning,
      uiState.lanTransfer.transfers.size,
      palette.isDarkLcd,
    ) {
      val medSubtitle =
        when {
          medSummary.first > 0 && medSummary.second > 0 -> "今日待服 ${medSummary.second} 项"
          medSummary.first > 0 -> "今日已全部完成打卡"
          else -> "建立用药档案与提醒计划"
        }
      val careSubtitle =
        if (medSummary.third > 0) "有 ${medSummary.third} 项关爱到期提醒"
        else "牙套调节等周期拍照记录"
      val pantrySubtitle =
        when {
          pantryOverview.expiredCount > 0 -> "有 ${pantryOverview.expiredCount} 件已过期，点击处理"
          pantryOverview.expiringSoonCount > 0 -> "有 ${pantryOverview.expiringSoonCount} 件即将过期"
          uiState.pantry.items.isNotEmpty() -> "当前 ${uiState.pantry.items.size} 件冷藏/常温食材"
          else -> "语音录入食材，自动估算保鲜期"
        }
      val recipeSubtitle =
        if (uiState.pantry.recipes.isNotEmpty()) "已收藏 ${uiState.pantry.recipes.size} 道拿手菜"
        else "随手记录做法，对照冰箱查缺料"
      val lifeHealthSub =
        when {
          medSummary.second > 0 && pantryOverview.expiringSoonCount > 0 ->
            "待服 ${medSummary.second} 项 · 临期食材 ${pantryOverview.expiringSoonCount} 件"
          medSummary.second > 0 -> "今日待服 ${medSummary.second} 项 · 含食库与菜谱"
          medSummary.third > 0 -> "关爱待办 ${medSummary.third} 项 · 含食库与菜谱"
          pantryOverview.expiredCount > 0 -> "食材过期 ${pantryOverview.expiredCount} 件 · 含健康助手"
          pantryOverview.expiringSoonCount > 0 -> "临期食材 ${pantryOverview.expiringSoonCount} 件 · 含健康助手"
          else -> "用药、关爱提醒、冰箱食库与菜谱"
        }

      val carSubtitle =
        if (selectedCar != null) "${selectedCar.name} · ${selectedCar.currentOdometerKm} km"
        else "车辆档案、保养雷达与账单"
      val outdoorAutoSub =
        when {
          outdoorState.hasLocationFix -> "GPS 已锁定 · 含航点与爱车养护"
          selectedCar != null -> "${selectedCar.name} · 户外罗盘与航点"
          else -> "坐标罗盘、航点簿与爱车养护"
        }

      val transferSubtitle =
        when {
          uiState.lanTransfer.isServerRunning -> "快传通道已开启 · 扫码直连"
          uiState.lanTransfer.transfers.isNotEmpty() -> "零流量互传 · 已完成 ${uiState.lanTransfer.transfers.size} 笔"
          else -> "面对面零流量扫码互传文件"
        }
      val measureSub =
        if (uiState.lanTransfer.isServerRunning) "快传通道运行中 · AR 与磁场探测"
        else "口袋快传、AR 测距与磁场探测"

      listOf(
        HomeCategoryEntry(
          id = HomeCategoryId.LIFE_HEALTH,
          title = "生活与健康",
          subtitle = lifeHealthSub,
          icon = Icons.Rounded.Favorite,
          iconTint = healthTint,
          testTag = "home_cat_life_health",
          subTools =
            listOf(
              HomeSubToolEntry(
                id = "med",
                category = HomeCategoryId.LIFE_HEALTH,
                title = "用药守护",
                subtitle = medSubtitle,
                keywords = "用药 吃药 打卡 提醒 健康 药箱",
                icon = Icons.Rounded.Medication,
                iconTint = healthTint,
                onOpen = { onOpenHealthBranch(HealthBranch.MEDICATION) },
                testTag = "menu_medication_care_card",
              ),
              HomeSubToolEntry(
                id = "love_care",
                category = HomeCategoryId.LIFE_HEALTH,
                title = "爱心关爱",
                subtitle = careSubtitle,
                keywords = "关爱 牙套 矫正 拍照 周期 孩子 提醒",
                icon = Icons.Rounded.Favorite,
                iconTint = healthTint,
                onOpen = { onOpenHealthBranch(HealthBranch.LOVE_CARE) },
              ),
              HomeSubToolEntry(
                id = "pantry_inv",
                category = HomeCategoryId.LIFE_HEALTH,
                title = "家庭食库",
                subtitle = pantrySubtitle,
                keywords = "冰箱 食材 食物 保鲜 过期 营养 物资 食库",
                icon = Icons.Rounded.Kitchen,
                iconTint = pantryTint,
                onOpen = { onOpenPantryBranch(PantryBranch.INVENTORY) },
                testTag = "menu_pantry_care_card",
              ),
              HomeSubToolEntry(
                id = "recipes",
                category = HomeCategoryId.LIFE_HEALTH,
                title = "家庭菜谱本",
                subtitle = recipeSubtitle,
                keywords = "菜谱 做饭 食谱 拿手菜 做法 烹饪",
                icon = Icons.Rounded.MenuBook,
                iconTint = pantryTint,
                onOpen = { onOpenPantryBranch(PantryBranch.RECIPES) },
              ),
            ),
        ),
        HomeCategoryEntry(
          id = HomeCategoryId.OUTDOOR_AUTO,
          title = "出行与户外",
          subtitle = outdoorAutoSub,
          icon = Icons.Rounded.Explore,
          iconTint = outdoorTint,
          testTag = "home_cat_outdoor_auto",
          subTools =
            listOf(
              HomeSubToolEntry(
                id = "gnss",
                category = HomeCategoryId.OUTDOOR_AUTO,
                title = "坐标海拔",
                subtitle = if (outdoorState.hasLocationFix) "GPS 信号已锁定 · 查看遥测" else "实时经纬度、海拔与速度",
                keywords = "户外 坐标 海拔 gps 气压 卫星",
                icon = Icons.Rounded.MyLocation,
                iconTint = outdoorTint,
                onOpen = { onOpenOutdoorPage(OutdoorPage.TELEMETRY) },
              ),
              HomeSubToolEntry(
                id = "compass",
                category = HomeCategoryId.OUTDOOR_AUTO,
                title = "指南航点",
                subtitle = "数字罗盘与目标回程指引",
                keywords = "指南针 罗盘 方位 导航 回程",
                icon = Icons.Rounded.Explore,
                iconTint = outdoorTint,
                onOpen = { onOpenOutdoorPage(OutdoorPage.COMPASS) },
              ),
              HomeSubToolEntry(
                id = "waypoints",
                category = HomeCategoryId.OUTDOOR_AUTO,
                title = "位置航点簿",
                subtitle = "已收藏 ${uiState.locationWaypoints.size} 个常用地点",
                keywords = "航点 收藏 停车 营地 地点 位置",
                icon = Icons.Rounded.Bookmark,
                iconTint = outdoorTint,
                onOpen = { onOpenOutdoorPage(OutdoorPage.WAYPOINTS) },
              ),
              HomeSubToolEntry(
                id = "outdoor_env",
                category = HomeCategoryId.OUTDOOR_AUTO,
                title = "气压卫星",
                subtitle = "气压趋势、光照度与 GNSS 卫星状态",
                keywords = "气压 卫星 光照 环境 gnss 海拔 天气 户外",
                icon = Icons.Rounded.Speed,
                iconTint = outdoorTint,
                onOpen = { onOpenOutdoorPage(OutdoorPage.ENVIRONMENT) },
              ),
              HomeSubToolEntry(
                id = "car",
                category = HomeCategoryId.OUTDOOR_AUTO,
                title = "爱车养护",
                subtitle = carSubtitle,
                keywords = "爱车 汽车 保养 机油 里程 维修 保险 年检",
                icon = Icons.Rounded.DirectionsCar,
                iconTint = measureTint,
                onOpen = { onOpenScreen(PodScreen.CAR_CARE) },
                testTag = "menu_car_care_card",
              ),
            ),
        ),
        HomeCategoryEntry(
          id = HomeCategoryId.RHYTHM_LIFE,
          title = "效率与律动",
          subtitle = "锻炼计时、调音节拍与人生进度",
          icon = Icons.Rounded.MusicNote,
          iconTint = rhythmTint,
          testTag = "home_cat_rhythm_life",
          subTools =
            listOf(
              HomeSubToolEntry(
                id = "hiit",
                category = HomeCategoryId.RHYTHM_LIFE,
                title = "间歇训练",
                subtitle = "HIIT / Tabata 自定义组数与记录",
                keywords = "锻炼 健身 间歇 hiit tabata 训练",
                icon = Icons.Rounded.FitnessCenter,
                iconTint = pantryTint,
                onOpen = { onOpenProductivity(ProductivityTab.TIMER, ProductivitySubMode.WORKOUT) },
              ),
              HomeSubToolEntry(
                id = "kegel",
                category = HomeCategoryId.RHYTHM_LIFE,
                title = "健康律动",
                subtitle = "私密 2 分钟圆环呼吸引导",
                keywords = "健康 律动 提肛 呼吸 放松 计时",
                icon = Icons.Rounded.SelfImprovement,
                iconTint = outdoorTint,
                onOpen = { onOpenProductivity(ProductivityTab.HEALTH, ProductivitySubMode.WORKOUT) },
              ),
              HomeSubToolEntry(
                id = "focus",
                category = HomeCategoryId.RHYTHM_LIFE,
                title = "专注倒计时",
                subtitle = "番茄专注，减少打断",
                keywords = "专注 番茄 倒计时 学习 工作",
                icon = Icons.Rounded.Timer,
                iconTint = rhythmTint,
                onOpen = { onOpenProductivity(ProductivityTab.TIMER, ProductivitySubMode.FOCUS) },
              ),
              HomeSubToolEntry(
                id = "workout_history",
                category = HomeCategoryId.RHYTHM_LIFE,
                title = "训练记录",
                subtitle = "历史锻炼打卡与完成统计",
                keywords = "训练 记录 历史 锻炼 统计 打卡",
                icon = Icons.Rounded.History,
                iconTint = pantryTint,
                onOpen = { onOpenProductivity(ProductivityTab.TIMER, ProductivitySubMode.HISTORY) },
              ),
              HomeSubToolEntry(
                id = "tuner",
                category = HomeCategoryId.RHYTHM_LIFE,
                title = "琴弦调音",
                subtitle = "吉他、尤克里里 · A4=${settings.a4ReferenceHz}Hz",
                keywords = "音乐 调音 吉他 尤克里里 弦 半音阶",
                icon = Icons.Rounded.MusicNote,
                iconTint = rhythmTint,
                onOpen = { onOpenMusicSubMode(MusicSubMode.TUNER) },
              ),
              HomeSubToolEntry(
                id = "metronome",
                category = HomeCategoryId.RHYTHM_LIFE,
                title = "精准节拍器",
                subtitle = if (uiState.metronome.isPlaying) "运行中 · ${uiState.metronome.bpm} BPM" else "40–220 BPM 与点拍测速",
                keywords = "节拍器 bpm 节奏 测速 练习",
                icon = Icons.Rounded.GraphicEq,
                iconTint = rhythmTint,
                onOpen = { onOpenMusicSubMode(MusicSubMode.METRONOME) },
              ),
              HomeSubToolEntry(
                id = "life_progress",
                category = HomeCategoryId.RHYTHM_LIFE,
                title = "人生进度",
                subtitle = "当前人生进度 ${lifeSnapshot.lifePercentText}",
                keywords = "人生 进度 寿命 年份 矩阵 桌面 小组件",
                icon = Icons.Rounded.HourglassTop,
                iconTint = measureTint,
                onOpen = { onOpenScreen(PodScreen.LIFE_PROGRESS) },
                testTag = "menu_life_progress_card",
              ),
            ),
        ),
        HomeCategoryEntry(
          id = HomeCategoryId.MEASURE_TRANSFER,
          title = "测量与快传",
          subtitle = measureSub,
          icon = Icons.Rounded.SwapHoriz,
          iconTint = measureTint,
          testTag = "home_cat_measure_transfer",
          subTools =
            listOf(
              HomeSubToolEntry(
                id = "lan_transfer",
                category = HomeCategoryId.MEASURE_TRANSFER,
                title = "口袋快传",
                subtitle = transferSubtitle,
                keywords = "快传 传文件 局域网 扫码 零流量 wifi 互传",
                icon = Icons.Rounded.SwapHoriz,
                iconTint = linkBlue,
                onOpen = { onOpenScreen(PodScreen.LAN_TRANSFER) },
                testTag = "menu_lan_transfer_card",
              ),
              HomeSubToolEntry(
                id = "ar_measure",
                category = HomeCategoryId.MEASURE_TRANSFER,
                title = "AR 测距仪",
                subtitle = "3D 空间测距与垂直层高锁定",
                keywords = "ar 测距 尺子 测量 高度 距离",
                icon = Icons.Rounded.Straighten,
                iconTint = outdoorTint,
                onOpen = { onOpenScreen(PodScreen.AR_MEASURE) },
              ),
              HomeSubToolEntry(
                id = "magnet",
                category = HomeCategoryId.MEASURE_TRANSFER,
                title = "磁场探测",
                subtitle = "墙体钢筋与 ΔµT 实时波形",
                keywords = "磁场 钢筋 电线 探测 磁力计",
                icon = Icons.Rounded.Radar,
                iconTint = measureTint,
                onOpen = { onOpenScreen(PodScreen.MAGNET_DETECTOR) },
                testTag = "menu_magnet_card",
              ),
            ),
        ),
        HomeCategoryEntry(
          id = HomeCategoryId.SOCIAL_PARTY,
          title = "聚会与娱乐",
          subtitle = "手持弹幕、骰子、转瓶与数字炸弹",
          icon = Icons.Rounded.Casino,
          iconTint = socialTint,
          testTag = "home_cat_social_party",
          subTools =
            listOf(
              HomeSubToolEntry(
                id = "led",
                category = HomeCategoryId.SOCIAL_PARTY,
                title = "LED 手持弹幕",
                subtitle = "纯黑高对比全屏横屏举牌",
                keywords = "弹幕 led 接机 演唱会 举牌 滚动",
                icon = Icons.Rounded.ScreenRotation,
                iconTint = socialTint,
                onOpen = { onOpenSocialTab(SocialPartyTab.LED) },
                testTag = "menu_social_party_card",
              ),
              HomeSubToolEntry(
                id = "dice",
                category = HomeCategoryId.SOCIAL_PARTY,
                title = "摇骰子",
                subtitle = "纯随机摇盅，支持盖盅隐藏",
                keywords = "骰子 摇骰子 吹牛 聚会 随机",
                icon = Icons.Rounded.Casino,
                iconTint = socialTint,
                onOpen = { onOpenSocialTab(SocialPartyTab.DICE) },
              ),
              HomeSubToolEntry(
                id = "bottle",
                category = HomeCategoryId.SOCIAL_PARTY,
                title = "转瓶指人",
                subtitle = "桌面一按即转，随机挑选朋友",
                keywords = "转瓶 指针 真心话 聚会 游戏",
                icon = Icons.Rounded.TouchApp,
                iconTint = socialTint,
                onOpen = { onOpenSocialTab(SocialPartyTab.BOTTLE) },
              ),
              HomeSubToolEntry(
                id = "bomb",
                category = HomeCategoryId.SOCIAL_PARTY,
                title = "数字炸弹",
                subtitle = "区间收窄，踩中炸弹震动告警",
                keywords = "数字炸弹 猜数字 惩罚 聚会",
                icon = Icons.Rounded.Numbers,
                iconTint = socialTint,
                onOpen = { onOpenSocialTab(SocialPartyTab.BOMB) },
              ),
            ),
        ),
      )
    }

  val allSubTools = remember(categories) { categories.flatMap { it.subTools } }
  val searchResults =
    remember(allSubTools, searchQuery) {
      val q = searchQuery.trim().lowercase()
      if (q.isEmpty()) emptyList()
      else {
        allSubTools.filter {
          it.title.lowercase().contains(q) ||
            it.subtitle.lowercase().contains(q) ||
            it.keywords.lowercase().contains(q)
        }
      }
    }

  val quickShortcuts =
    remember(palette.isDarkLcd) {
      listOf(
        QuickShortcutPill(
          id = "health",
          label = "健康",
          icon = Icons.Rounded.Medication,
          iconTint = healthTint,
          onClick = { onOpenHealthBranch(HealthBranch.MEDICATION) },
          testTag = "quick_pill_health",
        ),
        QuickShortcutPill(
          id = "pantry",
          label = "食库",
          icon = Icons.Rounded.Kitchen,
          iconTint = pantryTint,
          onClick = { onOpenPantryBranch(PantryBranch.INVENTORY) },
          testTag = "quick_pill_pantry",
        ),
        QuickShortcutPill(
          id = "transfer",
          label = "快传",
          icon = Icons.Rounded.SwapHoriz,
          iconTint = linkBlue,
          onClick = { onOpenScreen(PodScreen.LAN_TRANSFER) },
          testTag = "quick_pill_transfer",
        ),
        QuickShortcutPill(
          id = "ask_ai",
          label = "问 AI",
          icon = Icons.Rounded.AutoAwesome,
          iconTint = linkBlue,
          labelTint = linkBlue,
          onClick = { onOpenAiWithPrompt(null) },
          testTag = "quick_pill_ai",
        ),
      )
    }

  // Gentle breathing float for the cute Marmot mascot
  val floatTransition = rememberInfiniteTransition(label = "marmotFloat")
  val mascotOffsetY by floatTransition.animateFloat(
    initialValue = 0f,
    targetValue = -5f,
    animationSpec =
      infiniteRepeatable(
        animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse,
      ),
    label = "marmotFloatY",
  )

  val mottoBorderColor by animateColorAsState(
    targetValue = if (isEditingMotto) linkBlue else Color.Transparent,
    animationSpec = tween(180),
    label = "minimalMottoBorder",
  )

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(sheetSurface)
        .onGloballyPositioned { rootCoords = it }
        .pointerInput(isEditingMotto) {
          if (!isEditingMotto) return@pointerInput
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val tapInWindow = rootCoords?.localToWindow(down.position)
            val bounds = mottoBounds
            if (tapInWindow != null && (bounds == null || !bounds.contains(tapInWindow))) {
              down.consume()
              commitMottoEdit()
            }
          }
        },
  ) {
    AnimatedContent(
      targetState = selectedCategoryId,
      transitionSpec = {
        if (targetState != null && initialState == null) {
          (slideInHorizontally(tween(240)) { it / 4 } + fadeIn(tween(220))) togetherWith
            (slideOutHorizontally(tween(200)) { -it / 6 } + fadeOut(tween(160)))
        } else {
          (slideInHorizontally(tween(240)) { -it / 6 } + fadeIn(tween(220))) togetherWith
            (slideOutHorizontally(tween(200)) { it / 4 } + fadeOut(tween(160)))
        }
      },
      label = "homeCategoryDrillDown",
    ) { activeCategory ->
      if (activeCategory == null) {
        // --- ROOT HOME: Ultra-clean Waze-inspired sheet ---
        Column(
          modifier =
            Modifier.fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(bottom = 32.dp),
        ) {
          // Top subtle sheet handle + discreet settings button (no cluttered header bar)
          Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Box(
              modifier =
                Modifier.align(Alignment.Center)
                  .width(38.dp)
                  .height(4.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .background(if (palette.isDarkLcd) palette.lcdDivider else Color(0xFFD5D9E0)),
            )

            IconButton(
              onClick = { onOpenScreen(PodScreen.SETTINGS) },
              modifier = Modifier.align(Alignment.CenterEnd).testTag("lcd_settings_button"),
            ) {
              Box {
                Icon(
                  imageVector = Icons.Rounded.Settings,
                  contentDescription = "机身设置",
                  tint = palette.lcdTextSecondary,
                  modifier = Modifier.size(22.dp),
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

          // Hero Mascot sitting gracefully right above the voice/search pill bar
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_marmot_foreground),
              contentDescription = "Marmot 特工助手",
              contentScale = ContentScale.Fit,
              modifier =
                Modifier.size(116.dp)
                  .offset(y = mascotOffsetY.dp)
                  .clip(RoundedCornerShape(28.dp))
                  .clickable { onOpenAiWithPrompt(null) }
                  .testTag("home_mascot_hero"),
            )

            // Discreet long-press editable motto (zero pencil icon clutter)
            Box(
              modifier =
                Modifier.padding(top = 2.dp, bottom = 14.dp)
                  .onGloballyPositioned { mottoBounds = it.boundsInWindow() }
                  .clip(RoundedCornerShape(8.dp))
                  .border(1.dp, mottoBorderColor, RoundedCornerShape(8.dp))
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
                    } else Modifier
                  )
                  .padding(horizontal = 8.dp, vertical = 2.dp)
                  .testTag("home_motto_card"),
            ) {
              val mottoStyle =
                MaterialTheme.typography.bodySmall.copy(
                  fontSize = 12.5.sp,
                  color = palette.lcdTextSecondary,
                  textAlign = TextAlign.Center,
                )
              if (isEditingMotto) {
                BasicTextField(
                  value = mottoDraft,
                  onValueChange = { if (it.text.length <= 40) mottoDraft = it },
                  singleLine = true,
                  textStyle = mottoStyle.copy(color = palette.lcdTextPrimary),
                  cursorBrush = SolidColor(linkBlue),
                  keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                  keyboardActions = KeyboardActions(onDone = { commitMottoEdit() }),
                  modifier =
                    Modifier.width(220.dp)
                      .focusRequester(focusRequester)
                      .onFocusChanged { fs ->
                        if (fs.isFocused) hasGainedFocus = true
                        else if (hasGainedFocus && isEditingMotto) commitMottoEdit()
                      }
                      .testTag("motto_input"),
                )
              } else {
                Text(
                  text = settings.homeMotto,
                  style = mottoStyle,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }

          // Clean Full-Width Soft Pill Search & Voice Bar
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .padding(horizontal = 18.dp)
                .height(52.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(pillSurface),
          ) {
            Row(
              modifier = Modifier.fillMaxSize().padding(start = 18.dp, end = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = palette.lcdTextSecondary.copy(alpha = 0.85f),
                modifier = Modifier.size(22.dp),
              )
              Spacer(Modifier.width(12.dp))
              BasicTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it.take(60) },
                singleLine = true,
                textStyle =
                  MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    color = palette.lcdTextPrimary,
                  ),
                cursorBrush = SolidColor(linkBlue),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions =
                  KeyboardActions(
                    onSearch = {
                      val q = searchQuery.trim()
                      if (q.isNotEmpty() && searchResults.isEmpty()) {
                        searchQuery = ""
                        onOpenAiWithPrompt(q)
                      } else {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                      }
                    },
                  ),
                decorationBox = { inner ->
                  Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                      Text(
                        text = "要找什么工具？或直接说…",
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                        color = palette.lcdTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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
                  modifier = Modifier.testTag("home_search_clear_btn"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "清除",
                    tint = palette.lcdTextSecondary,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
              IconButton(
                onClick = {
                  keyboardController?.hide()
                  focusManager.clearFocus()
                  onOpenAiVoice()
                },
                modifier = Modifier.testTag("home_voice_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Mic,
                  contentDescription = "语音唤醒土拨鼠助手",
                  tint = palette.lcdTextPrimary,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }

          if (searchQuery.isBlank()) {
            // Quick-access rounded-pill shortcut row (matching reference screenshot)
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .horizontalScroll(rememberScrollState())
                  .padding(horizontal = 18.dp, vertical = 18.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              quickShortcuts.forEach { pill ->
                Surface(
                  onClick = pill.onClick,
                  shape = RoundedCornerShape(16.dp),
                  color = sheetSurface,
                  border = BorderStroke(1.dp, chipBorder),
                  modifier = Modifier.height(48.dp).testTag(pill.testTag),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                  ) {
                    Icon(
                      imageVector = pill.icon,
                      contentDescription = null,
                      tint = pill.iconTint,
                      modifier = Modifier.size(19.dp),
                    )
                    Text(
                      text = pill.label,
                      style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                      color = pill.labelTint ?: palette.lcdTextPrimary,
                      maxLines = 1,
                    )
                  }
                }
              }
            }

            // Section label ("更多选项" equivalent)
            Text(
              text = "更多工具",
              style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Medium),
              color = palette.lcdTextPrimary.copy(alpha = 0.85f),
              modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )

            // Clean, airy, hairline-divided category rows
            Column(modifier = Modifier.fillMaxWidth()) {
              categories.forEachIndexed { idx, cat ->
                MinimalListRow(
                  icon = cat.icon,
                  iconTint = cat.iconTint,
                  title = cat.title,
                  subtitle = cat.subtitle,
                  subtitleColor = linkBlue,
                  showChevron = true,
                  onClick = { onSelectCategoryName(cat.id.name) },
                  modifier = Modifier.testTag(cat.testTag),
                )
                if (idx < categories.lastIndex) {
                  HorizontalDivider(
                    color = hairline,
                    thickness = 0.8.dp,
                    modifier = Modifier.padding(start = 64.dp, end = 20.dp),
                  )
                }
              }
            }
          } else {
            // Instant live search across all sub-tools + ask AI fallback
            Spacer(Modifier.height(14.dp))
            Text(
              text = if (searchResults.isNotEmpty()) "匹配工具 (${searchResults.size})" else "没有找到完全匹配的工具",
              style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
              color = palette.lcdTextSecondary,
              modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
            Column(modifier = Modifier.fillMaxWidth()) {
              searchResults.forEach { tool ->
                MinimalListRow(
                  icon = tool.icon,
                  iconTint = tool.iconTint,
                  title = tool.title,
                  subtitle = tool.subtitle,
                  subtitleColor = linkBlue,
                  showChevron = true,
                  onClick = {
                    focusManager.clearFocus()
                    tool.onOpen()
                  },
                  modifier = if (tool.testTag != null) Modifier.testTag(tool.testTag) else Modifier,
                )
                HorizontalDivider(
                  color = hairline,
                  thickness = 0.8.dp,
                  modifier = Modifier.padding(start = 64.dp, end = 20.dp),
                )
              }

              MinimalListRow(
                icon = Icons.Rounded.AutoAwesome,
                iconTint = linkBlue,
                title = "让土拨鼠 AI 帮我处理",
                subtitle = "「${searchQuery.trim()}」",
                subtitleColor = linkBlue,
                showChevron = true,
                onClick = {
                  val prompt = searchQuery.trim()
                  searchQuery = ""
                  focusManager.clearFocus()
                  onOpenAiWithPrompt(prompt)
                },
                modifier = Modifier.testTag("home_search_ask_ai_row"),
              )
            }
          }
        }
      } else {
        // --- DRILL-DOWN LEVEL 2: Sub-tools list for selected category ---
        val entry = categories.firstOrNull { it.id == activeCategory } ?: categories.first()
        Column(
          modifier =
            Modifier.fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(bottom = 32.dp),
        ) {
          // Subtle top drag handle + minimalist back header
          Box(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier =
                Modifier.width(38.dp)
                  .height(4.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .background(if (palette.isDarkLcd) palette.lcdDivider else Color(0xFFD5D9E0)),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = { onSelectCategoryName(null) },
              modifier = Modifier.testTag("category_back_btn"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "返回首页",
                tint = palette.lcdTextPrimary,
              )
            }
            Text(
              text = "全部工具",
              style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
              ),
              color = palette.lcdTextSecondary,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = { onOpenAiVoice() },
              modifier = Modifier.testTag("category_voice_btn"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = "语音打开工具",
                tint = palette.lcdTextSecondary,
                modifier = Modifier.size(22.dp),
              )
            }
          }

          // Themed Marmot mascot hero card matching the category pastel background seamlessly
          val bannerBg = if (palette.isDarkLcd) entry.id.bannerBgDark else entry.id.bannerBgLight
          val bannerBorder =
            if (palette.isDarkLcd) entry.iconTint.copy(alpha = 0.24f)
            else entry.iconTint.copy(alpha = 0.14f)
          val previewPainter =
            if (LocalInspectionMode.current) painterResource(entry.id.mascotDrawable) else null

          Surface(
            onClick = {
              onOpenAiWithPrompt("帮我看看「${entry.title}」相关功能怎么用或有什么待办")
            },
            shape = RoundedCornerShape(24.dp),
            color = bannerBg,
            border = BorderStroke(1.dp, bannerBorder),
            modifier =
              Modifier.fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .testTag("category_mascot_hero"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = entry.iconTint.copy(alpha = if (palette.isDarkLcd) 0.22f else 0.12f),
                ) {
                  Text(
                    text = entry.id.mascotRole,
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontSize = 11.5.sp,
                      fontWeight = FontWeight.SemiBold,
                      letterSpacing = 0.2.sp,
                    ),
                    color = entry.iconTint,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
                Text(
                  text = entry.title,
                  style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                  ),
                  color = palette.lcdTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = entry.id.mascotTagline,
                  style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                  ),
                  color = palette.lcdTextSecondary,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "共 ${entry.subTools.size} 个子工具",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                  ),
                  color = linkBlue,
                  maxLines = 1,
                )
              }

              Box(
                modifier =
                  Modifier.size(110.dp)
                    .offset(y = (mascotOffsetY * 0.6f).dp)
                    .clip(RoundedCornerShape(20.dp))
                    .then(
                      if (palette.isDarkLcd) {
                        Modifier.border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
                      } else Modifier
                    ),
                contentAlignment = Alignment.Center,
              ) {
                AsyncImage(
                  model = entry.id.mascotDrawable,
                  contentDescription = "${entry.id.mascotRole}形象",
                  placeholder = previewPainter,
                  error = previewPainter,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              }
            }
          }

          Spacer(Modifier.height(10.dp))
          HorizontalDivider(color = hairline, thickness = 0.8.dp)

          Column(modifier = Modifier.fillMaxWidth()) {
            entry.subTools.forEachIndexed { idx, tool ->
              MinimalListRow(
                icon = tool.icon,
                iconTint = tool.iconTint,
                title = tool.title,
                subtitle = tool.subtitle,
                subtitleColor = linkBlue,
                showChevron = true,
                onClick = tool.onOpen,
                modifier = if (tool.testTag != null) Modifier.testTag(tool.testTag) else Modifier,
              )
              if (idx < entry.subTools.lastIndex) {
                HorizontalDivider(
                  color = hairline,
                  thickness = 0.8.dp,
                  modifier = Modifier.padding(start = 64.dp, end = 20.dp),
                )
              }
            }
          }

          // Helpful discreet AI shortcut at the bottom of each category
          Spacer(Modifier.height(24.dp))
          Surface(
            onClick = {
              onOpenAiWithPrompt("帮我看看「${entry.title}」相关功能怎么用或有什么待办")
            },
            shape = RoundedCornerShape(16.dp),
            color = pillSurface,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(50.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = linkBlue,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "让土拨鼠 AI 帮你快速操作「${entry.title}」",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                color = palette.lcdTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MinimalListRow(
  icon: ImageVector,
  iconTint: Color,
  title: String,
  subtitle: String,
  subtitleColor: Color,
  showChevron: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .padding(horizontal = 20.dp, vertical = 17.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier.size(30.dp),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(25.dp),
      )
    }
    Spacer(Modifier.width(16.dp))
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(
          fontSize = 17.sp,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = (-0.2).sp,
        ),
        color = palette.lcdTextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium.copy(
          fontSize = 14.sp,
          fontWeight = FontWeight.Normal,
        ),
        color = subtitleColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    if (showChevron) {
      Spacer(Modifier.width(8.dp))
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = palette.lcdTextSecondary.copy(alpha = 0.45f),
        modifier = Modifier.size(20.dp),
      )
    }
  }
}
