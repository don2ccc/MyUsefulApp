package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CareCategory
import com.example.data.CareDueStatus
import com.example.data.CareItemEntity
import com.example.data.CarePhotoStorage
import com.example.data.CareQuickPreset
import com.example.data.CareRecordEntity
import com.example.data.LOVE_CARE_PRESETS
import com.example.data.LoveCareMath
import com.example.ui.components.RecessedInstrumentWell
import com.example.ui.components.TactileButton
import com.example.ui.components.TactileCard
import com.example.ui.components.TactileChip
import com.example.ui.components.TactileIconBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularDisplayStyle

@Composable
fun LoveCareBranchContent(
  items: List<CareItemEntity>,
  records: List<CareRecordEntity>,
  hasNotifPermission: Boolean,
  onRequestNotifPermission: () -> Unit,
  onSaveItem: (CareItemEntity) -> Unit,
  onToggleItemEnabled: (Long, Boolean) -> Unit,
  onDeleteItem: (Long) -> Unit,
  onRecordCheckIn: (CareItemEntity, String, String?) -> Unit,
  onDeleteRecord: (CareRecordEntity) -> Unit,
) {
  val palette = LocalPodPalette.current

  var showAddDialog by remember { mutableStateOf(false) }
  var presetForAdd by remember { mutableStateOf<CareQuickPreset?>(null) }
  var editingItem by remember { mutableStateOf<CareItemEntity?>(null) }
  var checkingInItem by remember { mutableStateOf<CareItemEntity?>(null) }
  var previewRecord by remember { mutableStateOf<CareRecordEntity?>(null) }
  var filterItemId by remember { mutableStateOf<Long?>(null) }

  if (showAddDialog || editingItem != null) {
    CareItemEditorDialog(
      initialItem = editingItem,
      initialPreset = if (editingItem == null) presetForAdd else null,
      onDismiss = {
        showAddDialog = false
        presetForAdd = null
        editingItem = null
      },
      onSave = { item ->
        onSaveItem(item)
        if (!hasNotifPermission) {
          onRequestNotifPermission()
        }
      },
      onDelete = if (editingItem != null) onDeleteItem else null,
    )
  }

  if (checkingInItem != null) {
    val active = checkingInItem!!
    CareCheckInDialog(
      item = active,
      onDismiss = { checkingInItem = null },
      onConfirmRecord = { note, photoPath ->
        onRecordCheckIn(active, note, photoPath)
      },
    )
  }

  if (previewRecord != null) {
    CarePhotoPreviewDialog(
      record = previewRecord!!,
      onDismiss = { previewRecord = null },
    )
  }

  if (items.isEmpty()) {
    LoveCareEmptyState(
      onAddPreset = { preset ->
        presetForAdd = preset
        showAddDialog = true
      },
      onAddCustom = {
        presetForAdd = null
        showAddDialog = true
      },
    )
    return
  }

  val nowMillis = System.currentTimeMillis()
  val dueCount = remember(items) {
    items.count { it.isEnabled && LoveCareMath.dueStatusOf(it, nowMillis) != CareDueStatus.UPCOMING }
  }
  val filteredRecords =
    remember(records, filterItemId) {
      if (filterItemId == null) records else records.filter { it.itemId == filterItemId }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("love_care_list"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Hero Summary Card
    item {
      TactileCard(shape = RoundedCornerShape(20.dp), lipHeight = 3.dp, modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "周期关爱 · 拍照对比留档",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.lcdTextSecondary,
              )
              Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = "${records.size}",
                  style = TabularDisplayStyle.copy(fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold),
                  color = palette.lcdTextPrimary,
                )
                Text(
                  text = "次关爱记录 · ${items.size} 项计划",
                  fontSize = 12.sp,
                  color = palette.lcdTextSecondary,
                  modifier = Modifier.padding(bottom = 4.dp),
                )
              }
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Box(
                modifier =
                  Modifier.clip(RoundedCornerShape(999.dp))
                    .background(if (dueCount > 0) palette.limeAccent else palette.secondaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
              ) {
                Text(
                  text = if (dueCount > 0) "待办 $dueCount 项" else "全部按期",
                  fontFamily = JetBrainsMonoFamily,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (dueCount > 0) palette.limeOnColor else palette.accentPositive,
                )
              }

              Box(
                modifier =
                  Modifier.clip(RoundedCornerShape(999.dp))
                    .background(
                      if (hasNotifPermission) palette.surfaceRecessed
                      else palette.tertiaryContainer
                    )
                    .clickable(enabled = !hasNotifPermission, onClick = onRequestNotifPermission)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  Icon(
                    imageVector = if (hasNotifPermission) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                    contentDescription = null,
                    tint = if (hasNotifPermission) palette.accentPositive else palette.accentWarning,
                    modifier = Modifier.size(12.dp),
                  )
                  Text(
                    text = if (hasNotifPermission) "提醒已开" else "开通知",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (hasNotifPermission) palette.accentPositive else palette.accentWarning,
                  )
                }
              }
            }
          }

          TactileButton(
            label = "新增关爱事项",
            icon = Icons.Rounded.Add,
            onClick = {
              presetForAdd = null
              showAddDialog = true
            },
            faceColor = palette.accentPrimary,
            lipColor = palette.primaryLip,
            contentColor = Color.White,
            height = 48.dp,
            lipHeight = 2.5.dp,
            modifier = Modifier.fillMaxWidth().testTag("care_add_item_button"),
          )
        }
      }
    }

    // Periodic Care Items List
    items(items, key = { "care_item_${it.id}" }) { item ->
      val status = LoveCareMath.dueStatusOf(item, nowMillis)
      val countForItem = records.count { it.itemId == item.id }
      val icon = iconForCareCategory(item.category)
      val badgeColors =
        when (item.category) {
          CareCategory.ORTHODONTIC -> Triple(palette.primaryContainer, palette.primaryLip, Color.White)
          CareCategory.SKIN_WOUND -> Triple(palette.tertiaryContainer, palette.tertiaryLip, palette.accentWarning)
          CareCategory.EYE_CARE -> Triple(palette.secondaryContainer, palette.secondaryLip, palette.accentPositive)
          CareCategory.GROWTH -> Triple(palette.limeAccent, palette.limeLip, palette.limeOnColor)
          else -> Triple(palette.surfaceRecessed, palette.lipNeutral, palette.lcdTextPrimary)
        }
      val borderColor =
        when {
          !item.isEnabled -> palette.lcdDivider
          status == CareDueStatus.OVERDUE -> palette.accentWarning.copy(alpha = 0.72f)
          status == CareDueStatus.DUE_TODAY -> palette.limeLip
          else -> palette.lcdDivider
        }

      TactileCard(
        shape = RoundedCornerShape(18.dp),
        borderColor = borderColor,
        lipHeight = 2.5.dp,
        modifier = Modifier.fillMaxWidth().testTag("care_item_card_${item.id}"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            TactileIconBadge(
              icon = icon,
              faceColor = badgeColors.first,
              lipColor = badgeColors.second,
              iconTint = badgeColors.third,
              size = 42.dp,
              cornerRadius = 13.dp,
              iconSize = 21.dp,
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = item.title,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold,
                  color = palette.lcdTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f, fill = false),
                )
                Box(
                  modifier =
                    Modifier.clip(RoundedCornerShape(6.dp))
                      .background(palette.surfaceRecessed)
                      .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                  Text(item.personName, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.lcdTextSecondary)
                }
              }

              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = "每 ${item.intervalDays} 天 · ${item.reminderTimeText}",
                  fontFamily = JetBrainsMonoFamily,
                  fontSize = 11.sp,
                  color = palette.lcdTextSecondary,
                )
                Text(
                  text = "· ${LoveCareMath.formatRelativeDue(item, nowMillis)}",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold,
                  color =
                    when (status) {
                      CareDueStatus.OVERDUE -> palette.accentWarning
                      CareDueStatus.DUE_TODAY -> palette.accentPositive
                      CareDueStatus.UPCOMING -> palette.lcdTextSecondary
                    },
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            Switch(
              checked = item.isEnabled,
              onCheckedChange = { onToggleItemEnabled(item.id, it) },
              colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.accentPrimary),
            )
          }

          if (item.notes.isNotBlank()) {
            Text(
              text = item.notes,
              fontSize = 11.5.sp,
              color = palette.lcdTextSecondary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            TactileButton(
              label = "拍照打卡记录",
              icon = Icons.Rounded.PhotoCamera,
              onClick = { checkingInItem = item },
              faceColor = if (status == CareDueStatus.OVERDUE) palette.accentWarning else palette.accentPrimary,
              lipColor = if (status == CareDueStatus.OVERDUE) palette.tertiaryLip else palette.primaryLip,
              contentColor = Color.White,
              height = 48.dp,
              lipHeight = 2.5.dp,
              modifier = Modifier.weight(1f).testTag("care_checkin_btn_${item.id}"),
            )

            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.height(48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (filterItemId == item.id) palette.inverseSurface else palette.surfaceRecessed)
                  .clickable {
                    filterItemId = if (filterItemId == item.id) null else item.id
                  }
                  .padding(horizontal = 12.dp),
            ) {
              Text(
                text = "记录 $countForItem",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (filterItemId == item.id) palette.onInverseSurface else palette.lcdTextPrimary,
              )
            }

            IconButton(onClick = { editingItem = item }) {
              Icon(Icons.Rounded.Edit, contentDescription = "编辑事项", tint = palette.accentPrimary, modifier = Modifier.size(19.dp))
            }
          }
        }
      }
    }

    // Photo Timeline Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Rounded.History, contentDescription = null, tint = palette.lcdTextSecondary, modifier = Modifier.size(16.dp))
          Text(
            text = if (filterItemId == null) "全部关爱与照片记录" else "已筛选记录 (${filteredRecords.size})",
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = palette.lcdTextPrimary,
          )
        }
        if (filterItemId != null) {
          TactileChip(label = "显示全部", selected = false, onClick = { filterItemId = null })
        }
      }
    }

    if (filteredRecords.isEmpty()) {
      item {
        RecessedInstrumentWell(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text("还没有打卡记录", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.lcdTextPrimary)
            Text("点击上方「拍照打卡记录」开始留存每一次变化。", fontSize = 11.5.sp, color = palette.lcdTextSecondary)
          }
        }
      }
    } else {
      items(filteredRecords, key = { "care_rec_${it.id}" }) { record ->
        CareRecordTimelineCard(
          record = record,
          onClickPhoto = { previewRecord = record },
          onDelete = { onDeleteRecord(record) },
        )
      }
    }

    item {
      Text(
        text = "所有照片与记录均加密保存于本机私有目录，不上传云端。",
        fontSize = 11.sp,
        color = palette.lcdTextSecondary,
        modifier = Modifier.padding(top = 4.dp, bottom = 78.dp),
      )
    }
  }
}

