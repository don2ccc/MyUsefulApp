package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularSmallStyle
import com.example.update.AppUpdatePrefsConfig
import com.example.update.AppUpdateUiState
import com.example.update.AppUpdateUtils
import com.example.update.GitHubReleaseInfo
import com.example.update.UpdateCheckStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun openTrustedGitHubUrl(context: Context, rawUrl: String?) {
  if (rawUrl.isNullOrBlank() || !AppUpdateUtils.isTrustedGitHubHttpsUrl(rawUrl)) {
    Toast.makeText(context, "更新链接不安全或已失效", Toast.LENGTH_SHORT).show()
    return
  }
  runCatching {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl)).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
  }.onFailure {
    Toast.makeText(context, "未找到可打开链接的浏览器", Toast.LENGTH_SHORT).show()
  }
}

private fun formatCheckTime(epochMs: Long): String {
  if (epochMs <= 0L) return "尚未检查"
  val fmt = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
  return "上次检查 ${fmt.format(Date(epochMs))}"
}

@Composable
fun AppUpdateEntryRow(
  selected: Boolean,
  config: AppUpdatePrefsConfig,
  updateState: AppUpdateUiState,
  onClick: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val hasNew = updateState.hasUpdateBadge
  val currentLabel = AppUpdateUtils.formatVersionLabel(updateState.currentVersionName.ifBlank { "1.0" })
  val statusText =
    when (val st = updateState.status) {
      UpdateCheckStatus.Checking -> "检查中…"
      is UpdateCheckStatus.Available -> "发现 ${st.release.normalizedVersion}"
      is UpdateCheckStatus.UpToDate -> "已是最新"
      is UpdateCheckStatus.Error -> "检查失败"
      UpdateCheckStatus.Idle -> currentLabel
    }

  TactileCard(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    borderColor = if (hasNew) palette.accentPrimary else if (selected) palette.accentPrimary else palette.lcdDivider,
    modifier = Modifier.fillMaxWidth().testTag("settings_app_update_row"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box {
        TactileIconBadge(
          icon = if (hasNew) Icons.Rounded.NewReleases else Icons.Rounded.SystemUpdate,
          faceColor = if (hasNew) palette.accentPrimary else palette.surfaceRecessed,
          lipColor = if (hasNew) palette.primaryLip else palette.lipNeutral,
          iconTint = if (hasNew) Color.White else palette.lcdTextSecondary,
          size = 34.dp,
          cornerRadius = 10.dp,
          iconSize = 18.dp,
        )
        if (hasNew) {
          Box(
            modifier =
              Modifier.align(Alignment.TopEnd)
                .size(10.dp)
                .clip(CircleShape)
                .background(palette.accentPositive),
          )
        }
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "版本与更新提醒",
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
          color = palette.lcdTextPrimary,
        )
        Text(
          text = "$currentLabel · ${config.repoSlug}",
          style = MaterialTheme.typography.labelSmall,
          color = palette.lcdTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = statusText,
        style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
        color = if (hasNew) palette.accentPrimary else palette.lcdTextSecondary,
      )
    }
  }
}

