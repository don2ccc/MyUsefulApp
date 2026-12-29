package com.example.update

import org.json.JSONObject
import java.net.URI
import java.util.Locale

data class GitHubReleaseInfo(
  val tagName: String,
  val normalizedVersion: String,
  val title: String,
  val releaseNotes: String,
  val publishedAt: String,
  val htmlUrl: String,
  val apkAssetName: String?,
  val apkDownloadUrl: String?,
  val apkSizeBytes: Long,
  val isPrerelease: Boolean,
  val isDraft: Boolean,
) {
  /** Prefers the direct HTTPS APK asset URL if valid, otherwise falls back to the Release page URL. */
  val preferredOpenUrl: String?
    get() = apkDownloadUrl?.takeIf { AppUpdateUtils.isTrustedGitHubHttpsUrl(it) }
      ?: htmlUrl.takeIf { AppUpdateUtils.isTrustedGitHubHttpsUrl(it) }
}

sealed class UpdateCheckStatus {
  data object Idle : UpdateCheckStatus()
  data object Checking : UpdateCheckStatus()
  data class UpToDate(val currentVersion: String) : UpdateCheckStatus()
  data class Available(val release: GitHubReleaseInfo) : UpdateCheckStatus()
  data class Error(val message: String) : UpdateCheckStatus()
}

data class AppUpdatePrefsConfig(
  val autoCheckEnabled: Boolean = true,
  val repoSlug: String = AppUpdateUtils.DEFAULT_REPO_SLUG,
  val skippedTag: String = "",
  val lastCheckEpochMs: Long = 0L,
)

data class AppUpdateUiState(
  val currentVersionName: String = "",
  val currentVersionCode: Long = 0L,
  val status: UpdateCheckStatus = UpdateCheckStatus.Idle,
  val availableRelease: GitHubReleaseInfo? = null,
  val showUpdateDialog: Boolean = false,
  val lastCheckEpochMs: Long = 0L,
) {
  val hasUpdateBadge: Boolean
    get() = availableRelease != null
}

object AppUpdateUtils {
  const val DEFAULT_REPO_SLUG = "don2ccc/MyUsefulApp"
  const val AUTO_CHECK_COOLDOWN_MS = 6L * 60L * 60L * 1000L // 6 hours
  private const val MAX_NOTES_LENGTH = 2000

  private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")
  private val VERSION_NUMBER_REGEX = Regex("(\\d+)(?:\\.(\\d+))?(?:\\.(\\d+))?(?:\\.(\\d+))?")
  private val TRUSTED_HOSTS = setOf(
    "github.com",
    "objects.githubusercontent.com",
    "release-assets.githubusercontent.com",
  )

  fun normalizeRepoSlug(raw: String): String? {
    val trimmed = raw.trim()
      .removePrefix("https://github.com/")
      .removePrefix("http://github.com/")
      .removePrefix("github.com/")
      .trim('/')
      .removeSuffix(".git")
      .trim('/')
    if (!REPO_SLUG_REGEX.matches(trimmed)) return null
    val parts = trimmed.split('/')
    if (parts.any { it == "." || it == ".." }) return null
    return trimmed
  }

  fun buildLatestReleaseApiUrl(repoSlug: String): String? {
    val clean = normalizeRepoSlug(repoSlug) ?: return null
    return "https://api.github.com/repos/$clean/releases/latest"
  }

  fun buildReleasesWebUrl(repoSlug: String): String {
    val clean = normalizeRepoSlug(repoSlug) ?: DEFAULT_REPO_SLUG
    return "https://github.com/$clean/releases"
  }

  /**
   * Validates that an external download/release link is strictly HTTPS on official GitHub hosts.
   */
  fun isTrustedGitHubHttpsUrl(rawUrl: String): Boolean {
    if (rawUrl.isBlank()) return false
    val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
    val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
    if (scheme != "https") return false
    val host = uri.host?.lowercase(Locale.US) ?: return false
    return host in TRUSTED_HOSTS
  }

