package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CarCareAdvisor
import com.example.data.CarDueAssessment
import com.example.data.CarDueSeverity
import com.example.data.CarMaintenanceLogEntity
import com.example.data.CarPhotoStorage
import com.example.data.CarServiceCategory
import com.example.data.VehicleEntity
import com.example.ui.components.RecessedInstrumentWell
import com.example.ui.components.TactileButton
import com.example.ui.components.TactileCard
import com.example.ui.components.TactileIconBadge
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularDisplayStyle
import com.example.ui.theme.TabularMediumStyle
import com.example.ui.theme.TabularSmallStyle
import com.example.viewmodel.CarCareTab
import com.example.viewmodel.CarCareUiState
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CarCareScreen(
  state: CarCareUiState,
  onSelectTab: (CarCareTab) -> Unit,
  onSelectVehicle: (Long) -> Unit,
  onSaveVehicle: (id: Long, name: String, plateNumber: String, modelYear: String, odometerKm: Int, specsNote: String) -> Unit,
  onUpdateOdometer: (vehicleId: Long, odometerKm: Int) -> Unit,
  onUpdateVehiclePhoto: (vehicleId: Long, uri: Uri?) -> Unit,
  onDeleteVehicle: (Long) -> Unit,
  onSaveLog: (CarMaintenanceLogEntity) -> Unit,
  onDeleteLog: (Long) -> Unit,
) {
  val palette = LocalPodPalette.current
  val selectedVehicle = state.selectedVehicle

  var showAddVehicleDialog by remember { mutableStateOf(false) }
  var editingVehicle by remember { mutableStateOf<VehicleEntity?>(null) }
  var showOdometerDialog by remember { mutableStateOf(false) }
  var logEditorRequest by remember { mutableStateOf<Pair<CarMaintenanceLogEntity?, CarServiceCategory?>?>(null) }

  if (showAddVehicleDialog || editingVehicle != null) {
    VehicleEditorDialog(
      initialVehicle = editingVehicle,
      onDismiss = {
        showAddVehicleDialog = false
        editingVehicle = null
      },
      onSave = onSaveVehicle,
      onDelete = if (editingVehicle != null) onDeleteVehicle else null,
    )
  }

  if (showOdometerDialog && selectedVehicle != null) {
    QuickOdometerDialog(
      vehicle = selectedVehicle,
      onDismiss = { showOdometerDialog = false },
      onSaveOdometer = { km -> onUpdateOdometer(selectedVehicle.id, km) },
    )
  }

  if (logEditorRequest != null && selectedVehicle != null) {
    MaintenanceLogEditorDialog(
      vehicle = selectedVehicle,
      existingLogs = state.logs.filter { it.vehicleId == selectedVehicle.id },
      initialLog = logEditorRequest?.first,
      presetCategory = logEditorRequest?.second,
      onDismiss = { logEditorRequest = null },
      onSave = onSaveLog,
    )
  }

  if (selectedVehicle == null) {
    CarEmptyGarageState(
      onAddFirstVehicle = { showAddVehicleDialog = true },
    )
    return
  }

  val vehicleLogs = remember(state.logs, selectedVehicle.id) {
    state.logs.filter { it.vehicleId == selectedVehicle.id }
  }

  Column(
    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Hero Vehicle Photo Showcase (Zero-permission Android Photo Picker)
    VehicleHeroPhotoBanner(
      vehicle = selectedVehicle,
      onUpdatePhoto = { uri -> onUpdateVehiclePhoto(selectedVehicle.id, uri) },
      onRemovePhoto = { onUpdateVehiclePhoto(selectedVehicle.id, null) },
    )

    // Vehicle Selector + Quick Add Log CTA
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      LazyRow(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(state.vehicles, key = { it.id }) { vehicle ->
          val active = vehicle.id == selectedVehicle.id
          Surface(
            color = if (active) palette.accentPrimary.copy(alpha = 0.16f) else palette.lcdSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.lcdDivider),
            modifier =
              Modifier.height(48.dp)
                .clickable { onSelectVehicle(vehicle.id) }
                .testTag("vehicle_chip_${vehicle.id}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.DirectionsCar,
                contentDescription = null,
                tint = if (active) palette.accentPrimary else palette.lcdTextSecondary,
                modifier = Modifier.size(16.dp),
              )
              Column {
                Text(
                  text = vehicle.name,
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = palette.lcdTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (vehicle.plateNumber.isNotBlank()) {
                  Text(
                    text = vehicle.plateNumber,
                    fontSize = 9.5.sp,
                    color = palette.lcdTextSecondary,
                  )
                }
              }
            }
          }
        }
        item {
          Surface(
            color = palette.lcdSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, palette.lcdDivider),
            modifier =
              Modifier.height(48.dp)
                .clickable { showAddVehicleDialog = true }
                .testTag("add_vehicle_chip"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "添加车辆",
                tint = palette.lcdTextSecondary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      IconButton(
        onClick = { editingVehicle = selectedVehicle },
        modifier = Modifier.testTag("edit_vehicle_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Tune,
          contentDescription = "管理当前车辆",
          tint = palette.lcdTextSecondary,
          modifier = Modifier.size(20.dp),
        )
      }

      Button(
        onClick = { logEditorRequest = null to null },
        colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.height(48.dp).testTag("add_car_log_button"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("记一笔", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
      }
    }

    // 3-Pill Switcher
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(palette.lcdSurface)
          .border(1.dp, palette.lcdDivider, RoundedCornerShape(14.dp))
          .padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      CarCareTab.entries.forEach { tab ->
        val selected = state.activeTab == tab
        Box(
          modifier =
            Modifier.weight(1f)
              .height(40.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(if (selected) palette.accentPrimary else Color.Transparent)
              .clickable { onSelectTab(tab) }
              .testTag("car_tab_${tab.name.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = tab.label,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) palette.lcdBackground else palette.lcdTextSecondary,
          )
        }
      }
    }

    AnimatedContent(
      targetState = state.activeTab,
      transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
      label = "carCareTabTransition",
      modifier = Modifier.weight(1f).fillMaxWidth(),
    ) { activeTab ->
      when (activeTab) {
        CarCareTab.RADAR ->
          CarRadarTabContent(
            vehicle = selectedVehicle,
            logs = vehicleLogs,
            onOpenOdometerDialog = { showOdometerDialog = true },
            onQuickLogCategory = { category -> logEditorRequest = null to category },
          )
        CarCareTab.LOGS ->
          CarLogsTabContent(
            logs = vehicleLogs,
            onEditLog = { log -> logEditorRequest = log to null },
            onDeleteLog = onDeleteLog,
          )
        CarCareTab.EXPENSES ->
          CarExpensesAndMemoTabContent(
            vehicle = selectedVehicle,
            logs = vehicleLogs,
            onEditVehicle = { editingVehicle = selectedVehicle },
          )
      }
    }
  }
}

@Composable
private fun VehicleHeroPhotoBanner(
  vehicle: VehicleEntity,
  onUpdatePhoto: (Uri) -> Unit,
  onRemovePhoto: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.US) }
  val latestOnUpdatePhoto by rememberUpdatedState(onUpdatePhoto)
  var showRemoveConfirm by remember(vehicle.id) { mutableStateOf(false) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
      if (uri != null) {
        latestOnUpdatePhoto(uri)
      }
    }

  val openPhotoPicker = {
    photoPickerLauncher.launch(
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
    )
  }

  val loadedBitmap by
    produceState<Bitmap?>(initialValue = null, key1 = vehicle.photoPath) {
      value = CarPhotoStorage.decodeVehicleBitmap(vehicle.photoPath)
    }

  val imageBitmap = remember(loadedBitmap) { loadedBitmap?.asImageBitmap() }

  if (showRemoveConfirm) {
    AlertDialog(
      onDismissRequest = { showRemoveConfirm = false },
      containerColor = palette.lcdSurface,
      title = {
        Text(
          text = "移除爱车照片？",
          color = palette.lcdTextPrimary,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = "仅删除本机保存的展示图副本，不会影响手机相册中的原图。",
          color = palette.lcdTextSecondary,
          style = MaterialTheme.typography.bodySmall,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showRemoveConfirm = false
            onRemovePhoto()
          },
          modifier = Modifier.testTag("confirm_remove_car_photo_button"),
        ) {
          Text("移除", color = palette.accentDanger, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showRemoveConfirm = false }) {
          Text("取消", color = palette.lcdTextSecondary)
        }
      },
    )
  }

  TactileCard(
    shape = RoundedCornerShape(20.dp),
    faceColor = palette.lcdSurface,
    lipColor = palette.lipNeutral,
    borderColor = palette.lcdDivider,
    lipHeight = 3.dp,
    onClick = if (imageBitmap == null) openPhotoPicker else null,
    modifier = Modifier.fillMaxWidth().testTag("car_hero_photo_card"),
  ) {
    if (imageBitmap != null) {
      Box(
        modifier = Modifier.fillMaxWidth().height(162.dp),
      ) {
        Image(
          bitmap = imageBitmap,
          contentDescription = "${vehicle.name}的展示照片",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )

        // Subtle dark gradient scrim for readable foreground text and badges
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors =
                    listOf(
                      Color.Black.copy(alpha = 0.22f),
                      Color.Transparent,
                      Color.Black.copy(alpha = 0.78f),
                    ),
                ),
              ),
        )

        // Top-right photo actions with 48dp accessible touch targets
        Row(
          modifier = Modifier.align(Alignment.TopEnd).padding(horizontal = 6.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(2.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.height(48.dp)
                .clickable(onClick = openPhotoPicker)
                .padding(horizontal = 2.dp)
                .testTag("car_pick_photo_button"),
          ) {
            Row(
              modifier =
                Modifier.clip(RoundedCornerShape(999.dp))
                  .background(Color(0xFF0E1219).copy(alpha = 0.68f))
                  .border(1.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(999.dp))
                  .padding(horizontal = 11.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.PhotoCamera,
                contentDescription = "更换爱车照片",
                tint = Color.White,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "更换",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
              )
            }
          }

          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(48.dp)
                .clickable { showRemoveConfirm = true }
                .testTag("car_remove_photo_button"),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.size(30.dp)
                  .clip(CircleShape)
                  .background(Color(0xFF0E1219).copy(alpha = 0.68f))
                  .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "移除爱车照片",
                tint = Color.White,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }

        // Bottom vehicle identity & odometer readout
        Row(
          modifier =
            Modifier.align(Alignment.BottomStart)
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(
            modifier = Modifier.weight(1f).padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = vehicle.name,
              fontSize = 17.sp,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (vehicle.plateNumber.isNotBlank() || vehicle.modelYear.isNotBlank()) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                if (vehicle.plateNumber.isNotBlank()) {
                  Box(
                    modifier =
                      Modifier.clip(RoundedCornerShape(6.dp))
                        .background(palette.limeAccent)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                  ) {
                    Text(
                      text = vehicle.plateNumber,
                      fontSize = 10.5.sp,
                      fontWeight = FontWeight.Bold,
                      color = palette.limeOnColor,
                      maxLines = 1,
                    )
                  }
                }
                if (vehicle.modelYear.isNotBlank()) {
                  Text(
                    text = vehicle.modelYear,
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                  )
                }
              }
            }
          }

          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0E1219).copy(alpha = 0.62f))
                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
          ) {
            Text(
              text = "${numberFormat.format(vehicle.currentOdometerKm)} km",
              style = TabularSmallStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
              color = Color.White,
            )
          }
        }
      }
    } else {
      // Empty showcase state in tactile metallic gray + Acid Mint + Electric Cobalt
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
            Text(
              text = vehicle.name,
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
              color = palette.lcdTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (vehicle.plateNumber.isNotBlank()) {
              Box(
                modifier =
                  Modifier.clip(RoundedCornerShape(6.dp))
                    .background(palette.limeAccent)
                    .border(1.dp, palette.limeLip.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
              ) {
                Text(
                  text = vehicle.plateNumber,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  color = palette.limeOnColor,
                  maxLines = 1,
                )
              }
            }
          }
          Text(
            text = "${numberFormat.format(vehicle.currentOdometerKm)} km",
            style = TabularSmallStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
            color = palette.lcdTextSecondary,
          )
        }

        RecessedInstrumentWell(
          cornerRadius = 14.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            TactileIconBadge(
              icon = Icons.Rounded.AddPhotoAlternate,
              faceColor = palette.secondaryContainer,
              lipColor = palette.secondaryLip,
              iconTint = palette.accentPositive,
              size = 44.dp,
              cornerRadius = 13.dp,
              iconSize = 22.dp,
            )
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = "添加爱车照片",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.lcdTextPrimary,
              )
              Text(
                text = "从相册选择 · 仅保存在本机",
                fontSize = 11.sp,
                color = palette.lcdTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            TactileButton(
              label = "选照片",
              onClick = openPhotoPicker,
              faceColor = palette.accentPrimary,
              lipColor = palette.primaryLip,
              contentColor = Color.White,
              height = 48.dp,
              cornerRadius = 12.dp,
              lipHeight = 3.dp,
              modifier = Modifier.width(88.dp).testTag("car_pick_photo_button"),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CarEmptyGarageState(onAddFirstVehicle: () -> Unit) {
  val palette = LocalPodPalette.current
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier =
        Modifier.size(64.dp)
          .clip(RoundedCornerShape(20.dp))
          .background(palette.accentPrimary.copy(alpha = 0.14f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.DirectionsCar,
        contentDescription = null,
        tint = palette.accentPrimary,
        modifier = Modifier.size(34.dp),
      )
    }
    Spacer(Modifier.height(14.dp))
    Text(
      text = "建立你的爱车数字档案",
      style = MaterialTheme.typography.headlineMedium.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
      color = palette.lcdTextPrimary,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = "清晰记录每次更换过什么配件、当时里程与维修门店，并自动推算下次保养节点。",
      style = MaterialTheme.typography.bodySmall,
      color = palette.lcdTextSecondary,
    )
    Spacer(Modifier.height(18.dp))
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
        FeatureHintRow(Icons.Rounded.Speed, "保养到期雷达", "更新总里程后，自动预警机油、滤芯、轮胎刹车寿命")
        FeatureHintRow(Icons.Rounded.Storefront, "维修档案追溯", "记住在哪家门店更换、配件型号与质保备注，避免重复消费")
        FeatureHintRow(Icons.Rounded.ReceiptLong, "每公里养车成本", "自动汇总开销并常备胎压、机油标号等规格备忘")
      }
    }
    Spacer(Modifier.height(20.dp))
    Button(
      onClick = onAddFirstVehicle,
      colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth().height(50.dp).testTag("add_first_vehicle_button"),
    ) {
      Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(6.dp))
      Text("添加第一台爱车", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
    }
  }
}

