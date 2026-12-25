package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.LocationSearching
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LocationWaypointRecord
import com.example.sensors.OutdoorTelemetryState
import com.example.ui.components.RecessedInstrumentWell
import com.example.ui.components.TactileButton
import com.example.ui.components.TactileCard
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularDisplayStyle
import com.example.ui.theme.TabularMediumStyle
import com.example.ui.theme.TabularSmallStyle
import com.example.viewmodel.OutdoorPage
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun OutdoorLabScreen(
  page: OutdoorPage,
  telemetry: OutdoorTelemetryState,
  waypoints: List<LocationWaypointRecord>,
  onSelectPage: (OutdoorPage) -> Unit,
  onLocationPermissionChanged: (Boolean) -> Unit,
  onToggleWaypoint: () -> Unit,
  onToggleGpsTracking: () -> Unit,
  onSaveWaypoint: (String, String, String) -> Unit,
  onDeleteWaypoint: (String) -> Unit,
  onPinAsTarget: (LocationWaypointRecord) -> Unit,
) {
  val palette = LocalPodPalette.current
  val locationLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
      val granted =
        (results[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
          (results[Manifest.permission.ACCESS_COARSE_LOCATION] == true)
      onLocationPermissionChanged(granted)
    }

  Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 6.dp)) {
    // Recessed sub-page switcher matching Stitch mockup (48dp touch height)
    RecessedInstrumentWell(
      cornerRadius = 999.dp,
      modifier = Modifier.fillMaxWidth().height(48.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxSize().padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        OutdoorPage.entries.forEach { p ->
          val selected = p == page
          Box(
            modifier =
              Modifier.weight(1f)
                .fillMaxSize()
                .clip(RoundedCornerShape(999.dp))
                .background(if (selected) palette.lipNeutral else Color.Transparent)
                .padding(bottom = if (selected) 2.dp else 0.dp)
                .clickable { onSelectPage(p) }
                .testTag("outdoor_tab_${p.name.lowercase()}"),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .clip(RoundedCornerShape(999.dp))
                  .background(if (selected) palette.accentPrimary else Color.Transparent),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = p.label,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontSize = 11.5.sp,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) Color.White else palette.lcdTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    if (!telemetry.hasLocationPermission && page == OutdoorPage.TELEMETRY) {
      Surface(
        color = palette.lcdSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.LocationSearching,
              contentDescription = null,
              tint = palette.accentPrimary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "需要位置权限以获取实时坐标与海拔",
              style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
              color = palette.lcdTextPrimary,
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "授权后将调用设备 GNSS 芯片读取实时经纬度、GPS 海拔高度、精度误差及运动速度。",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
            color = palette.lcdTextSecondary,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Button(
            onClick = {
              locationLauncher.launch(
                arrayOf(
                  Manifest.permission.ACCESS_FINE_LOCATION,
                  Manifest.permission.ACCESS_COARSE_LOCATION,
                )
              )
            },
            colors =
              ButtonDefaults.buttonColors(
                containerColor = palette.accentSecondary,
                contentColor = if (palette.isDarkLcd) palette.lcdBackground else palette.lcdSurfaceElevated,
              ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("outdoor_grant_location"),
          ) {
            Text("开启 GNSS 定位", style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp))
          }
        }
      }
    }

    var showAddDialog by remember { mutableStateOf(false) }

    if (showAddDialog) {
      AddWaypointDialog(
        telemetry = telemetry,
        onDismiss = { showAddDialog = false },
        onConfirm = { name, cat, note ->
          onSaveWaypoint(name, cat, note)
          showAddDialog = false
        },
      )
    }

    when (page) {
      OutdoorPage.TELEMETRY ->
        TelemetryOverviewPane(
          telemetry = telemetry,
          onToggleGpsTracking = onToggleGpsTracking,
          onSaveLocationClick = { showAddDialog = true },
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )
      OutdoorPage.COMPASS ->
        CompassWaypointPane(
          telemetry = telemetry,
          onToggleWaypoint = onToggleWaypoint,
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )
      OutdoorPage.WAYPOINTS ->
        WaypointListPane(
          telemetry = telemetry,
          waypoints = waypoints,
          onSaveWaypoint = onSaveWaypoint,
          onDeleteWaypoint = onDeleteWaypoint,
          onPinAsTarget = onPinAsTarget,
          onOpenAddDialog = { showAddDialog = true },
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )
      OutdoorPage.ENVIRONMENT ->
        EnvironmentSensorsPane(
          telemetry = telemetry,
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )
    }
  }
}

@Composable
private fun WaypointListPane(
  telemetry: OutdoorTelemetryState,
  waypoints: List<LocationWaypointRecord>,
  onSaveWaypoint: (String, String, String) -> Unit,
  onDeleteWaypoint: (String) -> Unit,
  onPinAsTarget: (LocationWaypointRecord) -> Unit,
  onOpenAddDialog: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  val context = androidx.compose.ui.platform.LocalContext.current
  var selectedCategoryFilter by remember { mutableStateOf("全部") }

  val curLat = telemetry.latitude
  val curLon = telemetry.longitude

  val filteredAndSortedWaypoints = remember(waypoints, selectedCategoryFilter, curLat, curLon) {
    val categoryFiltered =
      if (selectedCategoryFilter == "全部") {
        waypoints
      } else {
        waypoints.filter { it.category.startsWith(selectedCategoryFilter) || it.category == selectedCategoryFilter }
      }

    if (curLat != null && curLon != null) {
      categoryFiltered.sortedBy { wp ->
        computeDistanceMeters(curLat, curLon, wp.latitude, wp.longitude) ?: Float.MAX_VALUE
      }
    } else {
      categoryFiltered.sortedByDescending { it.timestamp }
    }
  }

  Column(
    modifier = modifier.verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Header & Quick Add Button Card
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "位置航点笔记",
              style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
              color = palette.lcdTextPrimary,
            )
          }
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(8.dp))
                .background(palette.accentPrimary.copy(alpha = 0.16f))
                .clickable(onClick = onOpenAddDialog)
                .padding(horizontal = 10.dp, vertical = 5.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "记录当前位置",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.accentPrimary,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
          text =
            if (telemetry.hasLocationFix) {
              "当前 GPS 坐标: ${formatLat(telemetry.latitude)}, ${formatLon(telemetry.longitude)} (列表已按直线距离由近到远排序)"
            } else {
              "实时提取经纬度、海拔与分类，自动按与当前距离由近到远排序。"
            },
          style = TabularSmallStyle,
          color = palette.lcdTextSecondary,
        )
      }
    }

    // Category Filter Row
    val categoriesWithAll = remember { listOf("全部") + LocationWaypointRecord.CATEGORIES.map { it.split(" ").first() } }
    LazyRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      items(categoriesWithAll) { cat ->
        val selected = selectedCategoryFilter == cat
        Box(
          modifier =
            Modifier.height(34.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(if (selected) palette.accentPrimary.copy(alpha = 0.22f) else palette.lcdSurface)
              .border(1.dp, if (selected) palette.accentPrimary else palette.lcdDivider, RoundedCornerShape(8.dp))
              .clickable { selectedCategoryFilter = cat }
              .padding(horizontal = 10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = cat,
            style = TabularSmallStyle.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) palette.accentPrimary else palette.lcdTextSecondary,
          )
        }
      }
    }

    if (filteredAndSortedWaypoints.isEmpty()) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.lcdSurface),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(Icons.Rounded.Place, contentDescription = null, tint = palette.lcdTextSecondary, modifier = Modifier.size(32.dp))
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "尚无已保存的航点",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.lcdTextPrimary,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "点击上方“记录当前位置”即可将钓点、营地、景点打卡保存！",
            style = MaterialTheme.typography.labelSmall,
            color = palette.lcdTextSecondary,
          )
        }
      }
    } else {
      filteredAndSortedWaypoints.forEach { wp ->
        val distMeters = computeDistanceMeters(curLat, curLon, wp.latitude, wp.longitude)
        val distLabel = formatDistance(distMeters)

        Surface(
          color = palette.lcdSurface,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier.clip(RoundedCornerShape(6.dp))
                      .background(palette.accentSecondary.copy(alpha = 0.18f))
                      .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                  Text(
                    text = wp.category,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.accentSecondary,
                  )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = wp.name,
                  style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Bold),
                  color = palette.lcdTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                if (distLabel.isNotBlank()) {
                  Box(
                    modifier =
                      Modifier.clip(RoundedCornerShape(6.dp))
                        .background(palette.accentPositive.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                  ) {
                    Text(
                      text = distLabel,
                      style = TabularSmallStyle.copy(fontWeight = FontWeight.Bold, fontSize = 11.5.sp),
                      color = palette.accentPositive,
                    )
                  }
                }
                Box(
                  modifier =
                    Modifier.size(24.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .clickable { onDeleteWaypoint(wp.id) },
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.Delete, contentDescription = "删除位置", tint = palette.accentDanger, modifier = Modifier.size(16.dp))
                }
              }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
              text = "📍 ${wp.formattedCoords()} · 海拔 ${wp.formattedAlt()}",
              style = TabularSmallStyle,
              color = palette.accentPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )

            if (wp.note.isNotBlank()) {
              Spacer(modifier = Modifier.height(3.dp))
              Text(
                text = "备注: ${wp.note}",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = palette.lcdTextPrimary,
              )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = wp.formattedDate(),
                style = TabularSmallStyle,
                color = palette.lcdTextSecondary,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                // Open in External Map App Chooser (高德/百度/腾讯/谷歌地图)
                Row(
                  modifier =
                    Modifier.clip(RoundedCornerShape(6.dp))
                      .background(palette.accentSecondary.copy(alpha = 0.16f))
                      .clickable { openInExternalMap(context, wp.latitude, wp.longitude, wp.name) }
                      .padding(horizontal = 8.dp, vertical = 3.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Rounded.Map, contentDescription = null, tint = palette.accentSecondary, modifier = Modifier.size(13.dp))
                  Spacer(modifier = Modifier.width(3.dp))
                  Text(
                    text = "地图导航",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.accentSecondary,
                  )
                }

                // Pin as built-in compass navigation target
                Row(
                  modifier =
                    Modifier.clip(RoundedCornerShape(6.dp))
                      .background(palette.accentPrimary.copy(alpha = 0.12f))
                      .clickable { onPinAsTarget(wp) }
                      .padding(horizontal = 8.dp, vertical = 3.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Rounded.Navigation, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(13.dp))
                  Spacer(modifier = Modifier.width(3.dp))
                  Text(
                    text = "罗盘目标",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.accentPrimary,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

private fun computeDistanceMeters(curLat: Double?, curLon: Double?, wpLat: Double, wpLon: Double): Float? {
  if (curLat == null || curLon == null) return null
  val results = FloatArray(1)
  android.location.Location.distanceBetween(curLat, curLon, wpLat, wpLon, results)
  return results[0]
}

private fun formatDistance(meters: Float?): String {
  if (meters == null) return ""
  return if (meters >= 1000f) {
    String.format(Locale.US, "距当前 %.1f km", meters / 1000f)
  } else {
    String.format(Locale.US, "距当前 %.0f m", meters)
  }
}

private fun openInExternalMap(context: Context, lat: Double, lon: Double, label: String) {
  val geoUri = Uri.parse("geo:$lat,$lon?q=$lat,$lon($label)")
  val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
  val chooserIntent = Intent.createChooser(mapIntent, "选择地图导航到: $label")
  runCatching {
    context.startActivity(chooserIntent)
  }.onFailure {
    val webUri = Uri.parse("https://maps.google.com/maps?q=$lat,$lon")
    val webIntent = Intent(Intent.ACTION_VIEW, webUri)
    runCatching { context.startActivity(webIntent) }
  }
}

@Composable
private fun AddWaypointDialog(
  telemetry: OutdoorTelemetryState,
  onDismiss: () -> Unit,
  onConfirm: (String, String, String) -> Unit,
) {
  var nameText by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf(LocationWaypointRecord.CATEGORIES.first()) }
  var noteText by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("记录当前位置航点", style = MaterialTheme.typography.titleMedium) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text =
            if (telemetry.hasLocationFix) {
              "📍 捕获经纬度: ${formatLat(telemetry.latitude)}, ${formatLon(telemetry.longitude)}"
            } else {
              "⚠️ GPS 待机中，将记录初始坐标"
            },
          style = TabularSmallStyle,
        )

        OutlinedTextField(
          value = nameText,
          onValueChange = { nameText = it },
          label = { Text("地点名称 (如: 钓点 / 营地 / 停车场)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Text("选择分类标签：", style = MaterialTheme.typography.labelSmall)

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(LocationWaypointRecord.CATEGORIES) { cat ->
            val isSelected = selectedCategory == cat
            Box(
              modifier =
                Modifier.clip(RoundedCornerShape(8.dp))
                  .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                  .clickable { selectedCategory = cat }
                  .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
              Text(
                text = cat,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        OutlinedTextField(
          value = noteText,
          onValueChange = { noteText = it },
          label = { Text("用途/备注 (可选)") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      TextButton(onClick = { onConfirm(nameText, selectedCategory, noteText) }) {
        Text("保存航点")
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
private fun TelemetryOverviewPane(
  telemetry: OutdoorTelemetryState,
  onToggleGpsTracking: () -> Unit,
  onSaveLocationClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  Column(
    modifier = modifier.verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Coordinates Card
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Rounded.GpsFixed,
              contentDescription = null,
              tint = if (telemetry.hasLocationFix) palette.accentPositive else palette.accentWarning,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                when {
                  telemetry.hasLocationFix -> "${telemetry.providerName} 已锁定"
                  telemetry.isTrackingGps -> "正在搜星定位…"
                  else -> "GPS 待机"
                },
              style = MaterialTheme.typography.labelMedium,
              color = if (telemetry.hasLocationFix) palette.accentPositive else palette.accentWarning,
            )
          }
          telemetry.accuracyMeters?.let { acc ->
            Text(
              text = String.format(Locale.US, "±%.0fm", acc),
              style = TabularSmallStyle,
              color = palette.lcdTextSecondary,
            )
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("纬度 LAT", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
            Text(
              text = formatLat(telemetry.latitude),
              style = TabularMediumStyle.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
              color = palette.lcdTextPrimary,
            )
            Text(
              text = formatDms(telemetry.latitude, 'N', 'S'),
              style = TabularSmallStyle,
              color = palette.lcdTextSecondary,
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text("经度 LON", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
            Text(
              text = formatLon(telemetry.longitude),
              style = TabularMediumStyle.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
              color = palette.lcdTextPrimary,
            )
            Text(
              text = formatDms(telemetry.longitude, 'E', 'W'),
              style = TabularSmallStyle,
              color = palette.lcdTextSecondary,
            )
          }
        }
      }
    }

    if (telemetry.hasLocationFix) {
      Button(
        onClick = onSaveLocationClick,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = palette.accentPrimary,
            contentColor = if (palette.isDarkLcd) palette.lcdBackground else palette.lcdSurfaceElevated,
          ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("outdoor_save_location_button"),
      ) {
        Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "保存当前位置笔记 (打卡航点)",
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
        )
      }
    }

    // Asymmetric 2-Card Row: Altitude (wider) + Speed
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        color = palette.lcdSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.weight(1.25f),
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Terrain, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("海拔 ALTITUDE", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
          }
          Spacer(modifier = Modifier.height(6.dp))
          val primaryAlt = telemetry.gpsAltitudeMeters ?: telemetry.baroAltitudeMeters
          Text(
            text = primaryAlt?.let { String.format(Locale.US, "%.1f m", it) } ?: "-- m",
            style = TabularDisplayStyle.copy(fontSize = 24.sp),
            color = palette.lcdTextPrimary,
          )
          Text(
            text =
              when {
                telemetry.gpsAltitudeMeters != null && telemetry.baroAltitudeMeters != null ->
                  String.format(Locale.US, "气压估算 %.0fm", telemetry.baroAltitudeMeters)
                telemetry.gpsAltitudeMeters != null -> "GNSS 椭球高"
                telemetry.baroAltitudeMeters != null -> "气压计估算"
                else -> "等待定位或气压传感器"
              },
            style = MaterialTheme.typography.labelSmall,
            color = palette.lcdTextSecondary,
          )
        }
      }

      Surface(
        color = palette.lcdSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.weight(0.9f),
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Speed, contentDescription = null, tint = palette.accentSecondary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("速度", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = telemetry.speedKmh?.let { String.format(Locale.US, "%.1f", it) } ?: "0.0",
            style = TabularDisplayStyle.copy(fontSize = 24.sp),
            color = palette.lcdTextPrimary,
          )
          Text("km/h", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
        }
      }
    }

    if (telemetry.hasLocationPermission) {
      Button(
        onClick = onToggleGpsTracking,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = palette.lcdSurfaceElevated,
            contentColor = if (telemetry.isTrackingGps) palette.accentSecondary else palette.accentPrimary,
          ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("outdoor_toggle_gps"),
      ) {
        Text(
          text = if (telemetry.isTrackingGps) "暂停 GNSS 刷新 (按▶❚❚)" else "恢复 GNSS 实时追踪",
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
        )
      }
    }
  }
}

@Composable
private fun CompassWaypointPane(
  telemetry: OutdoorTelemetryState,
  onToggleWaypoint: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  val azimuth = telemetry.azimuthDegrees ?: 0f

  Column(
    modifier = modifier.verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        // Retro Compass Dial
        Box(modifier = Modifier.size(122.dp), contentAlignment = Alignment.Center) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension / 2f - 4.dp.toPx()

            drawCircle(
              color = palette.lcdDivider,
              radius = r,
              center = c,
              style = Stroke(width = 2.dp.toPx()),
            )

            rotate(degrees = -azimuth, pivot = c) {
              for (deg in 0 until 360 step 15) {
                val rad = Math.toRadians(deg.toDouble() - 90.0)
                val isCardinal = deg % 90 == 0
                val inner = if (isCardinal) r * 0.76f else r * 0.86f
                drawLine(
                  color =
                    when (deg) {
                      0 -> palette.accentPrimary
                      90, 180, 270 -> palette.accentSecondary
                      else -> palette.lcdTextSecondary.copy(alpha = 0.45f)
                    },
                  start = Offset(c.x + (cos(rad) * inner).toFloat(), c.y + (sin(rad) * inner).toFloat()),
                  end = Offset(c.x + (cos(rad) * r).toFloat(), c.y + (sin(rad) * r).toFloat()),
                  strokeWidth = if (isCardinal) 2.5.dp.toPx() else 1.dp.toPx(),
                  cap = StrokeCap.Round,
                )
              }

              // Cobalt North needle triangle
              val path =
                Path().apply {
                  moveTo(c.x, c.y - r * 0.62f)
                  lineTo(c.x - 6.dp.toPx(), c.y)
                  lineTo(c.x + 6.dp.toPx(), c.y)
                  close()
                }
              drawPath(path, color = palette.accentPrimary)
            }

            // Fixed lubber line at top
            drawLine(
              color = palette.accentPrimary,
              start = Offset(c.x, c.y - r - 3.dp.toPx()),
              end = Offset(c.x, c.y - r + 8.dp.toPx()),
              strokeWidth = 3.dp.toPx(),
              cap = StrokeCap.Round,
            )
          }

          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = telemetry.azimuthDegrees?.let { "${it.toInt()}°" } ?: "--°",
              style = TabularMediumStyle.copy(fontWeight = FontWeight.SemiBold),
              color = palette.lcdTextPrimary,
            )
          }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Explore, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("方位 HEADING", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text =
              if (telemetry.hasCompass && telemetry.azimuthDegrees != null) {
                "${cardinalDirection(telemetry.azimuthDegrees)} · ${telemetry.azimuthDegrees.toInt()}°"
              } else {
                "无磁力计传感器"
              },
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 18.sp),
            color = palette.lcdTextPrimary,
          )
          Spacer(modifier = Modifier.height(6.dp))
          val wp = telemetry.pinnedWaypoint
          if (wp != null) {
            val dist = telemetry.distanceToWaypointMeters ?: 0f
            Text(
              text =
                if (dist >= 1000f) String.format(Locale.US, "距目标(%.1skm): %s", dist / 1000f, wp.name)
                else String.format(Locale.US, "距目标(%.0fm): %s", dist, wp.name),
              style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
              color = palette.accentSecondary,
            )
            telemetry.bearingToWaypointDegrees?.let { b ->
              Text(
                text = "目标方位 ${b.toInt()}° ${cardinalDirection(b)}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.lcdTextSecondary,
              )
            }
          } else {
            Text(
              text = "可在位置航点簿选定目标，或直接标记",
              style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
              color = palette.lcdTextSecondary,
            )
          }
        }
      }
    }

    Button(
      onClick = onToggleWaypoint,
      enabled = telemetry.hasLocationFix || telemetry.pinnedWaypoint != null,
      colors =
        ButtonDefaults.buttonColors(
          containerColor =
            if (telemetry.pinnedWaypoint != null) palette.lcdSurfaceElevated else palette.accentPrimary,
          contentColor =
            if (telemetry.pinnedWaypoint != null) palette.accentDanger
            else if (palette.isDarkLcd) palette.lcdBackground else palette.lcdSurfaceElevated,
        ),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("outdoor_waypoint_button"),
    ) {
      Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = if (telemetry.pinnedWaypoint != null) "清除已标记航点" else "标记当前位置为航点 (中键)",
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
      )
    }
  }
}

