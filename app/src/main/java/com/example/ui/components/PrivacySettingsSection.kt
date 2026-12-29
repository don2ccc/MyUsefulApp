package com.example.ui.components

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.security.BiometricAuthHelper
import com.example.security.PrivacyAuthMode
import com.example.security.PrivacyLockConfig
import com.example.security.PrivacyLockTimeout
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularSmallStyle

@Composable
fun PrivacySettingsEntryRow(
  selected: Boolean,
  config: PrivacyLockConfig,
  onClick: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val statusText =
    if (config.enabled) "已开启 · ${config.authMode.shortLabel}"
    else "未开启"

  TactileCard(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    borderColor = if (selected) palette.accentPrimary else palette.lcdDivider,
    modifier = Modifier.fillMaxWidth().testTag("settings_privacy_lock_row"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TactileIconBadge(
        icon = if (config.enabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
        faceColor = if (config.enabled) palette.accentPrimary else palette.surfaceRecessed,
        lipColor = if (config.enabled) palette.primaryLip else palette.lipNeutral,
        iconTint = if (config.enabled) Color.White else palette.lcdTextSecondary,
        size = 34.dp,
        cornerRadius = 10.dp,
        iconSize = 18.dp,
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "隐私保护与锁屏",
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
          color = palette.lcdTextPrimary,
        )
        Text(
          text = "指纹 / 面容 / 独立密码 · 防止他人查看隐私",
          style = MaterialTheme.typography.labelSmall,
          color = palette.lcdTextSecondary,
        )
      }
      Text(
        text = statusText,
        style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
        color = if (config.enabled) palette.accentPositive else palette.lcdTextSecondary,
      )
    }
  }
}