@Composable
private fun FeatureHintRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  desc: String,
) {
  val palette = LocalPodPalette.current
  Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
    Icon(icon, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.lcdTextPrimary)
      Text(desc, fontSize = 11.5.sp, color = palette.lcdTextSecondary)
    }
  }
}

@Composable
private fun CarRadarTabContent(
  vehicle: VehicleEntity,
  logs: List<CarMaintenanceLogEntity>,
  onOpenOdometerDialog: () -> Unit,
  onQuickLogCategory: (CarServiceCategory) -> Unit,
) {
  val palette = LocalPodPalette.current
  val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.US) }
  val assessments = remember(vehicle, logs) { CarCareAdvisor.assessDueItems(vehicle, logs) }
  val overdueCount = assessments.count { it.severity == CarDueSeverity.OVERDUE }
  val soonCount = assessments.count { it.severity == CarDueSeverity.DUE_SOON }

  val unloggedPeriodicCategories = remember(logs) {
    val loggedCats = logs.map { it.category }.toSet()
    listOf(
      CarServiceCategory.OIL_FILTER,
      CarServiceCategory.FILTERS,
      CarServiceCategory.TIRES_BRAKES,
      CarServiceCategory.FLUIDS,
      CarServiceCategory.INSPECTION_INSURANCE,
    ).filterNot { it in loggedCats }
  }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Odometer Hero Card
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(18.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "当前总里程",
            style = MaterialTheme.typography.labelSmall,
            color = palette.lcdTextSecondary,
          )
          Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = numberFormat.format(vehicle.currentOdometerKm),
              style = TabularDisplayStyle.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
              color = palette.lcdTextPrimary,
            )
            Text(
              text = "km",
              style = TabularSmallStyle,
              color = palette.lcdTextSecondary,
              modifier = Modifier.padding(bottom = 3.dp),
            )
          }
          val healthText =
            when {
              overdueCount > 0 -> "$overdueCount 项已超期 · 建议尽快处理"
              soonCount > 0 -> "$soonCount 项临近保养节点"
              assessments.isNotEmpty() -> "全车跟踪项目状态良好"
              else -> "录入首条记录即可开启到期监测"
            }
          Text(
            text = healthText,
            fontSize = 11.5.sp,
            color =
              when {
                overdueCount > 0 -> palette.accentDanger
                soonCount > 0 -> palette.accentWarning
                else -> palette.accentPositive
              },
            fontWeight = FontWeight.Medium,
          )
        }

        Surface(
          color = palette.accentPrimary.copy(alpha = 0.14f),
          shape = RoundedCornerShape(12.dp),
          modifier =
            Modifier.height(48.dp)
              .clickable(onClick = onOpenOdometerDialog)
              .testTag("update_odometer_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Rounded.Speed, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
            Text("更新里程", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.accentPrimary)
          }
        }
      }
    }

    if (assessments.isNotEmpty()) {
      Text(
        text = "项目健康监测",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = palette.lcdTextSecondary,
      )
      assessments.forEach { assessment ->
        CarAssessmentCard(
          assessment = assessment,
          numberFormat = numberFormat,
          onLogAgain = { onQuickLogCategory(assessment.category) },
        )
      }
    }

    if (unloggedPeriodicCategories.isNotEmpty()) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = if (assessments.isEmpty()) "从常见保养项开始建档" else "尚未建档周期项 · 点击补录",
          style = MaterialTheme.typography.labelSmall,
          color = palette.lcdTextSecondary,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(unloggedPeriodicCategories) { cat ->
            Surface(
              color = palette.lcdSurface,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, palette.lcdDivider),
              modifier = Modifier.height(48.dp).clickable { onQuickLogCategory(cat) },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
                Text(cat.label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = palette.lcdTextPrimary)
              }
            }
          }
        }
      }
    }
    Spacer(Modifier.height(8.dp))
  }
}

