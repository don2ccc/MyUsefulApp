package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiDraftFormatters
import com.example.ai.AiDraftPayload
import com.example.ai.AiDraftStatus
import com.example.ai.AiPendingAction
import com.example.data.CarServiceCategory
import com.example.data.CareCategory
import com.example.data.MedicationIntakeStatus
import com.example.data.MedicationMealTiming
import com.example.data.RecipeCategory
import com.example.data.StorageZone
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.ShellFinish
import com.example.viewmodel.PodScreen
import java.util.Locale

@Composable
fun AiDraftReviewCard(
  action: AiPendingAction,
  onConfirm: () -> Unit,
  onCancel: () -> Unit,
  onUpdateAndConfirm: (AiDraftPayload) -> Unit,
  onUpdateOnly: (AiDraftPayload) -> Unit,
  onJumpToScreen: (PodScreen) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  var showEditDialog by remember { mutableStateOf(false) }

  val accentColor =
    when (action.status) {
      AiDraftStatus.PENDING -> palette.accentWarning
      AiDraftStatus.CONFIRMED -> palette.accentPositive
      AiDraftStatus.CANCELLED -> palette.lcdTextSecondary
    }
  val statusLabel =
    when (action.status) {
      AiDraftStatus.PENDING -> "待核对写入"
      AiDraftStatus.CONFIRMED -> "已确认写入"
      AiDraftStatus.CANCELLED -> "已放弃"
    }
  val headerIcon: ImageVector =
    when (action.payload) {
      is AiDraftPayload.CarMaintenanceLog,
      is AiDraftPayload.CarOdometerUpdate,
      is AiDraftPayload.CarVehicle -> Icons.Rounded.DirectionsCar
      is AiDraftPayload.LocationWaypoint -> Icons.Rounded.LocationOn
      is AiDraftPayload.WorkoutPlan -> Icons.Rounded.FitnessCenter
      is AiDraftPayload.LifeProgressConfigDraft -> Icons.Rounded.HourglassBottom
      is AiDraftPayload.HomeMottoDraft -> Icons.Rounded.Title
      is AiDraftPayload.MedicationProfileDraft,
      is AiDraftPayload.MedicationPlanDraft,
      is AiDraftPayload.MedicationIntakeDraft,
      is AiDraftPayload.MedicationRestockDraft -> Icons.Rounded.Medication
      is AiDraftPayload.CareItemDraft,
      is AiDraftPayload.CareCheckInDraft -> Icons.Rounded.Favorite
      is AiDraftPayload.DeviceSettingsDraft -> Icons.Rounded.Settings
      is AiDraftPayload.PantryBatchDraft,
      is AiDraftPayload.PantryConsumeDraft -> Icons.Rounded.Kitchen
      is AiDraftPayload.FamilyRecipeDraft -> Icons.Rounded.MenuBook
    }

  val ticketCode = remember(action.id) { action.id.filter { it.isLetterOrDigit() }.takeLast(4).uppercase(Locale.US).ifBlank { "0001" } }
  val stampLabel =
    when (action.payload) {
      is AiDraftPayload.PantryBatchDraft -> "已入库"
      is AiDraftPayload.PantryConsumeDraft -> "已核销"
      is AiDraftPayload.FamilyRecipeDraft -> "已收录"
      is AiDraftPayload.CarMaintenanceLog,
      is AiDraftPayload.CarOdometerUpdate,
      is AiDraftPayload.CarVehicle -> "已存档"
      is AiDraftPayload.MedicationIntakeDraft,
      is AiDraftPayload.CareCheckInDraft -> "已打卡"
      else -> "已确认"
    }
  var stampVisible by remember(action.status) { mutableStateOf(action.status == AiDraftStatus.CONFIRMED) }
  LaunchedEffect(action.status) {
    stampVisible = action.status == AiDraftStatus.CONFIRMED
  }
  val stampScale by
    animateFloatAsState(
      targetValue = if (stampVisible) 1f else 1.85f,
      animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow),
      label = "ticketStampScale",
    )
  val stampAlpha by
    animateFloatAsState(
      targetValue = if (stampVisible) 0.92f else 0f,
      animationSpec = spring(stiffness = Spring.StiffnessMedium),
      label = "ticketStampAlpha",
    )

  val paperColor = palette.lcdSurface
  val borderColor =
    when (action.status) {
      AiDraftStatus.PENDING -> palette.accentPrimary.copy(alpha = 0.40f)
      AiDraftStatus.CONFIRMED -> palette.accentPositive.copy(alpha = 0.45f)
      AiDraftStatus.CANCELLED -> palette.lcdDivider
    }
  val perforationColor = palette.lcdDivider.copy(alpha = 0.85f)
  val toothHeightDp = 7.dp
  val topShape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .testTag("ai_draft_card_${action.status.name.lowercase()}"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .shadow(
            elevation = if (action.status == AiDraftStatus.PENDING) 5.dp else 1.dp,
            shape = topShape,
            ambientColor = Color.Black.copy(alpha = if (palette.isDarkLcd) 0.4f else 0.10f),
            spotColor = Color.Black.copy(alpha = if (palette.isDarkLcd) 0.45f else 0.12f),
          ),
    ) {
      // Main receipt body with top rounded corners and seamless open-bottom border
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .clip(topShape)
            .background(paperColor)
            .drawWithContent {
              drawContent()
              val strokeW = 1.dp.toPx()
              val half = strokeW / 2f
              val r = 14.dp.toPx()
              val outline =
                Path().apply {
                  moveTo(half, size.height)
                  lineTo(half, r)
                  arcTo(
                    rect = Rect(half, half, half + 2f * r, half + 2f * r),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false,
                  )
                  lineTo(size.width - r, half)
                  arcTo(
                    rect = Rect(size.width - half - 2f * r, half, size.width - half, half + 2f * r),
                    startAngleDegrees = 270f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false,
                  )
                  lineTo(size.width - half, size.height)
                }
              drawPath(
                path = outline,
                color = borderColor,
                style = Stroke(width = strokeW),
              )
            },
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          // Ticket micro-metadata strip
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "TICKET #$ticketCode · ${action.payload.moduleLabel}",
              fontFamily = JetBrainsMonoFamily,
              fontSize = 10.sp,
              fontWeight = FontWeight.Medium,
              color = palette.lcdTextSecondary,
              letterSpacing = 0.6.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Surface(
              color = accentColor.copy(alpha = 0.14f),
              shape = RoundedCornerShape(999.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector =
                    when (action.status) {
                      AiDraftStatus.PENDING -> Icons.Rounded.PendingActions
                      AiDraftStatus.CONFIRMED -> Icons.Rounded.CheckCircle
                      AiDraftStatus.CANCELLED -> Icons.Rounded.Close
                    },
                  contentDescription = null,
                  tint = accentColor,
                  modifier = Modifier.size(11.dp),
                )
                Text(
                  text = statusLabel,
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                  color = accentColor,
                )
              }
            }
          }

          // Header Row
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.size(34.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(accentColor.copy(alpha = 0.13f)),
            ) {
              Icon(
                imageVector = headerIcon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp),
              )
            }
            Text(
              text = action.payload.title,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
              color = palette.lcdTextPrimary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
          }

          // Dashed Perforation Divider
          ReceiptPerforationLine(color = perforationColor)

          // Structured Review Fields
          DraftSummaryRows(payload = action.payload)

          if (action.payload is AiDraftPayload.LocationWaypoint && !action.payload.hasGpsFix && action.status == AiDraftStatus.PENDING) {
            Text(
              text = "提示：当前尚未获得 GPS 定位，确认后将以 0,0 坐标保存，你也可以先去户外助手等待定位完成。",
              style = MaterialTheme.typography.labelSmall,
              color = palette.accentWarning,
            )
          }
          if (action.payload is AiDraftPayload.CareCheckInDraft && action.status == AiDraftStatus.PENDING) {
            Text(
              text = "提示：确认后会直接完成文字打卡并顺延下次提醒；如需拍照留档，可前往「爱心关爱」页使用拍照打卡。",
              style = MaterialTheme.typography.labelSmall,
              color = palette.lcdTextSecondary,
            )
          }

          if (!action.resultNote.isNullOrBlank()) {
            Text(
              text = action.resultNote,
              style = MaterialTheme.typography.labelSmall,
              color = accentColor,
            )
          }

          if (action.status != AiDraftStatus.CANCELLED) {
            ReceiptPerforationLine(color = perforationColor)
          }

          // Action Buttons
          when (action.status) {
            AiDraftStatus.PENDING -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TextButton(
                  onClick = onCancel,
                  modifier = Modifier.height(48.dp).testTag("ai_draft_cancel_button"),
                ) {
                  Text("放弃", color = palette.lcdTextSecondary, fontSize = 13.sp)
                }
                OutlinedButton(
                  onClick = { showEditDialog = true },
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, palette.lcdDivider),
                  modifier = Modifier.height(48.dp).testTag("ai_draft_edit_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = palette.lcdTextPrimary,
                    modifier = Modifier.size(15.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text("微调", color = palette.lcdTextPrimary, fontSize = 13.sp)
                }
                Button(
                  onClick = onConfirm,
                  colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.weight(1f).height(48.dp).testTag("ai_draft_confirm_button"),
                ) {
                  Text("确认写入", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
              }
            }
            AiDraftStatus.CONFIRMED -> {
              OutlinedButton(
                onClick = { onJumpToScreen(action.payload.targetScreen) },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.accentPositive.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_draft_view_button"),
              ) {
                Text(
                  text = "前往「${action.payload.moduleLabel}」查看",
                  color = palette.accentPositive,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 13.sp,
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                  contentDescription = null,
                  tint = palette.accentPositive,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
            AiDraftStatus.CANCELLED -> Unit
          }
        }

        // Animated tilted rubber-stamp seal on confirmation
        if (action.status == AiDraftStatus.CONFIRMED) {
          Box(
            modifier =
              Modifier.align(Alignment.TopEnd)
                .padding(top = 34.dp, end = 12.dp)
                .graphicsLayer {
                  scaleX = stampScale
                  scaleY = stampScale
                  rotationZ = -12f
                  alpha = stampAlpha
                }
                .border(
                  width = 1.8.dp,
                  color = palette.accentPositive.copy(alpha = 0.85f),
                  shape = RoundedCornerShape(8.dp),
                )
                .background(
                  color = paperColor.copy(alpha = 0.82f),
                  shape = RoundedCornerShape(8.dp),
                )
                .padding(horizontal = 10.dp, vertical = 4.dp),
          ) {
            Text(
              text = stampLabel,
              fontFamily = JetBrainsMonoFamily,
              fontSize = 12.sp,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = 1.6.sp,
              color = palette.accentPositive,
            )
          }
        }
      }

      // Serrated zig-zag bottom thermal receipt tear edge
      Canvas(
        modifier =
          Modifier.fillMaxWidth()
            .height(toothHeightDp)
            .offset(y = (-1).dp),
      ) {
        val teethCount = 18
        val step = size.width / teethCount
        val h = size.height
        val fillPath =
          Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, h * 0.25f)
            for (i in teethCount downTo 1) {
              val midX = (i - 0.5f) * step
              val leftX = (i - 1) * step
              lineTo(midX, h)
              lineTo(leftX, h * 0.25f)
            }
            close()
          }
        drawPath(path = fillPath, color = paperColor)

        val edgePath =
          Path().apply {
            moveTo(0f, 0f)
            lineTo(0f, h * 0.25f)
            for (i in 0 until teethCount) {
              val midX = (i + 0.5f) * step
              val rightX = (i + 1) * step
              lineTo(midX, h)
              lineTo(rightX, h * 0.25f)
            }
            lineTo(size.width, 0f)
          }
        drawPath(
          path = edgePath,
          color = borderColor,
          style = Stroke(width = 1.dp.toPx()),
        )
      }
    }
  }

  if (showEditDialog) {
    AiDraftEditDialog(
      payload = action.payload,
      onDismiss = { showEditDialog = false },
      onSaveDraftOnly = { updated ->
        showEditDialog = false
        onUpdateOnly(updated)
      },
      onSaveAndConfirm = { updated ->
        showEditDialog = false
        onUpdateAndConfirm(updated)
      },
    )
  }
}

