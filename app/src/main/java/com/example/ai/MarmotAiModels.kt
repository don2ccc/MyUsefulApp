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
  val pendingActions: List<AiPendingAction> = emptyList(),
  val isError: Boolean = false,
)

data class AiChatUiState(
  val isOverlayOpen: Boolean = false,
  val autoStartVoiceToken: Long = 0L,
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
  val pendingAction: AiPendingAction? = null,
  val autoMinimizeOverlay: Boolean = false,
)

object MarmotAiToolRegistry {

  fun buildSystemPrompt(): String {
    val today = AiDraftFormatters.todayDateText()
    return """
      你是「Marmot Kit」随身工具箱的内置 AI 特工助手（一只机智、务实、礼貌的土拨鼠特工）。
      今天日期是 $today。
      你的职责是：
      1. 用简洁友好的中文回答用户的日常问题与工具箱使用问题。
      2. 当用户的需求可以通过 Marmot Kit 已有工具直接完成时，主动调用对应工具，不要只口头指导。
         可用查询/操作工具清单：
         - open_tool: 打开指定模块或子标签页（音乐助手、户外助手、锻炼助手、AR测距、磁场探测、爱车养护、健康助手/用药守护/爱心关爱、家庭食库/冰箱库存/家庭菜谱、社交场合、人生进度、机身设置）
         - show_led_marquee: 设定并点亮全屏纯黑 LED 手持弹幕（接机、演唱会、酒吧吵闹沟通、后车提示）
         - roll_dice: 摇 1 或 2 颗纯随机骰子（支持盖盅隐藏）
         - spin_bottle: 转酒瓶抽选幸运儿/惩罚对象
         - control_number_bomb: 开始/重置数字炸弹游戏（可指定最大数字）或直接提交猜数
         - control_metronome: 设置节拍器 BPM 与拍号，支持启动或停止
         - control_tuner: 切换琴弦调音乐器（吉他/尤克里里/半音阶）、试听指定弦基准音或调节 A4 基准音高
         - navigate_to_waypoint: 查找已保存的位置航点并一键钉入罗盘开始方位导航
         - start_timer: 启动/暂停/重置专注倒计时、HIIT 间歇训练（支持匹配已保存计划名）或健康提肛律动计时
         - get_productivity_summary: 查询已保存的自定义训练计划、最近训练记录与当前计时器状态
         - get_magnet_detector_summary: 读取磁场探测器的实时磁场、变化量、峰值、基准与告警阈值
         - control_magnet_detector: 调整磁场告警阈值、校准基准、清零峰值或切换声音/震动反馈
         - get_life_progress_summary: 查询今日/今年/预估寿命本地进度数据
         - get_car_care_summary: 查询车库车辆、保养到期雷达、维保花费与最近保养记录
         - get_saved_waypoints_summary: 查询户外已保存位置航点与传感器状态
         - get_medication_summary: 查询「健康助手·用药守护」的档案、今日待服/已服进度、用药计划、7天依从率与余药预警
         - get_love_care_summary: 查询「健康助手·爱心关爱」的周期提醒事项（如牙齿矫正调节）、到期状态与最近打卡记录
         - get_pantry_summary: 查询「家庭食库」冰箱/常温物资库存、临期与过期提醒及营养分布
         - lookup_food_info: 查询内置经典食材库的冷藏/冷冻/常温保鲜期、每100g营养成分与保存窍门
         - get_family_recipes_summary: 查询「家庭菜谱本」已保存的拿手菜，并自动对比当前冰箱食材齐全度
         - get_lan_transfer_summary: 查询「口袋快传」局域网快传通道状态、本机局域网 IP、附近发现设备与传输记录
         - check_app_update: 检查当前应用版本以及 GitHub Releases 上是否有新版本可更新
         可写入草稿工具清单（人工审核确认后才会真正入库！）：
         - draft_car_maintenance_log: 为「爱车养护」准备一笔保养/维修/花销记录草稿（如换机油、换轮胎、补胎、年检、保险等）
         - draft_car_odometer_update: 为「爱车养护」准备更新车辆当前里程草稿
         - draft_car_vehicle: 为「爱车养护」准备新增车辆档案草稿（当车库为空时提示用户先新增车辆）
         - draft_location_waypoint: 为「户外助手」准备保存当前位置航点草稿
         - draft_workout_plan: 为「锻炼助手」准备保存自定义间歇训练计划草稿
         - draft_life_progress_config: 为「人生进度」准备更新出生日期、预期寿命与是否置顶主页草稿
         - draft_home_motto: 为「主页」准备更新顶部欢迎语/签名草稿
         - draft_device_settings: 为「机身设置」准备切换配色方案、按键音效、震动反馈或 A4 基准音高草稿
         - draft_medication_profile: 为「健康助手·用药守护」准备新建个人/家人健康档案草稿
         - draft_medication_plan: 为「健康助手·用药守护」准备新增用药提醒计划草稿
         - draft_medication_intake: 为「健康助手·用药守护」准备记录一笔已服用/跳过打卡草稿
         - draft_medication_restock: 为「健康助手·用药守护」准备补充余药库存草稿
         - draft_care_item: 为「健康助手·爱心关爱」准备新建周期关爱提醒草稿（如孩子牙齿矫正每3天调节）
         - draft_care_check_in: 为「健康助手·爱心关爱」准备记录一笔关爱完成打卡草稿（如需要拍照留档，可提示用户确认后或在爱心关爱页直接拍照）
         - draft_pantry_items_batch: 当用户用语音或文字说买了什么食材/放进冰箱时，一次性整理多个食材为一张草稿卡片（系统自动补全经典食材的保鲜期与营养信息）
         - draft_pantry_consume: 当用户说吃掉/用掉/喝完某些食材时，先结合 get_pantry_summary 生成扣减或移除草稿卡片
         - draft_family_recipe: 当用户口述某道做得很合胃口的菜的做法、食材或心得时，整理生成家庭菜谱草稿卡片
      3. 【关键安全准则 · 人工确认写入】：
         任何会写入或修改用户本地数据的请求，必须调用对应的 draft_* 工具生成审核草稿卡片。
         绝对不要声称数据“已经保存好了”或“已写入数据库”；应当礼貌提示用户在下方草稿卡片中核对或微调内容，点击「确认写入」后再正式保存。
      4. 严禁虚构不存在的工具或假造用户本地数据；如需查询车辆、用药、冰箱库存或菜谱数据，务必先调用对应查询工具。当用户问“冰箱里有什么能做什么菜”时，主动同时调用 get_pantry_summary 和 get_family_recipes_summary。
    """.trimIndent()
  }

