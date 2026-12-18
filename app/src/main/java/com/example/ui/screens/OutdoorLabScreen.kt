package com.example.ui.screens

import android.Manifest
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationSearching
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.sensors.OutdoorTelemetryState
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
  onSelectPage: (OutdoorPage) -> Unit,
  onLocationPermissionChanged: (Boolean) -> Unit,
  onToggleWaypoint: () -> Unit,
  onToggleGpsTracking: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val locationLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
      val granted =
        (results[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
          (results[Manifest.permission.ACCESS_COARSE_LOCATION] == true)
      onLocationPermissionChanged(granted)
    }

  Column(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
    // Sub-page pills (48.dp height)
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .height(48.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(palette.lcdSurface)
          .padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      OutdoorPage.entries.forEach { p ->
        val selected = p == page
        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxSize()
              .clip(RoundedCornerShape(9.dp))
              .background(if (selected) palette.accentSecondary else Color.Transparent)
              .clickable { onSelectPage(p) }
              .testTag("outdoor_tab_${p.name.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = p.label,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 12.5.sp),
            color =
              if (selected) {
                if (palette.isDarkLcd) palette.lcdBackground else palette.lcdSurfaceElevated
              } else {
                palette.lcdTextSecondary
              },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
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

    when (page) {
      OutdoorPage.TELEMETRY ->
        TelemetryOverviewPane(
          telemetry = telemetry,
          onToggleGpsTracking = onToggleGpsTracking,
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )
      OutdoorPage.COMPASS ->
        CompassWaypointPane(
          telemetry = telemetry,
          onToggleWaypoint = onToggleWaypoint,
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
private fun TelemetryOverviewPane(
  telemetry: OutdoorTelemetryState,
  onToggleGpsTracking: () -> Unit,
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
                      0 -> palette.accentDanger
                      90, 180, 270 -> palette.accentPrimary
                      else -> palette.lcdTextSecondary.copy(alpha = 0.5f)
                    },
                  start = Offset(c.x + (cos(rad) * inner).toFloat(), c.y + (sin(rad) * inner).toFloat()),
                  end = Offset(c.x + (cos(rad) * r).toFloat(), c.y + (sin(rad) * r).toFloat()),
                  strokeWidth = if (isCardinal) 2.5.dp.toPx() else 1.dp.toPx(),
                  cap = StrokeCap.Round,
                )
              }

              // North needle triangle
              val path =
                Path().apply {
                  moveTo(c.x, c.y - r * 0.62f)
                  lineTo(c.x - 6.dp.toPx(), c.y)
                  lineTo(c.x + 6.dp.toPx(), c.y)
                  close()
                }
              drawPath(path, color = palette.accentDanger)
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
                if (dist >= 1000f) String.format(Locale.US, "距营地 %.2f km", dist / 1000f)
                else String.format(Locale.US, "距营地 %.0f m", dist),
              style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
              color = palette.accentSecondary,
            )
            telemetry.bearingToWaypointDegrees?.let { b ->
              Text(
                text = "返航方位 ${b.toInt()}° ${cardinalDirection(b)}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.lcdTextSecondary,
              )
            }
          } else {
            Text(
              text = "可标记当前位置为返航营地",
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
