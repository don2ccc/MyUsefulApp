package com.example.ui.components

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.security.BiometricAuthHelper
import com.example.security.PasscodeHasher
import com.example.security.PrivacyAuthMode
import com.example.security.PrivacyLockConfig
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val MAX_PIN_ATTEMPTS = 5
private const val LOCKOUT_DURATION_MS = 30_000L

@Composable
fun PrivacyLockOverlay(
  config: PrivacyLockConfig,
  onUnlockSuccess: () -> Unit,
  onVerifyPin: suspend (String) -> Boolean,
  onSetPromptInFlight: (Boolean) -> Unit,
  onMoveToBackground: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val context = LocalContext.current
  val activity = context as? FragmentActivity
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  val systemCap = remember(context) { BiometricAuthHelper.checkCapability(context) }

  var usingPasscode by
    remember(config.authMode, config.hasPasscode, systemCap.canAuthenticate) {
      mutableStateOf(
        when {
          config.authMode == PrivacyAuthMode.APP_PASSCODE && config.hasPasscode -> true
          !systemCap.canAuthenticate && config.hasPasscode -> true
          else -> false
        }
      )
    }

  var pinInput by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }
  var isVerifying by remember { mutableStateOf(false) }
  var failedAttempts by remember { mutableIntStateOf(0) }
  var lockoutUntilMs by remember { mutableLongStateOf(0L) }
  var lockoutRemainingSec by remember { mutableIntStateOf(0) }
  var autoPromptedOnce by remember { mutableStateOf(false) }

  val shakeOffset = remember { Animatable(0f) }

  // Countdown timer during temporary passcode lockout
  LaunchedEffect(lockoutUntilMs) {
    if (lockoutUntilMs <= 0L) {
      lockoutRemainingSec = 0
      return@LaunchedEffect
    }
    while (true) {
      val leftMs = lockoutUntilMs - SystemClock.elapsedRealtime()
      if (leftMs <= 0L) {
        lockoutUntilMs = 0L
        lockoutRemainingSec = 0
        failedAttempts = 0
        errorText = null
        break
      }
      lockoutRemainingSec = ((leftMs + 999L) / 1000L).toInt()
      delay(300L)
    }
  }

  fun triggerBiometric() {
    if (activity == null) {
      errorText = "当前环境无法调起系统验证，请改用独立密码"
      return
    }
    if (!systemCap.canAuthenticate) {
      errorText = systemCap.statusHint
      return
    }
    errorText = null
    onSetPromptInFlight(true)
    BiometricAuthHelper.launchPrompt(
      activity = activity,
      onSuccess = {
        onSetPromptInFlight(false)
        pinInput = ""
        errorText = null
        onUnlockSuccess()
      },
      onCanceled = {
        onSetPromptInFlight(false)
      },
      onError = { msg ->
        onSetPromptInFlight(false)
        errorText = msg
      },
    )
  }

  fun submitPin() {
    if (isVerifying || lockoutRemainingSec > 0) return
    if (!PasscodeHasher.isValidPinFormat(pinInput)) {
      errorText = "请输入 4 至 6 位数字密码"
      return
    }
    isVerifying = true
    errorText = null
    val attempt = pinInput
    scope.launch {
      val ok = onVerifyPin(attempt)
      isVerifying = false
      if (ok) {
        pinInput = ""
        failedAttempts = 0
        lockoutUntilMs = 0L
        onUnlockSuccess()
      } else {
        pinInput = ""
        failedAttempts += 1
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        launch {
          shakeOffset.snapTo(0f)
          shakeOffset.animateTo(
            targetValue = 0f,
            animationSpec =
              keyframes {
                durationMillis = 360
                (-16f) at 60
                16f at 120
                (-12f) at 180
                12f at 240
                (-6f) at 300
                0f at 360
              },
          )
        }
        if (failedAttempts >= MAX_PIN_ATTEMPTS) {
          lockoutUntilMs = SystemClock.elapsedRealtime() + LOCKOUT_DURATION_MS
          errorText = "连续输错 $MAX_PIN_ATTEMPTS 次，请 30 秒后重试"
        } else {
          val remain = MAX_PIN_ATTEMPTS - failedAttempts
          errorText = "密码不正确，还可尝试 $remain 次"
        }
      }
    }
  }

  // Auto-trigger system biometric prompt once upon entering the lock screen
  LaunchedEffect(usingPasscode) {
    if (!usingPasscode && !autoPromptedOnce && systemCap.canAuthenticate) {
      autoPromptedOnce = true
      delay(220L)
      triggerBiometric()
    }
  }

  // Prevent Back press from bypassing the privacy shield
  BackHandler(enabled = true) { onMoveToBackground() }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(listOf(palette.shellTop, palette.shellBottom))
        )
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 24.dp, vertical = 20.dp)
        .testTag("privacy_lock_overlay"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().widthIn(max = 380.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      // Guarding Marmot Agent badge
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(92.dp)
            .shadow(14.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.2f))
            .clip(CircleShape)
            .background(Color(0xFF242C24))
            .border(2.5.dp, palette.limeAccent, CircleShape),
      ) {
        Image(
          painter = painterResource(id = R.drawable.ic_marmot_foreground),
          contentDescription = "土拨鼠特工守护中",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize().padding(6.dp),
        )
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.align(Alignment.BottomEnd)
              .size(28.dp)
              .clip(CircleShape)
              .background(palette.accentPrimary)
              .border(2.dp, palette.shellTop, CircleShape),
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(14.dp),
          )
        }
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = "Marmot Kit 已上锁",
          style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
          color = palette.lcdTextPrimary,
        )
        Text(
          text = "土拨鼠特工正在保护您的健康、食库与爱车记录",
          style = MaterialTheme.typography.bodySmall,
          color = palette.lcdTextSecondary,
          textAlign = TextAlign.Center,
        )
      }

      AnimatedContent(
        targetState = usingPasscode,
        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
        label = "lockAuthMode",
      ) { showPinPad ->
        if (!showPinPad) {
          // System Biometric / Device Credential View
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            TactileCard(
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier =
                    Modifier.size(64.dp)
                      .clip(CircleShape)
                      .background(palette.primaryContainer),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = "生物识别验证",
                    tint = palette.accentPrimary,
                    modifier = Modifier.size(36.dp),
                  )
                }
                Text(
                  text =
                    errorText
                      ?: if (systemCap.hasBiometric) "轻触下方按钮验证指纹或面容"
                      else "使用手机锁屏密码验证解锁",
                  style = MaterialTheme.typography.bodySmall,
                  color = if (errorText != null) palette.accentDanger else palette.lcdTextSecondary,
                  textAlign = TextAlign.Center,
                )
                TactileButton(
                  label = "验证身份解锁",
                  icon = Icons.Rounded.Fingerprint,
                  onClick = { triggerBiometric() },
                  modifier = Modifier.fillMaxWidth().testTag("privacy_unlock_biometric_btn"),
                )
              }
            }

            if (config.hasPasscode) {
              TextButton(
                onClick = {
                  errorText = null
                  pinInput = ""
                  usingPasscode = true
                },
                modifier = Modifier.height(48.dp).testTag("privacy_switch_to_pin_btn"),
              ) {
                Icon(Icons.Rounded.Pin, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("改用独立密码解锁", color = palette.accentPrimary, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        } else {
          // Independent App Passcode Keypad
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            RecessedInstrumentWell(
              cornerRadius = 16.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().height(54.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                val dotCount = 6
                repeat(dotCount) { idx ->
                  val filled = idx < pinInput.length
                  Box(
                    modifier =
                      Modifier.padding(horizontal = 8.dp)
                        .size(if (filled) 13.dp else 10.dp)
                        .clip(CircleShape)
                        .background(
                          if (filled) palette.accentPrimary
                          else palette.lcdDivider.copy(alpha = 0.85f)
                        ),
                  )
                }
              }
            }

            Text(
              text =
                when {
                  lockoutRemainingSec > 0 -> "已临时锁定，请 $lockoutRemainingSec 秒后再试"
                  errorText != null -> errorText ?: ""
                  else -> "请输入 4–6 位独立应用密码"
                },
              fontFamily = if (lockoutRemainingSec > 0) JetBrainsMonoFamily else null,
              style = MaterialTheme.typography.labelSmall,
              color =
                if (errorText != null || lockoutRemainingSec > 0) palette.accentDanger
                else palette.lcdTextSecondary,
              textAlign = TextAlign.Center,
              modifier = Modifier.height(20.dp),
            )

            TactileNumericKeypad(
              enabled = !isVerifying && lockoutRemainingSec == 0,
              confirmEnabled = pinInput.length in 4..6 && !isVerifying && lockoutRemainingSec == 0,
              onDigit = { digit ->
                if (pinInput.length < 6) {
                  errorText = null
                  pinInput += digit
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
              },
              onBackspace = {
                if (pinInput.isNotEmpty()) {
                  pinInput = pinInput.dropLast(1)
                  errorText = null
                }
              },
              onConfirm = { submitPin() },
            )

            if (systemCap.canAuthenticate) {
              TextButton(
                onClick = {
                  errorText = null
                  pinInput = ""
                  usingPasscode = false
                  triggerBiometric()
                },
                modifier = Modifier.height(48.dp).testTag("privacy_switch_to_bio_btn"),
              ) {
                Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("改用指纹 / 锁屏密码", color = palette.accentPrimary, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TactileNumericKeypad(
  enabled: Boolean,
  confirmEnabled: Boolean,
  onDigit: (String) -> Unit,
  onBackspace: () -> Unit,
  onConfirm: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val rows =
    listOf(
      listOf("1", "2", "3"),
      listOf("4", "5", "6"),
      listOf("7", "8", "9"),
    )

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    rows.forEach { row ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
      ) {
        row.forEach { digit ->
          KeypadButton(
            label = digit,
            enabled = enabled,
            onClick = { onDigit(digit) },
            modifier = Modifier.weight(1f).testTag("pin_key_$digit"),
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
    ) {
      // Backspace
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.weight(1f)
            .height(58.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.lipNeutral)
            .padding(bottom = 2.5.dp)
            .clickable(enabled = enabled, onClick = onBackspace)
            .testTag("pin_key_backspace"),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.fillMaxSize()
              .clip(RoundedCornerShape(16.dp))
              .background(palette.surfaceRecessed),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = "删除一位",
            tint = palette.lcdTextPrimary,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      KeypadButton(
        label = "0",
        enabled = enabled,
        onClick = { onDigit("0") },
        modifier = Modifier.weight(1f).testTag("pin_key_0"),
      )

      // Confirm
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.weight(1f)
            .height(58.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (confirmEnabled) palette.primaryLip else palette.lipNeutral)
            .padding(bottom = 2.5.dp)
            .clickable(enabled = confirmEnabled, onClick = onConfirm)
            .testTag("pin_key_confirm"),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.fillMaxSize()
              .clip(RoundedCornerShape(16.dp))
              .background(if (confirmEnabled) palette.accentPrimary else palette.lcdDivider),
        ) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = "确认密码",
            tint = if (confirmEnabled) Color.White else palette.lcdTextSecondary,
            modifier = Modifier.size(24.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun KeypadButton(
  label: String,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .height(58.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(palette.lipNeutral)
        .padding(bottom = 2.5.dp)
        .clickable(enabled = enabled, onClick = onClick),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.fillMaxSize()
          .clip(RoundedCornerShape(16.dp))
          .background(palette.lcdSurface)
          .border(1.dp, palette.lcdDivider.copy(alpha = 0.7f), RoundedCornerShape(16.dp)),
    ) {
      Text(
        text = label,
        fontFamily = JetBrainsMonoFamily,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        color = if (enabled) palette.lcdTextPrimary else palette.lcdTextSecondary,
      )
    }
  }
}

@Composable
fun PrivacyPasscodeSetupDialog(
  isChangingExisting: Boolean,
  onDismiss: () -> Unit,
  onSavePin: (String) -> Unit,
) {
  val palette = LocalPodPalette.current
  var step by remember { mutableIntStateOf(0) } // 0 = enter new, 1 = confirm
  var firstPin by remember { mutableStateOf("") }
  var currentPin by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.lcdSurface,
    title = {
      Text(
        text =
          when {
            step == 0 && isChangingExisting -> "设置新独立密码"
            step == 0 -> "设置独立应用密码"
            else -> "再次输入以确认"
          },
        fontWeight = FontWeight.Bold,
        color = palette.lcdTextPrimary,
      )
    },
    text = {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text =
            errorMsg
              ?: if (step == 0) "请输入 4–6 位数字，将以不可逆加密方式仅存本机"
              else "请再输入一次刚才的密码",
          style = MaterialTheme.typography.bodySmall,
          color = if (errorMsg != null) palette.accentDanger else palette.lcdTextSecondary,
          textAlign = TextAlign.Center,
        )

        RecessedInstrumentWell(cornerRadius = 12.dp, modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth().height(48.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            repeat(6) { idx ->
              val filled = idx < currentPin.length
              Box(
                modifier =
                  Modifier.padding(horizontal = 7.dp)
                    .size(if (filled) 12.dp else 9.dp)
                    .clip(CircleShape)
                    .background(if (filled) palette.accentPrimary else palette.lcdDivider),
              )
            }
          }
        }

        TactileNumericKeypad(
          enabled = true,
          confirmEnabled = currentPin.length in 4..6,
          onDigit = { digit ->
            if (currentPin.length < 6) {
              errorMsg = null
              currentPin += digit
            }
          },
          onBackspace = {
            if (currentPin.isNotEmpty()) {
              currentPin = currentPin.dropLast(1)
              errorMsg = null
            }
          },
          onConfirm = {
            if (step == 0) {
              if (!PasscodeHasher.isValidPinFormat(currentPin)) {
                errorMsg = "请输入 4–6 位数字"
              } else {
                firstPin = currentPin
                currentPin = ""
                errorMsg = null
                step = 1
              }
            } else {
              if (currentPin == firstPin) {
                val chosen = currentPin
                firstPin = ""
                currentPin = ""
                onSavePin(chosen)
              } else {
                errorMsg = "两次输入不一致，请重新输入"
                firstPin = ""
                currentPin = ""
                step = 0
              }
            }
          },
        )
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("取消", color = palette.lcdTextSecondary)
      }
    },
  )
}

@Composable
fun PrivacyVerifyCurrentPinDialog(
  title: String,
  onDismiss: () -> Unit,
  onVerifyPin: suspend (String) -> Boolean,
  onVerified: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val scope = rememberCoroutineScope()
  var currentPin by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }
  var isChecking by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.lcdSurface,
    title = {
      Text(
        text = title,
        fontWeight = FontWeight.Bold,
        color = palette.lcdTextPrimary,
      )
    },
    text = {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = errorMsg ?: "请输入当前 4–6 位独立应用密码",
          style = MaterialTheme.typography.bodySmall,
          color = if (errorMsg != null) palette.accentDanger else palette.lcdTextSecondary,
          textAlign = TextAlign.Center,
        )

        RecessedInstrumentWell(cornerRadius = 12.dp, modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth().height(48.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            repeat(6) { idx ->
              val filled = idx < currentPin.length
              Box(
                modifier =
                  Modifier.padding(horizontal = 7.dp)
                    .size(if (filled) 12.dp else 9.dp)
                    .clip(CircleShape)
                    .background(if (filled) palette.accentPrimary else palette.lcdDivider),
              )
            }
          }
        }

        TactileNumericKeypad(
          enabled = !isChecking,
          confirmEnabled = currentPin.length in 4..6 && !isChecking,
          onDigit = { digit ->
            if (currentPin.length < 6) {
              errorMsg = null
              currentPin += digit
            }
          },
          onBackspace = {
            if (currentPin.isNotEmpty()) {
              currentPin = currentPin.dropLast(1)
              errorMsg = null
            }
          },
          onConfirm = {
            if (isChecking) return@TactileNumericKeypad
            isChecking = true
            val attempt = currentPin
            scope.launch {
              val ok = onVerifyPin(attempt)
              isChecking = false
              if (ok) {
                currentPin = ""
                onVerified()
              } else {
                currentPin = ""
                errorMsg = "密码不正确，请重试"
              }
            }
          },
        )
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("取消", color = palette.lcdTextSecondary)
      }
    },
  )
}
