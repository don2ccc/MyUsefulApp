package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LifeProgressConfig
import com.example.life.LifeBarDimension
import com.example.life.LifeProgressMath
import com.example.life.LifeProgressSnapshot
import com.example.ui.components.RecessedInstrumentWell
import com.example.ui.components.TactileCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularSmallStyle
import com.example.widget.LifeProgressWidgetProvider
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun LifeProgressScreen(
  config: LifeProgressConfig,
  onSaveConfig: (LifeProgressConfig) -> Unit,
) {
  val palette = LocalPodPalette.current
  val context = LocalContext.current

  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  LaunchedEffect(Unit) {
    while (true) {
      nowMillis = System.currentTimeMillis()
      delay(1000L)
    }
  }

  val snapshot =
    remember(
      config.birthYear,
      config.birthMonth,
      config.birthDay,
      config.expectedLifespanYears,
      nowMillis,
    ) {
      LifeProgressMath.computeSnapshot(
        birthYear = config.birthYear,
        birthMonth = config.birthMonth,
        birthDay = config.birthDay,
        expectedLifespanYears = config.expectedLifespanYears,
        nowMillis = nowMillis,
      )
    }

  var showBirthDateDialog by remember { mutableStateOf(false) }
  var showLifeGrid by remember { mutableStateOf(true) }
  var widgetStatusNotice by remember { mutableStateOf<String?>(null) }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp)
        .padding(top = 8.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 0. Stitch Hero Readout + Fluorescent Lime Age Pill
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      Column {
        Text(
          text = "已点亮人生",
          style = MaterialTheme.typography.labelSmall,
          color = palette.lcdTextSecondary,
        )
        Text(
          text = snapshot.lifePercentText,
          fontFamily = JetBrainsMonoFamily,
          fontSize = 32.sp,
          fontWeight = FontWeight.ExtraBold,
          color = palette.lcdTextPrimary,
        )
      }
      Box(
        modifier =
          Modifier.clip(RoundedCornerShape(999.dp))
            .background(palette.limeLip)
            .padding(bottom = 2.5.dp),
      ) {
        Text(
          text = String.format(Locale.US, "%.1f 岁", snapshot.livedYearsExact),
          fontFamily = JetBrainsMonoFamily,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Bold,
          color = palette.limeOnColor,
          modifier =
            Modifier.clip(RoundedCornerShape(999.dp))
              .background(palette.limeAccent)
              .padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    }

    // 1. Minimalist Monochrome Progress Card (live mirror of Desktop Widget)
    MonochromeLifeBarCard(
      config = config,
      snapshot = snapshot,
      onToggleDark = { onSaveConfig(config.copy(widgetDarkTheme = !config.widgetDarkTheme)) },
      modifier = Modifier.fillMaxWidth().testTag("life_monochrome_card"),
    )

    // 2. Dimension Mode Switcher (controls both preview card & Android desktop widget)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      LifeBarDimension.entries.forEach { dim ->
        val selected = config.widgetDimension == dim
        Surface(
          color = if (selected) palette.accentPrimary else palette.lcdSurface,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, if (selected) palette.accentPrimary else palette.lcdDivider),
          modifier =
            Modifier.weight(1f)
              .height(48.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable { onSaveConfig(config.copy(widgetDimension = dim)) }
              .testTag("life_dim_${dim.name.lowercase()}"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = dim.label,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = if (selected) palette.lcdBackground else palette.lcdTextPrimary,
            )
          }
        }
      }
    }

    // 3. Key Life Metrics Strip
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      MonochromeStatTile(
        label = "已走过天数",
        value = String.format(Locale.US, "%,d", snapshot.livedDays),
        sub = "${snapshot.livedWeeks} 周",
        modifier = Modifier.weight(1f),
      )
      MonochromeStatTile(
        label = "预计剩余",
        value = String.format(Locale.US, "%,d", snapshot.remainingDays),
        sub = "约 ${(config.expectedLifespanYears - snapshot.livedYearsExact).coerceAtLeast(0.0).toInt()} 年",
        modifier = Modifier.weight(1f),
      )
    }

    // 4. Desktop Widget & Home Pin Controls
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "放到手机桌面",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = palette.lcdTextPrimary,
            )
            Text(
              text = "纯本地计算 · 黑白极简桌面小组件",
              style = MaterialTheme.typography.labelSmall,
              color = palette.lcdTextSecondary,
            )
          }

          Button(
            onClick = {
              widgetStatusNotice = requestPinLifeWidget(context)
            },
            colors =
              ButtonDefaults.buttonColors(
                containerColor = if (palette.isDarkLcd) Color.White else Color(0xFF111111),
                contentColor = if (palette.isDarkLcd) Color(0xFF111111) else Color.White,
              ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.height(48.dp).testTag("life_pin_widget_button"),
          ) {
            Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = "添加小组件",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            )
          }
        }

        if (widgetStatusNotice != null) {
          Text(
            text = widgetStatusNotice!!,
            style = MaterialTheme.typography.labelSmall,
            color = palette.accentPrimary,
          )
        }

        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(palette.lcdBackground)
              .padding(horizontal = 12.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Rounded.PushPin,
              contentDescription = null,
              tint = palette.lcdTextSecondary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "在应用主菜单置顶进度条",
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
              color = palette.lcdTextPrimary,
            )
          }
          Switch(
            checked = config.pinOnHome,
            onCheckedChange = { checked -> onSaveConfig(config.copy(pinOnHome = checked)) },
            colors =
              SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF18181B),
              ),
            modifier = Modifier.testTag("life_pin_home_switch"),
          )
        }
      }
    }

    // 5. Birth Date & Expected Lifespan Configuration
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "出生日期",
              style = MaterialTheme.typography.labelSmall,
              color = palette.lcdTextSecondary,
            )
            Text(
              text = "${config.birthYear} 年 ${config.birthMonth} 月 ${config.birthDay} 日",
              style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
              color = palette.lcdTextPrimary,
            )
          }
          OutlinedButton(
            onClick = { showBirthDateDialog = true },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.height(48.dp).testTag("life_edit_birthdate_button"),
          ) {
            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("修改生日")
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "预估寿命",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = palette.lcdTextPrimary,
            )
            Text(
              text = "${config.expectedLifespanYears} 岁",
              style = TabularSmallStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
              color = palette.lcdTextPrimary,
            )
          }

          Slider(
            value = config.expectedLifespanYears.toFloat(),
            onValueChange = { raw ->
              onSaveConfig(config.copy(expectedLifespanYears = raw.roundToInt().coerceIn(40, 115)))
            },
            valueRange = 40f..115f,
            colors =
              SliderDefaults.colors(
                thumbColor = if (palette.isDarkLcd) Color.White else Color(0xFF111111),
                activeTrackColor = if (palette.isDarkLcd) Color.White else Color(0xFF111111),
              ),
            modifier = Modifier.testTag("life_lifespan_slider"),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(75, 80, 85, 90, 100).forEach { presetAge ->
              val active = config.expectedLifespanYears == presetAge
              Surface(
                color =
                  if (active) (if (palette.isDarkLcd) Color.White else Color(0xFF111111))
                  else palette.lcdBackground,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.lcdDivider),
                modifier =
                  Modifier.weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSaveConfig(config.copy(expectedLifespanYears = presetAge)) },
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = "${presetAge}岁",
                    style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                    color =
                      if (active) (if (palette.isDarkLcd) Color(0xFF111111) else Color.White)
                      else palette.lcdTextPrimary,
                  )
                }
              }
            }
          }
        }
      }
    }

    // 6. Collapsible Year-by-Year Memento Grid (10 years per row)
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .height(48.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable { showLifeGrid = !showLifeGrid },
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "人生刻度方阵（1 格 = 1 年）",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = palette.lcdTextPrimary,
            )
            Text(
              text = "已走过 ${snapshot.completedYearsCount} 年 / 设定 ${config.expectedLifespanYears} 年",
              style = MaterialTheme.typography.labelSmall,
              color = palette.lcdTextSecondary,
            )
          }
          Icon(
            imageVector = if (showLifeGrid) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = "展开或收起人生方阵",
            tint = palette.lcdTextSecondary,
          )
        }

        AnimatedVisibility(visible = showLifeGrid) {
          LifeYearsMatrix(
            completedYears = snapshot.completedYearsCount,
            totalYears = config.expectedLifespanYears,
            isDark = config.widgetDarkTheme,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
          )
        }
      }
    }

    // 7. Time-Scale Color-Blocked Bars & Milestone Countdowns (Stitch)
    StitchTimeScalesAndMilestones(config = config, snapshot = snapshot, nowMillis = nowMillis)

    Spacer(Modifier.height(6.dp))
  }

  if (showBirthDateDialog) {
    BirthDatePickerDialog(
      initialYear = config.birthYear,
      initialMonth = config.birthMonth,
      initialDay = config.birthDay,
      onDismiss = { showBirthDateDialog = false },
      onConfirm = { y, m, d ->
        showBirthDateDialog = false
        onSaveConfig(config.copy(birthYear = y, birthMonth = m, birthDay = d))
      },
    )
  }
}

