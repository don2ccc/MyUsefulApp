package com.example.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

class AppUpdateChecker(
  private val client: OkHttpClient = defaultClient(),
) {

  sealed class FetchOutcome {
    data class Success(val release: GitHubReleaseInfo) : FetchOutcome()
    data object NoPublishedRelease : FetchOutcome()
    data class Failure(val userMessage: String) : FetchOutcome()
  }

  suspend fun fetchLatestRelease(repoSlug: String): FetchOutcome =
    withContext(Dispatchers.IO) {
      val url = AppUpdateUtils.buildLatestReleaseApiUrl(repoSlug)
        ?: return@withContext FetchOutcome.Failure("仓库路径格式不正确，应为 用户名/仓库名")

      val request =
        Request.Builder()
          .url(url)
          .header("Accept", "application/vnd.github+json")
          .header("X-GitHub-Api-Version", "2022-11-28")
          .header("User-Agent", "MarmotKit-Android-UpdateChecker")
          .get()
          .build()

      try {
        client.newCall(request).execute().use { response ->
          when (response.code) {
            200 -> {
              val body = response.body ?: return@withContext FetchOutcome.Failure("服务器返回空内容")
              val text = readBoundedUtf8(body.byteStream(), MAX_RESPONSE_BYTES)
                ?: return@withContext FetchOutcome.Failure("响应体积超出安全限制")
              val release = AppUpdateUtils.parseReleaseJson(text)
                ?: return@withContext FetchOutcome.Failure("暂未解析到有效的版本信息")
              if (release.isDraft || release.isPrerelease) {
                FetchOutcome.NoPublishedRelease
              } else {
                FetchOutcome.Success(release)
              }
            }
            404 -> FetchOutcome.NoPublishedRelease
            403 -> {
              val remaining = response.header("X-RateLimit-Remaining")
              if (remaining == "0") {
                FetchOutcome.Failure("GitHub 请求次数已达本小时上限，请稍后再试")
              } else {
                FetchOutcome.Failure("无法访问该仓库，请确认仓库为公开状态")
              }
            }
            else -> FetchOutcome.Failure("检查更新失败（状态码 ${response.code}）")
          }
        }
      } catch (_: IOException) {
        FetchOutcome.Failure("网络连接失败，请检查网络后重试")
      } catch (_: SecurityException) {
        FetchOutcome.Failure("网络权限受限，暂时无法检查更新")
      } catch (_: Exception) {
        FetchOutcome.Failure("检查更新时遇到异常，请稍后重试")
      }
    }

  private fun readBoundedUtf8(input: java.io.InputStream, maxBytes: Int): String? {
    val buffer = ByteArray(4096)
    val out = ByteArrayOutputStream()
    var total = 0
    while (true) {
      val read = input.read(buffer)
      if (read <= 0) break
      total += read
      if (total > maxBytes) return null
      out.write(buffer, 0, read)
    }
    return out.toString(Charsets.UTF_8.name())
  }

  companion object {
    private const val MAX_RESPONSE_BYTES = 1024 * 1024 // 1 MB safety cap

    private fun defaultClient(): OkHttpClient =
      OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
  }
}