@Composable
fun AppUpdateSettingsDialog(
  config: AppUpdatePrefsConfig,
  updateState: AppUpdateUiState,
  onDismiss: () -> Unit,
  onCheckNow: () -> Unit,
  onSetAutoCheck: (Boolean) -> Unit,
  onSaveRepoSlug: (String) -> Unit,
  onClearSkippedTag: () -> Unit,
  onShowAvailableDialog: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val context = LocalContext.current
  var repoInput by remember(config.repoSlug) { mutableStateOf(config.repoSlug) }
  var repoError by remember { mutableStateOf<String?>(null) }

  val currentLabel = AppUpdateUtils.formatVersionLabel(updateState.currentVersionName.ifBlank { "1.0" })
  val isChecking = updateState.status is UpdateCheckStatus.Checking

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.lcdSurface,
    icon = {
      Icon(
        imageVector = Icons.Rounded.SystemUpdate,
        contentDescription = null,
        tint = palette.accentPrimary,
      )
    },
    title = {
      Text(
        text = "版本与更新提醒",
        fontWeight = FontWeight.Bold,
        color = palette.lcdTextPrimary,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Version Summary Card
        RecessedInstrumentWell(cornerRadius = 12.dp) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = "当前版本 $currentLabel",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = palette.lcdTextPrimary,
              )
              Text(
                text = formatCheckTime(updateState.lastCheckEpochMs.takeIf { it > 0L } ?: config.lastCheckEpochMs),
                style = MaterialTheme.typography.labelSmall,
                color = palette.lcdTextSecondary,
              )
            }
            if (isChecking) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = palette.accentPrimary,
              )
            } else if (updateState.hasUpdateBadge) {
              Icon(
                imageVector = Icons.Rounded.NewReleases,
                contentDescription = "发现新版本",
                tint = palette.accentPrimary,
                modifier = Modifier.size(22.dp),
              )
            } else if (updateState.status is UpdateCheckStatus.UpToDate) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "已是最新版本",
                tint = palette.accentPositive,
                modifier = Modifier.size(22.dp),
              )
            }
          }
        }

        // Status Feedback
        when (val st = updateState.status) {
          is UpdateCheckStatus.Available -> {
            TactileButton(
              label = "查看新版本 ${st.release.normalizedVersion}",
              icon = Icons.Rounded.NewReleases,
              onClick = {
                onDismiss()
                onShowAvailableDialog()
              },
              modifier = Modifier.fillMaxWidth().testTag("update_view_available_btn"),
            )
          }
          is UpdateCheckStatus.UpToDate -> {
            Text(
              text = "当前已是最新发布版本，无需更新。",
              style = MaterialTheme.typography.labelSmall,
              color = palette.accentPositive,
            )
          }
          is UpdateCheckStatus.Error -> {
            Text(
              text = st.message,
              style = MaterialTheme.typography.labelSmall,
              color = palette.accentDanger,
            )
          }
          else -> Unit
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onCheckNow,
            enabled = !isChecking,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.5f)),
            modifier = Modifier.weight(1f).height(48.dp).testTag("update_check_now_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
              tint = palette.accentPrimary,
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = if (isChecking) "检查中…" else "立即检查",
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.accentPrimary,
            )
          }
          OutlinedButton(
            onClick = {
              openTrustedGitHubUrl(context, AppUpdateUtils.buildReleasesWebUrl(config.repoSlug))
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, palette.lcdDivider),
            modifier = Modifier.weight(1f).height(48.dp).testTag("update_open_releases_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.OpenInBrowser,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
              tint = palette.lcdTextPrimary,
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = "打开发布页",
              fontSize = 13.sp,
              color = palette.lcdTextPrimary,
            )
          }
        }

        HorizontalDivider(color = palette.lcdDivider)

        // Auto Check Switch
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
              text = "启动时自动检查新版本",
              fontWeight = FontWeight.Bold,
              fontSize = 14.sp,
              color = palette.lcdTextPrimary,
            )
            Text(
              text = "每 6 小时静默检查一次 GitHub Releases",
              style = MaterialTheme.typography.labelSmall,
              color = palette.lcdTextSecondary,
            )
          }
          Switch(
            checked = config.autoCheckEnabled,
            onCheckedChange = onSetAutoCheck,
            colors = SwitchDefaults.colors(checkedTrackColor = palette.accentPrimary),
            modifier = Modifier.testTag("update_auto_check_switch"),
          )
        }

        if (config.skippedTag.isNotBlank()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "已跳过提醒：${AppUpdateUtils.formatVersionLabel(config.skippedTag)}",
              style = MaterialTheme.typography.labelSmall,
              color = palette.lcdTextSecondary,
            )
            TextButton(
              onClick = onClearSkippedTag,
              modifier = Modifier.height(48.dp),
            ) {
              Text("恢复提醒", fontSize = 12.5.sp, color = palette.accentPrimary)
            }
          }
        }

        HorizontalDivider(color = palette.lcdDivider)

        // Repo slug input (supports forks)
        Text(
          text = "GitHub 仓库（支持 Fork 自定义）",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = palette.lcdTextPrimary,
        )
        OutlinedTextField(
          value = repoInput,
          onValueChange = {
            repoInput = it
            repoError = null
          },
          singleLine = true,
          placeholder = { Text(AppUpdateUtils.DEFAULT_REPO_SLUG, fontSize = 13.sp) },
          isError = repoError != null,
          supportingText = {
            Text(
              text = repoError ?: "格式：用户名/仓库名（仅支持公开仓库）",
              fontSize = 11.sp,
            )
          },
          modifier = Modifier.fillMaxWidth().testTag("update_repo_slug_input"),
        )
        if (repoInput.trim() != config.repoSlug) {
          OutlinedButton(
            onClick = {
              val clean = AppUpdateUtils.normalizeRepoSlug(repoInput)
              if (clean == null) {
                repoError = "请输入合法的 GitHub 仓库路径，例如 don2ccc/MyUsefulApp"
              } else {
                repoInput = clean
                repoError = null
                onSaveRepoSlug(clean)
              }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("update_save_repo_btn"),
          ) {
            Text("保存仓库地址", fontWeight = FontWeight.SemiBold, color = palette.accentPrimary)
          }
        }

        Text(
          text = "安全说明：点击下载后会通过系统浏览器前往 GitHub 官方发布页下载安装包，应用本身不申请高风险安装权限。覆盖安装需使用相同的签名密钥以保留本机数据。",
          style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
          color = palette.lcdTextSecondary,
        )
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("完成", fontWeight = FontWeight.Bold, color = palette.accentPrimary)
      }
    },
  )
}

