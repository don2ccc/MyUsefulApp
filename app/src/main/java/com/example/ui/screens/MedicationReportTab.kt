package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DailyAdherencePoint
import com.example.data.MedicationAnalytics
import com.example.data.MedicationIntakeLogEntity
import com.example.data.MedicationIntakeStatus
import com.example.data.MedicationPlanEntity
import com.example.ui.components.RecessedInstrumentWell
import com.example.ui.components.TactileCard
import com.example.ui.components.TactileChip
import com.example.ui.components.TactileIconBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularMediumStyle
import com.example.ui.theme.TabularSmallStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MedicationReportTab(
  plans: List<MedicationPlanEntity>,
  logs: List<MedicationIntakeLogEntity>,
  windowDays: Int,
  onSelectWindow: (Int) -> Unit,
  onDeleteLog: (Long) -> Unit,
) {
  val palette = LocalPodPalette.current
  val report =
    remember(plans, logs, windowDays) {
      MedicationAnalytics.computeAdherenceReport(plans = plans, logs = logs, windowDays = windowDays)
    }
  val dateTimeFmt = remember { SimpleDateFormat("MM/dd HH:mm", Locale.US) }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("med_report_list"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Window switcher
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "依从性监控报表",
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          color = palette.lcdTextPrimary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          TactileChip(
            label = "近 7 天",
            selected = windowDays == 7,
            onClick = { onSelectWindow(7) },
            modifier = Modifier.testTag("med_report_7d"),
          )
          TactileChip(
            label = "近 30 天",
            selected = windowDays == 30,
            onClick = { onSelectWindow(30) },
            modifier = Modifier.testTag("med_report_30d"),
          )
        }
      }
    }

    // 3 KPI metric wells
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ReportKpiTile(
          label = "按时服药率",
          value = if (report.totalExpected > 0) "${report.adherencePercent}%" else "—",
          accent =
            when {
              report.totalExpected == 0 -> palette.lcdTextPrimary
              report.adherencePercent >= 80 -> palette.accentPositive
              else -> palette.accentWarning
            },
          modifier = Modifier.weight(1f),
        )
        ReportKpiTile(
          label = "已服 / 应服",
          value = "${report.totalTaken}/${report.totalExpected}",
          accent = palette.accentPrimary,
          modifier = Modifier.weight(1f),
        )
        ReportKpiTile(
          label = "连续达标",
          value = "${report.streakDays}天",
          accent = palette.lcdTextPrimary,
          modifier = Modifier.weight(1f),
        )
      }
    }

    // Trend Bar Chart
    item {
      TactileCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "每日服药完成率趋势",
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Bold,
              color = palette.lcdTextPrimary,
            )
            Text(
              text = "虚线为 80% 达标线",
              fontSize = 10.5.sp,
              color = palette.lcdTextSecondary,
            )
          }

          RecessedInstrumentWell(
            cornerRadius = 14.dp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
          ) {
            AdherenceBarChart(
              points = report.dailyPoints,
              modifier = Modifier.fillMaxWidth().height(136.dp).padding(horizontal = 6.dp, vertical = 8.dp),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            LegendDot(palette.accentPositive, "达标 (≥80%)")
            LegendDot(palette.accentWarning, "需留意 (<80%)")
            LegendDot(palette.lcdTextSecondary.copy(alpha = 0.35f), "无计划")
          }

          if (report.totalMissed > 0 || report.totalSkipped > 0) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(palette.tertiaryContainer.copy(alpha = 0.85f))
                  .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
              Text(
                text = "统计期内漏服 ${report.totalMissed} 次，主动跳过 ${report.totalSkipped} 次。建议开启系统通知并保持固定服药时段。",
                fontSize = 11.sp,
                color = palette.accentWarning,
                lineHeight = 16.sp,
              )
            }
          }
        }
      }
    }

    // Per-medication breakdown
    if (report.byMedication.isNotEmpty()) {
      item {
        Text(
          text = "各药品依从明细",
          fontSize = 13.5.sp,
          fontWeight = FontWeight.Bold,
          color = palette.lcdTextPrimary,
          modifier = Modifier.padding(top = 4.dp),
        )
      }

      items(report.byMedication, key = { "plan_${it.plan.id}" }) { row ->
        val barColor =
          when {
            row.expectedCount == 0 -> palette.lcdDivider
            row.ratePercent >= 80 -> palette.accentPrimary
            else -> palette.accentWarning
          }
        TactileCard(shape = RoundedCornerShape(16.dp), lipHeight = 2.dp, modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                TactileIconBadge(
                  icon = Icons.Rounded.Medication,
                  faceColor = if (row.isLowStock) palette.tertiaryContainer else palette.surfaceRecessed,
                  lipColor = if (row.isLowStock) palette.tertiaryLip else palette.lipNeutral,
                  iconTint = if (row.isLowStock) palette.accentWarning else palette.accentPrimary,
                  size = 34.dp,
                  cornerRadius = 10.dp,
                  iconSize = 17.dp,
                )
                Column {
                  Text(
                    text = row.plan.name,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.lcdTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${row.plan.conditionTag} · ${row.takenCount}/${row.expectedCount} 次",
                    fontSize = 11.sp,
                    color = palette.lcdTextSecondary,
                  )
                }
              }

              Text(
                text = if (row.expectedCount > 0) "${row.ratePercent}%" else "—",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (row.expectedCount > 0 && row.ratePercent < 80) palette.accentWarning else palette.lcdTextPrimary,
              )
            }

            RecessedInstrumentWell(cornerRadius = 999.dp, modifier = Modifier.fillMaxWidth().height(8.dp)) {
              Box(
                modifier =
                  Modifier.fillMaxWidth((row.ratePercent / 100f).coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor),
              )
            }

            if (row.isLowStock && row.estimatedDaysLeft != null) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.WarningAmber,
                  contentDescription = null,
                  tint = palette.accentWarning,
                  modifier = Modifier.size(13.dp),
                )
                Text(
                  text = "余量偏低：预计还能服用约 ${row.estimatedDaysLeft} 天，请及时备药",
                  fontSize = 11.sp,
                  color = palette.accentWarning,
                  fontWeight = FontWeight.Medium,
                )
              }
            }
          }
        }
      }
    }

    // Recent intake history
    item {
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(Icons.Rounded.History, contentDescription = null, tint = palette.lcdTextSecondary, modifier = Modifier.size(16.dp))
        Text(
          text = "最近打卡记录 (${logs.size})",
          fontSize = 13.5.sp,
          fontWeight = FontWeight.Bold,
          color = palette.lcdTextPrimary,
        )
      }
    }

    if (logs.isEmpty()) {
      item {
        Text(
          text = "完成服药打卡后，每一次记录都会汇集在这里形成完整档案。",
          fontSize = 12.sp,
          color = palette.lcdTextSecondary,
          modifier = Modifier.padding(vertical = 8.dp),
        )
      }
    } else {
      items(logs.take(25), key = { "log_${it.id}" }) { log ->
        val isTaken = log.status == MedicationIntakeStatus.TAKEN
        TactileCard(shape = RoundedCornerShape(14.dp), lipHeight = 2.dp, modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = if (isTaken) Icons.Rounded.CheckCircle else Icons.Rounded.RemoveCircleOutline,
              contentDescription = null,
              tint = if (isTaken) palette.accentPositive else palette.lcdTextSecondary,
              modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${log.planNameSnapshot} · ${log.dosageSnapshot}",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.lcdTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${log.dateKey} ${log.scheduledTimeText} · 打卡 ${dateTimeFmt.format(Date(log.takenAtMillis))}" +
                  if (log.note.isNotBlank()) " · ${log.note}" else "",
                style = TabularSmallStyle.copy(fontSize = 10.5.sp),
                color = palette.lcdTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            IconButton(onClick = { onDeleteLog(log.id) }) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "删除记录",
                tint = palette.lcdTextSecondary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }

    item { Spacer(Modifier.height(78.dp)) }
  }
}

