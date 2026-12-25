package com.example.ai

import com.example.viewmodel.PodScreen
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

enum class AiChatRole {
  USER,
  ASSISTANT,
}

data class AiToolActionBadge(
  val toolName: String,
  val summaryLabel: String,
  val targetScreen: PodScreen? = null,
)

data class AiChatMessage(
  val id: String = UUID.randomUUID().toString(),
  val role: AiChatRole,
  val text: String,
  val toolActions: List<AiToolActionBadge> = emptyList(),
  val isError: Boolean = false,
)

data class AiChatUiState(
  val isOverlayOpen: Boolean = false,
  val isSending: Boolean = false,
  val activeToolStatus: String? = null,
  val messages: List<AiChatMessage> = emptyList(),
  val vault: AiVaultSnapshot = AiVaultSnapshot(),
  val testStatusMessage: String? = null,
  val isTestingConnection: Boolean = false,
)

data class ToolExecutionResult(
  val jsonPayload: JSONObject,
  val badge: AiToolActionBadge,
  val autoMinimizeOverlay: Boolean = false,
)

object MarmotAiToolRegistry {

  val SYSTEM_PROMPT =
    """
    你是「Marmot Kit」随身工具箱的内置 AI 特工助手（一只机智、务实、礼貌的土拨鼠特工）。
    你的职责是：
    1. 用简洁友好的中文回答用户的日常问题与工具箱使用问题。
    2. 当用户的需求可以通过 Marmot Kit 已有工具直接完成时，主动调用对应工具，不要只口头指导。
       可用工具清单：
       - open_tool: 打开指定模块或子标签页（音乐助手、户外助手、锻炼助手、AR测距、磁场探测、爱车养护、社交场合、人生进度、机身设置）
       - show_led_marquee: 设定并点亮全屏纯黑 LED 手持弹幕（接机、演唱会、酒吧吵闹沟通、后车提示）
       - roll_dice: 摇 1 或 2 颗纯随机骰子（支持盖盅隐藏）
       - control_metronome: 设置节拍器 BPM 与拍号并启停
       - start_timer: 启动专注倒计时、HIIT 间歇训练或健康提肛律动计时
       - get_life_progress_summary: 查询今日/今年/预估寿命本地进度数据
       - get_car_care_summary: 查询车库车辆、保养到期雷达与维保花费
       - get_saved_waypoints_summary: 查询户外已保存位置航点与传感器状态
    3. 严禁虚构不存在的工具或假造用户本地数据；如需查询车辆或人生进度数据，务必先调用对应查询工具。
    """.trimIndent()