@Composable
fun MonochromeLifeBarCard(
  config: LifeProgressConfig,
  snapshot: LifeProgressSnapshot,
  onToggleDark: (() -> Unit)? = null,
  onClickCard: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val bgColor = if (config.widgetDarkTheme) Color(0xFF0B0B0D) else Color(0xFFFAFAFA)
  val borderColor = if (config.widgetDarkTheme) Color(0xFF27272A) else Color(0xFFE0E0E0)
  val fgColor = if (config.widgetDarkTheme) Color.White else Color(0xFF111111)
  val mutedColor = if (config.widgetDarkTheme) Color(0xFFA1A1AA) else Color(0xFF71717A)
  val trackColor = if (config.widgetDarkTheme) Color(0xFF27272A) else Color(0xFFE6E6E6)

  val showToday = config.widgetDimension == LifeBarDimension.ALL || config.widgetDimension == LifeBarDimension.TODAY
  val showYear = config.widgetDimension == LifeBarDimension.ALL || config.widgetDimension == LifeBarDimension.YEAR
  val showLife = config.widgetDimension == LifeBarDimension.ALL || config.widgetDimension == LifeBarDimension.LIFE

  Surface(
    color = bgColor,
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, borderColor),
    modifier =
      modifier.then(
        if (onClickCard != null) Modifier.clip(RoundedCornerShape(18.dp)).clickable(onClick = onClickCard)
        else Modifier
      ),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (onToggleDark != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "PROGRESS · 纯本地计算",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = mutedColor,
          )
          IconButton(
            onClick = onToggleDark,
            modifier = Modifier.testTag("life_theme_toggle_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Contrast,
              contentDescription = "切换黑白反转配色",
              tint = fgColor,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      if (showToday) {
        MinimalProgressRow(
          title = "TODAY · 今日",
          meta = snapshot.todayRemainingText,
          percentText = snapshot.todayPercentText,
          progress = snapshot.todayProgress,
          fgColor = fgColor,
          mutedColor = mutedColor,
          trackColor = trackColor,
        )
      }
      if (showYear) {
        MinimalProgressRow(
          title = "YEAR · 今年",
          meta = "${snapshot.yearDayIndex}/${snapshot.yearTotalDays}d",
          percentText = snapshot.yearPercentText,
          progress = snapshot.yearProgress,
          fgColor = fgColor,
          mutedColor = mutedColor,
          trackColor = trackColor,
        )
      }
      if (showLife) {
        MinimalProgressRow(
          title = "LIFE · 人生",
          meta = "${snapshot.completedYearsCount}/${snapshot.expectedLifespanYears}岁",
          percentText = snapshot.lifePercentText,
          progress = snapshot.lifeProgress,
          fgColor = fgColor,
          mutedColor = mutedColor,
          trackColor = trackColor,
        )
      }
    }
  }
}

