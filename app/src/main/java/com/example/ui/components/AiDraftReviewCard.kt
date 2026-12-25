package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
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
    }

  Surface(
    color = palette.lcdSurface,
    shape = RoundedCornerShape(18.dp),
    border =
      BorderStroke(
        width = if (action.status == AiDraftStatus.PENDING) 1.25.dp else 1.dp,
        color = accentColor.copy(alpha = if (action.status == AiDraftStatus.PENDING) 0.55f else 0.30f),
      ),
    shadowElevation = if (action.status == AiDraftStatus.PENDING) 4.dp else 0.dp,
    modifier = modifier.fillMaxWidth().testTag("ai_draft_card_${action.status.name.lowercase()}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Header Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.size(34.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(accentColor.copy(alpha = 0.14f)),
        ) {
          Icon(
            imageVector = headerIcon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(18.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = action.payload.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.lcdTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = action.payload.moduleLabel,
            style = MaterialTheme.typography.labelSmall,
            color = palette.lcdTextSecondary,
          )
        }
        Surface(
          color = accentColor.copy(alpha = 0.14f),
          shape = RoundedCornerShape(999.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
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
              modifier = Modifier.size(12.dp),
            )
            Text(
              text = statusLabel,
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
              color = accentColor,
            )
          }
        }
      }

      HorizontalDivider(color = palette.lcdDivider.copy(alpha = 0.65f))

      // Structured Review Fields
      DraftSummaryRows(payload = action.payload)

      if (action.payload is AiDraftPayload.LocationWaypoint && !action.payload.hasGpsFix && action.status == AiDraftStatus.PENDING) {
        Text(
          text = "提示：当前尚未获得 GPS 定位，确认后将以 0,0 坐标保存，你也可以先去户外助手等待定位完成。",
          style = MaterialTheme.typography.labelSmall,
          color = palette.accentWarning,
        )
      }

      if (!action.resultNote.isNullOrBlank()) {
        Text(
          text = action.resultNote,
          style = MaterialTheme.typography.labelSmall,
          color = accentColor,
        )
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
      }
      is AiDraftPayload.HomeMottoDraft -> {
        if (payload.previousMotto.isNotBlank()) ReviewFieldRow("原欢迎语", payload.previousMotto)
        ReviewFieldRow("新欢迎语", payload.newMotto, emphasize = true)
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
