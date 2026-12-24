package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CarCareAdvisor
import com.example.data.CarMaintenanceLogEntity
import com.example.data.CarServiceCategory
import com.example.data.VehicleEntity
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularSmallStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VehicleEditorDialog(
  initialVehicle: VehicleEntity?,
  onDismiss: () -> Unit,
  onSave: (id: Long, name: String, plateNumber: String, modelYear: String, odometerKm: Int, specsNote: String) -> Unit,
  onDelete: ((Long) -> Unit)? = null,
) {
  val palette = LocalPodPalette.current
  var name by remember(initialVehicle) { mutableStateOf(initialVehicle?.name ?: "") }
  var plate by remember(initialVehicle) { mutableStateOf(initialVehicle?.plateNumber ?: "") }
  var year by remember(initialVehicle) { mutableStateOf(initialVehicle?.modelYear ?: "") }
  var odometerText by remember(initialVehicle) {
    mutableStateOf(initialVehicle?.currentOdometerKm?.takeIf { it > 0 }?.toString() ?: "")
  }
  var specsNote by remember(initialVehicle) { mutableStateOf(initialVehicle?.specsNote ?: "") }
  var confirmDelete by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (initialVehicle == null) "添加爱车档案" else "编辑爱车信息",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { if (it.length <= 30) name = it },
          label = { Text("车型名称 *") },
          placeholder = { Text("例如：雅阁混动 / Model Y") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("vehicle_name_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = plate,
            onValueChange = { if (it.length <= 12) plate = it },
            label = { Text("车牌号") },
            placeholder = { Text("沪A·88888") },
            singleLine = true,
            modifier = Modifier.weight(1.2f).testTag("vehicle_plate_input"),
          )
          OutlinedTextField(
            value = year,
            onValueChange = { input -> year = input.filter { it.isDigit() }.take(4) },
            label = { Text("年款") },
            placeholder = { Text("2023") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(0.8f).testTag("vehicle_year_input"),
          )
        }
        OutlinedTextField(
          value = odometerText,
          onValueChange = { input -> odometerText = input.filter { it.isDigit() }.take(7) },
          label = { Text("当前总里程 (km)") },
          placeholder = { Text("例如：35000") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("vehicle_odometer_input"),
        )
        OutlinedTextField(
          value = specsNote,
          onValueChange = { if (it.length <= 240) specsNote = it },
          label = { Text("常用规格备忘") },
          placeholder = { Text("如：机油 0W-20 (4.5L) · 胎压 2.4 bar · 轮胎 235/45 R18") },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth().testTag("vehicle_specs_input"),
        )
        if (initialVehicle != null && onDelete != null) {
          if (!confirmDelete) {
            TextButton(
              onClick = { confirmDelete = true },
              modifier = Modifier.align(Alignment.End),
            ) {
              Text("删除此车辆", color = palette.accentDanger, fontSize = 12.sp)
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("确定删除车辆及所有维保记录？", fontSize = 12.sp, color = palette.accentDanger)
              TextButton(
                onClick = {
                  onDelete(initialVehicle.id)
                  onDismiss()
                }
              ) {
                Text("确认删除", color = palette.accentDanger, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        enabled = name.isNotBlank(),
        onClick = {
          onSave(
            initialVehicle?.id ?: 0L,
            name,
            plate,
            year,
            odometerText.toIntOrNull() ?: 0,
            specsNote,
          )
          onDismiss()
        },
        modifier = Modifier.testTag("save_vehicle_button"),
      ) {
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

@Composable
fun QuickOdometerDialog(
  vehicle: VehicleEntity,
  onDismiss: () -> Unit,
  onSaveOdometer: (Int) -> Unit,
) {
  val palette = LocalPodPalette.current
  var odometerText by remember(vehicle.id) { mutableStateOf(vehicle.currentOdometerKm.toString()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("更新总里程 · ${vehicle.name}", style = MaterialTheme.typography.titleMedium) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "更新后将自动重算所有保养项目的剩余里程",
          style = MaterialTheme.typography.bodySmall,
          color = palette.lcdTextSecondary,
        )
        OutlinedTextField(
          value = odometerText,
          onValueChange = { input -> odometerText = input.filter { it.isDigit() }.take(7) },
          label = { Text("当前表显里程 (km)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("quick_odometer_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(500, 1000, 2000).forEach { step ->
            Surface(
              color = palette.accentPrimary.copy(alpha = 0.12f),
              shape = RoundedCornerShape(10.dp),
              modifier =
                Modifier.weight(1f).height(48.dp).clickable {
                  val current = odometerText.toIntOrNull() ?: vehicle.currentOdometerKm
                  odometerText = (current + step).toString()
                },
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                Text(
                  text = "+$step",
                  style = TabularSmallStyle.copy(fontWeight = FontWeight.Bold),
                  color = palette.accentPrimary,
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          val km = odometerText.toIntOrNull() ?: vehicle.currentOdometerKm
          onSaveOdometer(km)
          onDismiss()
        },
        modifier = Modifier.testTag("confirm_odometer_button"),
      ) {
        Text("更新")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("取消")
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaintenanceLogEditorDialog(
  vehicle: VehicleEntity,
  existingLogs: List<CarMaintenanceLogEntity>,
  initialLog: CarMaintenanceLogEntity? = null,
  presetCategory: CarServiceCategory? = null,
  onDismiss: () -> Unit,
  onSave: (CarMaintenanceLogEntity) -> Unit,
) {
  val palette = LocalPodPalette.current
  val startCategory = initialLog?.category ?: presetCategory ?: CarServiceCategory.OIL_FILTER

  var selectedCategory by remember(initialLog, presetCategory) { mutableStateOf(startCategory) }
  var title by remember(initialLog, presetCategory) {
    mutableStateOf(initialLog?.title ?: presetCategory?.quickItems?.firstOrNull().orEmpty())
  }
  var odometerText by remember(initialLog) {
    mutableStateOf((initialLog?.odometerKm ?: vehicle.currentOdometerKm).toString())
  }
  var serviceDateMillis by remember(initialLog) {
    mutableLongStateOf(initialLog?.serviceDateMillis ?: System.currentTimeMillis())
  }
  var shop by remember(initialLog) { mutableStateOf(initialLog?.locationShop ?: "") }
  var costText by remember(initialLog) {
    mutableStateOf(
      initialLog?.costYuan?.takeIf { it > 0.0 }?.let {
        if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
      } ?: ""
    )
  }
  var notes by remember(initialLog) { mutableStateOf(initialLog?.notes ?: "") }
  var dueKmText by remember(initialLog, presetCategory) {
    val km =
      if (initialLog != null) initialLog.nextDueIntervalKm
      else startCategory.defaultKmInterval
    mutableStateOf(km?.toString() ?: "")
  }
  var dueMonthsText by remember(initialLog, presetCategory) {
    val m =
      if (initialLog != null) initialLog.nextDueMonths
      else startCategory.defaultMonthsInterval
    mutableStateOf(m?.toString() ?: "")
  }
  var showDatePicker by remember { mutableStateOf(false) }

  val recentShops = remember(existingLogs) { CarCareAdvisor.recentShopSuggestions(existingLogs) }
  val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

  if (showDatePicker) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = serviceDateMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { serviceDateMillis = it }
            showDatePicker = false
          }
        ) { Text("确定") }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text("取消") }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (initialLog == null) "记录维保事项" else "编辑维保记录",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("项目分类", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(CarServiceCategory.entries) { cat ->
            val selected = cat == selectedCategory
            Surface(
              color = if (selected) palette.accentPrimary else palette.lcdSurface,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, if (selected) palette.accentPrimary else palette.lcdDivider),
              modifier =
                Modifier.height(48.dp).clickable {
                  selectedCategory = cat
                  if (initialLog == null) {
                    dueKmText = cat.defaultKmInterval?.toString() ?: ""
                    dueMonthsText = cat.defaultMonthsInterval?.toString() ?: ""
                  }
                },
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.Center,
              ) {
                Text(
                  text = cat.label,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = if (selected) palette.lcdBackground else palette.lcdTextPrimary,
                )
              }
            }
          }
        }

        // Quick items for selected category
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(selectedCategory.quickItems) { suggestion ->
            Surface(
              color = palette.accentPrimary.copy(alpha = 0.10f),
              shape = RoundedCornerShape(8.dp),
              modifier =
                Modifier.height(48.dp).clickable {
                  title = suggestion
                },
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.Center,
              ) {
                Text(text = "+ $suggestion", fontSize = 11.5.sp, color = palette.accentPrimary)
              }
            }
          }
        }

        OutlinedTextField(
          value = title,
          onValueChange = { if (it.length <= 40) title = it },
          label = { Text("更换/维修内容 *") },
          placeholder = { Text("例如：更换全合成机油 + 机滤") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("log_title_input"),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = odometerText,
            onValueChange = { input -> odometerText = input.filter { it.isDigit() }.take(7) },
            label = { Text("当时里程 (km)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("log_odometer_input"),
          )
          OutlinedTextField(
            value = costText,
            onValueChange = { input ->
              val filtered = input.filter { it.isDigit() || it == '.' }
              if (filtered.count { it == '.' } <= 1 && filtered.length <= 8) costText = filtered
            },
            label = { Text("费用 (元)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(0.9f).testTag("log_cost_input"),
          )
        }

        // Service Date selector row
        Surface(
          color = palette.lcdSurface,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, palette.lcdDivider),
          modifier = Modifier.fillMaxWidth().height(48.dp).clickable { showDatePicker = true },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("服务日期", fontSize = 12.5.sp, color = palette.lcdTextSecondary)
            Text(
              text = dateFormatter.format(Date(serviceDateMillis)),
              style = TabularSmallStyle.copy(fontWeight = FontWeight.Bold),
              color = palette.accentPrimary,
            )
          }
        }

        OutlinedTextField(
          value = shop,
          onValueChange = { if (it.length <= 40) shop = it },
          label = { Text("维修/保养地点（门店）") },
          placeholder = { Text("例如：途虎养车(高新店) / 4S店") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("log_shop_input"),
        )

        if (recentShops.isNotEmpty()) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(recentShops) { historyShop ->
              Surface(
                color = palette.lcdSurface,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, palette.lcdDivider),
                modifier = Modifier.height(48.dp).clickable { shop = historyShop },
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 10.dp),
                  verticalArrangement = Arrangement.Center,
                ) {
                  Text(historyShop, fontSize = 11.5.sp, color = palette.lcdTextPrimary)
                }
              }
            }
          }
        }

        Text("下次提醒周期（留空则不提醒）", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = dueKmText,
            onValueChange = { input -> dueKmText = input.filter { it.isDigit() }.take(6) },
            label = { Text("周期里程 (km)") },
            placeholder = { Text("如 8000") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = dueMonthsText,
            onValueChange = { input -> dueMonthsText = input.filter { it.isDigit() }.take(3) },
            label = { Text("周期时间 (月)") },
            placeholder = { Text("如 6") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { if (it.length <= 150) notes = it },
          label = { Text("配件品牌 / 质保备注") },
          placeholder = { Text("例如：美孚1号 0W-20 4.5L，质保1年") },
          minLines = 2,
          maxLines = 3,
          modifier = Modifier.fillMaxWidth().testTag("log_notes_input"),
        )
        Spacer(modifier = Modifier.height(2.dp))
      }
    },
    confirmButton = {
      TextButton(
        enabled = title.isNotBlank(),
        onClick = {
          onSave(
            CarMaintenanceLogEntity(
              id = initialLog?.id ?: 0L,
              vehicleId = vehicle.id,
              categoryName = selectedCategory.name,
              title = title.trim(),
              odometerKm = odometerText.toIntOrNull() ?: vehicle.currentOdometerKm,
              serviceDateMillis = serviceDateMillis,
              locationShop = shop.trim(),
              costYuan = costText.toDoubleOrNull() ?: 0.0,
              notes = notes.trim(),
              nextDueIntervalKm = dueKmText.toIntOrNull()?.takeIf { it > 0 },
              nextDueMonths = dueMonthsText.toIntOrNull()?.takeIf { it > 0 },
              createdAtMillis = initialLog?.createdAtMillis ?: System.currentTimeMillis(),
            )
          )
          onDismiss()
        },
        modifier = Modifier.testTag("save_log_button"),
      ) {
        Text("保存记录")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("取消")
      }
    },
  )
}