@Composable
fun AppUpdateAvailableDialog(
  currentVersionName: String,
  release: GitHubReleaseInfo,
  onDismiss: () -> Unit,
  onSkipVersion: (String) -> Unit,
) {
  val palette = LocalPodPalette.current
  val context = LocalContext.current
  val currentLabel = AppUpdateUtils.formatVersionLabel(currentVersionName.ifBlank { "1.0" })
  val sizeLabel = AppUpdateUtils.formatApkSize(release.apkSizeBytes)

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.lcdSurface,
    icon = {
      Icon(
        imageVector = Icons.Rounded.NewReleases,
        contentDescription = null,
        tint = palette.accentPrimary,
      )
    },
    title = {
      Text(
        text = "发现新版本 ${release.normalizedVersion}",
        fontWeight = FontWeight.Bold,
        color = palette.lcdTextPrimary,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(8.dp))
                .background(palette.surfaceRecessed)
                .padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Text(
              text = "$currentLabel → ${release.normalizedVersion}",
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
              color = palette.lcdTextPrimary,
            )
          }
          if (sizeLabel.isNotEmpty()) {
            Text(
              text = sizeLabel,
              style = TabularSmallStyle,
              color = palette.lcdTextSecondary,
            )
          }
          if (release.publishedAt.isNotBlank()) {
            Text(
              text = release.publishedAt,
              style = TabularSmallStyle,
              color = palette.lcdTextSecondary,
            )
          }
        }

        if (release.title.isNotBlank() && release.title != release.tagName) {
          Text(
            text = release.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.lcdTextPrimary,
          )
        }

        RecessedInstrumentWell(cornerRadius = 12.dp) {
          Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Text(
              text = "更新说明",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = palette.lcdTextSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = release.releaseNotes.ifBlank { "作者未填写详细更新日志，可直接前往发布页下载最新安装包。" },
              style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
              color = palette.lcdTextPrimary,
            )
          }
        }

        if (!release.apkAssetName.isNullOrBlank()) {
          Text(
            text = "安装包：${release.apkAssetName}",
            style = MaterialTheme.typography.labelSmall,
            color = palette.lcdTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Text(
          text = "将通过系统浏览器打开 GitHub 官方链接下载更新。",
          style = MaterialTheme.typography.labelSmall,
          color = palette.lcdTextSecondary,
        )

        if (!release.apkDownloadUrl.isNullOrBlank()) {
          OutlinedButton(
            onClick = {
              openTrustedGitHubUrl(context, release.htmlUrl)
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, palette.lcdDivider),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("update_dialog_release_page_btn"),
          ) {
            Text("查看发布详情页", color = palette.lcdTextPrimary, fontSize = 13.sp)
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          openTrustedGitHubUrl(context, release.preferredOpenUrl)
          onDismiss()
        },
        modifier = Modifier.height(48.dp).testTag("update_dialog_download_btn"),
      ) {
        Text(
          text = if (!release.apkDownloadUrl.isNullOrBlank()) "前往下载 APK" else "前往发布页",
          fontWeight = FontWeight.Bold,
          color = palette.accentPrimary,
        )
      }
    },
    dismissButton = {
      Row {
        TextButton(
          onClick = { onSkipVersion(release.tagName) },
          modifier = Modifier.height(48.dp).testTag("update_dialog_skip_btn"),
        ) {
          Text("跳过此版本", color = palette.lcdTextSecondary)
        }
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.height(48.dp).testTag("update_dialog_later_btn"),
        ) {
          Text("稍后", color = palette.lcdTextPrimary)
        }
      }
    },
  )
}