  fun buildGeminiToolDeclarations(): JSONArray {
    return JSONArray().apply {
      put(
        decl(
          name = "open_tool",
          description = "打开 Marmot Kit 的某个功能页面或指定子标签页",
          props =
            mapOf(
              "screen" to
                propEnum(
                  "目标模块名称",
                  listOf(
                    "MUSIC_STUDIO",
                    "OUTDOOR_LAB",
                    "PRODUCTIVITY",
                    "AR_MEASURE",
                    "MAGNET_DETECTOR",
                    "CAR_CARE",
                    "SOCIAL_PARTY",
                    "LIFE_PROGRESS",
                    "SETTINGS",
                  ),
                ),
              "sub_tab" to
                propString(
                  "可选子标签：LED/DICE/BOTTLE/BOMB/TUNER/METRONOME/WORKOUT/FOCUS/HEALTH/RADAR/LOGS/EXPENSES/TELEMETRY/COMPASS/WAYPOINTS",
                ),
            ),
          required = listOf("screen"),
        )
      )
      put(
        decl(
          name = "show_led_marquee",
          description = "设置 LED 手持弹幕文字、灯色和样式，并可选直接进入全屏纯黑举牌模式",
          props =
            mapOf(
              "text" to propString("要滚动展示的弹幕文字（不超过80字）"),
              "color" to propEnum("文字高对比灯色", listOf("WHITE", "AMBER", "NEON_GREEN", "ICE_CYAN", "CORAL_RED")),
              "style" to propEnum("灯效风格：点阵或高清大字", listOf("DOT_MATRIX", "CRISP_TEXT")),
              "speed" to propEnum("滚动速度", listOf("STATIC", "SLOW", "NORMAL", "FAST", "TURBO")),
              "landscape" to propBool("是否 90 度横屏举牌（默认 true）"),
              "launch_fullscreen" to propBool("是否立即全屏点亮（默认 true）"),
            ),
          required = listOf("text"),
        )
      )
      put(
        decl(
          name = "roll_dice",
          description = "用社交场合骰子工具摇出 1 或 2 颗纯随机骰子并展示结果",
          props =
            mapOf(
              "count" to propInt("骰子颗数，1 或 2"),
              "stealth_covered" to propBool("是否开启盖盅隐藏结果模式，默认 false"),
            ),
          required = listOf("count"),
        )
      )
      put(
        decl(
          name = "control_metronome",
          description = "设置节拍器速度 BPM 和拍号并启动或打开节拍器",
          props =
            mapOf(
              "bpm" to propInt("速度 BPM（40 到 220）"),
              "time_signature" to propEnum("拍号", listOf("4/4", "3/4", "2/4", "6/8")),
              "auto_start" to propBool("是否立即开始打拍，默认 true"),
            ),
          required = listOf("bpm"),
        )
      )
      put(
        decl(
          name = "start_timer",
          description = "打开并启动专注倒计时、锻炼间歇计时或健康律动训练",
          props =
            mapOf(
              "mode" to propEnum("计时器类型", listOf("FOCUS", "WORKOUT", "HEALTH_RHYTHM")),
              "focus_minutes" to propInt("专注分钟数（1 到 90）"),
              "work_seconds" to propInt("锻炼秒数（10 到 300）"),
              "rest_seconds" to propInt("休息秒数（5 到 180）"),
              "rounds" to propInt("训练组数（1 到 30）"),
            ),
          required = listOf("mode"),
        )
      )
      put(
        decl(
          name = "get_life_progress_summary",
          description = "读取用户本机人生进度条设置与实时百分比（今日、今年、预估寿命）",
          props = emptyMap(),
          required = emptyList(),
        )
      )
      put(
        decl(
          name = "get_car_care_summary",
          description = "读取本机车库中的车辆档案、保养雷达预警与维保花销汇总",
          props = emptyMap(),
          required = emptyList(),
        )
      )
      put(
        decl(
          name = "get_saved_waypoints_summary",
          description = "读取户外助手中已保存的位置航点簿与 GNSS 状态",
          props = emptyMap(),
          required = emptyList(),
        )
      )
    }
  }

  fun buildOpenAiTools(): JSONArray {
    val geminiDecls = buildGeminiToolDeclarations()
    val result = JSONArray()
    for (i in 0 until geminiDecls.length()) {
      val d = geminiDecls.getJSONObject(i)
      val geminiParams = d.optJSONObject("parameters") ?: JSONObject().put("type", "object").put("properties", JSONObject())
      val openaiParams = convertSchemaToLowercaseTypes(geminiParams)
      result.put(
        JSONObject()
          .put("type", "function")
          .put(
            "function",
            JSONObject()
              .put("name", d.getString("name"))
              .put("description", d.getString("description"))
              .put("parameters", openaiParams),
          )
      )
    }
    return result
  }

  private fun convertSchemaToLowercaseTypes(node: JSONObject): JSONObject {
    val copy = JSONObject(node.toString())
    if (copy.has("type")) {
      copy.put("type", copy.getString("type").lowercase())
    }
    if (copy.has("properties")) {
      val props = copy.getJSONObject("properties")
      val nextProps = JSONObject()
      val keys = props.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        nextProps.put(k, convertSchemaToLowercaseTypes(props.getJSONObject(k)))
      }
      copy.put("properties", nextProps)
    }
    return copy
  }

  private fun decl(
    name: String,
    description: String,
    props: Map<String, JSONObject>,
    required: List<String>,
  ): JSONObject {
    val propsObj = JSONObject()
    props.forEach { (k, v) -> propsObj.put(k, v) }
    val paramsObj =
      JSONObject()
        .put("type", "OBJECT")
        .put("properties", propsObj)
    if (required.isNotEmpty()) {
      paramsObj.put("required", JSONArray(required))
    }
    return JSONObject()
      .put("name", name)
      .put("description", description)
      .put("parameters", paramsObj)
  }

  private fun propString(desc: String) = JSONObject().put("type", "STRING").put("description", desc)
  private fun propBool(desc: String) = JSONObject().put("type", "BOOLEAN").put("description", desc)
  private fun propInt(desc: String) = JSONObject().put("type", "INTEGER").put("description", desc)
  private fun propEnum(desc: String, values: List<String>) =
    JSONObject().put("type", "STRING").put("description", desc).put("enum", JSONArray(values))
}