@Composable
fun PrivacySettingsDialog(
  config: PrivacyLockConfig,
  onDismiss: () -> Unit,
  onUpdateConfig: (enabled: Boolean, authMode: PrivacyAuthMode, lockTimeout: PrivacyLockTimeout, hideInRecents: Boolean) -> Unit,
  onSavePasscode: (String) -> Unit,
  onClearPasscode: () -> Unit,
  onVerifyPin: suspend (String) -> Boolean,
  onSetPromptInFlight: (Boolean) -> Unit,
  onLockNow: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val context = LocalContext.current
  val activity = context as? FragmentActivity
  val systemCap = remember(context) { BiometricAuthHelper.checkCapability(context) }

  var feedbackText by remember { mutableStateOf<String?>(null) }
  var feedbackIsError by remember { mutableStateOf(false) }
  var showPinSetupDialog by remember { mutableStateOf(false) }
  var enableAfterPinSetup by remember { mutableStateOf(false) }
  var pendingPinVerifyAction by remember { mutableStateOf<(() -> Unit)?>(null) }
  var pendingPinVerifyTitle by remember { mutableStateOf("验证当前独立密码") }

  fun verifySystemThen(actionTitle: String, onVerified: () -> Unit) {
    if (activity == null || !systemCap.canAuthenticate) {
      feedbackText = systemCap.statusHint
      feedbackIsError = true
      return
    }
    onSetPromptInFlight(true)
    BiometricAuthHelper.launchPrompt(
      activity = activity,
      title = actionTitle,
      subtitle = "请先确认是您本人操作",
      onSuccess = {
        onSetPromptInFlight(false)
        feedbackText = null
        onVerified()
      },
      onCanceled = { onSetPromptInFlight(false) },
      onError = { msg ->
        onSetPromptInFlight(false)
        feedbackText = msg
        feedbackIsError = true
      },
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.lcdSurface,
    icon = {
      Icon(
        imageVector = Icons.Rounded.Security,
        contentDescription = null,
        tint = palette.accentPrimary,
      )
    },
    title = {
      Text(
        text = "隐私保护与锁屏",
        fontWeight = FontWeight.Bold,
        color = palette.lcdTextPrimary,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Master Toggle
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
              text = "启用隐私保护",
              fontWeight = FontWeight.Bold,
              fontSize = 14.5.sp,
              color = palette.lcdTextPrimary,
            )
            Text(
              text = "打开应用或从后台切回时需先验证身份",
              style = MaterialTheme.typography.labelSmall,
              color = palette.lcdTextSecondary,
            )
          }
          Switch(
            checked = config.enabled,
            onCheckedChange = { wantEnable ->
              feedbackText = null
              if (wantEnable) {
                when {
                  config.authMode == PrivacyAuthMode.APP_PASSCODE && config.hasPasscode -> {
                    onUpdateConfig(true, config.authMode, config.lockTimeout, config.hideInRecents)
                    feedbackText = "隐私保护已开启"
                    feedbackIsError = false
                  }
                  config.authMode == PrivacyAuthMode.APP_PASSCODE && !config.hasPasscode -> {
                    enableAfterPinSetup = true
                    showPinSetupDialog = true
                  }
                  systemCap.canAuthenticate -> {
                    verifySystemThen("验证身份以开启隐私保护") {
                      onUpdateConfig(true, PrivacyAuthMode.SYSTEM_BIOMETRIC_OR_DEVICE, config.lockTimeout, config.hideInRecents)
                      feedbackText = "隐私保护已开启"
                      feedbackIsError = false
                    }
                  }
                  config.hasPasscode -> {
                    onUpdateConfig(true, PrivacyAuthMode.APP_PASSCODE, config.lockTimeout, config.hideInRecents)
                    feedbackText = "当前设备未设锁屏密码，已改用独立应用密码开启"
                    feedbackIsError = false
                  }
                  else -> {
                    enableAfterPinSetup = true
                    showPinSetupDialog = true
                  }
                }
              } else {
                // Turning OFF always requires verification when available
                when {
                  config.authMode == PrivacyAuthMode.APP_PASSCODE && config.hasPasscode -> {
                    pendingPinVerifyTitle = "验证当前密码以关闭隐私保护"
                    pendingPinVerifyAction = {
                      onUpdateConfig(false, config.authMode, config.lockTimeout, config.hideInRecents)
                      feedbackText = "已关闭隐私保护"
                      feedbackIsError = false
                    }
                  }
                  systemCap.canAuthenticate -> {
                    verifySystemThen("验证身份以关闭隐私保护") {
                      onUpdateConfig(false, config.authMode, config.lockTimeout, config.hideInRecents)
                      feedbackText = "已关闭隐私保护"
                      feedbackIsError = false
                    }
                  }
                  else -> {
                    onUpdateConfig(false, config.authMode, config.lockTimeout, config.hideInRecents)
                    feedbackText = "已关闭隐私保护"
                    feedbackIsError = false
                  }
                }
              }
            },
            colors = SwitchDefaults.colors(checkedTrackColor = palette.accentPrimary),
            modifier = Modifier.testTag("privacy_master_switch"),
          )
        }

        // System Capability Hint
        Text(
          text = systemCap.statusHint,
          style = MaterialTheme.typography.labelSmall,
          color = if (systemCap.canAuthenticate) palette.accentPositive else palette.accentWarning,
        )

        if (!systemCap.canAuthenticate) {
          OutlinedButton(
            onClick = {
              runCatching {
                context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
              }
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, palette.lcdDivider),
            modifier = Modifier.fillMaxWidth().height(48.dp),
          ) {
            Text("前往系统设置录入指纹 / 锁屏密码", fontSize = 12.5.sp, color = palette.accentPrimary)
          }
        }

        HorizontalDivider(color = palette.lcdDivider)

        // Verification Method Selector
        Text(
          text = "首选验证方式",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = palette.lcdTextPrimary,
        )

        PrivacyAuthMode.entries.forEach { mode ->
          val selected = config.authMode == mode
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) palette.primaryContainer.copy(alpha = 0.55f) else Color.Transparent)
                .clickable {
                  feedbackText = null
                  if (mode == PrivacyAuthMode.APP_PASSCODE && !config.hasPasscode) {
                    enableAfterPinSetup = config.enabled
                    showPinSetupDialog = true
                  } else if (mode == PrivacyAuthMode.SYSTEM_BIOMETRIC_OR_DEVICE && !systemCap.canAuthenticate) {
                    feedbackText = systemCap.statusHint
                    feedbackIsError = true
                  } else {
                    onUpdateConfig(config.enabled, mode, config.lockTimeout, config.hideInRecents)
                  }
                }
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .testTag("privacy_mode_${mode.name.lowercase()}"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = selected,
              onClick = null,
              colors = RadioButtonDefaults.colors(selectedColor = palette.accentPrimary),
            )
            Spacer(Modifier.width(8.dp))
            Icon(
              imageVector = if (mode == PrivacyAuthMode.SYSTEM_BIOMETRIC_OR_DEVICE) Icons.Rounded.Fingerprint else Icons.Rounded.Pin,
              contentDescription = null,
              tint = palette.accentPrimary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = mode.label,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.lcdTextPrimary,
              )
              Text(
                text = mode.subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = palette.lcdTextSecondary,
              )
            }
          }
        }

        // Independent Passcode Management
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = {
              enableAfterPinSetup = false
              if (config.enabled && config.hasPasscode) {
                pendingPinVerifyTitle = "验证当前独立密码"
                pendingPinVerifyAction = {
                  showPinSetupDialog = true
                }
              } else {
                showPinSetupDialog = true
              }
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, palette.lcdDivider),
            modifier = Modifier.weight(1f).height(48.dp).testTag("privacy_setup_pin_btn"),
          ) {
            Text(
              text = if (config.hasPasscode) "修改独立密码" else "设置独立密码",
              fontSize = 12.5.sp,
              color = palette.lcdTextPrimary,
            )
          }
          if (config.hasPasscode && config.authMode != PrivacyAuthMode.APP_PASSCODE) {
            TextButton(
              onClick = {
                onClearPasscode()
                feedbackText = "已清除独立密码"
                feedbackIsError = false
              },
              modifier = Modifier.height(48.dp),
            ) {
              Text("清除", fontSize = 12.5.sp, color = palette.accentDanger)
            }
          }
        }

        HorizontalDivider(color = palette.lcdDivider)

        // Auto-lock Timeout
        Text(
          text = "切到后台多久后自动上锁",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = palette.lcdTextPrimary,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          PrivacyLockTimeout.entries.forEach { option ->
            val active = config.lockTimeout == option
            TactileChip(
              label = option.label,
              selected = active,
              onClick = {
                onUpdateConfig(config.enabled, config.authMode, option, config.hideInRecents)
              },
              modifier = Modifier.weight(1f).testTag("privacy_timeout_${option.name.lowercase()}"),
            )
          }
        }

        // Anti-screenshot & Recents hiding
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
            Icon(
              imageVector = Icons.Rounded.VisibilityOff,
              contentDescription = null,
              tint = palette.lcdTextSecondary,
              modifier = Modifier.size(18.dp),
            )
            Column {
              Text(
                text = "防截屏与隐藏后台预览",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.lcdTextPrimary,
              )
              Text(
                text = "开启隐私保护时屏蔽多任务缩略图与截屏",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = palette.lcdTextSecondary,
              )
            }
          }
          Switch(
            checked = config.hideInRecents,
            onCheckedChange = { checked ->
              onUpdateConfig(config.enabled, config.authMode, config.lockTimeout, checked)
            },
            colors = SwitchDefaults.colors(checkedTrackColor = palette.accentPrimary),
            modifier = Modifier.testTag("privacy_hide_recents_switch"),
          )
        }

        if (config.enabled) {
          TactileButton(
            label = "立即锁定测试",
            icon = Icons.Rounded.Lock,
            onClick = {
              onDismiss()
              onLockNow()
            },
            modifier = Modifier.fillMaxWidth().testTag("privacy_lock_now_btn"),
          )
        }

        if (!feedbackText.isNullOrBlank()) {
          Text(
            text = feedbackText ?: "",
            style = MaterialTheme.typography.labelSmall,
            color = if (feedbackIsError) palette.accentDanger else palette.accentPositive,
          )
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("完成", fontWeight = FontWeight.Bold, color = palette.accentPrimary)
      }
    },
  )

  if (showPinSetupDialog) {
    PrivacyPasscodeSetupDialog(
      isChangingExisting = config.hasPasscode,
      onDismiss = {
        showPinSetupDialog = false
        enableAfterPinSetup = false
      },
      onSavePin = { pin ->
        showPinSetupDialog = false
        onSavePasscode(pin)
        if (enableAfterPinSetup) {
          onUpdateConfig(true, PrivacyAuthMode.APP_PASSCODE, config.lockTimeout, config.hideInRecents)
          feedbackText = "独立密码已设置，隐私保护已开启"
          feedbackIsError = false
        } else {
          feedbackText = "独立密码已保存"
          feedbackIsError = false
        }
        enableAfterPinSetup = false
      },
    )
  }

  pendingPinVerifyAction?.let { verifiedAction ->
    PrivacyVerifyCurrentPinDialog(
      title = pendingPinVerifyTitle,
      onDismiss = { pendingPinVerifyAction = null },
      onVerifyPin = onVerifyPin,
      onVerified = {
        pendingPinVerifyAction = null
        verifiedAction()
      },
    )
  }
}