@Composable
private fun ReceiptPerforationLine(color: Color) {
  Canvas(modifier = Modifier.fillMaxWidth().height(1.dp)) {
    drawLine(
      color = color,
      start = Offset(0f, size.height / 2f),
      end = Offset(size.width, size.height / 2f),
      strokeWidth = 1.dp.toPx(),
      pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
    )
  }
}

@Composable
private fun DraftSummaryRows(payload: AiDraftPayload) {
  Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
    when (payload) {
      is AiDraftPayload.CarMaintenanceLog -> {
        ReviewFieldRow("车辆", payload.vehicleName)
        ReviewFieldRow("分类", payload.category.label)
        ReviewFieldRow("项目", payload.itemTitle)
        ReviewFieldRow("花费", AiDraftFormatters.formatYuan(payload.costYuan), isMono = true, emphasize = true)
        ReviewFieldRow("里程", "${payload.odometerKm} km", isMono = true)
        ReviewFieldRow("日期", payload.dateText, isMono = true)
        if (payload.locationShop.isNotBlank()) ReviewFieldRow("门店", payload.locationShop)
        if (payload.notes.isNotBlank()) ReviewFieldRow("备注", payload.notes)
        val reminderParts =
          listOfNotNull(
            payload.nextDueIntervalKm?.let { "${it}km" },
            payload.nextDueMonths?.let { "${it}个月" },
          )
        if (reminderParts.isNotEmpty()) {
          ReviewFieldRow("下次提醒", "间隔 ${reminderParts.joinToString(" / ")}", isMono = true)
        }
      }
      is AiDraftPayload.CarOdometerUpdate -> {
        ReviewFieldRow("车辆", payload.vehicleName)
        ReviewFieldRow("原里程", "${payload.previousKm} km", isMono = true)
        ReviewFieldRow("新里程", "${payload.newOdometerKm} km", isMono = true, emphasize = true)
      }
      is AiDraftPayload.CarVehicle -> {
        ReviewFieldRow("昵称", payload.name, emphasize = true)
        if (payload.plateNumber.isNotBlank()) ReviewFieldRow("车牌", payload.plateNumber, isMono = true)
        if (payload.modelYear.isNotBlank()) ReviewFieldRow("年款", payload.modelYear)
        ReviewFieldRow("里程", "${payload.odometerKm} km", isMono = true)
        if (payload.specsNote.isNotBlank()) ReviewFieldRow("备注", payload.specsNote)
      }
      is AiDraftPayload.LocationWaypoint -> {
        ReviewFieldRow("名称", payload.name, emphasize = true)
        ReviewFieldRow("分类", payload.category)
        ReviewFieldRow(
          "坐标",
          if (payload.hasGpsFix) {
            String.format(Locale.US, "%.5f, %.5f", payload.latitude, payload.longitude)
          } else {
            "等待定位"
          },
          isMono = true,
        )
        if (payload.note.isNotBlank()) ReviewFieldRow("备注", payload.note)
      }
      is AiDraftPayload.WorkoutPlan -> {
        ReviewFieldRow("计划", payload.name, emphasize = true)
        ReviewFieldRow("训练", "${payload.workSeconds}s", isMono = true)
        ReviewFieldRow("休息", "${payload.restSeconds}s", isMono = true)
        ReviewFieldRow("组数", "${payload.totalRounds} 组", isMono = true)
      }
      is AiDraftPayload.LifeProgressConfigDraft -> {
        val dateStr =
          String.format(Locale.US, "%04d-%02d-%02d", payload.birthYear, payload.birthMonth, payload.birthDay)
        ReviewFieldRow("出生日期", dateStr, isMono = true)
        ReviewFieldRow("预期寿命", "${payload.expectedLifespanYears} 岁", isMono = true, emphasize = true)
        payload.pinOnHome?.let { pin -> ReviewFieldRow("主页置顶", if (pin) "开启" else "关闭") }
      }
      is AiDraftPayload.HomeMottoDraft -> {
        if (payload.previousMotto.isNotBlank()) ReviewFieldRow("原欢迎语", payload.previousMotto)
        ReviewFieldRow("新欢迎语", payload.newMotto, emphasize = true)
      }
      is AiDraftPayload.MedicationProfileDraft -> {
        ReviewFieldRow("姓名", payload.name, emphasize = true)
        ReviewFieldRow("关系", payload.relation)
        if (payload.conditions.isNotBlank()) ReviewFieldRow("标签", payload.conditions)
        if (payload.allergyNote.isNotBlank()) ReviewFieldRow("过敏", payload.allergyNote)
        if (payload.doctorNote.isNotBlank()) ReviewFieldRow("医嘱", payload.doctorNote)
      }
      is AiDraftPayload.MedicationPlanDraft -> {
        ReviewFieldRow("档案", payload.profileName)
        ReviewFieldRow("药品", payload.name, emphasize = true)
        ReviewFieldRow("剂量", payload.dosageText)
        ReviewFieldRow("时机", "${payload.mealTiming.label} · ${payload.conditionTag}")
        ReviewFieldRow("时间", payload.timesCsv, isMono = true)
        payload.remainingStock?.let { ReviewFieldRow("余药", "$it 份", isMono = true) }
        if (payload.notes.isNotBlank()) ReviewFieldRow("备注", payload.notes)
      }
      is AiDraftPayload.MedicationIntakeDraft -> {
        ReviewFieldRow("档案", payload.profileName)
        ReviewFieldRow("药品", "${payload.planName} (${payload.dosageText})", emphasize = true)
        ReviewFieldRow("时段", "${payload.dateKey} ${payload.scheduledTimeText}", isMono = true)
        ReviewFieldRow("状态", payload.status.label)
      }
      is AiDraftPayload.CareItemDraft -> {
        ReviewFieldRow("事项", payload.titleText, emphasize = true)
        ReviewFieldRow("对象", "${payload.personName} · ${payload.category.label}")
        ReviewFieldRow("周期", "每 ${payload.intervalDays} 天 · ${payload.reminderTimeText}", isMono = true)
        if (payload.notes.isNotBlank()) ReviewFieldRow("备注", payload.notes)
      }
      is AiDraftPayload.CareCheckInDraft -> {
        ReviewFieldRow("事项", payload.itemTitle, emphasize = true)
        ReviewFieldRow("对象", payload.personName)
        ReviewFieldRow("周期", "完成后顺延 ${payload.intervalDays} 天", isMono = true)
        if (payload.note.isNotBlank()) ReviewFieldRow("备注", payload.note)
      }
      is AiDraftPayload.MedicationRestockDraft -> {
        ReviewFieldRow("档案", payload.profileName)
        ReviewFieldRow("药品", payload.planName, emphasize = true)
        ReviewFieldRow("当前余量", payload.currentStock?.let { "$it 份" } ?: "未记录", isMono = true)
        ReviewFieldRow("本次补充", "+${payload.addDelta} 份", isMono = true, emphasize = true)
      }
      is AiDraftPayload.DeviceSettingsDraft -> {
        payload.shellFinishName?.let { name ->
          val label = runCatching { ShellFinish.valueOf(name).subtitle }.getOrDefault(name)
          ReviewFieldRow("配色方案", label, emphasize = true)
        }
        payload.wheelClickSound?.let { ReviewFieldRow("按键音效", if (it) "开启" else "静音") }
        payload.hapticsEnabled?.let { ReviewFieldRow("触觉震动", if (it) "开启" else "关闭") }
        payload.a4ReferenceHz?.let { ReviewFieldRow("A4 音高", "$it Hz", isMono = true) }
      }
      is AiDraftPayload.PantryBatchDraft -> {
        payload.items.forEach { item ->
          val zone = StorageZone.fromName(item.storageZoneName).shortLabel
          val qtyText = if (item.quantity % 1.0 == 0.0) item.quantity.toLong().toString() else item.quantity.toString()
          val nutritionPart = if (item.nutritionTag.isNotBlank()) " · ${item.nutritionTag}" else ""
          ReviewFieldRow(
            label = item.name,
            value = "$qtyText${item.unit} · $zone · ${item.shelfLifeDays}天$nutritionPart",
            emphasize = payload.items.size == 1,
          )
        }
      }
      is AiDraftPayload.PantryConsumeDraft -> {
        payload.items.forEach { item ->
          val summary =
            if (item.removeAll || item.remainingAfter <= 0.001) {
              "全部吃完 · 移除"
            } else {
              val remText = if (item.remainingAfter % 1.0 == 0.0) item.remainingAfter.toLong().toString() else item.remainingAfter.toString()
              "余 $remText${item.unit}"
            }
          ReviewFieldRow(label = item.name, value = summary, emphasize = true)
        }
      }
      is AiDraftPayload.FamilyRecipeDraft -> {
        ReviewFieldRow("菜名", payload.dishTitle, emphasize = true)
        ReviewFieldRow("分类", "${RecipeCategory.fromName(payload.categoryName).label} · ${payload.cookMinutes}分 · ${payload.servings}人份")
        if (payload.ingredientsText.isNotBlank()) {
          ReviewFieldRow("食材", payload.ingredientsText.replace('\n', '、'))
        }
        if (payload.tipsNote.isNotBlank()) {
          ReviewFieldRow("心得", payload.tipsNote)
        }
      }
    }
  }
}

