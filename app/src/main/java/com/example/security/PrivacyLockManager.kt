package com.example.security

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class PrivacyAuthMode(val label: String, val shortLabel: String, val subtitle: String) {
  SYSTEM_BIOMETRIC_OR_DEVICE(
    label = "指纹 / 面容 / 锁屏密码",
    shortLabel = "指纹 / 锁屏",
    subtitle = "优先调用系统生物识别，可无缝切换手机锁屏密码",
  ),
  APP_PASSCODE(
    label = "独立应用密码",
    shortLabel = "独立密码",
    subtitle = "使用 4–6 位数字密码解锁，与手机锁屏互不影响",
  ),
}

enum class PrivacyLockTimeout(val label: String, val timeoutMillis: Long) {
  IMMEDIATE("立即上锁", 0L),
  ONE_MINUTE("1 分钟后", 60_000L),
  FIVE_MINUTES("5 分钟后", 300_000L),
}

data class PrivacyLockConfig(
  val enabled: Boolean = false,
  val authMode: PrivacyAuthMode = PrivacyAuthMode.SYSTEM_BIOMETRIC_OR_DEVICE,
  val lockTimeout: PrivacyLockTimeout = PrivacyLockTimeout.ONE_MINUTE,
  val hideInRecents: Boolean = true,
  val hasPasscode: Boolean = false,
)

data class PrivacySystemCapability(
  val canAuthenticate: Boolean,
  val hasBiometric: Boolean,
  val hasDeviceCredential: Boolean,
  val statusHint: String,
)

/**
 * Pure PBKDF2 passcode hasher using per-record random salt and constant-time equality check.
 * Supports PBKDF2WithHmacSHA256 on API 26+ (and SHA1 fallback on API 24–25) with algorithm tagging.
 */
object PasscodeHasher {
  private const val SALT_BYTES = 16
  private const val KEY_LENGTH_BITS = 256
  private const val ITERATIONS = 100_000
  private const val ALG_SHA256 = "pbkdf2_sha256"
  private const val ALG_SHA1 = "pbkdf2_sha1"

  private val PIN_REGEX = Regex("^[0-9]{4,6}$")

  fun isValidPinFormat(pin: String): Boolean = PIN_REGEX.matches(pin)

  fun hashPin(pin: String): String {
    require(isValidPinFormat(pin)) { "密码需为 4 至 6 位数字" }
    val salt = ByteArray(SALT_BYTES)
    SecureRandom().nextBytes(salt)
    val (tag, javaAlg) =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        ALG_SHA256 to "PBKDF2WithHmacSHA256"
      } else {
        ALG_SHA1 to "PBKDF2WithHmacSHA1"
      }
    val derived = deriveKey(pin.toCharArray(), salt, ITERATIONS, javaAlg)
    val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
    val hashB64 = Base64.encodeToString(derived, Base64.NO_WRAP)
    return "$tag$$ITERATIONS$$saltB64$$hashB64"
  }

  fun verifyPin(pin: String, storedToken: String?): Boolean {
    if (storedToken.isNullOrBlank() || !isValidPinFormat(pin)) return false
    val parts = storedToken.split('$')
    if (parts.size != 4) return false
    val javaAlg =
      when (parts[0]) {
        ALG_SHA256 -> "PBKDF2WithHmacSHA256"
        ALG_SHA1 -> "PBKDF2WithHmacSHA1"
        else -> return false
      }
    val iterations = parts[1].toIntOrNull()?.takeIf { it in 10_000..500_000 } ?: return false
    val salt = runCatching { Base64.decode(parts[2], Base64.NO_WRAP) }.getOrNull() ?: return false
    val expected = runCatching { Base64.decode(parts[3], Base64.NO_WRAP) }.getOrNull() ?: return false
    if (salt.isEmpty() || expected.isEmpty()) return false
    val actual = runCatching { deriveKey(pin.toCharArray(), salt, iterations, javaAlg) }.getOrNull() ?: return false
    return MessageDigest.isEqual(actual, expected)
  }

  private fun deriveKey(chars: CharArray, salt: ByteArray, iterations: Int, alg: String): ByteArray {
    val spec = PBEKeySpec(chars, salt, iterations, KEY_LENGTH_BITS)
    return try {
      SecretKeyFactory.getInstance(alg).generateSecret(spec).encoded
    } finally {
      spec.clearPassword()
      chars.fill('\u0000')
    }
  }
}