@Composable
private fun ReportKpiTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  TactileCard(shape = RoundedCornerShape(16.dp), lipHeight = 2.dp, modifier = modifier) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Text(
        text = value,
        style = TabularMediumStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
        color = accent,
        maxLines = 1,
      )
      Text(
        text = label,
        fontSize = 10.5.sp,
        color = palette.lcdTextSecondary,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun AdherenceBarChart(
  points: List<DailyAdherencePoint>,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  val goodColor = palette.accentPositive
  val warnColor = palette.accentWarning
  val trackColor = palette.lcdDivider.copy(alpha = 0.55f)
  val targetLineColor = palette.accentPrimary.copy(alpha = 0.45f)

  Column(modifier = modifier) {
    Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
      if (points.isEmpty()) return@Canvas
      val count = points.size
      val gap = if (count <= 7) 12.dp.toPx() else 3.dp.toPx()
      val totalGap = gap * (count - 1).coerceAtLeast(0)
      val barWidth = ((size.width - totalGap) / count.coerceAtLeast(1)).coerceAtLeast(3.dp.toPx())
      val chartHeight = size.height

      // 80% target dashed guide line
      val targetY = chartHeight * (1f - 0.8f)
      drawLine(
        color = targetLineColor,
        start = Offset(0f, targetY),
        end = Offset(size.width, targetY),
        strokeWidth = 1.2.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
      )

      points.forEachIndexed { idx, point ->
        val left = idx * (barWidth + gap)
        // Background track
        drawRoundRect(
          color = trackColor,
          topLeft = Offset(left, 0f),
          size = Size(barWidth, chartHeight),
          cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        )

        if (point.expectedCount > 0) {
          val fraction = (point.ratePercent / 100f).coerceIn(0.06f, 1f)
          val fillH = chartHeight * fraction
          drawRoundRect(
            color = if (point.ratePercent >= 80) goodColor else warnColor,
            topLeft = Offset(left, chartHeight - fillH),
            size = Size(barWidth, fillH),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
          )
        }
      }
    }

    if (points.size <= 7) {
      Spacer(Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        points.forEach { point ->
          Text(
            text = point.shortLabel,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.5.sp,
            color = palette.lcdTextSecondary,
          )
        }
      }
    } else if (points.isNotEmpty()) {
      Spacer(Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(points.first().shortLabel, fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, color = palette.lcdTextSecondary)
        Text(points[points.size / 2].shortLabel, fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, color = palette.lcdTextSecondary)
        Text(points.last().shortLabel, fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, color = palette.lcdTextSecondary)
      }
    }
  }
}

@Composable
private fun LegendDot(color: Color, label: String) {
  val palette = LocalPodPalette.current
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Box(
      modifier =
        Modifier.size(8.dp)
          .clip(RoundedCornerShape(3.dp))
          .background(color),
    )
    Text(label, fontSize = 10.5.sp, color = palette.lcdTextSecondary)
  }
}