@Composable
private fun CarAssessmentCard(
  assessment: CarDueAssessment,
  numberFormat: NumberFormat,
  onLogAgain: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
  val (statusLabel, statusColor) =
    when (assessment.severity) {
      CarDueSeverity.OVERDUE -> "已超期" to palette.accentDanger
      CarDueSeverity.DUE_SOON -> "临近到期" to palette.accentWarning
      CarDueSeverity.GOOD -> "状态良好" to palette.accentPositive
    }

  Surface(
    color = palette.lcdSurface,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, if (assessment.severity == CarDueSeverity.OVERDUE) statusColor.copy(alpha = 0.5f) else palette.lcdDivider),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = assessment.category.label,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
            color = palette.lcdTextPrimary,
          )
          Text(
            text = assessment.latestLog.title,
            fontSize = 11.5.sp,
            color = palette.lcdTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(8.dp))
              .background(statusColor.copy(alpha = 0.14f))
              .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          Text(statusLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = statusColor)
        }
      }

      // Lifecycle Progress Bar
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(palette.lcdDivider)
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth(assessment.progressFraction.coerceIn(0.05f, 1f))
              .fillMaxHeight()
              .clip(RoundedCornerShape(3.dp))
              .background(statusColor)
        )
      }

      val lastShopText =
        assessment.latestLog.locationShop.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
      Text(
        text = "上次：${dateFormatter.format(Date(assessment.latestLog.serviceDateMillis))} · ${numberFormat.format(assessment.latestLog.odometerKm)} km$lastShopText",
        fontSize = 11.5.sp,
        color = palette.lcdTextSecondary,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val remainParts = buildList {
          assessment.remainingKm?.let { remKm ->
            add(if (remKm <= 0) "超出 ${numberFormat.format(-remKm)} km" else "剩 ${numberFormat.format(remKm)} km")
          }
          assessment.remainingDays?.let { remDays ->
            add(if (remDays <= 0) "超期 ${-remDays} 天" else "约 $remDays 天")
          }
        }.joinToString(" · ")

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          if (assessment.severity != CarDueSeverity.GOOD) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = statusColor, modifier = Modifier.size(15.dp))
          } else {
            Icon(Icons.Rounded.EventAvailable, contentDescription = null, tint = statusColor, modifier = Modifier.size(15.dp))
          }
          Text(
            text = remainParts,
            style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
            color = statusColor,
          )
        }

        Surface(
          color = palette.accentPrimary.copy(alpha = 0.12f),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.height(48.dp).clickable(onClick = onLogAgain),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.Center,
          ) {
            Text("刷新记录", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.accentPrimary)
          }
        }
      }
    }
  }
}

