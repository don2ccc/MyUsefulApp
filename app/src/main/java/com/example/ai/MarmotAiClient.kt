package com.example.ai

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class AiTurnReply(
  val text: String,
  val executedBadges: List<AiToolActionBadge>,
  val pendingActions: List<AiPendingAction> = emptyList(),
)

class MarmotAiClient {

  private val httpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(45, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .build()

  suspend fun testConnection(
    snapshot: AiVaultSnapshot,
    rawApiKey: String,
  ): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        when (snapshot.provider) {
          AiProviderType.GEMINI -> {
            val reply =
              callGeminiRaw(
                modelId = snapshot.modelId,
                apiKey = rawApiKey,
                contents =
                  JSONArray().put(
                    JSONObject()
                      .put("role", "user")
                      .put("parts", JSONArray().put(JSONObject().put("text", "Reply with OK"))),
                  ),
                includeTools = false,
              )
            val text = extractGeminiText(reply).ifBlank { "连接成功" }
            "Gemini 连通成功（${snapshot.modelId}）：${text.take(24)}"
          }
          AiProviderType.OPENAI_COMPATIBLE -> {
            val validBase = SecureAiKeyVault.validateHttpsEndpoint(snapshot.baseUrl).getOrThrow()
            val reply =
              callOpenAiRaw(
                baseUrl = validBase,
                modelId = snapshot.modelId,
                apiKey = rawApiKey,
                messages =
                  JSONArray()
                    .put(JSONObject().put("role", "user").put("content", "Reply with OK")),
                includeTools = false,
              )
            val choice = reply.getJSONArray("choices").getJSONObject(0)
            val content = choice.getJSONObject("message").optString("content", "OK")
            "接口连通成功（${snapshot.modelId}）：${content.take(24)}"
          }
        }
      }.recoverCatching { err ->
        val safeMsg = SecureAiKeyVault.redactSecrets(err.message ?: "连接测试失败", rawApiKey)
        throw IllegalStateException(safeMsg, err)
      }
    }

  suspend fun runConversationTurn(
    snapshot: AiVaultSnapshot,
    rawApiKey: String,
    history: List<AiChatMessage>,
    userPrompt: String,
    onToolStepStatus: (String) -> Unit,
    executeTool: suspend (name: String, args: JSONObject) -> ToolExecutionResult,
  ): Result<AiTurnReply> =
    withContext(Dispatchers.IO) {
      runCatching {
        when (snapshot.provider) {
          AiProviderType.GEMINI ->
            runGeminiToolLoop(
              modelId = snapshot.modelId,
              apiKey = rawApiKey,
              history = history,
              userPrompt = userPrompt,
              onToolStepStatus = onToolStepStatus,
              executeTool = executeTool,
            )
          AiProviderType.OPENAI_COMPATIBLE -> {
            val validBase = SecureAiKeyVault.validateHttpsEndpoint(snapshot.baseUrl).getOrThrow()
            runOpenAiToolLoop(
              baseUrl = validBase,
              modelId = snapshot.modelId,
              apiKey = rawApiKey,
              history = history,
              userPrompt = userPrompt,
              onToolStepStatus = onToolStepStatus,
              executeTool = executeTool,
            )
          }
        }
      }.recoverCatching { err ->
        val safeMsg = SecureAiKeyVault.redactSecrets(err.message ?: "请求失败，请检查网络与密钥配置", rawApiKey)
        throw IllegalStateException(safeMsg, err)
      }
    }

  private suspend fun runGeminiToolLoop(
    modelId: String,
    apiKey: String,
    history: List<AiChatMessage>,
    userPrompt: String,
    onToolStepStatus: (String) -> Unit,
    executeTool: suspend (name: String, args: JSONObject) -> ToolExecutionResult,
  ): AiTurnReply {
    val contents = JSONArray()
    history.filter { !it.isError && it.text.isNotBlank() }.takeLast(12).forEach { msg ->
      contents.put(
        JSONObject()
          .put("role", if (msg.role == AiChatRole.USER) "user" else "model")
          .put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
      )
    }
    contents.put(
      JSONObject()
        .put("role", "user")
        .put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
    )

    val badges = mutableListOf<AiToolActionBadge>()
    val pendingActions = mutableListOf<AiPendingAction>()
    repeat(3) {
      val responseJson =
        callGeminiRaw(
          modelId = modelId,
          apiKey = apiKey,
          contents = contents,
          includeTools = true,
        )
      val candidates = responseJson.optJSONArray("candidates")
      val contentObj =
        candidates?.optJSONObject(0)?.optJSONObject("content")
          ?: throw IllegalStateException("模型未返回有效回复内容")
      val parts = contentObj.optJSONArray("parts") ?: JSONArray()
      val functionCalls = mutableListOf<Pair<String, JSONObject>>()
      for (i in 0 until parts.length()) {
        val part = parts.optJSONObject(i) ?: continue
        if (part.has("functionCall")) {
          val fc = part.getJSONObject("functionCall")
          functionCalls += fc.getString("name") to (fc.optJSONObject("args") ?: JSONObject())
        }
      }

      if (functionCalls.isEmpty()) {
        val text = extractGeminiText(responseJson).ifBlank {
          when {
            pendingActions.isNotEmpty() -> "已为你准备好待确认草稿，请核对下方卡片内容后点击「确认写入」。"
            badges.isNotEmpty() -> "已为你完成工具操作。"
            else -> "收到，不过模型没有返回文字内容。"
          }
        }
        return AiTurnReply(text = text, executedBadges = badges, pendingActions = pendingActions)
      }

      contents.put(contentObj)
      val responseParts = JSONArray()
      for ((toolName, args) in functionCalls) {
        onToolStepStatus("正在调用工具：$toolName…")
        val execResult = executeTool(toolName, args)
        badges += execResult.badge
        execResult.pendingAction?.let { pendingActions += it }
        responseParts.put(
          JSONObject().put(
            "functionResponse",
            JSONObject()
              .put("name", toolName)
              .put("response", JSONObject().put("result", execResult.jsonPayload)),
          )
        )
      }
      contents.put(JSONObject().put("role", "user").put("parts", responseParts))
    }

    return AiTurnReply(
      text =
        when {
          pendingActions.isNotEmpty() -> "已为你准备好待确认草稿，请核对下方信息并点击「确认写入」。"
          badges.isNotEmpty() -> "已为你调用工具完成操作。"
          else -> "工具执行轮次已达上限。"
        },
      executedBadges = badges,
      pendingActions = pendingActions,
    )
  }

  private suspend fun runOpenAiToolLoop(
    baseUrl: String,
    modelId: String,
    apiKey: String,
    history: List<AiChatMessage>,
    userPrompt: String,
    onToolStepStatus: (String) -> Unit,
    executeTool: suspend (name: String, args: JSONObject) -> ToolExecutionResult,
  ): AiTurnReply {
    val messages = JSONArray()
    messages.put(JSONObject().put("role", "system").put("content", MarmotAiToolRegistry.SYSTEM_PROMPT))
    history.filter { !it.isError && it.text.isNotBlank() }.takeLast(12).forEach { msg ->
      messages.put(
        JSONObject()
          .put("role", if (msg.role == AiChatRole.USER) "user" else "assistant")
          .put("content", msg.text)
      )
    }
    messages.put(JSONObject().put("role", "user").put("content", userPrompt))

    val badges = mutableListOf<AiToolActionBadge>()
    val pendingActions = mutableListOf<AiPendingAction>()
    repeat(3) {
      val responseJson =
        callOpenAiRaw(
          baseUrl = baseUrl,
          modelId = modelId,
          apiKey = apiKey,
          messages = messages,
          includeTools = true,
        )
      val choice = responseJson.optJSONArray("choices")?.optJSONObject(0)
        ?: throw IllegalStateException("模型未返回有效回复")
      val msgObj = choice.getJSONObject("message")
      val toolCalls = msgObj.optJSONArray("tool_calls")

      if (toolCalls == null || toolCalls.length() == 0) {
        val text = msgObj.optString("content", "").trim().ifBlank {
          when {
            pendingActions.isNotEmpty() -> "已为你准备好待确认草稿，请核对下方卡片内容后点击「确认写入」。"
            badges.isNotEmpty() -> "已为你完成工具操作。"
            else -> "模型返回内容为空。"
          }
        }
        return AiTurnReply(text = text, executedBadges = badges, pendingActions = pendingActions)
      }

      messages.put(msgObj)
      for (i in 0 until toolCalls.length()) {
        val tc = toolCalls.getJSONObject(i)
        val tcId = tc.getString("id")
        val fn = tc.getJSONObject("function")
        val fnName = fn.getString("name")
        val rawArgs = fn.optString("arguments", "{}")
        val args = runCatching { JSONObject(rawArgs) }.getOrDefault(JSONObject())

        onToolStepStatus("正在调用工具：$fnName…")
        val execResult = executeTool(fnName, args)
        badges += execResult.badge
        execResult.pendingAction?.let { pendingActions += it }
        messages.put(
          JSONObject()
            .put("role", "tool")
            .put("tool_call_id", tcId)
            .put("content", execResult.jsonPayload.toString())
        )
      }
    }

    return AiTurnReply(
      text =
        when {
          pendingActions.isNotEmpty() -> "已为你准备好待确认草稿，请核对下方信息并点击「确认写入」。"
          badges.isNotEmpty() -> "已为你调用工具完成操作。"
          else -> "工具执行轮次已达上限。"
        },
      executedBadges = badges,
      pendingActions = pendingActions,
    )
  }

  private fun callGeminiRaw(
    modelId: String,
    apiKey: String,
    contents: JSONArray,
    includeTools: Boolean,
  ): JSONObject {
    val safeModel = modelId.trim().ifBlank { AiProviderType.GEMINI.defaultModel }
    val url = "https://generativelanguage.googleapis.com/v1beta/models/$safeModel:generateContent"

    val bodyJson =
      JSONObject()
        .put(
          "systemInstruction",
          JSONObject().put("parts", JSONArray().put(JSONObject().put("text", MarmotAiToolRegistry.SYSTEM_PROMPT))),
        )
        .put("contents", contents)
        .put(
          "generationConfig",
          JSONObject()
            .put("temperature", 0.5)
            .put("maxOutputTokens", 1024),
        )
    if (includeTools) {
      bodyJson.put(
        "tools",
        JSONArray().put(JSONObject().put("functionDeclarations", MarmotAiToolRegistry.buildGeminiToolDeclarations())),
      )
    }

    val request =
      Request.Builder()
        .url(url)
        .header("x-goog-api-key", apiKey)
        .header("Content-Type", "application/json")
        .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
        .build()

    httpClient.newCall(request).execute().use { response ->
      val bodyStr = response.body?.string().orEmpty()
      if (!response.isSuccessful) {
        val errMsg = parseApiErrorMessage(bodyStr, response.code)
        throw IllegalStateException(errMsg)
      }
      return JSONObject(bodyStr)
    }
  }

  private fun callOpenAiRaw(
    baseUrl: String,
    modelId: String,
    apiKey: String,
    messages: JSONArray,
    includeTools: Boolean,
  ): JSONObject {
    val endpoint = "${baseUrl.trimEnd('/')}/chat/completions"
    val bodyJson =
      JSONObject()
        .put("model", modelId.trim().ifBlank { AiProviderType.OPENAI_COMPATIBLE.defaultModel })
        .put("messages", messages)
        .put("temperature", 0.5)
    if (includeTools) {
      bodyJson.put("tools", MarmotAiToolRegistry.buildOpenAiTools())
    }

    val request =
      Request.Builder()
        .url(endpoint)
        .header("Authorization", "Bearer $apiKey")
        .header("Content-Type", "application/json")
        .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
        .build()

    httpClient.newCall(request).execute().use { response ->
      val bodyStr = response.body?.string().orEmpty()
      if (!response.isSuccessful) {
        val errMsg = parseApiErrorMessage(bodyStr, response.code)
        throw IllegalStateException(errMsg)
      }
      return JSONObject(bodyStr)
    }
  }

  private fun extractGeminiText(responseJson: JSONObject): String {
    val parts =
      responseJson.optJSONArray("candidates")
        ?.optJSONObject(0)
        ?.optJSONObject("content")
        ?.optJSONArray("parts")
        ?: return ""
    val sb = StringBuilder()
    for (i in 0 until parts.length()) {
      val text = parts.optJSONObject(i)?.optString("text", "")
      if (!text.isNullOrBlank()) {
        if (sb.isNotEmpty()) sb.append("\n")
        sb.append(text.trim())
      }
    }
    return sb.toString()
  }

  private fun parseApiErrorMessage(bodyStr: String, httpCode: Int): String {
    val extracted =
      runCatching {
        val root = JSONObject(bodyStr)
        root.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
      }.getOrNull()
    return when (httpCode) {
      401, 403 -> "认证失败（HTTP $httpCode）：请检查 API Key 是否有效或权限是否开启"
      404 -> "模型或接口地址不存在（HTTP 404）：${extracted ?: "请核对模型 ID"}"
      429 -> "请求频率或配额超限（HTTP 429）：请稍后重试"
      else -> extracted?.let { "请求出错（HTTP $httpCode）：$it" } ?: "请求失败（HTTP $httpCode）"
    }
  }

  companion object {
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
  }
}
