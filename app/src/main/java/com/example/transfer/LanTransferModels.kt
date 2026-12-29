package com.example.transfer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

enum class LanTransferMode(val label: String, val subtitle: String) {
  SEND("我要发文件", "对方扫码下载，或直推到附近设备"),
  RECEIVE("我要收文件", "对方扫码上传，直存「下载/MarmotKit」"),
}

enum class TransferDirection {
  OUTGOING,
  INCOMING,
}

enum class TransferStatus {
  ACTIVE,
  COMPLETED,
  FAILED,
}

data class ShareableFile(
  val id: String,
  val uri: Uri,
  val name: String,
  val sizeBytes: Long,
  val mimeType: String,
)

data class TransferLogItem(
  val id: String,
  val direction: TransferDirection,
  val fileName: String,
  val totalBytes: Long,
  val transferredBytes: Long,
  val speedBytesPerSec: Double,
  val status: TransferStatus,
  val detailNote: String = "",
  val timestampMillis: Long = System.currentTimeMillis(),
) {
  val progressFraction: Float
    get() = if (totalBytes > 0L) (transferredBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class LanPeerDevice(
  val id: String,
  val deviceName: String,
  val ip: String,
  val port: Int,
  val mode: LanTransferMode,
  val lastSeenMillis: Long,
)

data class LanTransferUiState(
  val mode: LanTransferMode = LanTransferMode.SEND,
  val selectedFiles: List<ShareableFile> = emptyList(),
  val isServerRunning: Boolean = false,
  val localIp: String? = null,
  val serverPort: Int = 0,
  val sessionToken: String = "",
  val pairingCode: String = "",
  val shareUrl: String = "",
  val currentSpeedBytesPerSec: Double = 0.0,
  val totalTransferredBytes: Long = 0L,
  val nearbyPeers: List<LanPeerDevice> = emptyList(),
  val transfers: List<TransferLogItem> = emptyList(),
  val statusMessage: String? = null,
  val isError: Boolean = false,
)

object LanTransferUtils {
  private val secureRandom = SecureRandom()
  private val UNSAFE_NAME_CHARS = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]+")

  fun generateSessionToken(): String {
    val bytes = ByteArray(16)
    secureRandom.nextBytes(bytes)
    return bytes.joinToString("") { "%02x".format(it) }
  }

  fun generatePairingCode(): String {
    val n = secureRandom.nextInt(900_000) + 100_000
    return n.toString()
  }

  fun formatPairingCode(code: String): String =
    if (code.length == 6) "${code.substring(0, 3)} ${code.substring(3, 6)}" else code

  fun constantTimeEquals(a: String, b: String): Boolean {
    if (a.isEmpty() || b.isEmpty()) return false
    return MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))
  }

  /**
   * Sanitizes client-supplied filenames to strictly block path traversal and illegal characters.
   */
  fun sanitizeFileName(raw: String, fallbackPrefix: String = "marmot_file"): String {
    val baseOnly = raw.substringAfterLast('/').substringAfterLast('\\')
    var cleaned =
      baseOnly
        .replace(UNSAFE_NAME_CHARS, "_")
        .trim()
        .trimStart('.')
        .replace("..", "_")
    if (cleaned.isBlank()) {
      cleaned = "${fallbackPrefix}_${System.currentTimeMillis() % 100_000}"
    }
    if (cleaned.length > 100) {
      val dot = cleaned.lastIndexOf('.')
      cleaned =
        if (dot in 1..(cleaned.length - 1) && cleaned.length - dot <= 12) {
          val ext = cleaned.substring(dot)
          cleaned.substring(0, 100 - ext.length) + ext
        } else {
          cleaned.substring(0, 100)
        }
    }
    return cleaned
  }

  /**
   * Escapes dynamic text before embedding into the built-in mobile web page to prevent XSS.
   */
  fun escapeHtml(raw: String): String =
    buildString(raw.length) {
      for (ch in raw) {
        when (ch) {
          '&' -> append("&amp;")
          '<' -> append("&lt;")
          '>' -> append("&gt;")
          '"' -> append("&quot;")
          '\'' -> append("&#39;")
          else -> append(ch)
        }
      }
    }

  /**
   * Validates strictly RFC-1918 private LAN IPv4 addresses for direct App-to-App socket push.
   */
  fun isPrivateLanIpv4(ip: String): Boolean {
    val parts = ip.trim().split('.')
    if (parts.size != 4) return false
    val octets = parts.map { it.toIntOrNull() ?: return false }
    if (octets.any { it !in 0..255 }) return false
    val (a, b, _, _) = octets
    return when {
      a == 10 -> true
      a == 192 && b == 168 -> true
      a == 172 && b in 16..31 -> true
      else -> false
    }
  }

  fun formatBytes(bytes: Long): String {
    if (bytes < 0L) return "0 B"
    val b = bytes.toDouble()
    return when {
      bytes < 1024L -> "$bytes B"
      bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", b / 1024.0)
      bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", b / (1024.0 * 1024.0))
      else -> String.format(Locale.US, "%.2f GB", b / (1024.0 * 1024.0 * 1024.0))
    }
  }

  fun formatSpeed(bytesPerSec: Double): String {
    if (bytesPerSec <= 0.0) return "0.0 MB/s"
    return when {
      bytesPerSec < 1024.0 * 1024.0 -> String.format(Locale.US, "%.0f KB/s", bytesPerSec / 1024.0)
      else -> String.format(Locale.US, "%.1f MB/s", bytesPerSec / (1024.0 * 1024.0))
    }
  }

  /**
   * Finds the most likely active private LAN IPv4 address (Wi-Fi or Personal Hotspot AP interface).
   */
  fun findLocalLanIp(): String? {
    var fallback: String? = null
    return runCatching {
      val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
      for (ni in interfaces) {
        if (!ni.isUp || ni.isLoopback || ni.isVirtual) continue
        val name = ni.name.lowercase(Locale.US)
        val isPreferred = name.startsWith("wlan") || name.startsWith("ap") || name.startsWith("swlan") || name.startsWith("eth")
        for (addr in ni.inetAddresses) {
          if (addr is Inet4Address && !addr.isLoopbackAddress) {
            val host = addr.hostAddress ?: continue
            if (isPrivateLanIpv4(host)) {
              if (isPreferred) return host
              if (fallback == null) fallback = host
            }
          }
        }
      }
      fallback
    }.getOrNull()
  }

  fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
    if (content.isBlank()) return null
    return runCatching {
      val hints =
        mapOf(
          EncodeHintType.MARGIN to 1,
          EncodeHintType.CHARACTER_SET to "UTF-8",
        )
      val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
      val w = matrix.width
      val h = matrix.height
      val pixels = IntArray(w * h)
      val dark = Color.rgb(17, 22, 34)
      for (y in 0 until h) {
        val offset = y * w
        for (x in 0 until w) {
          pixels[offset + x] = if (matrix.get(x, y)) dark else Color.WHITE
        }
      }
      Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }.getOrNull()
  }
}