@Composable
private fun MinimalProgressRow(
  title: String,
  meta: String,
  percentText: String,
  progress: Float,
  fgColor: Color,
  mutedColor: Color,
  trackColor: Color,
) {
  Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          fontFamily = JetBrainsMonoFamily,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.Bold,
          color = fgColor,
        )
        Text(
          text = meta,
          fontFamily = JetBrainsMonoFamily,
          fontSize = 10.sp,
          color = mutedColor,
        )
      }
      Text(
        text = percentText,
        fontFamily = JetBrainsMonoFamily,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = fgColor,
      )
    }

    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(7.dp)
          .clip(RoundedCornerShape(3.5.dp))
          .background(trackColor),
    ) {
      Box(
        modifier =
          Modifier.fillMaxHeight()
            .fillMaxWidth(fraction = progress.coerceIn(0.005f, 1f))
            .clip(RoundedCornerShape(3.5.dp))
            .background(fgColor),
      )
    }
  }
}

@Composable
private fun MonochromeStatTile(
  label: String,
  value: String,
  sub: String,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  Surface(
    color = palette.lcdSurface,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, palette.lcdDivider),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = palette.lcdTextSecondary,
      )
      Text(
        text = value,
        fontFamily = JetBrainsMonoFamily,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        color = palette.lcdTextPrimary,
      )
      Text(
        text = sub,
        style = MaterialTheme.typography.labelSmall,
        color = palette.lcdTextSecondary,
      )
    }
  }
}