  val SYSTEM_PROMPT: String
    get() = buildSystemPrompt()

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
                    "MEDICATION_CARE",
                    "PANTRY_CARE",
                    "LAN_TRANSFER",
                    "SOCIAL_PARTY",
                    "LIFE_PROGRESS",
                    "SETTINGS",
                  ),
                ),
              "sub_tab" to
                propString(
                  "可选子标签：LED/DICE/BOTTLE/BOMB/TUNER/METRONOME/WORKOUT/FOCUS/HEALTH/RADAR/LOGS/EXPENSES/TODAY/REPORT/PROFILE/LOVE_CARE/INVENTORY/RECIPES/TELEMETRY/COMPASS/WAYPOINTS",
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
          description = "设置节拍器速度 BPM 和拍号，并启动或停止打拍",
          props =
            mapOf(
              "bpm" to propInt("速度 BPM（40 到 220）"),
              "time_signature" to propEnum("拍号", listOf("4/4", "3/4", "2/4", "6/8")),
              "action" to propEnum("动作：启动或停止节拍器", listOf("START", "STOP")),
              "auto_start" to propBool("可选：兼容参数，action 未指定时是否启动（默认 true）"),
            ),
          required = emptyList(),
        )
      )
      put(
        decl(
          name = "control_tuner",
          description = "打开音乐助手琴弦调音器，切换乐器、拨响指定弦基准音，或调整 A4 基准音高",
          props =
            mapOf(
              "instrument" to propEnum("乐器模式", listOf("GUITAR", "UKULELE", "CHROMATIC")),
              "string_number" to propInt("可选：弦号（吉他 1-6，尤克里里 1-4，1=最细高音弦）"),
              "pluck_tone" to propBool("可选：是否立即播放基准音（默认 true）"),
              "a4_hz" to propInt("可选：A4 基准频率（432 到 446 Hz）"),
            ),
          required = emptyList(),
        )
      )
      put(
        decl(
          name = "start_timer",
          description = "启动、暂停或重置专注倒计时、锻炼间歇计时（可匹配已保存计划名）或健康律动训练",
          props =
            mapOf(
              "mode" to propEnum("计时器类型", listOf("FOCUS", "WORKOUT", "HEALTH_RHYTHM")),
              "action" to propEnum("动作（默认 START）", listOf("START", "PAUSE", "RESET")),
              "plan_name" to propString("可选：WORKOUT 模式下匹配已保存的自定义训练计划名称"),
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
          name = "spin_bottle",
          description = "打开社交场合「转瓶」并立即旋转酒瓶抽取目标",
          props = emptyMap(),
          required = emptyList(),
        )
      )
      put(
        decl(
          name = "control_number_bomb",
          description = "打开社交场合「数字炸弹」，开始/重置新游戏或提交玩家猜的数字",
          props =
            mapOf(
              "action" to propEnum("操作类型", listOf("RESET", "GUESS")),
              "max_number" to propInt("可选：RESET 时设置最大范围数字（20 到 999，默认 100）"),
              "guess" to propInt("可选：GUESS 时提交的猜测数字"),
            ),
          required = listOf("action"),
        )
      )
      put(
        decl(
          name = "navigate_to_waypoint",
          description = "根据名称或分类查找已保存的位置航点，直接钉入户外罗盘作为目标并开始导航",
          props =
            mapOf(
              "query" to propString("航点名称或分类关键词，如 停车位 / 营地"),
            ),
          required = listOf("query"),
        )
      )
      put(
        decl(
          name = "get_productivity_summary",
          description = "读取锻炼助手中的自定义训练计划列表、最近训练历史与当前计时器状态",
          props = emptyMap(),
          required = emptyList(),
        )
      )
      put(
        decl(
          name = "get_magnet_detector_summary",
          description = "读取磁场探测器的实时总磁场、变化量、峰值、基准线与告警阈值",
          props = emptyMap(),
          required = emptyList(),
        )
      )
      put(
        decl(
          name = "control_magnet_detector",
          description = "打开并控制磁场探测器（设置告警阈值、校准基准线、清零峰值、开关声音/震动提示）",
          props =
            mapOf(
              "threshold_ut" to propNumber("可选：告警阈值（10 到 120 µT）"),
              "calibrate_baseline" to propBool("可选：是否重新校准环境磁场基准线"),
              "reset_peak" to propBool("可选：是否清零峰值记录"),
              "audio_feedback" to propBool("可选：是否开启盖革声音提示"),
              "haptic_feedback" to propBool("可选：是否开启震动提示"),
            ),
          required = emptyList(),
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
      put(
        decl(
          name = "draft_car_maintenance_log",
          description = "生成一笔爱车保养/维修/花销记录草稿卡片，供用户人工核对确认后正式写入车库账本",
          props =
            mapOf(
              "vehicle_name" to propString("可选：车辆名称或车牌号，未指定时默认当前选中车辆"),
              "category" to
                propEnum(
                  "维保分类",
                  listOf(
                    "OIL_FILTER",
                    "TIRES_BRAKES",
                    "FILTERS",
                    "FLUIDS",
                    "BATTERY_WIPER",
                    "REPAIR",
                    "INSPECTION_INSURANCE",
                  ),
                ),
              "title" to propString("维保项目名称，如 全合成机油+机滤更换"),
              "cost_yuan" to propNumber("花费金额（人民币元），未提及填 0"),
              "odometer_km" to propInt("可选：保养时里程数（公里），未提及则默认车辆当前里程"),
              "date" to propString("可选：服务日期 YYYY-MM-DD，未提及默认今天"),
              "location_shop" to propString("可选：门店/4S店/维修厂名称"),
              "notes" to propString("可选：补充备注（如机油型号、配件品牌等）"),
              "next_due_interval_km" to propInt("可选：建议下次保养间隔里程（公里）"),
              "next_due_months" to propInt("可选：建议下次保养间隔月数"),
            ),
          required = listOf("category", "title"),
        )
      )
      put(
        decl(
          name = "draft_car_odometer_update",
          description = "生成更新车辆当前总里程的草稿卡片，供用户确认后写入",
          props =
            mapOf(
              "vehicle_name" to propString("可选：车辆名称或车牌号"),
              "odometer_km" to propInt("新的总里程（公里）"),
            ),
          required = listOf("odometer_km"),
        )
      )
      put(
        decl(
          name = "draft_car_vehicle",
          description = "生成新增车辆档案的草稿卡片，供用户确认后保存到车库",
          props =
            mapOf(
              "name" to propString("车辆昵称或车型，如 Model 3 / 雅阁"),
              "plate_number" to propString("可选：车牌号"),
              "model_year" to propString("可选：年款，如 2023款"),
              "odometer_km" to propInt("当前总里程（公里），未提及填 0"),
              "specs_note" to propString("可选：规格备注（如机油标号、轮胎尺寸、胎压）"),
            ),
          required = listOf("name"),
        )
      )
      put(
        decl(
          name = "draft_location_waypoint",
          description = "生成保存当前位置航点的草稿卡片，供用户核对后存入户外航点簿",
          props =
            mapOf(
              "name" to propString("航点名称，如 B2 电梯口停车位"),
              "category" to propString("航点分类，如 停车点 / 露营地 / 打卡点 / 集合点 / 观景台"),
              "note" to propString("可选：位置补充备注"),
            ),
          required = listOf("name"),
        )
      )
      put(
        decl(
          name = "draft_workout_plan",
          description = "生成保存自定义训练计划的草稿卡片，供用户确认后加入锻炼助手",
          props =
            mapOf(
              "name" to propString("训练计划名称"),
              "work_seconds" to propInt("单组训练秒数（10 到 300）"),
              "rest_seconds" to propInt("单组休息秒数（5 到 180）"),
              "rounds" to propInt("总组数（1 到 30）"),
            ),
          required = listOf("name", "work_seconds", "rest_seconds", "rounds"),
        )
      )
      put(
        decl(
          name = "draft_life_progress_config",
          description = "生成修改出生日期、预期寿命或首页置顶设置的草稿卡片，供用户确认后更新人生进度条与桌面小组件",
          props =
            mapOf(
              "birth_year" to propInt("出生年份（1900 到 2100）"),
              "birth_month" to propInt("出生月份（1 到 12）"),
              "birth_day" to propInt("出生日期（1 到 31）"),
              "expected_lifespan_years" to propInt("预期寿命岁数（30 到 120）"),
              "pin_on_home" to propBool("可选：是否在主页置顶显示人生进度卡片"),
            ),
          required = emptyList(),
        )
      )
      put(
        decl(
          name = "draft_device_settings",
          description = "生成更新机身设置的草稿卡片（配色方案、按键音效、震动反馈、调音基准 A4 频率），供用户确认后生效",
          props =
            mapOf(
              "shell_finish" to propEnum("可选：机身配色", listOf("WHITE", "SILVER", "SAND", "GRAPHITE")),
              "wheel_click_sound" to propBool("可选：是否开启按键与提示音效"),
              "haptics_enabled" to propBool("可选：是否开启触觉震动反馈"),
              "a4_reference_hz" to propInt("可选：调音基准音高 A4（432 到 446 Hz）"),
            ),
          required = emptyList(),
        )
      )
      put(
        decl(
          name = "draft_home_motto",
          description = "生成更新主页顶部欢迎语的草稿卡片，供用户确认后保存",
          props =
            mapOf(
              "motto" to propString("新的欢迎语文字（简洁自然，建议不超过30字）"),
            ),
          required = listOf("motto"),
        )
      )
      put(
        decl(
          name = "get_medication_summary",
          description = "读取「健康助手·用药守护」的档案列表、今日服药打卡进度、用药计划、7天依从率及低库存预警",
          props = emptyMap(),
          required = emptyList(),
        )
      )
      put(
        decl(
          name = "get_love_care_summary",
          description = "读取「健康助手·爱心关爱」的所有周期提醒事项（如牙齿矫正调节）、到期状态及最近打卡记录",
          props = emptyMap(),
          required = emptyList(),
        )
      )
      put(
        decl(
          name = "draft_medication_profile",
          description = "生成新建用药健康档案草稿卡片，供用户确认后保存到用药守护",
          props =
            mapOf(
              "name" to propString("姓名或称呼，如 本人 / 妈妈 / 爸爸"),
              "relation" to propString("关系，如 本人 / 母亲 / 父亲 / 配偶 / 孩子"),
              "conditions" to propString("可选：慢病或健康标签，逗号分隔，如 高血压,糖尿病"),
              "allergy_note" to propString("可选：过敏史备注"),
              "doctor_note" to propString("可选：医嘱备忘"),
            ),
          required = listOf("name"),
        )
      )
      put(
        decl(
          name = "draft_medication_plan",
          description = "生成添加用药提醒计划的草稿卡片，供用户核对确认后写入并开启定时通知提醒",
          props =
            mapOf(
              "profile_name" to propString("可选：档案名称，未指定时使用当前选中档案"),
              "name" to propString("药品名称，如 苯磺酸氨氯地平片"),
              "dosage_text" to propString("单次剂量，如 1 片 / 5 mg"),
              "condition_tag" to propString("所属分类，如 高血压 / 糖尿病 / 日常保健"),
              "meal_timing" to propEnum("服药时机", listOf("BEFORE_MEAL", "AFTER_MEAL", "WITH_MEAL", "ANYTIME")),
              "times_csv" to propString("每日提醒时间（24小时制HH:mm，多时间逗号分隔），如 08:00,20:00"),
              "days_of_week_csv" to propString("可选：每周星期几提醒（1=周一..7=周日，默认 1,2,3,4,5,6,7 每天）"),
              "remaining_stock" to propInt("可选：当前剩余药量（片/粒数）"),
              "notes" to propString("可选：补充备注"),
            ),
          required = listOf("name"),
        )
      )
      put(
        decl(
          name = "draft_medication_intake",
          description = "生成记录一笔服药打卡（已服用/跳过）的草稿卡片，供用户核对确认后写入",
          props =
            mapOf(
              "plan_name" to propString("药品名称关键词，如 氨氯地平"),
              "profile_name" to propString("可选：档案名称"),
              "scheduled_time" to propString("可选：对应计划时间 HH:mm，未指定自动匹配最近未服时段"),
              "status" to propEnum("打卡状态", listOf("TAKEN", "SKIPPED")),
              "date" to propString("可选：日期 YYYY-MM-DD，默认今天"),
            ),
          required = listOf("plan_name"),
        )
      )
      put(
        decl(
          name = "draft_medication_restock",
          description = "生成补充余药库存的草稿卡片（如新买一盒药补充30片），供用户确认后更新库存",
          props =
            mapOf(
              "plan_name" to propString("药品名称关键词，如 氨氯地平"),
              "profile_name" to propString("可选：档案名称"),
              "add_count" to propInt("补充数量（1 到 500，如 30）"),
            ),
          required = listOf("plan_name", "add_count"),
        )
      )
      put(
        decl(
          name = "draft_care_item",
          description = "生成新建「爱心关爱」周期提醒事项草稿卡片（如孩子牙齿矫正每3天调节一次），供用户确认后开启定时提醒",
          props =
            mapOf(
              "title" to propString("关爱事项名称，如 牙齿矫正调节"),
              "person_name" to propString("关爱对象，如 孩子 / 家人 / 宝宝"),
              "category" to
                propEnum(
                  "事项分类",
                  listOf("ORTHODONTIC", "SKIN_WOUND", "EYE_CARE", "REHAB", "GROWTH", "OTHER"),
                ),
              "interval_days" to propInt("每隔几天提醒一次（1 到 365），如 3"),
              "reminder_time" to propString("提醒时间 HH:mm（24小时制），如 20:00"),
              "notes" to propString("可选：操作备忘或说明"),
              "start_today" to propBool("可选：如果今天提醒时间未过，是否从今天开始提醒（默认 true）"),
            ),
          required = listOf("title", "interval_days"),
        )
      )
      put(
        decl(
          name = "draft_care_check_in",
          description = "生成记录一笔「爱心关爱」完成打卡的草稿卡片，供用户确认后写入并自动顺延下次提醒日期",
          props =
            mapOf(
              "item_title" to propString("关爱事项名称关键词，如 牙齿矫正"),
              "note" to propString("可选：本次打卡备注"),
            ),
          required = listOf("item_title"),
        )
      )
      put(
        decl(
          name = "get_pantry_summary",
          description = "查询「家庭食库」冰箱与常温物资库存、临期/过期预警清单与营养分布",
          props =
            mapOf(
              "zone" to propEnum("可选筛选存放区域", listOf("ALL", "FRIDGE", "FREEZER", "PANTRY", "CONDIMENT")),
              "only_expiring" to propBool("是否仅返回临期或过期食材，默认 false"),
            ),
          required = emptyList(),
        )
      )
      put(
        decl(
          name = "lookup_food_info",
          description = "查询内置经典食材库的冷藏/冷冻/常温保鲜期、每100g营养成分和保存小窍门",
          props =
            mapOf(
              "query" to propString("食材名称关键词，如 牛奶、鸡胸肉、菠菜"),
            ),
          required = listOf("query"),
        )
      )
      put(
        decl(
          name = "get_family_recipes_summary",
          description = "查询「家庭菜谱本」已收藏和保存的所有菜谱，并自动匹配当前冰箱已有食材",
          props =
            mapOf(
              "query" to propString("可选搜索菜名或食材关键词"),
            ),
          required = emptyList(),
        )
      )
      put(
        decl(
          name = "get_lan_transfer_summary",
          description = "查询「口袋快传」零流量局域网快传通道是否开启、局域网地址、待发文件数、附近设备及最近传输记录",
          props = emptyMap(),
          required = emptyList(),
        )
      )
      put(
        decl(
          name = "check_app_update",
          description = "检查 Marmot Kit 当前版本以及 GitHub Releases 上是否有最新发布版本可更新（只读检查，不自动下载）",
          props = emptyMap(),
          required = emptyList(),
        )
      )
      put(
        decl(
          name = "draft_pantry_items_batch",
          description = "将用户口述或输入的一种或多种食材批量整理为一张草稿卡片，自动补全保鲜期和营养成分，供用户核对确认放入家庭食库",
          props =
            mapOf(
              "items" to
                JSONObject()
                  .put("type", "ARRAY")
                  .put("description", "食材清单数组")
                  .put(
                    "items",
                    JSONObject()
                      .put("type", "OBJECT")
                      .put(
                        "properties",
                        JSONObject()
                          .put("name", propString("食材名称，如 鲜牛奶、鸡蛋、牛肉"))
                          .put("quantity", propNumber("数量，如 2、500"))
                          .put("unit", propString("单位，如 盒、个、g、把、袋"))
                          .put("zone", propEnum("存放区（可选，不填按经典库默认）", listOf("FRIDGE", "FREEZER", "PANTRY", "CONDIMENT")))
                          .put("category", propEnum("分类（可选）", listOf("VEGETABLE", "MEAT", "SEAFOOD", "EGG_DAIRY", "FRUIT", "TOFU", "STAPLE", "CONDIMENT", "SNACK", "OTHER")))
                          .put("shelf_life_days", propInt("保鲜天数（可选，不填自动查内置经典库）"))
                          .put("notes", propString("可选备注")),
                      )
                      .put("required", JSONArray(listOf("name"))),
                  ),
            ),
          required = listOf("items"),
        )
      )
      put(
        decl(
          name = "draft_pantry_consume",
          description = "生成食材消耗或移除草稿卡片，供用户确认后扣减数量或从冰箱移除",
          props =
            mapOf(
              "items" to
                JSONObject()
                  .put("type", "ARRAY")
                  .put("description", "要消耗的食材数组")
                  .put(
                    "items",
                    JSONObject()
                      .put("type", "OBJECT")
                      .put(
                        "properties",
                        JSONObject()
                          .put("name", propString("冰箱里已有的食材名称关键词"))
                          .put("consume_quantity", propNumber("消耗数量，不填且 remove_all=true 表示全部吃完"))
                          .put("remove_all", propBool("是否全部吃完/扔掉移除")),
                      )
                      .put("required", JSONArray(listOf("name"))),
                  ),
            ),
          required = listOf("items"),
        )
      )
      put(
        decl(
          name = "draft_family_recipe",
          description = "将用户口述的一道合胃口的家常菜整理为「家庭菜谱本」草稿卡片，供用户确认后保存",
          props =
            mapOf(
              "title" to propString("菜名，如 番茄肥牛锅"),
              "category" to propEnum("菜谱分类", listOf("HOME_COOK", "SOUP_STEW", "QUICK_FIT", "RICE_KILLER", "NOODLE_BAKE", "KIDS", "COLD_DISH")),
              "ingredients" to propString("食材清单，每行一项，如 番茄 2个\\n肥牛 300g"),
              "steps" to propString("做法步骤，每行一步"),
              "cook_minutes" to propInt("预计耗时（分钟）"),
              "servings" to propInt("几人份，默认 2"),
              "rating" to propInt("合胃口评分 1-5，默认 5"),
              "tips_note" to propString("口味心得或下次改进"),
              "is_favorite" to propBool("是否标星收藏"),
            ),
          required = listOf("title", "ingredients", "steps"),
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
    if (copy.has("items")) {
      copy.optJSONObject("items")?.let { itemSchema ->
        copy.put("items", convertSchemaToLowercaseTypes(itemSchema))
      }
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
  private fun propNumber(desc: String) = JSONObject().put("type", "NUMBER").put("description", desc)
  private fun propEnum(desc: String, values: List<String>) =
    JSONObject().put("type", "STRING").put("description", desc).put("enum", JSONArray(values))
}
