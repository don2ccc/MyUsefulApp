package com.example

import com.example.update.AppUpdateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppUpdateUtilsTest {

  @Test
  fun compareAndCheckNewerVersions() {
    assertTrue(AppUpdateUtils.isNewerVersion("v1.0.1", "1.0"))
    assertTrue(AppUpdateUtils.isNewerVersion("1.2", "1.1.9"))
    assertTrue(AppUpdateUtils.isNewerVersion("v2.0.0", "1.99.99"))
    assertFalse(AppUpdateUtils.isNewerVersion("v1.0.0", "1.0"))
    assertFalse(AppUpdateUtils.isNewerVersion("0.9.9", "1.0"))
    assertNull(AppUpdateUtils.compareVersions("nightly-build", "1.0"))
  }

  @Test
  fun normalizeRepoSlugAcceptsValidAndRejectsInvalid() {
    assertEquals("don2ccc/MyUsefulApp", AppUpdateUtils.normalizeRepoSlug("don2ccc/MyUsefulApp"))
    assertEquals(
      "don2ccc/MyUsefulApp",
      AppUpdateUtils.normalizeRepoSlug("https://github.com/don2ccc/MyUsefulApp.git/"),
    )
    assertNull(AppUpdateUtils.normalizeRepoSlug("https://evil.com/foo/bar"))
    assertNull(AppUpdateUtils.normalizeRepoSlug("../secret/repo"))
    assertNull(AppUpdateUtils.normalizeRepoSlug("only-owner"))
  }

  @Test
  fun trustedGitHubHttpsUrlBlocksUntrustedSchemesAndHosts() {
    assertTrue(AppUpdateUtils.isTrustedGitHubHttpsUrl("https://github.com/don2ccc/MyUsefulApp/releases/tag/v1.1.0"))
    assertTrue(AppUpdateUtils.isTrustedGitHubHttpsUrl("https://objects.githubusercontent.com/some/file.apk"))
    assertTrue(AppUpdateUtils.isTrustedGitHubHttpsUrl("https://release-assets.githubusercontent.com/some/file.apk"))

    assertFalse(AppUpdateUtils.isTrustedGitHubHttpsUrl("http://github.com/don2ccc/MyUsefulApp/releases"))
    assertFalse(AppUpdateUtils.isTrustedGitHubHttpsUrl("https://evil-github.com/a/b.apk"))
    assertFalse(AppUpdateUtils.isTrustedGitHubHttpsUrl("javascript:alert(1)"))
  }

  @Test
  fun parseReleaseJsonExtractsApkAndRejectsUntrustedAsset() {
    val json = """
      {
        "tag_name": "v1.2.0",
        "name": "口袋快传升级",
        "body": "- 新增局域网快传\n- 修复已知问题",
        "published_at": "2026-12-28T10:20:30Z",
        "html_url": "https://github.com/don2ccc/MyUsefulApp/releases/tag/v1.2.0",
        "draft": false,
        "prerelease": false,
        "assets": [
          {
            "name": "evil.apk",
            "size": 100,
            "browser_download_url": "https://evil.example.com/evil.apk"
          },
          {
            "name": "MarmotKit-v1.2.0.apk",
            "size": 15728640,
            "browser_download_url": "https://github.com/don2ccc/MyUsefulApp/releases/download/v1.2.0/MarmotKit-v1.2.0.apk"
          }
        ]
      }
    """.trimIndent()

    val release = AppUpdateUtils.parseReleaseJson(json)
    assertNotNull(release)
    assertEquals("v1.2.0", release!!.tagName)
    assertEquals("v1.2.0", release.normalizedVersion)
    assertEquals("2026-12-28", release.publishedAt)
    assertEquals("MarmotKit-v1.2.0.apk", release.apkAssetName)
    assertEquals(15728640L, release.apkSizeBytes)
    assertEquals("15.0 MB", AppUpdateUtils.formatApkSize(release.apkSizeBytes))
    assertEquals(
      "https://github.com/don2ccc/MyUsefulApp/releases/download/v1.2.0/MarmotKit-v1.2.0.apk",
      release.preferredOpenUrl,
    )
  }
}