@Composable
private fun LifeYearsMatrix(
  completedYears: Int,
  totalYears: Int,
  isDark: Boolean,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  val rows = (totalYears + 9) / 10
  // Refined calm color swatches matching the unified minimalist palette
  val swatchPalette =
    remember(palette) {
      listOf(
        palette.accentPrimary,      // Refined Sky Blue (or theme accent)
        palette.accentSecondary,    // Muted Sage Teal
        Color(0xFF4764A8),          // Dusty Periwinkle
        Color(0xFF6B539B),          // Soft Lavender Slate
        palette.accentWarning,      // Warm Soft Ochre
        Color(0xFFD16A5E),          // Muted Coral Rose
        palette.lcdTextPrimary,     // Clean Charcoal Ink
      )
    }
  var selectedSwatchIdx by remember { mutableIntStateOf(0) }
  val emptyFill = if (palette.isDarkLcd) Color(0xFF222938) else Color(0xFFE8ECF2)

  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
    RecessedInstrumentWell(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        for (r in 0 until rows) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            for (c in 0 until 10) {
              val yearIdx = r * 10 + c
              if (yearIdx < totalYears) {
                val isLived = yearIdx < completedYears
                val isCurrent = yearIdx == completedYears
                val cellColor =
                  when {
                    isCurrent -> swatchPalette[selectedSwatchIdx]
                    isLived -> swatchPalette[(yearIdx * 3 + r) % swatchPalette.size]
                    else -> emptyFill
                  }
                Box(
                  modifier =
                    Modifier.weight(1f)
                      .height(22.dp)
                      .clip(RoundedCornerShape(5.dp))
                      .background(cellColor)
                      .then(
                        if (isCurrent) {
                          Modifier.border(2.dp, palette.inverseSurface, RoundedCornerShape(5.dp))
                        } else {
                          Modifier
                        }
                      ),
                )
              } else {
                Spacer(Modifier.weight(1f))
              }
            }
          }
        }
      }
    }

    // Current-year swatch selector bar
    RecessedInstrumentWell(cornerRadius = 12.dp, modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "第 ${completedYears + 1} 年色块",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = palette.lcdTextPrimary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          swatchPalette.forEachIndexed { idx, color ->
            Box(
              modifier =
                Modifier.size(20.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .background(color)
                  .then(
                    if (idx == selectedSwatchIdx) {
                      Modifier.border(2.dp, palette.inverseSurface, RoundedCornerShape(999.dp))
                    } else {
                      Modifier.border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                    }
                  )
                  .clickable { selectedSwatchIdx = idx },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StitchTimeScalesAndMilestones(
  config: LifeProgressConfig,
  snapshot: LifeProgressSnapshot,
  nowMillis: Long,
) {
  val palette = LocalPodPalette.current
  val cal = remember(nowMillis) { Calendar.getInstance().apply { timeInMillis = nowMillis } }
  val curYear = cal.get(Calendar.YEAR)
  val curMonth = cal.get(Calendar.MONTH) + 1
  val curDayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
  val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
  val monthFraction = (curDayOfMonth.toFloat() / daysInMonth.toFloat()).coerceIn(0f, 1f)

  val rawDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sun=1..Sat=7
  val isoDayOfWeek = if (rawDayOfWeek == Calendar.SUNDAY) 7 else rawDayOfWeek - 1
  val weekFraction = (isoDayOfWeek.toFloat() / 7f).coerceIn(0f, 1f)

  // Next birthday countdown
  val nextBirthdayCal =
    remember(config.birthMonth, config.birthDay, curYear, nowMillis) {
      val candidate = Calendar.getInstance().apply {
        clear()
        set(curYear, (config.birthMonth - 1).coerceIn(0, 11), config.birthDay.coerceIn(1, 28), 0, 0, 0)
      }
      if (candidate.timeInMillis <= nowMillis) {
        candidate.set(Calendar.YEAR, curYear + 1)
      }
      candidate
    }
  val daysToBirthday = ((nextBirthdayCal.timeInMillis - nowMillis) / 86_400_000L).coerceAtLeast(0L)
  val nextAge = nextBirthdayCal.get(Calendar.YEAR) - config.birthYear

  val nextNewYearCal =
    remember(curYear) {
      Calendar.getInstance().apply {
        clear()
        set(curYear + 1, Calendar.JANUARY, 1, 0, 0, 0)
      }
    }
  val daysToNewYear = ((nextNewYearCal.timeInMillis - nowMillis) / 86_400_000L).coerceAtLeast(0L)

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Text(
      text = "时间刻度",
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
      color = palette.lcdTextPrimary,
    )
    TactileCard(modifier = Modifier.fillMaxWidth()) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ColorScaleRow(
          label = "今年 ($curYear)",
          meta = "${snapshot.yearDayIndex} / ${snapshot.yearTotalDays} 天 · ${snapshot.yearPercentText}",
          fraction = snapshot.yearProgress,
          barColor = palette.accentPrimary,
        )
        ColorScaleRow(
          label = "本月 (${curMonth}月)",
          meta = "$curDayOfMonth / $daysInMonth 天 · ${LifeProgressMath.formatPercent(monthFraction, 1)}",
          fraction = monthFraction,
          barColor = palette.accentSecondary,
        )
        ColorScaleRow(
          label = "本周",
          meta = "$isoDayOfWeek / 7 天 · ${LifeProgressMath.formatPercent(weekFraction, 1)}",
          fraction = weekFraction,
          barColor = palette.accentWarning,
        )
      }
    }

    Text(
      text = "里程碑倒数",
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
      color = palette.lcdTextPrimary,
    )
    TactileCard(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "下个整岁生日",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.lcdTextPrimary,
          )
          Text(
            text = "${nextBirthdayCal.get(Calendar.YEAR)} 年 ${config.birthMonth} 月 ${config.birthDay} 日 · $nextAge 岁",
            style = MaterialTheme.typography.labelSmall,
            color = palette.lcdTextSecondary,
          )
        }
        Text(
          text = "$daysToBirthday 天",
          fontFamily = JetBrainsMonoFamily,
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold,
          color = palette.accentPrimary,
        )
      }
    }
    TactileCard(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "距 ${curYear + 1} 新年",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.lcdTextPrimary,
          )
          Text(
            text = "新的一年即将开启",
            style = MaterialTheme.typography.labelSmall,
            color = palette.lcdTextSecondary,
          )
        }
        Text(
          text = "$daysToNewYear 天",
          fontFamily = JetBrainsMonoFamily,
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold,
          color = palette.accentSecondary,
        )
      }
    }
  }
}

