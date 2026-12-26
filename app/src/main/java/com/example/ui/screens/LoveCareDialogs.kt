package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.CareCategory
import com.example.data.CareItemEntity
import com.example.data.CarePhotoStorage
import com.example.data.CareQuickPreset
import com.example.data.CareRecordEntity
import com.example.data.LOVE_CARE_PRESETS
import com.example.data.LoveCareMath
import com.example.data.MedicationAnalytics
import com.example.ui.components.RecessedInstrumentWell
import com.example.ui.components.TactileButton
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareItemEditorDialog(
  initialItem: CareItemEntity?,
  initialPreset: CareQuickPreset? = null,
  onDismiss: () -> Unit,
  onSave: (CareItemEntity) -> Unit,
  onDelete: ((Long) -> Unit)? = null,
) {
  val context = LocalContext.current
  val palette = LocalPodPalette.current

  var title by remember(initialItem, initialPreset) {
    mutableStateOf(initialItem?.title ?: initialPreset?.title ?: "")
  }
  var personName by remember(initialItem, initialPreset) {
    mutableStateOf(initialItem?.personName ?: initialPreset?.personHint ?: "孩子")
  }
  var category by remember(initialItem, initialPreset) {
    mutableStateOf(initialItem?.category ?: initialPreset?.category ?: CareCategory.ORTHODONTIC)
  }
  var intervalDays by remember(initialItem, initialPreset) {
    mutableIntStateOf(initialItem?.intervalDays ?: initialPreset?.intervalDays ?: 3)
  }
  var reminderTime by remember(initialItem, initialPreset) {
    mutableStateOf(initialItem?.reminderTimeText ?: initialPreset?.reminderTimeText ?: "20:00")
  }
  var startToday by remember(initialItem) { mutableStateOf(true) }
  var notes by remember(initialItem, initialPreset) {
    mutableStateOf(initialItem?.notes ?: initialPreset?.noteHint ?: "")
  }

  val openTimePicker = {
    val (curH, curM) = MedicationAnalytics.parseTimeHm(reminderTime) ?: (20 to 0)
    TimePickerDialog(
      context,
      { _, hour, minute ->
        reminderTime = MedicationAnalytics.formatTimeHm(hour, minute)
      },
      curH,
      curM,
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
          text = if (initialItem == null) "新建关爱提醒" else "编辑关爱提醒",
          fontWeight = FontWeight.Bold,
          color = palette.lcdTextPrimary,
        )
        if (initialItem != null && onDelete != null) {
          IconButton(
            onClick = {
              onDelete(initialItem.id)
              onDismiss()
            },
          ) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除事项", tint = palette.accentDanger, modifier = Modifier.size(19.dp))
          }
        }
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (initialItem == null) {
          Text("常用模板", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = palette.lcdTextSecondary)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LOVE_CARE_PRESETS.forEach { preset ->
              CareSelectablePill(
                label = "${preset.title}·${preset.intervalDays}天",
                selected = title == preset.title && intervalDays == preset.intervalDays,
                onClick = {
                  title = preset.title
                  personName = preset.personHint
                  category = preset.category
                  intervalDays = preset.intervalDays
                  reminderTime = preset.reminderTimeText
                  notes = preset.noteHint
                },
              )
            }
          }
        }

        OutlinedTextField(
          value = title,
          onValueChange = { if (it.length <= 32) title = it },
          label = { Text("关爱事项（如：牙齿矫正调节）") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("care_item_title_input"),
        )
        OutlinedTextField(
          value = personName,
          onValueChange = { if (it.length <= 16) personName = it },
          label = { Text("关爱对象（如：孩子 / 妈妈）") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Text("分类", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = palette.lcdTextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          CareCategory.entries.forEach { cat ->
            CareSelectablePill(
              label = cat.label,
              selected = category == cat,
              onClick = { category = cat },
            )
          }
        }

        // Interval days stepper + quick chips
        Text("提醒周期（每几天一次）", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = palette.lcdTextSecondary)
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surfaceRecessed)
                .border(1.dp, palette.lcdDivider, RoundedCornerShape(12.dp))
                .clickable { if (intervalDays > 1) intervalDays-- },
          ) {
            Icon(Icons.Rounded.Remove, contentDescription = "减少天数", tint = palette.lcdTextPrimary)
          }

          RecessedInstrumentWell(cornerRadius = 12.dp, modifier = Modifier.weight(1f).height(48.dp)) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              Text(
                text = "每 $intervalDays 天一次",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = palette.accentPrimary,
              )
            }
          }

          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surfaceRecessed)
                .border(1.dp, palette.lcdDivider, RoundedCornerShape(12.dp))
                .clickable { if (intervalDays < 90) intervalDays++ },
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "增加天数", tint = palette.lcdTextPrimary)
          }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(1, 2, 3, 5, 7, 14, 30).forEach { days ->
            CareSelectablePill(
              label = "${days}天",
              selected = intervalDays == days,
              onClick = { intervalDays = days },
            )
          }
        }

        // Reminder time picker row
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(palette.surfaceRecessed)
              .clickable(onClick = openTimePicker)
              .padding(horizontal = 12.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
            Text("提醒时间", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.lcdTextPrimary)
          }
          Text(
            text = reminderTime,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = palette.accentPrimary,
          )
        }

        if (initialItem == null) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = if (startToday) "今天到点先提醒我" else "$intervalDays 天后再首次提醒",
              fontSize = 12.sp,
              color = palette.lcdTextSecondary,
            )
            Switch(
              checked = startToday,
              onCheckedChange = { startToday = it },
              colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.accentPrimary),
            )
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { if (it.length <= 160) notes = it },
          label = { Text("操作要点 / 备注（选填）") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      TactileButton(
        label = "保存提醒",
        enabled = title.isNotBlank(),
        onClick = {
          val nextDue =
            if (initialItem != null) {
              if (initialItem.lastDoneAtMillis != null) {
                LoveCareMath.computeNextDueMillis(intervalDays, reminderTime, initialItem.lastDoneAtMillis)
              } else {
                LoveCareMath.computeInitialNextDueMillis(intervalDays, reminderTime, startToday = true)
              }
            } else {
              LoveCareMath.computeInitialNextDueMillis(intervalDays, reminderTime, startToday = startToday)
            }
          val entity =
            CareItemEntity(
              id = initialItem?.id ?: 0L,
              title = title.trim(),
              personName = personName.trim().ifEmpty { "家人" },
              categoryName = category.name,
              intervalDays = intervalDays,
              reminderTimeText = reminderTime,
              lastDoneAtMillis = initialItem?.lastDoneAtMillis,
              nextDueAtMillis = nextDue,
              notes = notes.trim(),
              isEnabled = initialItem?.isEnabled ?: true,
              createdAtMillis = initialItem?.createdAtMillis ?: System.currentTimeMillis(),
            )
          onSave(entity)
          onDismiss()
        },
        height = 48.dp,
        modifier = Modifier.testTag("care_save_item_button"),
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
fun CareCheckInDialog(
  item: CareItemEntity,
  onDismiss: () -> Unit,
  onConfirmRecord: (note: String, savedPhotoPath: String?) -> Unit,
) {
  val context = LocalContext.current
  val palette = LocalPodPalette.current
  val scope = rememberCoroutineScope()

  var note by remember { mutableStateOf("") }
  var savedPhotoPath by remember { mutableStateOf<String?>(null) }
  var isProcessingPhoto by remember { mutableStateOf(false) }
  var statusHint by remember { mutableStateOf<String?>(null) }
  var pendingCameraFile by remember { mutableStateOf<File?>(null) }

  val previewBitmap by
    produceState<Bitmap?>(initialValue = null, key1 = savedPhotoPath) {
      value = CarePhotoStorage.decodeCareBitmap(savedPhotoPath)
    }

  val cameraLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
      val file = pendingCameraFile
      pendingCameraFile = null
      if (success && file != null && file.exists()) {
        val oldPath = savedPhotoPath
        isProcessingPhoto = true
        statusHint = null
        scope.launch {
          val persisted = CarePhotoStorage.saveCarePhoto(context, item.id, Uri.fromFile(file))
          CarePhotoStorage.deleteTempFileIfCache(context, file)
          if (persisted != null) {
            if (oldPath != null && oldPath != persisted) {
              CarePhotoStorage.deleteCarePhotoFile(context, oldPath)
            }
            savedPhotoPath = persisted
          } else {
            statusHint = "照片保存失败，请重试"
          }
          isProcessingPhoto = false
        }
      } else {
        CarePhotoStorage.deleteTempFileIfCache(context, file)
      }
    }

  val launchCamera = {
    runCatching {
      val tempFile = CarePhotoStorage.createTempCameraCaptureFile(context)
      pendingCameraFile = tempFile
      val authority = "${context.packageName}.fileprovider"
      val contentUri = FileProvider.getUriForFile(context, authority, tempFile)
      cameraLauncher.launch(contentUri)
    }.onFailure {
      statusHint = "未能启动相机，可改用「从相册选」"
    }
  }

  val cameraPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        launchCamera()
      } else {
        statusHint = "未开启相机权限，仍可直接从相册选择照片"
      }
    }

  val galleryLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        val oldPath = savedPhotoPath
        isProcessingPhoto = true
        statusHint = null
        scope.launch {
          val persisted = CarePhotoStorage.saveCarePhoto(context, item.id, uri)
          if (persisted != null) {
            if (oldPath != null && oldPath != persisted) {
              CarePhotoStorage.deleteCarePhotoFile(context, oldPath)
            }
            savedPhotoPath = persisted
          } else {
            statusHint = "读取相册照片失败，请重试"
          }
          isProcessingPhoto = false
        }
      }
    }

  val requestCameraAndCapture = {
    val hasCamera =
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    if (hasCamera) {
      launchCamera()
    } else {
      cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  val cancelAndCleanup = {
    CarePhotoStorage.deleteCarePhotoFile(context, savedPhotoPath)
    CarePhotoStorage.deleteTempFileIfCache(context, pendingCameraFile)
    onDismiss()
  }

  AlertDialog(
    onDismissRequest = cancelAndCleanup,
    containerColor = palette.lcdSurface,
    title = {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "记录 · ${item.title}",
          fontWeight = FontWeight.Bold,
          color = palette.lcdTextPrimary,
        )
        Text(
          text = "${item.personName} · 完成后将自动提醒下次（${item.intervalDays} 天后 ${item.reminderTimeText}）",
          fontSize = 11.5.sp,
          color = palette.lcdTextSecondary,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Photo capture / preview well
        RecessedInstrumentWell(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
          val bmp = previewBitmap
          if (bmp != null) {
            Box(modifier = Modifier.fillMaxWidth().height(176.dp)) {
              Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "本次关爱记录照片预览",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)),
              )
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.align(Alignment.TopEnd)
                    .size(48.dp)
                    .clickable {
                      CarePhotoStorage.deleteCarePhotoFile(context, savedPhotoPath)
                      savedPhotoPath = null
                    },
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier =
                    Modifier.size(30.dp)
                      .clip(CircleShape)
                      .background(Color(0xFF0E1219).copy(alpha = 0.72f)),
                ) {
                  Icon(Icons.Rounded.Close, contentDescription = "移除照片", tint = Color.White, modifier = Modifier.size(16.dp))
                }
              }
            }
          } else {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 12.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.PhotoCamera,
                contentDescription = null,
                tint = palette.accentPrimary,
                modifier = Modifier.size(28.dp),
              )
              Text(
                text = if (isProcessingPhoto) "正在压缩保存照片…" else "拍一张照片留档对比（选填）",
                fontSize = 12.sp,
                color = palette.lcdTextSecondary,
              )
            }
          }
        }

        // Dual photo source buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TactileButton(
            label = if (savedPhotoPath != null) "重拍" else "拍照记录",
            icon = Icons.Rounded.PhotoCamera,
            onClick = { requestCameraAndCapture() },
            faceColor = palette.accentPrimary,
            lipColor = palette.primaryLip,
            contentColor = Color.White,
            height = 48.dp,
            lipHeight = 2.5.dp,
            modifier = Modifier.weight(1f).testTag("care_take_photo_button"),
          )
          TactileButton(
            label = "从相册选",
            icon = Icons.Rounded.PhotoLibrary,
            onClick = {
              galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            faceColor = palette.surfaceRecessed,
            lipColor = palette.lipNeutral,
            contentColor = palette.lcdTextPrimary,
            height = 48.dp,
            lipHeight = 2.dp,
            modifier = Modifier.weight(1f).testTag("care_pick_photo_button"),
          )
        }

        if (!statusHint.isNullOrBlank()) {
          Text(
            text = statusHint!!,
            fontSize = 11.5.sp,
            color = palette.accentWarning,
          )
        }

        OutlinedTextField(
          value = note,
          onValueChange = { if (it.length <= 200) note = it },
          label = { Text("本次记录备注（如：已调 1/4 圈，无不适）") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth().testTag("care_checkin_note_input"),
        )
      }
    },
    confirmButton = {
      TactileButton(
        label = "完成并打卡",
        enabled = !isProcessingPhoto,
        onClick = {
          onConfirmRecord(note.trim(), savedPhotoPath)
          onDismiss()
        },
        height = 48.dp,
        modifier = Modifier.testTag("care_confirm_checkin_button"),
      )
    },
    dismissButton = {
      TextButton(onClick = cancelAndCleanup) {
        Text("取消", color = palette.lcdTextSecondary)
      }
    },
  )
}