@Composable
private fun ReviewFieldRow(
  label: String,
  value: String,
  isMono: Boolean = false,
  emphasize: Boolean = false,
) {
  val palette = LocalPodPalette.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Top,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = palette.lcdTextSecondary,
      modifier = Modifier.width(64.dp),
    )
    Text(
      text = value,
      fontFamily = if (isMono) JetBrainsMonoFamily else null,
      fontSize = if (emphasize) 13.5.sp else 12.5.sp,
      fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Medium,
      color = if (emphasize) palette.accentPrimary else palette.lcdTextPrimary,
      modifier = Modifier.weight(1f),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiDraftEditDialog(
  payload: AiDraftPayload,
  onDismiss: () -> Unit,
  onSaveDraftOnly: (AiDraftPayload) -> Unit,
  onSaveAndConfirm: (AiDraftPayload) -> Unit,
) {
  val palette = LocalPodPalette.current
  var edited by remember(payload) { mutableStateOf(payload) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.lcdSurface,
    shape = RoundedCornerShape(22.dp),
    title = {
      Text(
        text = "微调「${payload.title}」",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = palette.lcdTextPrimary,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        when (val cur = edited) {
          is AiDraftPayload.CarMaintenanceLog -> {
            Text("保养分类", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              CarServiceCategory.entries.forEach { cat ->
                val selected = cur.categoryName == cat.name
                Surface(
                  color = if (selected) palette.accentPrimary else palette.lcdSurface,
                  shape = RoundedCornerShape(999.dp),
                  border = BorderStroke(1.dp, if (selected) palette.accentPrimary else palette.lcdDivider),
                  modifier =
                    Modifier.height(48.dp)
                      .clip(RoundedCornerShape(999.dp))
                      .clickable {
                        edited =
                          cur.copy(
                            categoryName = cat.name,
                            nextDueIntervalKm = cat.defaultKmInterval,
                            nextDueMonths = cat.defaultMonthsInterval,
                          )
                      },
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text(
                      text = cat.shortLabel,
                      fontSize = 12.sp,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                      color = if (selected) Color.White else palette.lcdTextPrimary,
                    )
                  }
                }
              }
            }
            OutlinedTextField(
              value = cur.itemTitle,
              onValueChange = { edited = cur.copy(itemTitle = it) },
              label = { Text("项目名称") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            var costText by remember {
              mutableStateOf(
                if (cur.costYuan % 1.0 == 0.0) cur.costYuan.toLong().toString() else cur.costYuan.toString()
              )
            }
            OutlinedTextField(
              value = costText,
              onValueChange = { raw ->
                costText = raw
                raw.toDoubleOrNull()?.let { edited = cur.copy(costYuan = it.coerceAtLeast(0.0)) }
              },
              label = { Text("花费金额（元）") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            var kmText by remember { mutableStateOf(cur.odometerKm.toString()) }
            OutlinedTextField(
              value = kmText,
              onValueChange = { raw ->
                kmText = raw.filter { it.isDigit() }
                kmText.toIntOrNull()?.let { edited = cur.copy(odometerKm = it) }
              },
              label = { Text("当时里程（km）") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            var dateInput by remember { mutableStateOf(cur.dateText) }
            OutlinedTextField(
              value = dateInput,
              onValueChange = { raw ->
                dateInput = raw
                val (ms, txt) = AiDraftFormatters.parseDateOrDefault(raw, cur.dateMillis)
                edited = cur.copy(dateMillis = ms, dateText = txt)
              },
              label = { Text("服务日期（YYYY-MM-DD）") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.locationShop,
              onValueChange = { edited = cur.copy(locationShop = it) },
              label = { Text("服务门店（可选）") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.notes,
              onValueChange = { edited = cur.copy(notes = it) },
              label = { Text("备注（可选）") },
              maxLines = 2,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          is AiDraftPayload.CarOdometerUpdate -> {
            var kmText by remember { mutableStateOf(cur.newOdometerKm.toString()) }
            OutlinedTextField(
              value = kmText,
              onValueChange = { raw ->
                kmText = raw.filter { it.isDigit() }
                kmText.toIntOrNull()?.let { edited = cur.copy(newOdometerKm = it) }
              },
              label = { Text("新里程（km）") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          is AiDraftPayload.CarVehicle -> {
            OutlinedTextField(
              value = cur.name,
              onValueChange = { edited = cur.copy(name = it) },
              label = { Text("车辆昵称 / 车型") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.plateNumber,
              onValueChange = { edited = cur.copy(plateNumber = it.uppercase()) },
              label = { Text("车牌号（可选）") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.modelYear,
              onValueChange = { edited = cur.copy(modelYear = it) },
              label = { Text("年款（可选）") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            var kmText by remember { mutableStateOf(cur.odometerKm.toString()) }
            OutlinedTextField(
              value = kmText,
              onValueChange = { raw ->
                kmText = raw.filter { it.isDigit() }
                kmText.toIntOrNull()?.let { edited = cur.copy(odometerKm = it) }
              },
              label = { Text("当前里程（km）") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.specsNote,
              onValueChange = { edited = cur.copy(specsNote = it) },
              label = { Text("规格备注（可选）") },
              maxLines = 2,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          is AiDraftPayload.LocationWaypoint -> {
            OutlinedTextField(
              value = cur.name,
              onValueChange = { edited = cur.copy(name = it) },
              label = { Text("航点名称") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.category,
              onValueChange = { edited = cur.copy(category = it) },
              label = { Text("分类") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.note,
              onValueChange = { edited = cur.copy(note = it) },
              label = { Text("备注（可选）") },
              maxLines = 2,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          is AiDraftPayload.WorkoutPlan -> {
            OutlinedTextField(
              value = cur.name,
              onValueChange = { edited = cur.copy(name = it) },
              label = { Text("计划名称") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            var workTxt by remember { mutableStateOf(cur.workSeconds.toString()) }
            var restTxt by remember { mutableStateOf(cur.restSeconds.toString()) }
            var roundsTxt by remember { mutableStateOf(cur.totalRounds.toString()) }
            OutlinedTextField(
              value = workTxt,
              onValueChange = { raw ->
                workTxt = raw.filter { it.isDigit() }
                workTxt.toIntOrNull()?.let { edited = cur.copy(workSeconds = it.coerceIn(10, 300)) }
              },
              label = { Text("训练秒数（10-300）") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = restTxt,
              onValueChange = { raw ->
                restTxt = raw.filter { it.isDigit() }
                restTxt.toIntOrNull()?.let { edited = cur.copy(restSeconds = it.coerceIn(5, 180)) }
              },
              label = { Text("休息秒数（5-180）") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = roundsTxt,
              onValueChange = { raw ->
                roundsTxt = raw.filter { it.isDigit() }
                roundsTxt.toIntOrNull()?.let { edited = cur.copy(totalRounds = it.coerceIn(1, 30)) }
              },
              label = { Text("组数（1-30）") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          is AiDraftPayload.LifeProgressConfigDraft -> {
            var yTxt by remember { mutableStateOf(cur.birthYear.toString()) }
            var mTxt by remember { mutableStateOf(cur.birthMonth.toString()) }
            var dTxt by remember { mutableStateOf(cur.birthDay.toString()) }
            var lifeTxt by remember { mutableStateOf(cur.expectedLifespanYears.toString()) }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedTextField(
                value = yTxt,
                onValueChange = { raw ->
                  yTxt = raw.filter { it.isDigit() }.take(4)
                  yTxt.toIntOrNull()?.let { edited = cur.copy(birthYear = it.coerceIn(1900, 2100)) }
                },
                label = { Text("年") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1.4f),
              )
              OutlinedTextField(
                value = mTxt,
                onValueChange = { raw ->
                  mTxt = raw.filter { it.isDigit() }.take(2)
                  mTxt.toIntOrNull()?.let { edited = cur.copy(birthMonth = it.coerceIn(1, 12)) }
                },
                label = { Text("月") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = dTxt,
                onValueChange = { raw ->
                  dTxt = raw.filter { it.isDigit() }.take(2)
                  dTxt.toIntOrNull()?.let { edited = cur.copy(birthDay = it.coerceIn(1, 31)) }
                },
                label = { Text("日") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }
            OutlinedTextField(
              value = lifeTxt,
              onValueChange = { raw ->
                lifeTxt = raw.filter { it.isDigit() }.take(3)
                lifeTxt.toIntOrNull()?.let { edited = cur.copy(expectedLifespanYears = it.coerceIn(30, 120)) }
              },
              label = { Text("预期寿命（岁）") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          is AiDraftPayload.HomeMottoDraft -> {
            OutlinedTextField(
              value = cur.newMotto,
              onValueChange = { edited = cur.copy(newMotto = it.take(60)) },
              label = { Text("新的欢迎语") },
              maxLines = 2,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          is AiDraftPayload.MedicationProfileDraft -> {
            OutlinedTextField(
              value = cur.name,
              onValueChange = { edited = cur.copy(name = it) },
              label = { Text("姓名 / 称呼") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.relation,
              onValueChange = { edited = cur.copy(relation = it) },
              label = { Text("关系（本人/父亲/母亲/孩子）") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.conditions,
              onValueChange = { edited = cur.copy(conditions = it) },
              label = { Text("慢病标签（逗号分隔，可选）") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.allergyNote,
              onValueChange = { edited = cur.copy(allergyNote = it) },
              label = { Text("过敏史备注（可选）") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.doctorNote,
              onValueChange = { edited = cur.copy(doctorNote = it) },
              label = { Text("医嘱备忘（可选）") },
              maxLines = 2,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          is AiDraftPayload.MedicationPlanDraft -> {
            OutlinedTextField(
              value = cur.name,
              onValueChange = { edited = cur.copy(name = it) },
              label = { Text("药品名称") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.dosageText,
              onValueChange = { edited = cur.copy(dosageText = it) },
              label = { Text("单次剂量（如 1 片 / 5 mg）") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.conditionTag,
              onValueChange = { edited = cur.copy(conditionTag = it) },
              label = { Text("分类标签（如 高血压）") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Text("服药时机", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              MedicationMealTiming.entries.forEach { timing ->
                val selected = cur.mealTimingName == timing.name
                Surface(
                  color = if (selected) palette.accentPrimary else palette.lcdSurface,
                  shape = RoundedCornerShape(999.dp),
                  border = BorderStroke(1.dp, if (selected) palette.accentPrimary else palette.lcdDivider),
                  modifier =
                    Modifier.height(48.dp)
                      .clip(RoundedCornerShape(999.dp))
                      .clickable { edited = cur.copy(mealTimingName = timing.name) },
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text(
                      text = timing.shortLabel,
                      fontSize = 12.sp,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                      color = if (selected) Color.White else palette.lcdTextPrimary,
                    )
                  }
                }
              }
            }
            OutlinedTextField(
              value = cur.timesCsv,
              onValueChange = { edited = cur.copy(timesCsv = it) },
              label = { Text("提醒时间（HH:mm，逗号分隔）") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            var stockTxt by remember { mutableStateOf(cur.remainingStock?.toString().orEmpty()) }
            OutlinedTextField(
              value = stockTxt,
              onValueChange = { raw ->
                stockTxt = raw.filter { it.isDigit() }
                edited = cur.copy(remainingStock = stockTxt.toIntOrNull())
              },
              label = { Text("余药数量（可选）") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.notes,
              onValueChange = { edited = cur.copy(notes = it) },
              label = { Text("备注（可选）") },
              maxLines = 2,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          is AiDraftPayload.MedicationIntakeDraft -> {
            ReviewFieldRow("药品", "${cur.planName} (${cur.dosageText})", emphasize = true)
            OutlinedTextField(
              value = cur.scheduledTimeText,
              onValueChange = { edited = cur.copy(scheduledTimeText = it) },
              label = { Text("计划时间（HH:mm）") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Text("打卡状态", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              MedicationIntakeStatus.entries.forEach { st ->
                val selected = cur.statusName == st.name
                Surface(
                  color = if (selected) palette.accentPrimary else palette.lcdSurface,
                  shape = RoundedCornerShape(999.dp),
                  border = BorderStroke(1.dp, if (selected) palette.accentPrimary else palette.lcdDivider),
                  modifier =
                    Modifier.height(48.dp)
                      .clip(RoundedCornerShape(999.dp))
                      .clickable { edited = cur.copy(statusName = st.name) },
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                      text = st.label,
                      fontSize = 12.5.sp,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                      color = if (selected) Color.White else palette.lcdTextPrimary,
                    )
                  }
                }
              }
            }
          }
          is AiDraftPayload.CareItemDraft -> {
            Text("关爱分类", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              CareCategory.entries.forEach { cat ->
                val selected = cur.categoryName == cat.name
                Surface(
                  color = if (selected) palette.accentWarning else palette.lcdSurface,
                  shape = RoundedCornerShape(999.dp),
                  border = BorderStroke(1.dp, if (selected) palette.accentWarning else palette.lcdDivider),
                  modifier =
                    Modifier.height(48.dp)
                      .clip(RoundedCornerShape(999.dp))
                      .clickable { edited = cur.copy(categoryName = cat.name) },
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text(
                      text = cat.label,
                      fontSize = 12.sp,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                      color = if (selected) Color.White else palette.lcdTextPrimary,
                    )
                  }
                }
              }
            }
            OutlinedTextField(
              value = cur.titleText,
              onValueChange = { edited = cur.copy(titleText = it) },
              label = { Text("关爱事项名称") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.personName,
              onValueChange = { edited = cur.copy(personName = it) },
              label = { Text("关爱对象（如 孩子）") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            var intervalTxt by remember { mutableStateOf(cur.intervalDays.toString()) }
            OutlinedTextField(
              value = intervalTxt,
              onValueChange = { raw ->
                intervalTxt = raw.filter { it.isDigit() }
                intervalTxt.toIntOrNull()?.let { edited = cur.copy(intervalDays = it.coerceIn(1, 365)) }
              },
              label = { Text("间隔天数（1-365）") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.reminderTimeText,
              onValueChange = { edited = cur.copy(reminderTimeText = it) },
              label = { Text("提醒时间（HH:mm）") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.notes,
              onValueChange = { edited = cur.copy(notes = it) },
              label = { Text("备注（可选）") },
              maxLines = 2,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          is AiDraftPayload.CareCheckInDraft -> {
            ReviewFieldRow("关爱事项", "${cur.itemTitle}（${cur.personName}）", emphasize = true)
            OutlinedTextField(
              value = cur.note,
              onValueChange = { edited = cur.copy(note = it) },
              label = { Text("本次打卡备注（可选）") },
              maxLines = 3,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          is AiDraftPayload.MedicationRestockDraft -> {
            ReviewFieldRow("药品", cur.planName, emphasize = true)
            var deltaTxt by remember { mutableStateOf(cur.addDelta.toString()) }
            OutlinedTextField(
              value = deltaTxt,
              onValueChange = { raw ->
                deltaTxt = raw.filter { it.isDigit() }
                deltaTxt.toIntOrNull()?.let { edited = cur.copy(addDelta = it.coerceIn(1, 500)) }
              },
              label = { Text("补充数量（1-500）") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          is AiDraftPayload.DeviceSettingsDraft -> {
            Text("机身配色（可选）", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              ShellFinish.entries.forEach { fin ->
                val selected = cur.shellFinishName == fin.name
                Surface(
                  color = if (selected) palette.accentPrimary else palette.lcdSurface,
                  shape = RoundedCornerShape(999.dp),
                  border = BorderStroke(1.dp, if (selected) palette.accentPrimary else palette.lcdDivider),
                  modifier =
                    Modifier.height(48.dp)
                      .clip(RoundedCornerShape(999.dp))
                      .clickable { edited = cur.copy(shellFinishName = fin.name) },
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text(
                      text = fin.label,
                      fontSize = 12.sp,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                      color = if (selected) Color.White else palette.lcdTextPrimary,
                    )
                  }
                }
              }
            }
            cur.a4ReferenceHz?.let { hz ->
              var hzTxt by remember { mutableStateOf(hz.toString()) }
              OutlinedTextField(
                value = hzTxt,
                onValueChange = { raw ->
                  hzTxt = raw.filter { it.isDigit() }.take(3)
                  hzTxt.toIntOrNull()?.let { edited = cur.copy(a4ReferenceHz = it.coerceIn(432, 446)) }
                },
                label = { Text("A4 基准频率（432-446 Hz）") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
          is AiDraftPayload.PantryBatchDraft -> {
            Text(
              text = "核对或修改各项食材的名称与保鲜天数（营养与分区已自动补全）：",
              style = MaterialTheme.typography.labelSmall,
              color = palette.lcdTextSecondary,
            )
            cur.items.forEachIndexed { idx, entry ->
              var nameTxt by remember(idx) { mutableStateOf(entry.name) }
              var daysTxt by remember(idx) { mutableStateOf(entry.shelfLifeDays.toString()) }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedTextField(
                  value = nameTxt,
                  onValueChange = { v ->
                    nameTxt = v
                    val updated = cur.items.toMutableList()
                    updated[idx] = entry.copy(name = v)
                    edited = cur.copy(items = updated)
                  },
                  label = { Text("食材 ${idx + 1}") },
                  singleLine = true,
                  modifier = Modifier.weight(1.4f),
                )
                OutlinedTextField(
                  value = daysTxt,
                  onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() }.take(4)
                    daysTxt = clean
                    clean.toIntOrNull()?.let { d ->
                      val updated = cur.items.toMutableList()
                      updated[idx] = entry.copy(shelfLifeDays = d.coerceIn(1, 1825))
                      edited = cur.copy(items = updated)
                    }
                  },
                  label = { Text("天数") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  singleLine = true,
                  modifier = Modifier.weight(0.7f),
                )
              }
            }
          }
          is AiDraftPayload.PantryConsumeDraft -> {
            Text(
              text = "核对要扣减或移除的食材（点击确认写入即可生效）：",
              style = MaterialTheme.typography.labelSmall,
              color = palette.lcdTextSecondary,
            )
            cur.items.forEachIndexed { idx, entry ->
              var deltaTxt by remember(idx) { mutableStateOf(entry.consumeDelta.toString()) }
              OutlinedTextField(
                value = deltaTxt,
                onValueChange = { v ->
                  deltaTxt = v
                  v.toDoubleOrNull()?.let { d ->
                    val updated = cur.items.toMutableList()
                    updated[idx] = entry.copy(consumeDelta = d.coerceAtLeast(0.1), removeAll = d >= entry.currentQuantity - 0.001)
                    edited = cur.copy(items = updated)
                  }
                },
                label = { Text("${entry.name}（现有 ${entry.currentQuantity}${entry.unit}，扣除量）") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
          is AiDraftPayload.FamilyRecipeDraft -> {
            OutlinedTextField(
              value = cur.dishTitle,
              onValueChange = { edited = cur.copy(dishTitle = it) },
              label = { Text("菜名") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.ingredientsText,
              onValueChange = { edited = cur.copy(ingredientsText = it) },
              label = { Text("所需食材") },
              minLines = 2,
              maxLines = 5,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.stepsText,
              onValueChange = { edited = cur.copy(stepsText = it) },
              label = { Text("做法步骤") },
              minLines = 3,
              maxLines = 6,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = cur.tipsNote,
              onValueChange = { edited = cur.copy(tipsNote = it) },
              label = { Text("口味心得") },
              maxLines = 2,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSaveAndConfirm(edited) },
        colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.height(48.dp),
      ) {
        Text("确认写入", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
          Text("取消", color = palette.lcdTextSecondary)
        }
        TextButton(
          onClick = { onSaveDraftOnly(edited) },
          modifier = Modifier.height(48.dp),
        ) {
          Text("暂存草稿", color = palette.accentPrimary)
        }
      }
    },
  )
}