@Composable
private fun ColorScaleRow(
  label: String,
  meta: String,
  fraction: Float,
  barColor: Color,
) {
  val palette = LocalPodPalette.current
  Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = palette.lcdTextPrimary,
      )
      Text(
        text = meta,
        fontFamily = JetBrainsMonoFamily,
        fontSize = 10.5.sp,
        color = palette.lcdTextSecondary,
      )
    }
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(8.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(palette.surfaceRecessed),
    ) {
      Box(
        modifier =
          Modifier.fillMaxHeight()
            .fillMaxWidth(fraction = fraction.coerceIn(0.02f, 1f))
            .clip(RoundedCornerShape(999.dp))
            .background(barColor),
      )
    }
  }
}

@Composable
private fun BirthDatePickerDialog(
  initialYear: Int,
  initialMonth: Int,
  initialDay: Int,
  onDismiss: () -> Unit,
  onConfirm: (Int, Int, Int) -> Unit,
) {
  var yearText by remember { mutableStateOf(initialYear.toString()) }
  var month by remember { mutableIntStateOf(initialMonth) }
  var day by remember { mutableIntStateOf(initialDay) }

  val parsedYear = yearText.toIntOrNull()?.coerceIn(1920, 2025) ?: initialYear
  val maxDay =
    remember(parsedYear, month) {
      Calendar.getInstance().apply {
        clear()
        set(parsedYear, month - 1, 1)
      }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
  val safeDay = day.coerceIn(1, maxDay)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("设置出生日期", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = yearText,
          onValueChange = { input ->
            if (input.length <= 4 && input.all { it.isDigit() }) {
              yearText = input
            }
          },
          singleLine = true,
          label = { Text("出生年份 (1920–2025)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth().testTag("birth_year_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("月份", style = MaterialTheme.typography.bodyMedium)
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { month = if (month <= 1) 12 else month - 1 }) {
              Icon(Icons.Rounded.Remove, contentDescription = "减小月份")
            }
            Text(
              text = "${month} 月",
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp),
            )
            IconButton(onClick = { month = if (month >= 12) 1 else month + 1 }) {
              Icon(Icons.Rounded.Add, contentDescription = "增大月份")
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("日期", style = MaterialTheme.typography.bodyMedium)
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { day = if (safeDay <= 1) maxDay else safeDay - 1 }) {
              Icon(Icons.Rounded.Remove, contentDescription = "减小日期")
            }
            Text(
              text = "${safeDay} 日",
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp),
            )
            IconButton(onClick = { day = if (safeDay >= maxDay) 1 else safeDay + 1 }) {
              Icon(Icons.Rounded.Add, contentDescription = "增大日期")
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = { onConfirm(parsedYear, month, safeDay) }) {
        Text("保存")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("取消")
      }
    },
  )
}

private fun requestPinLifeWidget(context: Context): String {
  LifeProgressWidgetProvider.updateAllWidgets(context)
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    val manager = AppWidgetManager.getInstance(context)
    val provider = ComponentName(context, LifeProgressWidgetProvider::class.java)
    if (manager.isRequestPinAppWidgetSupported) {
      val requested = manager.requestPinAppWidget(provider, null, null)
      if (requested) {
        return "已请求系统添加「人生进度条」微件到桌面，请在系统弹窗确认。"
      }
    }
  }
  return "请长按手机桌面空白处 -> 微件/小组件 -> 选择「Marmot Kit · 人生进度条」添加。"
}