object BiometricAuthHelper {
  fun checkCapability(context: Context): PrivacySystemCapability {
    val bm = BiometricManager.from(context)
    val kg = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    val hasDeviceCred = kg?.isDeviceSecure == true

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bioRes = bm.canAuthenticate(Authenticators.BIOMETRIC_STRONG or Authenticators.BIOMETRIC_WEAK)
      val hasBio = bioRes == BiometricManager.BIOMETRIC_SUCCESS
      val allRes =
        bm.canAuthenticate(
          Authenticators.BIOMETRIC_STRONG or Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL
        )
      val canAuth = allRes == BiometricManager.BIOMETRIC_SUCCESS || hasBio || hasDeviceCred
      val hint =
        when {
          hasBio && hasDeviceCred -> "已检测到指纹 / 面容与系统锁屏密码"
          hasBio -> "已检测到系统生物识别"
          hasDeviceCred -> "当前未录入指纹，可使用系统锁屏密码验证"
          else -> "当前设备尚未设置指纹或锁屏密码，建议先去系统设置开启或改用独立应用密码"
        }
      PrivacySystemCapability(
        canAuthenticate = canAuth,
        hasBiometric = hasBio,
        hasDeviceCredential = hasDeviceCred,
        statusHint = hint,
      )
    } else {
      @Suppress("DEPRECATION")
      val bioRes = bm.canAuthenticate()
      val hasBio = bioRes == BiometricManager.BIOMETRIC_SUCCESS
      val canAuth = hasBio || hasDeviceCred
      val hint =
        when {
          hasBio && hasDeviceCred -> "已检测到生物识别与系统锁屏密码"
          hasBio -> "已检测到系统生物识别"
          hasDeviceCred -> "可使用系统锁屏密码验证"
          else -> "当前设备尚未设置指纹或锁屏密码，建议改用独立应用密码"
        }
      PrivacySystemCapability(
        canAuthenticate = canAuth,
        hasBiometric = hasBio,
        hasDeviceCredential = hasDeviceCred,
        statusHint = hint,
      )
    }
  }

  fun launchPrompt(
    activity: FragmentActivity,
    title: String = "验证身份以解锁 Marmot Kit",
    subtitle: String = "保护您的健康、食库与爱车等隐私记录",
    onSuccess: () -> Unit,
    onCanceled: () -> Unit,
    onError: (String) -> Unit,
  ) {
    val executor = ContextCompat.getMainExecutor(activity)
    val callback =
      object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
          super.onAuthenticationSucceeded(result)
          onSuccess()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
          super.onAuthenticationError(errorCode, errString)
          if (
            errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
            errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
            errorCode == BiometricPrompt.ERROR_CANCELED
          ) {
            onCanceled()
          } else {
            onError(errString.toString().ifBlank { "验证失败，请重试" })
          }
        }
      }

    val prompt = BiometricPrompt(activity, executor, callback)
    val builder =
      BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setConfirmationRequired(false)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      builder.setAllowedAuthenticators(
        Authenticators.BIOMETRIC_STRONG or Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL
      )
    } else {
      @Suppress("DEPRECATION")
      builder.setDeviceCredentialAllowed(true)
    }

    runCatching {
      prompt.authenticate(builder.build())
    }.onFailure { err ->
      onError(err.localizedMessage ?: "当前设备无法调起系统验证")
    }
  }
}