@Composable
private fun CarLogsTabContent(
  logs: List<CarMaintenanceLogEntity>,
  onEditLog: (CarMaintenanceLogEntity) -> Unit,
  onDeleteLog: (Long) -> Unit,
) {
  val palette = LocalPodPalette.current
  val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.US) }
  val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
  var searchQuery by remember { mutableStateOf("") }
  var filterCategory by remember { mutableStateOf<CarServiceCategory?>(null) }

  val filteredLogs = remember(logs, searchQuery, filterCategory) {
    val q = searchQuery.trim().lowercase(Locale.getDefault())
    logs.filter { log ->
      val catOk = filterCategory == null || log.category == filterCategory
      val qOk =
        q.isEmpty() ||
          log.title.lowercase(Locale.getDefault()).contains(q) ||
          log.locationShop.lowercase(Locale.getDefault()).contains(q) ||
          log.notes.lowercase(Locale.getDefault()).contains(q)
      catOk && qOk
    }
  }

  Column(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
      placeholder = { Text("搜换过什么、门店名称或备注...", fontSize = 12.5.sp) },
      singleLine = true,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth().testTag("car_log_search_input"),
    )

    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      item {
        val active = filterCategory == null
        Surface(
          color = if (active) palette.accentPrimary else palette.lcdSurface,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.lcdDivider),
          modifier = Modifier.height(48.dp).clickable { filterCategory = null },
        ) {
          Column(modifier = Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.Center) {
            Text("全部 (${logs.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (active) palette.lcdBackground else palette.lcdTextPrimary)
          }
        }
      }
      items(CarServiceCategory.entries) { cat ->
        val active = filterCategory == cat
        Surface(
          color = if (active) palette.accentPrimary else palette.lcdSurface,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.lcdDivider),
          modifier = Modifier.height(48.dp).clickable { filterCategory = if (active) null else cat },
        ) {
          Column(modifier = Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.Center) {
            Text(cat.shortLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (active) palette.lcdBackground else palette.lcdTextPrimary)
          }
        }
      }
    }

    if (filteredLogs.isEmpty()) {
      Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Rounded.History, contentDescription = null, tint = palette.lcdTextSecondary, modifier = Modifier.size(28.dp))
          Text(
            text = if (logs.isEmpty()) "还没有维保记录，点右上角「记一笔」添加" else "没有找到匹配的维保档案",
            fontSize = 12.5.sp,
            color = palette.lcdTextSecondary,
          )
        }
      }
    } else {
      Column(
        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        filteredLogs.forEach { log ->
          Surface(
            color = palette.lcdSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, palette.lcdDivider),
            modifier = Modifier.fillMaxWidth().clickable { onEditLog(log) },
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier =
                      Modifier.clip(RoundedCornerShape(6.dp))
                        .background(palette.accentPrimary.copy(alpha = 0.14f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                  ) {
                    Text(log.category.shortLabel, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = palette.accentPrimary)
                  }
                  Text(
                    text = dateFormatter.format(Date(log.serviceDateMillis)),
                    style = TabularSmallStyle,
                    color = palette.lcdTextSecondary,
                  )
                }
                Text(
                  text = "${numberFormat.format(log.odometerKm)} km",
                  style = TabularSmallStyle.copy(fontWeight = FontWeight.Bold),
                  color = palette.lcdTextPrimary,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = log.title,
                  fontSize = 14.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = palette.lcdTextPrimary,
                  modifier = Modifier.weight(1f),
                )
                if (log.costYuan > 0.0) {
                  Text(
                    text = "¥${if (log.costYuan % 1.0 == 0.0) log.costYuan.toInt() else String.format(Locale.US, "%.1f", log.costYuan)}",
                    style = TabularMediumStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = palette.accentSecondary,
                  )
                }
              }

              if (log.locationShop.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  Icon(Icons.Rounded.Storefront, contentDescription = null, tint = palette.lcdTextSecondary, modifier = Modifier.size(14.dp))
                  Text(log.locationShop, fontSize = 12.sp, color = palette.lcdTextSecondary)
                }
              }

              if (log.notes.isNotBlank()) {
                Text(
                  text = log.notes,
                  fontSize = 11.5.sp,
                  color = palette.lcdTextSecondary,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = { onEditLog(log) }) {
                  Icon(Icons.Rounded.Edit, contentDescription = "编辑记录", tint = palette.lcdTextSecondary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { onDeleteLog(log.id) }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除记录", tint = palette.accentDanger, modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }
        Spacer(Modifier.height(6.dp))
      }
    }
  }
}