@Composable
private fun EnvironmentSensorsPane(
  telemetry: OutdoorTelemetryState,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  Column(
    modifier = modifier.verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(12.dp)) {
        Text("大气压 BAROMETER", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text =
            telemetry.pressureHpa?.let { String.format(Locale.US, "%.2f hPa", it) }
              ?: "设备无气压传感器",
          style = TabularDisplayStyle.copy(fontSize = 24.sp),
          color = palette.lcdTextPrimary,
        )
        telemetry.baroAltitudeMeters?.let { alt ->
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = String.format(Locale.US, "标准海平面气压估算海拔: %.1f m", alt),
            style = TabularSmallStyle,
            color = palette.accentSecondary,
          )
        }
      }
    }

    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("GNSS 卫星状态", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "${telemetry.satellitesUsed} 颗解算 / ${telemetry.satellitesVisible} 颗可见",
            style = TabularMediumStyle,
            color = palette.lcdTextPrimary,
          )
        }
        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(8.dp))
              .background(palette.accentPositive.copy(alpha = 0.16f))
              .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
          Text(
            text = telemetry.providerName,
            style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
            color = palette.accentPositive,
          )
        }
      }
    }
  }
}

private fun formatLat(lat: Double?): String {
  if (lat == null) return "--.-----°"
  val hemi = if (lat >= 0) "N" else "S"
  return String.format(Locale.US, "%.5f° %s", abs(lat), hemi)
}

private fun formatLon(lon: Double?): String {
  if (lon == null) return "---.-----°"
  val hemi = if (lon >= 0) "E" else "W"
  return String.format(Locale.US, "%.5f° %s", abs(lon), hemi)
}

private fun formatDms(value: Double?, pos: Char, neg: Char): String {
  if (value == null) return "--°--'--\""
  val hemi = if (value >= 0) pos else neg
  val absVal = abs(value)
  val d = absVal.toInt()
  val mFloat = (absVal - d) * 60.0
  val m = mFloat.toInt()
  val s = ((mFloat - m) * 60.0).toInt()
  return String.format(Locale.US, "%d°%02d'%02d\"%c", d, m, s, hemi)
}

private fun cardinalDirection(deg: Float): String {
  val dirs = listOf("北 N", "东北 NE", "东 E", "东南 SE", "南 S", "西南 SW", "西 W", "西北 NW")
  val idx = (((deg + 22.5f) % 360f) / 45f).toInt().coerceIn(0, 7)
  return dirs[idx]
}