@Composable
private fun CareRecordTimelineCard(
  record: CareRecordEntity,
  onClickPhoto: () -> Unit,
  onDelete: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val thumb by produceState<Bitmap?>(initialValue = null, key1 = record.photoPath) {
    value = CarePhotoStorage.decodeCareBitmap(record.photoPath)
  }

  TactileCard(shape = RoundedCornerShape(16.dp), lipHeight = 2.dp, modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(11.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      val bmp = thumb
      if (bmp != null) {
        Image(
          bitmap = bmp.asImageBitmap(),
          contentDescription = "点击查看大图",
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.size(64.dp)
              .clip(RoundedCornerShape(12.dp))
              .border(1.dp, palette.lcdDivider, RoundedCornerShape(12.dp))
              .clickable(onClick = onClickPhoto),
        )
      } else {
        RecessedInstrumentWell(cornerRadius = 12.dp, modifier = Modifier.size(50.dp)) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = palette.accentPositive, modifier = Modifier.size(20.dp))
          }
        }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "${record.itemTitleSnapshot} · ${record.personSnapshot}",
          fontSize = 13.5.sp,
          fontWeight = FontWeight.Bold,
          color = palette.lcdTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = LoveCareMath.formatShortDateTime(record.recordedAtMillis),
          fontFamily = JetBrainsMonoFamily,
          fontSize = 10.5.sp,
          color = palette.lcdTextSecondary,
        )
        if (record.note.isNotBlank()) {
          Text(
            text = record.note,
            fontSize = 12.sp,
            color = palette.lcdTextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      IconButton(onClick = onDelete) {
        Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除记录", tint = palette.lcdTextSecondary, modifier = Modifier.size(18.dp))
      }
    }
  }
}

