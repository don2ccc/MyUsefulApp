package com.example.viewmodel

import com.example.ai.AiToolActionBadge
import com.example.ai.ToolExecutionResult
import com.example.data.CarCareAdvisor
import com.example.life.LifeProgressMath
import com.example.social.LedDisplayStyle
import com.example.social.LedMarqueeColorPreset
import com.example.social.LedMarqueeConfig
import com.example.social.LedSizeTier
import com.example.social.LedSpeedTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object PocketPodAiHandler {

  suspend fun executeTool(
    vm: PocketPodViewModel,
    toolName: String,
    args: JSONObject,
  ): ToolExecutionResult =
    withContext(Dispatchers.Main.immediate) {
      when (toolName) {
        "open_tool" -> handleOpenTool(vm, args)
        "show_led_marquee" -> handleShowLedMarquee(vm, args)
        "roll_dice" -> handleRollDice(vm, args)
        "control_metronome" -> handleControlMetronome(vm, args)
        "start_timer" -> handleStartTimer(vm, args)
        "get_life_progress_summary" -> handleLifeProgressSummary(vm)
        "get_car_care_summary" -> handleCarCareSummary(vm)
        "get_saved_waypoints_summary" -> handleWaypointsSummary(vm)
        else ->
          ToolExecutionResult(
            jsonPayload = JSONObject().put("error", "未知工具名称：$toolName"),
            badge = AiToolActionBadge(toolName, "未知工具：$toolName"),
          )
      }
    }

  private fun handleOpenTool(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val screenName = args.optString("screen", "").uppercase()
    val subTab = args.optString("sub_tab", "").uppercase()
    val screen = runCatching { PodScreen.valueOf(screenName) }.getOrNull()
      ?: return ToolExecutionResult(
        jsonPayload = JSONObject().put("error", "未识别的功能模块：$screenName"),
        badge = AiToolActionBadge("open_tool", "未识别模块"),
      )

    vm.openScreen(screen)
    when (screen) {
      PodScreen.SOCIAL_PARTY ->
        runCatching { SocialPartyTab.valueOf(subTab) }.getOrNull()?.let(vm::setSocialTab)
      PodScreen.MUSIC_STUDIO ->
        runCatching { MusicSubMode.valueOf(subTab) }.getOrNull()?.let(vm::setMusicSubMode)
      PodScreen.OUTDOOR_LAB ->
        runCatching { OutdoorPage.valueOf(subTab) }.getOrNull()?.let(vm::setOutdoorPage)
      PodScreen.CAR_CARE ->
        runCatching { CarCareTab.valueOf(subTab) }.getOrNull()?.let(vm::setCarCareTab)
      PodScreen.PRODUCTIVITY ->
        when (subTab) {
          "HEALTH" -> vm.setProductivityTab(ProductivityTab.HEALTH)
          "WORKOUT", "FOCUS", "HISTORY" -> {
            vm.setProductivityTab(ProductivityTab.TIMER)
            vm.setProductivitySubMode(ProductivitySubMode.valueOf(subTab))
          }
        }
      else -> {}
    }

    return ToolExecutionResult(
      jsonPayload = JSONObject().put("opened", screen.name).put("title", screen.title),
      badge = AiToolActionBadge("open_tool", "已打开 · ${screen.title}", screen),
    )
  }

  private fun handleShowLedMarquee(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val text = args.optString("text", "").trim().take(80).ifBlank { LedMarqueeConfig.DEFAULT_TEXT }
    val cur = vm.settings.value.ledConfig
    val color =
      runCatching { LedMarqueeColorPreset.valueOf(args.optString("color", cur.colorPreset.name).uppercase()) }
        .getOrDefault(cur.colorPreset)
    val style =
      runCatching { LedDisplayStyle.valueOf(args.optString("style", cur.style.name).uppercase()) }
        .getOrDefault(cur.style)
    val speed =
      runCatching { LedSpeedTier.valueOf(args.optString("speed", cur.speed.name).uppercase()) }
        .getOrDefault(cur.speed)
    val landscape = args.optBoolean("landscape", true)
    val launchFullscreen = args.optBoolean("launch_fullscreen", true)

    val nextConfig =
      cur.copy(
        text = text,
        colorPreset = color,
        style = style,
        speed = speed,
        size = LedSizeTier.MAX,
        isLandscapeHold = landscape,
      )
    vm.saveLedMarqueeConfig(nextConfig)
    vm.openScreen(PodScreen.SOCIAL_PARTY)
    vm.setSocialTab(SocialPartyTab.LED)
    if (launchFullscreen) {
      vm.setLedFullscreen(true)
    }

    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "ok")
          .put("text", text)
          .put("color", color.label)
          .put("fullscreen", launchFullscreen),
      badge = AiToolActionBadge("show_led_marquee", "点亮弹幕 · $text", PodScreen.SOCIAL_PARTY),
      autoMinimizeOverlay = launchFullscreen,
    )
  }

  private fun handleRollDice(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val count = args.optInt("count", 2).coerceIn(1, 2)
    val stealth = args.optBoolean("stealth_covered", false)
    vm.openScreen(PodScreen.SOCIAL_PARTY)
    vm.setSocialTab(SocialPartyTab.DICE)
    val rolled = vm.performImmediateAiDiceRoll(count = count, stealthCovered = stealth)

    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("count", count)
          .put("stealth_covered", stealth)
          .put("dice_values", JSONArray(rolled))
          .put("total", rolled.sum()),
      badge =
        AiToolActionBadge(
          "roll_dice",
          if (stealth) "已摇 $count 颗（盖盅隐藏）" else "骰子结果：${rolled.joinToString(" + ")}",
          PodScreen.SOCIAL_PARTY,
        ),
    )
  }

  private fun handleControlMetronome(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val bpm = args.optInt("bpm", 120).coerceIn(40, 220)
    val sigStr = args.optString("time_signature", "4/4")
    val sig =
      TimeSignature.entries.firstOrNull { it.label == sigStr } ?: vm.uiState.value.metronome.timeSignature
    val autoStart = args.optBoolean("auto_start", true)

    vm.openScreen(PodScreen.MUSIC_STUDIO)
    vm.setMusicSubMode(MusicSubMode.METRONOME)
    vm.setMetronomeBpm(bpm)
    vm.setTimeSignature(sig)
    if (autoStart && !vm.uiState.value.metronome.isPlaying) {
      vm.toggleMetronome()
    }

    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("bpm", bpm)
          .put("time_signature", sig.label)
          .put("is_playing", vm.uiState.value.metronome.isPlaying),
      badge = AiToolActionBadge("control_metronome", "节拍器 ${bpm} BPM (${sig.label})", PodScreen.MUSIC_STUDIO),
    )
  }

  private fun handleStartTimer(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val mode = args.optString("mode", "FOCUS").uppercase()
    vm.openScreen(PodScreen.PRODUCTIVITY)
    return when (mode) {
      "HEALTH_RHYTHM" -> {
        vm.setProductivityTab(ProductivityTab.HEALTH)
        if (!vm.uiState.value.health.isRunning) {
          vm.toggleHealthTimer()
        }
        ToolExecutionResult(
          jsonPayload = JSONObject().put("started", "HEALTH_RHYTHM").put("duration_sec", 120),
          badge = AiToolActionBadge("start_timer", "已开启 2 分钟健康律动", PodScreen.PRODUCTIVITY),
        )
      }
      "WORKOUT" -> {
        val w = args.optInt("work_seconds", 45).coerceIn(10, 300)
        val r = args.optInt("rest_seconds", 15).coerceIn(5, 180)
        val rounds = args.optInt("rounds", 6).coerceIn(1, 30)
        vm.setProductivityTab(ProductivityTab.TIMER)
        vm.setProductivitySubMode(ProductivitySubMode.WORKOUT)
        vm.applyWorkoutPreset(w, r, rounds)
        vm.toggleWorkoutTimer()
        ToolExecutionResult(
          jsonPayload = JSONObject().put("started", "WORKOUT").put("work_sec", w).put("rest_sec", r).put("rounds", rounds),
          badge = AiToolActionBadge("start_timer", "已开启 HIIT ${w}s/${r}s × $rounds", PodScreen.PRODUCTIVITY),
        )
      }
      else -> {
        val mins = args.optInt("focus_minutes", 25).coerceIn(1, 90)
        vm.setProductivityTab(ProductivityTab.TIMER)
        vm.setProductivitySubMode(ProductivitySubMode.FOCUS)
        vm.setFocusMinutes(mins)
        vm.toggleFocusTimer()
        ToolExecutionResult(
          jsonPayload = JSONObject().put("started", "FOCUS").put("minutes", mins),
          badge = AiToolActionBadge("start_timer", "已开启专注 $mins 分钟", PodScreen.PRODUCTIVITY),
        )
      }
    }
  }

  private fun handleLifeProgressSummary(vm: PocketPodViewModel): ToolExecutionResult {
    val cfg = vm.settings.value.lifeConfig
    val snap =
      LifeProgressMath.computeSnapshot(
        birthYear = cfg.birthYear,
        birthMonth = cfg.birthMonth,
        birthDay = cfg.birthDay,
        expectedLifespanYears = cfg.expectedLifespanYears,
      )
    val payload =
      JSONObject()
        .put("birth_date", "${cfg.birthYear}-${cfg.birthMonth}-${cfg.birthDay}")
        .put("expected_lifespan_years", cfg.expectedLifespanYears)
        .put("today_percent", snap.todayPercentText)
        .put("today_remaining", snap.todayRemainingText)
        .put("year_percent", snap.yearPercentText)
        .put("year_day", "${snap.yearDayIndex}/${snap.yearTotalDays}")
        .put("life_percent", snap.lifePercentText)
        .put("lived_days", snap.livedDays)
        .put("remaining_days", snap.remainingDays)

    return ToolExecutionResult(
      jsonPayload = payload,
      badge = AiToolActionBadge("get_life_progress_summary", "人生已过 ${snap.lifePercentText}", PodScreen.LIFE_PROGRESS),
    )
  }

  private fun handleCarCareSummary(vm: PocketPodViewModel): ToolExecutionResult {
    val carState = vm.uiState.value.carCare
    val vehiclesArr = JSONArray()
    carState.vehicles.forEach { vehicle ->
      val vehicleLogs = carState.logs.filter { it.vehicleId == vehicle.id }
      val dueItems = CarCareAdvisor.assessDueItems(vehicle, vehicleLogs)
      val expenseSummary = CarCareAdvisor.summarizeExpenses(vehicle, vehicleLogs)
      val alerts =
        dueItems.filter { it.severity != com.example.data.CarDueSeverity.GOOD }.map { assessment ->
          val kmPart = assessment.remainingKm?.let { "余 ${it}km" }
          val dayPart = assessment.remainingDays?.let { "余 ${it}天" }
          val detail = listOfNotNull(kmPart, dayPart).joinToString(" / ")
          "${assessment.category.label} (${assessment.severity.name}): $detail"
        }
      vehiclesArr.put(
        JSONObject()
          .put("name", vehicle.name)
          .put("plate", vehicle.plateNumber)
          .put("odometer_km", vehicle.currentOdometerKm)
          .put("total_spend_yuan", expenseSummary.totalSpendYuan)
          .put("log_count", vehicleLogs.size)
          .put("alerts", JSONArray(alerts)),
      )
    }

    val payload =
      JSONObject()
        .put("vehicle_count", carState.vehicles.size)
        .put("vehicles", vehiclesArr)
    return ToolExecutionResult(
      jsonPayload = payload,
      badge = AiToolActionBadge("get_car_care_summary", "已读取 ${carState.vehicles.size} 台车辆档案", PodScreen.CAR_CARE),
    )
  }

  private fun handleWaypointsSummary(vm: PocketPodViewModel): ToolExecutionResult {
    val waypoints = vm.uiState.value.locationWaypoints
    val outdoor = vm.outdoorState.value
    val list = JSONArray()
    waypoints.take(10).forEach { wp ->
      list.put(
        JSONObject()
          .put("name", wp.name)
          .put("category", wp.category)
          .put("lat", wp.latitude)
          .put("lon", wp.longitude)
          .put("altitude_m", wp.altitude),
      )
    }
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("saved_waypoints_count", waypoints.size)
          .put("waypoints", list)
          .put("has_gps_fix", outdoor.hasLocationFix),
      badge = AiToolActionBadge("get_saved_waypoints_summary", "已读取 ${waypoints.size} 个位置航点", PodScreen.OUTDOOR_LAB),
    )
  }
}
