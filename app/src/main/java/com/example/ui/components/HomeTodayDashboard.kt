package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CarCareAdvisor
import com.example.data.CarDueSeverity
import com.example.data.CareDueStatus
import com.example.data.DoseDisplayStatus
import com.example.data.LoveCareMath
import com.example.data.MedicationAnalytics
import com.example.data.PantryMath
import com.example.data.PodSettingsState
import com.example.life.LifeProgressSnapshot
import com.example.sensors.OutdoorTelemetryState
import com.example.ui.screens.MonochromeLifeBarCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularDisplayStyle
import com.example.viewmodel.HealthBranch
import com.example.viewmodel.HomeViewMode
import com.example.viewmodel.PantryBranch
import com.example.viewmodel.PodMainUiState
import com.example.viewmodel.PodScreen
import java.util.Locale

private data class QuickVoiceAction(
  val label: String,
  val icon: ImageVector,
  val prompt: String?,
)

@Composable
fun HomeTodayDashboard(
  uiState: PodMainUiState,
  outdoorState: OutdoorTelemetryState,
  settings: PodSettingsState,
  lifeSnapshot: LifeProgressSnapshot,
  toolCount: Int,
  onOpenScreen: (PodScreen) -> Unit,
  onOpenOutdoorPage: (com.example.viewmodel.OutdoorPage) -> Unit,
  onOpenHealthBranch: (HealthBranch) -> Unit,
  onOpenPantryBranch: (PantryBranch) -> Unit,
  onOpenAiWithPrompt: (String?) -> Unit,
  onOpenAiVoice: () -> Unit,
  onSwitchToTools: () -> Unit,
) {
  val palette = LocalPodPalette.current

  val medProfile = uiState.medication.selectedProfile
  val medPlans = uiState.medication.plans
  val medLogs = uiState.medication.logs
  val medToday =
    remember(medProfile, medPlans, medLogs) {
      if (medProfile == null) emptyList()
      else MedicationAnalytics.buildDaySchedule(medPlans.filter { it.profileId == medProfile.id }, medLogs)
    }
  val medTaken = medToday.count { it.status == DoseDisplayStatus.TAKEN }

  val careItems = uiState.medication.careItems
  val careDueItems =
    remember(careItems) {
      careItems.filter { item ->
        val s = LoveCareMath.dueStatusOf(item)
        s == CareDueStatus.OVERDUE || s == CareDueStatus.DUE_TODAY
      }
    }

  val pantryItems = uiState.pantry.items
  val pantryRecipes = uiState.pantry.recipes
  val pantryOverview = remember(pantryItems) { PantryMath.computeOverview(pantryItems) }
  val readyRecipeCount =
    remember(pantryRecipes, pantryItems) {
      pantryRecipes.count { PantryMath.matchRecipeWithPantry(it, pantryItems).isAllReady }
    }

  val selectedVehicle = uiState.carCare.selectedVehicle
  val carAlerts =
    remember(selectedVehicle, uiState.carCare.logs) {
      if (selectedVehicle == null) 0
      else {
        CarCareAdvisor.assessDueItems(selectedVehicle, uiState.carCare.logs)
          .count { it.severity != CarDueSeverity.GOOD }
      }
    }

  val quickActions =
    remember {
      listOf(
        QuickVoiceAction("语音快录", Icons.Rounded.Mic, null),
        QuickVoiceAction("录食材", Icons.Rounded.Kitchen, "帮我整理刚买的食材放入冰箱"),
        QuickVoiceAction("今晚吃啥", Icons.Rounded.AutoAwesome, "看看我冰箱里现在有什么食材，尤其是快过期的，推荐今天做什么菜"),
        QuickVoiceAction("记保养", Icons.Rounded.DirectionsCar, "帮我记录一笔爱车保养"),
        QuickVoiceAction("记菜谱", Icons.Rounded.AutoAwesome, "我想口述一道今天做得很好吃的菜，帮我记到家庭菜谱本"),
      )
    }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Editorial Quick Voice Strip (Lime strictly reserved here for primary action!)
    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(vertical = 2.dp),
    ) {
      items(quickActions) { act ->
        val isPrimaryVoice = act.prompt == null
        Box(
          modifier =
            Modifier.height(48.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(if (isPrimaryVoice) palette.limeLip else palette.lipNeutral)
              .padding(bottom = 2.5.dp)
              .clickable {
                if (isPrimaryVoice) onOpenAiVoice() else onOpenAiWithPrompt(act.prompt)
              }
              .testTag(if (isPrimaryVoice) "today_quick_voice_pill" else "today_quick_${act.label}"),
        ) {
          Row(
            modifier =
              Modifier.height(45.5.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (isPrimaryVoice) palette.limeAccent else palette.lcdSurface)
                .border(
                  1.dp,
                  if (isPrimaryVoice) Color.White.copy(alpha = 0.5f) else palette.lcdDivider,
                  RoundedCornerShape(999.dp),
                )
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = act.icon,
              contentDescription = null,
              tint = if (isPrimaryVoice) palette.limeOnColor else palette.accentPrimary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = act.label,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Bold,
              color = if (isPrimaryVoice) palette.limeOnColor else palette.lcdTextPrimary,
              maxLines = 1,
            )
          }
        }
      }
    }

    // 2. Smart Today Priority Stack
    if (medToday.isNotEmpty() || careDueItems.isNotEmpty() || pantryOverview.expiringSoonCount > 0 || pantryOverview.expiredCount > 0) {
      SectionLabelRow(title = "今日焦点", trailing = "需你关注")
    }

    // Priority Card: Medication Schedule Progress
    if (medToday.isNotEmpty()) {
      val progress = medTaken.toFloat() / medToday.size.toFloat()
      val nextPending =
        medToday.firstOrNull {
          it.status == DoseDisplayStatus.OVERDUE ||
            it.status == DoseDisplayStatus.DUE_NOW ||
            it.status == DoseDisplayStatus.UPCOMING
        }
      TactileCard(
        onClick = { onOpenHealthBranch(HealthBranch.MEDICATION) },
        modifier = Modifier.fillMaxWidth().testTag("today_med_hero_card"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            TactileIconBadge(
              icon = Icons.Rounded.Medication,
              faceColor = palette.secondaryContainer,
              lipColor = palette.secondaryLip,
              iconTint = palette.accentSecondary,
              size = 42.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "今日用药进度",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp, fontWeight = FontWeight.Bold),
                color = palette.lcdTextPrimary,
              )
              Text(
                text =
                  if (nextPending != null) {
                    "下一剂 ${nextPending.scheduledTimeText} · ${nextPending.plan.name}"
                  } else {
                    "今日用药已全部打卡"
                  },
                fontSize = 12.sp,
                color = palette.lcdTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = "$medTaken/${medToday.size}",
              style = TabularDisplayStyle.copy(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold),
              color = palette.accentSecondary,
            )
          }
          // Minimal crisp progress bar (no extra nested card!)
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(palette.surfaceRecessed),
          ) {
            Box(
              modifier =
                Modifier.fillMaxWidth(progress.coerceIn(0f, 1f))
                  .height(6.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .background(palette.accentSecondary),
            )
          }
        }
      }
    }

    // Priority Card: Love Care Due Today / Overdue
    if (careDueItems.isNotEmpty()) {
      val first = careDueItems.first()
      TactileCard(
        onClick = { onOpenHealthBranch(HealthBranch.LOVE_CARE) },
        modifier = Modifier.fillMaxWidth().testTag("today_care_hero_card"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(15.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          TactileIconBadge(
            icon = Icons.Rounded.Favorite,
            faceColor = palette.tertiaryContainer,
            lipColor = palette.tertiaryLip,
            iconTint = palette.accentWarning,
            size = 42.dp,
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "爱心关爱 · ${careDueItems.size} 项待办",
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              color = palette.lcdTextPrimary,
            )
            Text(
              text = "${first.personName} · ${first.title}",
              fontSize = 12.sp,
              color = palette.accentWarning,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Icon(
            Icons.Rounded.NorthEast,
            contentDescription = null,
            tint = palette.lcdTextSecondary,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }

    // Priority Card: Pantry Expiry or Ready-to-Cook Recipes
    if (pantryOverview.expiringSoonCount > 0 || pantryOverview.expiredCount > 0 || readyRecipeCount > 0) {
      val hasAlert = pantryOverview.expiredCount > 0 || pantryOverview.expiringSoonCount > 0
      val alertColor =
        when {
          pantryOverview.expiredCount > 0 -> palette.accentDanger
          pantryOverview.expiringSoonCount > 0 -> palette.accentWarning
          else -> palette.accentSecondary
        }
      TactileCard(
        onClick = {
          onOpenPantryBranch(if (hasAlert) PantryBranch.INVENTORY else PantryBranch.RECIPES)
        },
        modifier = Modifier.fillMaxWidth().testTag("today_pantry_hero_card"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(15.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          TactileIconBadge(
            icon = if (hasAlert) Icons.Rounded.WarningAmber else Icons.Rounded.Kitchen,
            faceColor = if (hasAlert) palette.tertiaryContainer else palette.secondaryContainer,
            lipColor = if (hasAlert) palette.tertiaryLip else palette.secondaryLip,
            iconTint = alertColor,
            size = 42.dp,
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text =
                when {
                  pantryOverview.expiredCount > 0 -> "冰箱有 ${pantryOverview.expiredCount} 件已过期"
                  pantryOverview.expiringSoonCount > 0 -> "冰箱有 ${pantryOverview.expiringSoonCount} 件即将到期"
                  else -> "$readyRecipeCount 道拿手菜食材齐全"
                },
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              color = palette.lcdTextPrimary,
            )
            Text(
              text =
                if (readyRecipeCount > 0 && hasAlert) {
                  "当前可做 $readyRecipeCount 道菜谱 · 点此查看或问 AI"
                } else {
                  "在库 ${pantryOverview.totalItems} 项 · 家庭菜谱 ${pantryRecipes.size} 道"
                },
              fontSize = 12.sp,
              color = alertColor,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Icon(
            Icons.Rounded.NorthEast,
            contentDescription = null,
            tint = palette.lcdTextSecondary,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }

    // 3. Asymmetric Bento Live Duo (Compass + Car Care / Workout)
    SectionLabelRow(title = "随身仪表", trailing = "实时状态")

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Left Bento Tile: Live Compass
      TactileCard(
        onClick = { onOpenOutdoorPage(com.example.viewmodel.OutdoorPage.COMPASS) },
        modifier = Modifier.weight(1.25f).testTag("today_compass_bento"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().height(132.dp).padding(14.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "户外罗盘",
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.lcdTextSecondary,
            )
            Icon(
              Icons.Rounded.Explore,
              contentDescription = null,
              tint = palette.accentPrimary,
              modifier = Modifier.size(18.dp),
            )
          }
          Column {
            val deg = outdoorState.azimuthDegrees
            Text(
              text = if (deg != null) "${deg.toInt()}°" else "—°",
              style = TabularDisplayStyle.copy(fontSize = 32.sp, fontWeight = FontWeight.ExtraBold),
              color = palette.lcdTextPrimary,
            )
            val alt = outdoorState.gpsAltitudeMeters ?: outdoorState.baroAltitudeMeters
            Text(
              text =
                if (alt != null) String.format(Locale.US, "海拔 %.0f m", alt)
                else "点击启动 GNSS",
              fontFamily = JetBrainsMonoFamily,
              fontSize = 11.sp,
              color = palette.accentSecondary,
            )
          }
        }
      }

      // Right Bento Tile: Garage or Fitness
      TactileCard(
        onClick = {
          onOpenScreen(if (selectedVehicle != null) PodScreen.CAR_CARE else PodScreen.MUSIC_STUDIO)
        },
        modifier = Modifier.weight(1f).testTag("today_secondary_bento"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().height(132.dp).padding(14.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (selectedVehicle != null) "爱车养护" else "音乐助手",
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.lcdTextSecondary,
            )
            Icon(
              if (selectedVehicle != null) Icons.Rounded.DirectionsCar else Icons.Rounded.MusicNote,
              contentDescription = null,
              tint = if (selectedVehicle != null && carAlerts > 0) palette.accentWarning else palette.accentPrimary,
              modifier = Modifier.size(18.dp),
            )
          }
          Column {
            if (selectedVehicle != null) {
              Text(
                text = if (carAlerts > 0) "$carAlerts 项" else "正常",
                style = TabularDisplayStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold),
                color = if (carAlerts > 0) palette.accentWarning else palette.accentPositive,
              )
              Text(
                text = "${selectedVehicle.currentOdometerKm} km",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = palette.lcdTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            } else {
              Text(
                text = if (uiState.metronome.isPlaying) "${uiState.metronome.bpm}" else "${settings.a4ReferenceHz}",
                style = TabularDisplayStyle.copy(fontSize = 28.sp, fontWeight = FontWeight.ExtraBold),
                color = palette.lcdTextPrimary,
              )
              Text(
                text = if (uiState.metronome.isPlaying) "BPM 运行中" else "Hz 调音基准",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = palette.lcdTextSecondary,
              )
            }
          }
        }
      }
    }

    // 4. Compact Household Quick Entry Trio
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      MiniShortcutCap(
        label = "健康助手",
        icon = Icons.Rounded.Medication,
        tint = palette.accentSecondary,
        onClick = { onOpenScreen(PodScreen.MEDICATION_CARE) },
        modifier = Modifier.weight(1f),
      )
      MiniShortcutCap(
        label = "家庭食库",
        icon = Icons.Rounded.Kitchen,
        tint = palette.accentPositive,
        onClick = { onOpenScreen(PodScreen.PANTRY_CARE) },
        modifier = Modifier.weight(1f),
      )
      MiniShortcutCap(
        label = "锻炼计时",
        icon = Icons.Rounded.FitnessCenter,
        tint = palette.accentWarning,
        onClick = { onOpenScreen(PodScreen.PRODUCTIVITY) },
        modifier = Modifier.weight(1f),
      )
    }

    // 5. Pinned Life Progress Bar (if enabled)
    if (settings.lifeConfig.pinOnHome) {
      MonochromeLifeBarCard(
        config = settings.lifeConfig,
        snapshot = lifeSnapshot,
        onClickCard = { onOpenScreen(PodScreen.LIFE_PROGRESS) },
        modifier = Modifier.fillMaxWidth().testTag("home_pinned_life_bar"),
      )
    }

    // 6. Crisp Jump Banner to Full Tool Matrix
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .border(1.dp, palette.lcdDivider, RoundedCornerShape(16.dp))
          .background(palette.lcdSurface.copy(alpha = 0.65f))
          .clickable { onSwitchToTools() }
          .padding(horizontal = 16.dp, vertical = 14.dp)
          .testTag("today_view_all_tools_btn"),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "浏览全部 $toolCount 项随身工具",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = palette.lcdTextPrimary,
          modifier = Modifier.weight(1f),
        )
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
          contentDescription = null,
          tint = palette.accentPrimary,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun SectionLabelRow(title: String, trailing: String) {
  val palette = LocalPodPalette.current
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp),
      color = palette.lcdTextPrimary,
    )
    Text(
      text = trailing,
      style = MaterialTheme.typography.labelSmall,
      color = palette.lcdTextSecondary,
    )
  }
}

@Composable
private fun MiniShortcutCap(
  label: String,
  icon: ImageVector,
  tint: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  TactileCard(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    lipHeight = 2.5.dp,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(32.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.12f)),
      ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
      }
      Text(
        text = label,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.lcdTextPrimary,
        maxLines = 1,
      )
    }
  }
}
