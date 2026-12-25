package com.example.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.net.URI
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class AiProviderType(val label: String, val defaultModel: String, val defaultBaseUrl: String) {
  GEMINI(
    label = "Google Gemini",
    defaultModel = "gemini-3.5-flash-lite",
    defaultBaseUrl = "https://generativelanguage.googleapis.com",
  ),
  OPENAI_COMPATIBLE(
    label = "OpenAI 兼容接口",
    defaultModel = "gpt-4o-mini",
    defaultBaseUrl = "https://api.openai.com/v1",
  ),
}

data class AiVaultSnapshot(
  val hasApiKey: Boolean = false,
  val maskedKey: String = "",
  val provider: AiProviderType = AiProviderType.GEMINI,
  val modelId: String = AiProviderType.GEMINI.defaultModel,
  val baseUrl: String = AiProviderType.GEMINI.defaultBaseUrl,
)

/**
 * Stores end-user AI API keys encrypted locally with an Android Keystore AES-256-GCM key.
 * Keys never enter plaintext DataStore, logs, or Android cloud backups.
 */
class SecureAiKeyVault(context: Context) {

  private val prefs = context.getSharedPreferences(VAULT_PREFS_NAME, Context.MODE_PRIVATE)

  fun readSnapshot(): AiVaultSnapshot {
    val provider =
      runCatching {
        AiProviderType.valueOf(prefs.getString(KEY_PROVIDER, AiProviderType.GEMINI.name) ?: AiProviderType.GEMINI.name)
      }.getOrDefault(AiProviderType.GEMINI)

    val modelId =
      prefs.getString(KEY_MODEL_ID, null)?.takeIf { it.isNotBlank() } ?: provider.defaultModel
    val baseUrl =
      prefs.getString(KEY_BASE_URL, null)?.takeIf { it.isNotBlank() } ?: provider.defaultBaseUrl
    val rawKey = decryptApiKeyInternal()

    return AiVaultSnapshot(
      hasApiKey = !rawKey.isNullOrBlank(),
      maskedKey = rawKey?.let(::maskKeyForDisplay).orEmpty(),
      provider = provider,
      modelId = modelId,
      baseUrl = baseUrl,
    )
  }

  fun readRawApiKey(): String? = decryptApiKeyInternal()

  fun saveConfig(
    provider: AiProviderType,
    modelId: String,
    baseUrl: String,
    newApiKeyOrNull: String?,
  ): Result<AiVaultSnapshot> {
    val cleanBaseUrl =
      if (provider == AiProviderType.GEMINI) {
        AiProviderType.GEMINI.defaultBaseUrl
      } else {
        validateHttpsEndpoint(baseUrl).getOrElse { return Result.failure(it) }
      }
    val cleanModel = modelId.trim().take(80).ifBlank { provider.defaultModel }

    val editor =
      prefs.edit()
        .putString(KEY_PROVIDER, provider.name)
        .putString(KEY_MODEL_ID, cleanModel)
        .putString(KEY_BASE_URL, cleanBaseUrl)

    if (!newApiKeyOrNull.isNullOrBlank()) {
      val trimmedKey = newApiKeyOrNull.trim()
      if (trimmedKey.length < 8) {
        return Result.failure(IllegalArgumentException("API Key 格式过短，请检查后重新输入"))
      }
      val encryptedBlob =
        runCatching { encryptString(trimmedKey) }
          .getOrElse { return Result.failure(IllegalStateException("本地安全密钥加密失败")) }
      editor.putString(KEY_CIPHER_BLOB, encryptedBlob)
    }

    editor.commit()
    return Result.success(readSnapshot())
  }

  fun clearApiKey(): AiVaultSnapshot {
    prefs.edit().remove(KEY_CIPHER_BLOB).commit()
    return readSnapshot()
  }

  private fun decryptApiKeyInternal(): String? {
    val blob = prefs.getString(KEY_CIPHER_BLOB, null) ?: return null
    return runCatching { decryptString(blob) }.getOrNull()
  }

  private fun getOrCreateMasterKey(): SecretKey {
    val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
    if (existing != null) return existing

    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
    val spec =
      KeyGenParameterSpec.Builder(
          KEYSTORE_ALIAS,
          KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
    generator.init(spec)
    return generator.generateKey()
  }

  private fun encryptString(plaintext: String): String {
    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
    val iv = cipher.iv
    val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
    val packed = ByteBuffer.allocate(4 + iv.size + ciphertext.size)
      .putInt(iv.size)
      .put(iv)
      .put(ciphertext)
      .array()
    return Base64.encodeToString(packed, Base64.NO_WRAP)
  }

  private fun decryptString(encodedBlob: String): String {
    val packed = Base64.decode(encodedBlob, Base64.NO_WRAP)
    val buffer = ByteBuffer.wrap(packed)
    val ivLength = buffer.int
    require(ivLength in 12..16) { "Invalid IV length" }
    val iv = ByteArray(ivLength)
    buffer.get(iv)
    val ciphertext = ByteArray(buffer.remaining())
    buffer.get(ciphertext)

    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(128, iv))
    return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
  }

  companion object {
    private const val VAULT_PREFS_NAME = "marmot_ai_secure_vault"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEYSTORE_ALIAS = "marmot_kit_ai_key_aes_v1"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"

    private const val KEY_CIPHER_BLOB = "enc_api_key"
    private const val KEY_PROVIDER = "ai_provider"
    private const val KEY_MODEL_ID = "ai_model_id"
    private const val KEY_BASE_URL = "ai_base_url"

    fun maskKeyForDisplay(rawKey: String): String {
      val trimmed = rawKey.trim()
      if (trimmed.length <= 8) return "••••••••"
      val prefix = trimmed.take(4)
      val suffix = trimmed.takeLast(4)
      return "$prefix••••$suffix"
    }

    fun validateHttpsEndpoint(rawUrl: String): Result<String> {
      val cleaned = rawUrl.trim().trimEnd('/')
      if (cleaned.isEmpty()) {
        return Result.failure(IllegalArgumentException("请输入有效的 HTTPS 接口地址"))
      }
      val uri =
        runCatching { URI(cleaned) }.getOrNull()
          ?: return Result.failure(IllegalArgumentException("接口地址格式无效"))
      if (!uri.scheme.equals("https", ignoreCase = true)) {
        return Result.failure(IllegalArgumentException("出于安全传输要求，仅支持 https:// 开头的加密地址"))
      }
      val host = uri.host.orEmpty().lowercase()
      if (host.isBlank() || host == "localhost" || host == "127.0.0.1" || host.startsWith("169.254.")) {
        return Result.failure(IllegalArgumentException("不允许使用本机或链路本地地址"))
      }
      return Result.success(cleaned)
    }

    fun redactSecrets(text: String, rawSecret: String?): String {
      if (rawSecret.isNullOrBlank()) return text
      return text.replace(rawSecret, maskKeyForDisplay(rawSecret))
    }
  }
}
