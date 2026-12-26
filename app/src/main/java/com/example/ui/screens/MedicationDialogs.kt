package com.example.ui.screens

import android.app.TimePickerDialog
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.CHRONIC_CONDITION_PRESETS
import com.example.data.COMMON_MED_TIME_PRESETS
import com.example.data.MedicationAnalytics
import com.example.data.MedicationMealTiming
import com.example.data.MedicationPlanEntity
import com.example.data.MedicationProfileEntity
import com.example.ui.components.TactileButton
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicationProfileDialog(
  initialProfile: MedicationProfileEntity?,
  onDismiss: () -> Unit,
  onSave: (id: Long, name: String, relation: String, conditions: String, allergyNote: String, doctorNote: String) -> Unit,
  onDelete: ((Long) -> Unit)? = null,
) {
  val palette = LocalPodPalette.current
  var name by remember(initialProfile) { mutableStateOf(initialProfile?.name ?: "") }
  var relation by remember(initialProfile) { mutableStateOf(initialProfile?.relation ?: "本人") }
  val selectedConditions =
    remember(initialProfile) {
      mutableStateListOf<String>().apply {
        if (initialProfile != null) addAll(initialProfile.conditionList)
      }
    }
  var allergyNote by remember(initialProfile) { mutableStateOf(initialProfile?.allergyNote ?: "") }
  var doctorNote by remember(initialProfile) { mutableStateOf(initialProfile?.doctorNote ?: "") }
  var showDeleteConfirm by remember { mutableStateOf(false) }

  if (showDeleteConfirm && initialProfile != null && onDelete != null) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      containerColor = palette.lcdSurface,
      title = { Text("删除档案「${initialProfile.name}」？", color = palette.lcdTextPrimary, fontWeight = FontWeight.Bold) },
      text = { Text("该档案下的所有用药计划与打卡历史将一并清除。", color = palette.lcdTextSecondary) },
      confirmButton = {
        TextButton(
          onClick = {
            onDelete(initialProfile.id)
            showDeleteConfirm = false
            onDismiss()
          },
        ) {
          Text("删除", color = palette.accentDanger, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text("取消", color = palette.lcdTextSecondary) }
      },
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.lcdSurface,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = if (initialProfile == null) "新建用药档案" else "编辑用药档案",
          fontWeight = FontWeight.Bold,
          color = palette.lcdTextPrimary,
        )
        if (initialProfile != null && onDelete != null) {
          TextButton(onClick = { showDeleteConfirm = true }) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除档案", tint = palette.accentDanger, modifier = Modifier.size(18.dp))
          }
        }
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { if (it.length <= 20) name = it },
          label = { Text("档案名称（如：我 / 爸爸）") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("med_profile_name_input"),
        )

        Text("关系", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.lcdTextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("本人", "父亲", "母亲", "伴侣", "其他家人").forEach { option ->
            SelectablePill(
              label = option,
              selected = relation == option,
              onClick = { relation = option },
            )
          }
        }

        Text("关注的健康管理项（可多选）", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.lcdTextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          CHRONIC_CONDITION_PRESETS.forEach { cond ->
            val selected = cond in selectedConditions
            SelectablePill(
              label = cond,
              selected = selected,
              onClick = {
                if (selected) selectedConditions.remove(cond)
                else selectedConditions.add(cond)
              },
            )
          }
        }

        OutlinedTextField(
          value = allergyNote,
          onValueChange = { if (it.length <= 80) allergyNote = it },
          label = { Text("药物过敏史（选填）") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = doctorNote,
          onValueChange = { if (it.length <= 160) doctorNote = it },
          label = { Text("医嘱 / 就诊医院备忘（选填）") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      TactileButton(
        label = "保存档案",
        enabled = name.isNotBlank(),
        onClick = {
          onSave(
            initialProfile?.id ?: 0L,
            name.trim(),
            relation,
            selectedConditions.joinToString(","),
            allergyNote.trim(),
            doctorNote.trim(),
          )
          onDismiss()
        },
        height = 48.dp,
        modifier = Modifier.testTag("med_save_profile_button"),
      )
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("取消", color = palette.lcdTextSecondary)
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicationPlanDialog(
  profileId: Long,
  defaultCondition: String,
  initialPlan: MedicationPlanEntity?,
  onDismiss: () -> Unit,
  onSave: (MedicationPlanEntity) -> Unit,
  onDelete: ((Long) -> Unit)? = null,
) {
  val context = LocalContext.current
  val palette = LocalPodPalette.current

  var name by remember(initialPlan) { mutableStateOf(initialPlan?.name ?: "") }
  var dosage by remember(initialPlan) { mutableStateOf(initialPlan?.dosageText ?: "1 片") }
  var conditionTag by remember(initialPlan) { mutableStateOf(initialPlan?.conditionTag ?: defaultCondition) }
  var mealTiming by remember(initialPlan) {
    mutableStateOf(initialPlan?.mealTiming ?: MedicationMealTiming.AFTER_MEAL)
  }
  val selectedTimes =
    remember(initialPlan) {
      mutableStateListOf<String>().apply {
        val seed = initialPlan?.reminderTimes.orEmpty().ifEmpty { listOf("08:00") }
        addAll(seed)
      }
    }
  val selectedDays =
    remember(initialPlan) {
      mutableStateListOf<Int>().apply {
        addAll((initialPlan?.activeDays ?: setOf(1, 2, 3, 4, 5, 6, 7)).sorted())
      }
    }
  var stockText by remember(initialPlan) { mutableStateOf(initialPlan?.remainingStock?.toString() ?: "") }
  var notes by remember(initialPlan) { mutableStateOf(initialPlan?.notes ?: "") }

  val dayLabels = listOf(1 to "一", 2 to "二", 3 to "三", 4 to "四", 5 to "五", 6 to "六", 7 to "日")

  val openTimePicker = {
    TimePickerDialog(
      context,
      { _, hour, minute ->
        val formatted = MedicationAnalytics.formatTimeHm(hour, minute)
        if (formatted !in selectedTimes) {
          selectedTimes.add(formatted)
          selectedTimes.sort()
        }
      },
      8,
      0,
      true,
    ).show()
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.lcdSurface,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = if (initialPlan == null) "添加用药提醒" else "编辑用药提醒",
          fontWeight = FontWeight.Bold,
          color = palette.lcdTextPrimary,
        )
        if (initialPlan != null && onDelete != null) {
          TextButton(
            onClick = {
              onDelete(initialPlan.id)
              onDismiss()
            },
          ) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除药品", tint = palette.accentDanger, modifier = Modifier.size(18.dp))
          }
        }
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { if (it.length <= 40) name = it },
          label = { Text("药品名称（如：氨氯地平 / 二甲双胍）") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("med_plan_name_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = dosage,
            onValueChange = { if (it.length <= 24) dosage = it },
            label = { Text("每次剂量") },
            singleLine = true,
            modifier = Modifier.weight(1.2f),
          )
          OutlinedTextField(
            value = stockText,
            onValueChange = { raw -> stockText = raw.filter { it.isDigit() }.take(4) },
            label = { Text("余量(选填)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
        }

        Text("餐时建议", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.lcdTextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          MedicationMealTiming.entries.forEach { option ->
            SelectablePill(
              label = option.shortLabel,
              selected = mealTiming == option,
              onClick = { mealTiming = option },
            )
          }
        }

        Text("分类标签", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.lcdTextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          CHRONIC_CONDITION_PRESETS.take(6).forEach { tag ->
            SelectablePill(
              label = tag,
              selected = conditionTag == tag,
              onClick = { conditionTag = tag },
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("每日提醒时间", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.lcdTextSecondary)
          TextButton(onClick = openTimePicker) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(2.dp))
            Text("自定义时间", fontSize = 12.sp)
          }
        }

        // Currently selected times (tap to remove if > 1)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          selectedTimes.forEach { t ->
            Box(
              modifier =
                Modifier.height(48.dp)
                  .clickable(enabled = selectedTimes.size > 1) { selectedTimes.remove(t) },
              contentAlignment = Alignment.Center,
            ) {
              Row(
                modifier =
                  Modifier.clip(RoundedCornerShape(10.dp))
                    .background(palette.accentPrimary)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = t,
                  fontFamily = JetBrainsMonoFamily,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
                if (selectedTimes.size > 1) {
                  Icon(Icons.Rounded.Close, contentDescription = "移除 $t", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(13.dp))
                }
              }
            }
          }
        }

        // Quick preset time toggles
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          COMMON_MED_TIME_PRESETS.filter { it !in selectedTimes }.forEach { preset ->
            SelectablePill(
              label = "+ $preset",
              selected = false,
              onClick = {
                selectedTimes.add(preset)
                selectedTimes.sort()
              },
            )
          }
        }

        Text("重复周期", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.lcdTextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          dayLabels.forEach { (isoDay, label) ->
            val checked = isoDay in selectedDays
            SelectablePill(
              label = label,
              selected = checked,
              onClick = {
                if (checked && selectedDays.size > 1) selectedDays.remove(isoDay)
                else if (!checked) selectedDays.add(isoDay)
              },
            )
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { if (it.length <= 120) notes = it },
          label = { Text("备注（如：不可掰开 / 配合测血压）") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      TactileButton(
        label = "保存提醒",
        enabled = name.isNotBlank() && selectedTimes.isNotEmpty(),
        onClick = {
          val plan =
            MedicationPlanEntity(
              id = initialPlan?.id ?: 0L,
              profileId = profileId,
              name = name.trim(),
              dosageText = dosage.trim().ifEmpty { "1 片" },
              conditionTag = conditionTag,
              mealTimingName = mealTiming.name,
              timesCsv = selectedTimes.distinct().sorted().joinToString(","),
              daysOfWeekCsv = selectedDays.distinct().sorted().joinToString(","),
              remainingStock = stockText.toIntOrNull(),
              notes = notes.trim(),
              isEnabled = initialPlan?.isEnabled ?: true,
              createdAtMillis = initialPlan?.createdAtMillis ?: System.currentTimeMillis(),
            )
          onSave(plan)
          onDismiss()
        },
        height = 48.dp,
        modifier = Modifier.testTag("med_save_plan_button"),
      )
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("取消", color = palette.lcdTextSecondary)
      }
    },
  )
}

@Composable
private fun SelectablePill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val palette = LocalPodPalette.current
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier.height(48.dp)
        .clickable(onClick = onClick),
  ) {
    Box(
      modifier =
        Modifier.clip(RoundedCornerShape(999.dp))
          .background(if (selected) palette.inverseSurface else palette.surfaceRecessed)
          .border(1.dp, if (selected) palette.inverseSurface else palette.lcdDivider, RoundedCornerShape(999.dp))
          .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(
          fontSize = 11.5.sp,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        ),
        color = if (selected) palette.onInverseSurface else palette.lcdTextPrimary,
      )
    }
  }
}