@Composable
private fun LoveCareEmptyState(
  onAddPreset: (CareQuickPreset) -> Unit,
  onAddCustom: () -> Unit,
) {
  val palette = LocalPodPalette.current
  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 10.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Spacer(Modifier.height(6.dp))
    TactileIconBadge(
      icon = Icons.Rounded.Favorite,
      faceColor = palette.limeAccent,
      lipColor = palette.limeLip,
      iconTint = palette.limeOnColor,
      size = 60.dp,
      cornerRadius = 18.dp,
      iconSize = 30.dp,
    )
    Text(
      text = "爱心关爱 · 定期提醒与拍照留档",
      style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
      color = palette.lcdTextPrimary,
    )
    Text(
      text = "比如孩子牙齿矫正每 3 天调节一次、家人伤口定期换药观察，到点自动提醒，每次可拍照记录变化对比。",
      fontSize = 12.5.sp,
      lineHeight = 19.sp,
      color = palette.lcdTextSecondary,
    )

    TactileCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("一键使用常用场景", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.lcdTextSecondary)
        LOVE_CARE_PRESETS.forEach { preset ->
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surfaceRecessed)
                .clickable { onAddPreset(preset) }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(preset.title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = palette.lcdTextPrimary)
              Text("${preset.personHint} · 每 ${preset.intervalDays} 天 ${preset.reminderTimeText}", fontSize = 11.sp, color = palette.lcdTextSecondary)
            }
            Icon(Icons.Rounded.Add, contentDescription = "使用模板", tint = palette.accentPrimary, modifier = Modifier.size(20.dp))
          }
        }
      }
    }

    TactileButton(
      label = "自定义关爱提醒",
      icon = Icons.Rounded.Add,
      onClick = onAddCustom,
      faceColor = palette.accentPrimary,
      lipColor = palette.primaryLip,
      contentColor = Color.White,
      height = 50.dp,
      modifier = Modifier.fillMaxWidth().testTag("care_create_custom_button"),
    )
    Spacer(Modifier.height(72.dp))
  }
}

private fun iconForCareCategory(category: CareCategory): ImageVector =
  when (category) {
    CareCategory.ORTHODONTIC -> Icons.Rounded.MedicalServices
    CareCategory.SKIN_WOUND -> Icons.Rounded.Healing
    CareCategory.EYE_CARE -> Icons.Rounded.Visibility
    CareCategory.REHAB -> Icons.Rounded.FitnessCenter
    CareCategory.GROWTH -> Icons.Rounded.Height
    CareCategory.OTHER -> Icons.Rounded.Favorite
  }