@Composable
fun CarePhotoPreviewDialog(
  record: CareRecordEntity,
  onDismiss: () -> Unit,
) {
  val bitmap by produceState<Bitmap?>(initialValue = null, key1 = record.photoPath) {
    value = CarePhotoStorage.decodeCareBitmap(record.photoPath)
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color(0xE80A0D13))
          .clickable(onClick = onDismiss)
          .padding(16.dp),
    ) {
      IconButton(
        onClick = onDismiss,
        modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp),
      ) {
        Icon(Icons.Rounded.Close, contentDescription = "关闭预览", tint = Color.White, modifier = Modifier.size(26.dp))
      }

      Column(
        modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        val bmp = bitmap
        if (bmp != null) {
          Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "${record.itemTitleSnapshot}照片",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).clip(RoundedCornerShape(16.dp)),
          )
        } else {
          Text("照片无法读取或已删除", color = Color.White.copy(alpha = 0.75f))
        }

        Column(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(Color(0xFF161C27).copy(alpha = 0.92f))
              .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "${record.itemTitleSnapshot} · ${record.personSnapshot}",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = LoveCareMath.formatShortDateTime(record.recordedAtMillis),
            fontFamily = JetBrainsMonoFamily,
            color = Color(0xFF9FB0CA),
            fontSize = 11.5.sp,
          )
          if (record.note.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
              text = record.note,
              color = Color.White.copy(alpha = 0.88f),
              fontSize = 13.sp,
              lineHeight = 19.sp,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CareSelectablePill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val palette = LocalPodPalette.current
  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier.height(48.dp).clickable(onClick = onClick),
  ) {
    Box(
      modifier =
        Modifier.clip(RoundedCornerShape(999.dp))
          .background(if (selected) palette.inverseSurface else palette.surfaceRecessed)
          .border(1.dp, if (selected) palette.inverseSurface else palette.lcdDivider, RoundedCornerShape(999.dp))
          .padding(horizontal = 11.dp, vertical = 6.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(
          fontSize = 11.sp,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        ),
        color = if (selected) palette.onInverseSurface else palette.lcdTextPrimary,
      )
    }
  }
}