  /**
   * Extracts up to 4 numeric version components (e.g. "v1.2.3-rc1" -> [1, 2, 3]).
   */
  fun parseVersionNumbers(rawTag: String): List<Int>? {
    val cleaned = rawTag.trim().removePrefix("v").removePrefix("V")
    if (cleaned.isBlank()) return null
    val match = VERSION_NUMBER_REGEX.find(cleaned) ?: return null
    val parts = match.groupValues.drop(1).filter { it.isNotEmpty() }.map { it.toIntOrNull() ?: return null }
    return parts.ifEmpty { null }
  }

  fun formatVersionLabel(rawTag: String): String {
    val clean = rawTag.trim().removePrefix("v").removePrefix("V")
    return if (clean.isBlank()) rawTag.trim() else "v$clean"
  }

  /**
   * Returns positive if [candidateTag] is strictly newer than [currentVersion], 0 if equal, negative if older.
   * Returns null if either string contains no valid numeric version.
   */
  fun compareVersions(candidateTag: String, currentVersion: String): Int? {
    val candParts = parseVersionNumbers(candidateTag) ?: return null
    val currParts = parseVersionNumbers(currentVersion) ?: return null
    val maxLen = maxOf(candParts.size, currParts.size)
    for (i in 0 until maxLen) {
      val a = candParts.getOrElse(i) { 0 }
      val b = currParts.getOrElse(i) { 0 }
      if (a != b) return a.compareTo(b)
    }
    return 0
  }

  fun isNewerVersion(candidateTag: String, currentVersion: String): Boolean =
    (compareVersions(candidateTag, currentVersion) ?: 0) > 0

  fun parseReleaseJson(rawJson: String): GitHubReleaseInfo? {
    val obj = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
    val tag = obj.optString("tag_name").trim()
    if (tag.isBlank()) return null
    val isDraft = obj.optBoolean("draft", false)
    val isPrerelease = obj.optBoolean("prerelease", false)
    val htmlUrl = obj.optString("html_url").trim()
    if (!isTrustedGitHubHttpsUrl(htmlUrl)) return null

    val title = obj.optString("name").trim().ifBlank { tag }
    val rawBody = obj.optString("body").trim()
    val notes =
      if (rawBody.length > MAX_NOTES_LENGTH) {
        rawBody.take(MAX_NOTES_LENGTH).trimEnd() + "\n…"
      } else {
        rawBody
      }
    val publishedAt = obj.optString("published_at").trim().take(10)

    var apkName: String? = null
    var apkUrl: String? = null
    var apkSize = 0L
    val assets = obj.optJSONArray("assets")
    if (assets != null) {
      for (i in 0 until assets.length()) {
        val asset = assets.optJSONObject(i) ?: continue
        val name = asset.optString("name").trim()
        val url = asset.optString("browser_download_url").trim()
        if (name.endsWith(".apk", ignoreCase = true) && isTrustedGitHubHttpsUrl(url)) {
          val size = asset.optLong("size", 0L).coerceAtLeast(0L)
          // Prefer release/universal APK if multiple APKs exist
          if (apkUrl == null || name.contains("release", ignoreCase = true) || name.contains("universal", ignoreCase = true)) {
            apkName = name
            apkUrl = url
            apkSize = size
          }
        }
      }
    }

    return GitHubReleaseInfo(
      tagName = tag,
      normalizedVersion = formatVersionLabel(tag),
      title = title,
      releaseNotes = notes,
      publishedAt = publishedAt,
      htmlUrl = htmlUrl,
      apkAssetName = apkName,
      apkDownloadUrl = apkUrl,
      apkSizeBytes = apkSize,
      isPrerelease = isPrerelease,
      isDraft = isDraft,
    )
  }

  fun formatApkSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
  }
}
