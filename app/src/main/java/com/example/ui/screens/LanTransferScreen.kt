package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transfer.LanPeerDevice
import com.example.transfer.LanTransferMode
import com.example.transfer.LanTransferUiState
import com.example.transfer.LanTransferUtils
import com.example.transfer.ShareableFile
import com.example.transfer.TransferDirection
import com.example.transfer.TransferLogItem
import com.example.transfer.TransferStatus
import com.example.ui.components.RecessedInstrumentWell
import com.example.ui.components.TactileButton
import com.example.ui.components.TactileCard
import com.example.ui.components.TactileIconBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularDisplayStyle

@Composable
fun LanTransferScreen(
  state: LanTransferUiState,
  onSelectMode: (LanTransferMode) -> Unit,
  onAddUris: (List<Uri>) -> Unit,
  onRemoveFile: (String) -> Unit,
  onClearFiles: () -> Unit,
  onToggleServer: () -> Unit,
  onRefreshNetwork: () -> Unit,
  onEnterScreen: () -> Unit,
  onLeaveScreen: () -> Unit,
  onSendToPeer: (peer: LanPeerDevice, pairingPin: String) -> Unit,
  onClearTransfers: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val context = LocalContext.current

  var selectedPeerForPush by remember { mutableStateOf<LanPeerDevice?>(null) }

  // Start/stop UDP peer discovery while on this screen
  DisposableEffect(Unit) {
    onEnterScreen()
    onDispose { onLeaveScreen() }
  }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50)) { uris ->
      if (uris.isNotEmpty()) onAddUris(uris)
    }

  val docPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
      if (uris.isNotEmpty()) onAddUris(uris)
    }

  val qrBitmap =
    remember(state.shareUrl) {
      if (state.isServerRunning && state.shareUrl.isNotBlank()) {
        LanTransferUtils.generateQrBitmap(state.shareUrl, sizePx = 560)
      } else null
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    contentPadding = PaddingValues(top = 6.dp, bottom = 44.dp),
  ) {
    // 1. Mode Switcher (Send / Receive)
    item {
      RecessedInstrumentWell(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          LanTransferMode.entries.forEach { mode ->
            val selected = mode == state.mode
            val icon =
              if (mode == LanTransferMode.SEND) Icons.Rounded.ArrowUpward
              else Icons.Rounded.ArrowDownward
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.weight(1f)
                  .height(48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (selected) palette.accentPrimary else Color.Transparent)
                  .clickable { onSelectMode(mode) }
                  .testTag("lan_mode_${mode.name.lowercase()}"),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  icon,
                  contentDescription = null,
                  tint = if (selected) Color.White else palette.lcdTextSecondary,
                  modifier = Modifier.size(17.dp),
                )
                Text(
                  text = mode.label,
                  fontSize = 13.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (selected) Color.White else palette.lcdTextSecondary,
                )
              }
            }
          }
        }
      }
    }

    // 2. Network & Live Speedometer Hero Card
    item {
      TactileCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            TactileIconBadge(
              icon = Icons.Rounded.Wifi,
              faceColor = if (state.localIp != null) palette.secondaryContainer else palette.surfaceRecessed,
              lipColor = if (state.localIp != null) palette.secondaryLip else palette.lipNeutral,
              iconTint = if (state.localIp != null) palette.accentSecondary else palette.lcdTextSecondary,
              size = 40.dp,
              cornerRadius = 12.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  if (state.localIp != null) "局域网就绪 · ${state.localIp}"
                  else "未检测到局域网 Wi-Fi",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = palette.lcdTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text =
                  if (state.localIp != null) "同 Wi-Fi 或个人热点零流量直传"
                  else "请连接同一 Wi-Fi，或开启手机热点让对方连入",
                style = MaterialTheme.typography.labelSmall,
                color = palette.lcdTextSecondary,
              )
            }
            IconButton(
              onClick = onRefreshNetwork,
              modifier = Modifier.testTag("lan_refresh_ip_btn"),
            ) {
              Icon(
                Icons.Rounded.Refresh,
                contentDescription = "刷新网络",
                tint = palette.accentPrimary,
                modifier = Modifier.size(20.dp),
              )
            }
          }

          RecessedInstrumentWell(cornerRadius = 14.dp) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column {
                Text(
                  text = "实时速率",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.lcdTextSecondary,
                )
                Text(
                  text = LanTransferUtils.formatSpeed(state.currentSpeedBytesPerSec),
                  style = TabularDisplayStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold),
                  color =
                    if (state.currentSpeedBytesPerSec > 0.0) palette.accentPrimary
                    else palette.lcdTextPrimary,
                )
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = "本次已传",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.lcdTextSecondary,
                )
                Text(
                  text = LanTransferUtils.formatBytes(state.totalTransferredBytes),
                  fontFamily = JetBrainsMonoFamily,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold,
                  color = palette.lcdTextPrimary,
                )
              }
            }
          }

          // Primary Start / Stop CTA (Lime strictly reserved for live active action)
          val canStart = state.mode == LanTransferMode.RECEIVE || state.selectedFiles.isNotEmpty()
          TactileButton(
            label =
              when {
                state.isServerRunning -> "停止快传通道"
                state.mode == LanTransferMode.RECEIVE -> "开启接收 · 生成扫码页"
                else -> "开启发送 · 生成二维码"
              },
            icon = if (state.isServerRunning) Icons.Rounded.StopCircle else Icons.Rounded.QrCode2,
            faceColor = if (state.isServerRunning) palette.inverseSurface else palette.limeAccent,
            lipColor = if (state.isServerRunning) palette.inverseLip else palette.limeLip,
            contentColor = if (state.isServerRunning) palette.onInverseSurface else palette.limeOnColor,
            enabled = state.isServerRunning || canStart,
            onClick = onToggleServer,
            modifier = Modifier.fillMaxWidth().testTag("lan_toggle_server_btn"),
          )

          if (!state.statusMessage.isNullOrBlank()) {
            Text(
              text = state.statusMessage,
              style = MaterialTheme.typography.labelSmall,
              color = if (state.isError) palette.accentDanger else palette.accentPositive,
            )
          }
        }
      }
    }

    // 3. QR Code & Pairing Card (when server is active)
    item {
      AnimatedVisibility(
        visible = state.isServerRunning && state.shareUrl.isNotBlank(),
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(140)),
      ) {
        TactileCard(
          borderColor = palette.accentPrimary.copy(alpha = 0.45f),
          modifier = Modifier.fillMaxWidth().testTag("lan_qr_card"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text =
                if (state.mode == LanTransferMode.SEND) "对方相机扫码 · 直接高速下载"
                else "对方相机扫码 · 选择文件传给我",
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp,
              color = palette.lcdTextPrimary,
            )

            // Crisp pure-white QR quiet zone for reliable scanning even in dark themes
            if (qrBitmap != null) {
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.size(210.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
                    .border(1.dp, palette.lcdDivider, RoundedCornerShape(18.dp))
                    .padding(10.dp),
              ) {
                Image(
                  bitmap = qrBitmap.asImageBitmap(),
                  contentDescription = "局域网快传二维码",
                  contentScale = ContentScale.Fit,
                  modifier = Modifier.fillMaxSize(),
                )
              }
            }

            RecessedInstrumentWell(cornerRadius = 12.dp, modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column {
                  Text("配对码（App 直连）", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
                  Text(
                    text = LanTransferUtils.formatPairingCode(state.pairingCode),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp,
                    color = palette.accentPrimary,
                  )
                }
                OutlinedButton(
                  onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("MarmotKit 快传地址", state.shareUrl))
                    Toast.makeText(context, "已复制局域网快传链接", Toast.LENGTH_SHORT).show()
                  },
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.height(48.dp).testTag("lan_copy_url_btn"),
                ) {
                  Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(5.dp))
                  Text("复制链接", fontSize = 12.5.sp)
                }
              }
            }

            Text(
              text = state.shareUrl,
              fontFamily = JetBrainsMonoFamily,
              fontSize = 10.5.sp,
              color = palette.lcdTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "安全提示：仅在同一局域网生效，关闭此页面或点击停止后链接立即作废。",
              style = MaterialTheme.typography.labelSmall,
              color = palette.lcdTextSecondary,
            )
          }
        }
      }
    }

    // 4. File Picker & Selected Files (Send Mode)
    if (state.mode == LanTransferMode.SEND) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TactileButton(
            label = "选照片 / 视频",
            icon = Icons.Rounded.PhotoLibrary,
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
              )
            },
            modifier = Modifier.weight(1f).testTag("lan_pick_media_btn"),
          )
          TactileButton(
            label = "选任意文件",
            icon = Icons.Rounded.FolderOpen,
            faceColor = palette.lcdSurface,
            lipColor = palette.lipNeutral,
            contentColor = palette.lcdTextPrimary,
            borderColor = palette.lcdDivider,
            onClick = { docPickerLauncher.launch(arrayOf("*/*")) },
            modifier = Modifier.weight(1f).testTag("lan_pick_doc_btn"),
          )
        }
      }

      if (state.selectedFiles.isNotEmpty()) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            val totalSize = state.selectedFiles.sumOf { it.sizeBytes }
            Text(
              text = "待发队列 · ${state.selectedFiles.size} 项（${LanTransferUtils.formatBytes(totalSize)}）",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = palette.lcdTextPrimary,
            )
            TextButton(onClick = onClearFiles, modifier = Modifier.height(48.dp)) {
              Text("清空", color = palette.lcdTextSecondary, fontSize = 12.5.sp)
            }
          }
        }

        items(state.selectedFiles, key = { it.id }) { file ->
          SelectedFileRow(file = file, onRemove = { onRemoveFile(file.id) })
        }
      }
    }

    // 5. Auto-discovered Nearby Marmot Kit Peers
    if (state.nearbyPeers.isNotEmpty()) {
      item {
        Text(
          text = "附近 Marmot Kit 设备（同局域网自动发现）",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = palette.lcdTextPrimary,
        )
      }
      items(state.nearbyPeers, key = { it.id }) { peer ->
        TactileCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.size(38.dp)
                  .clip(CircleShape)
                  .background(palette.primaryContainer),
            ) {
              Icon(Icons.Rounded.Devices, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = peer.deviceName,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = palette.lcdTextPrimary,
              )
              Text(
                text = "${peer.ip} · ${if (peer.mode == LanTransferMode.RECEIVE) "等待接收" else "分享中"}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = palette.lcdTextSecondary,
              )
            }
            if (state.selectedFiles.isNotEmpty() && peer.mode == LanTransferMode.RECEIVE) {
              TactileButton(
                label = "直连发送",
                icon = Icons.Rounded.Send,
                onClick = { selectedPeerForPush = peer },
                modifier = Modifier.testTag("lan_push_peer_${peer.id}"),
              )
            }
          }
        }
      }
    }

    // 6. Live Progress & History
    if (state.transfers.isNotEmpty()) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "传输记录（${state.transfers.size}）",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.lcdTextPrimary,
          )
          TextButton(onClick = onClearTransfers, modifier = Modifier.height(48.dp)) {
            Text("清除", color = palette.lcdTextSecondary, fontSize = 12.5.sp)
          }
        }
      }

      items(state.transfers, key = { it.id }) { item ->
        TransferLogRow(item = item)
      }
    }
  }

  selectedPeerForPush?.let { peer ->
    PairingPinInputDialog(
      peerName = peer.deviceName,
      onDismiss = { selectedPeerForPush = null },
      onConfirm = { pin ->
        selectedPeerForPush = null
        onSendToPeer(peer, pin)
      },
    )
  }
}