@Composable
private fun CarExpensesAndMemoTabContent(
  vehicle: VehicleEntity,
  logs: List<CarMaintenanceLogEntity>,
  onEditVehicle: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val summary = remember(vehicle, logs) { CarCareAdvisor.summarizeExpenses(vehicle, logs) }
  val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.US) }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Expense Summary Card
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(18.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text("累计维保支出", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
            Text(
              text = "¥${numberFormat.format(summary.totalSpendYuan.toInt())}",
              style = TabularDisplayStyle.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
              color = palette.lcdTextPrimary,
            )
          }
          Column(horizontalAlignment = Alignment.End) {
            Text("单公里维保成本", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
            Text(
              text = summary.costPerKmYuan?.let { String.format(Locale.US, "¥%.2f / km", it) } ?: "--",
              style = TabularMediumStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
              color = palette.accentPrimary,
            )
          }
        }

        if (summary.spendByCategory.isNotEmpty() && summary.totalSpendYuan > 0.0) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            summary.spendByCategory.forEach { (cat, amount) ->
              val ratio = (amount / summary.totalSpendYuan).toFloat().coerceIn(0f, 1f)
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(cat.label, fontSize = 12.sp, color = palette.lcdTextPrimary)
                  Text(
                    text = "¥${numberFormat.format(amount.toInt())} (${(ratio * 100).toInt()}%)",
                    style = TabularSmallStyle,
                    color = palette.lcdTextSecondary,
                  )
                }
                Box(
                  modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(palette.lcdDivider)
                ) {
                  Box(
                    modifier = Modifier.fillMaxWidth(ratio.coerceAtLeast(0.04f)).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(palette.accentPrimary)
                  )
                }
              }
            }
          }
        } else {
          Text(
            text = "记录时填写花费金额与里程后，这里会自动统计每公里维保成本和分类占比。",
            fontSize = 12.sp,
            color = palette.lcdTextSecondary,
          )
        }
      }
    }

    // Glovebox Specs Memo Card
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(18.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth().clickable(onClick = onEditVehicle),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.LocalGasStation, contentDescription = null, tint = palette.accentSecondary, modifier = Modifier.size(18.dp))
            Text("爱车规格与铭牌备忘", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.lcdTextPrimary)
          }
          Icon(Icons.Rounded.Edit, contentDescription = "编辑爱车规格", tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
        }
        Text(
          text = vehicle.specsNote.ifBlank {
            "点击添加常用规格（如：机油 0W-20 4.5L、冷胎压 2.4 bar、雨刮尺寸 24/18 寸、轮胎规格 235/45 R18），去汽修店不用再翻说明书。"
          },
          fontSize = 12.5.sp,
          color = if (vehicle.specsNote.isBlank()) palette.lcdTextSecondary else palette.lcdTextPrimary,
        )
      }
    }
    Spacer(Modifier.height(6.dp))
  }
}