@Composable
private fun SelectedFileRow(file: ShareableFile, onRemove: () -> Unit) {
  val palette = LocalPodPalette.current
  TactileCard(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.surfaceRecessed),
      ) {
        Icon(Icons.Rounded.Description, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = file.name,
          fontSize = 13.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = palette.lcdTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = LanTransferUtils.formatBytes(file.sizeBytes),
          fontFamily = JetBrainsMonoFamily,
          fontSize = 11.sp,
          color = palette.lcdTextSecondary,
        )
      }
      IconButton(onClick = onRemove) {
        Icon(Icons.Rounded.Close, contentDescription = "移除文件", tint = palette.lcdTextSecondary, modifier = Modifier.size(18.dp))
      }
    }
  }
}

@Composable
private fun TransferLogRow(item: TransferLogItem) {
  val palette = LocalPodPalette.current
  val accent =
    when (item.status) {
      TransferStatus.COMPLETED -> palette.accentPositive
      TransferStatus.FAILED -> palette.accentDanger
      TransferStatus.ACTIVE -> palette.accentPrimary
    }
  TactileCard(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector =
            when {
              item.status == TransferStatus.COMPLETED -> Icons.Rounded.CheckCircle
              item.status == TransferStatus.FAILED -> Icons.Rounded.ErrorOutline
              item.direction == TransferDirection.OUTGOING -> Icons.Rounded.ArrowUpward
              else -> Icons.Rounded.ArrowDownward
            },
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = item.fileName,
          fontWeight = FontWeight.SemiBold,
          fontSize = 13.5.sp,
          color = palette.lcdTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Text(
          text =
            if (item.status == TransferStatus.ACTIVE) LanTransferUtils.formatSpeed(item.speedBytesPerSec)
            else LanTransferUtils.formatBytes(item.transferredBytes),
          fontFamily = JetBrainsMonoFamily,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.Bold,
          color = accent,
        )
      }

      if (item.status == TransferStatus.ACTIVE) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(6.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(palette.surfaceRecessed),
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth(item.progressFraction)
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(palette.accentPrimary),
          )
        }
      }

      Text(
        text =
          buildString {
            append(if (item.direction == TransferDirection.OUTGOING) "发出" else "接收")
            if (item.detailNote.isNotBlank()) append(" · ${item.detailNote}")
            if (item.status == TransferStatus.COMPLETED && item.speedBytesPerSec > 0.0) {
              append(" · 均速 ${LanTransferUtils.formatSpeed(item.speedBytesPerSec)}")
            }
          },
        style = MaterialTheme.typography.labelSmall,
        color = palette.lcdTextSecondary,
      )
    }
  }
}

@Composable
private fun PairingPinInputDialog(
  peerName: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  val palette = LocalPodPalette.current
  var pin by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.lcdSurface,
    title = { Text("输入配对码", fontWeight = FontWeight.Bold, color = palette.lcdTextPrimary) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "请输入「$peerName」屏幕上显示的 6 位配对码以直连高速发送：",
          style = MaterialTheme.typography.bodySmall,
          color = palette.lcdTextSecondary,
        )
        OutlinedTextField(
          value = pin,
          onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          placeholder = { Text("6 位数字配对码") },
          modifier = Modifier.fillMaxWidth().testTag("lan_peer_pin_input"),
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = { onConfirm(pin) },
        enabled = pin.length == 6,
      ) {
        Text("开始直传", fontWeight = FontWeight.Bold, color = palette.accentPrimary)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("取消", color = palette.lcdTextSecondary)
      }
    },
  )
}
