package com.example.viewmodel

import com.example.ai.AiDraftFormatters
import com.example.ai.AiDraftPayload
import com.example.ai.AiPendingAction
import com.example.ai.AiToolActionBadge
import com.example.ai.ToolExecutionResult
import com.example.data.CarCareAdvisor
import com.example.data.CarServiceCategory
import com.example.data.VehicleEntity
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
        "draft_car_maintenance_log" -> handleDraftCarMaintenanceLog(vm, args)
        "draft_car_odometer_update" -> handleDraftCarOdometerUpdate(vm, args)
        "draft_car_vehicle" -> handleDraftCarVehicle(args)
        "draft_location_waypoint" -> handleDraftLocationWaypoint(vm, args)
        "draft_workout_plan" -> handleDraftWorkoutPlan(args)
        "draft_life_progress_config" -> handleDraftLifeProgressConfig(vm, args)
        "draft_home_motto" -> handleDraftHomeMotto(vm, args)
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
      PodScreen.MEDICATION_CARE ->
        when (subTab) {
          "LOVE_CARE" -> vm.setHealthBranch(HealthBranch.LOVE_CARE)
          "TODAY", "REPORT", "PROFILE" -> {
            vm.setHealthBranch(HealthBranch.MEDICATION)
            vm.setMedicationTab(MedicationTab.valueOf(subTab))
          }
        }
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

  private fun resolveVehicle(vm: PocketPodViewModel, query: String): VehicleEntity? {
    val carState = vm.uiState.value.carCare
    val vehicles = carState.vehicles
    if (vehicles.isEmpty()) return null
    val q = query.trim().lowercase()
    if (q.isNotEmpty()) {
      vehicles.firstOrNull {
        it.name.lowercase().contains(q) || it.plateNumber.lowercase().contains(q)
      }?.let { return it }
    }
    val selectedId = carState.selectedVehicleId
    return vehicles.firstOrNull { it.id == selectedId } ?: vehicles.first()
  }

  private fun handleDraftCarMaintenanceLog(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val vehicleQuery = args.optString("vehicle_name", "")
    val vehicle = resolveVehicle(vm, vehicleQuery)
      ?: return ToolExecutionResult(
        jsonPayload =
          JSONObject()
            .put("status", "missing_vehicle")
            .put("message", "当前车库里还没有车辆档案，请先调用 draft_car_vehicle 帮用户创建车辆后再记录保养。"),
        badge = AiToolActionBadge("draft_car_maintenance_log", "请先创建车辆档案", PodScreen.CAR_CARE),
      )

    val catName = args.optString("category", CarServiceCategory.OIL_FILTER.name).uppercase()
    val category = CarServiceCategory.fromName(catName)
    val itemTitle = args.optString("title", "").trim().ifBlank { category.quickItems.firstOrNull() ?: category.label }
    val costYuan = args.optDouble("cost_yuan", 0.0).takeIf { !it.isNaN() && it >= 0.0 } ?: 0.0
    val odometerKm =
      if (args.has("odometer_km") && !args.isNull("odometer_km")) {
        args.optInt("odometer_km", vehicle.currentOdometerKm).coerceAtLeast(0)
      } else {
        vehicle.currentOdometerKm
      }
    val (dateMillis, dateText) = AiDraftFormatters.parseDateOrDefault(args.optString("date", ""))
    val shop = args.optString("location_shop", "").trim()
    val notes = args.optString("notes", "").trim()
    val nextKm =
      if (args.has("next_due_interval_km") && !args.isNull("next_due_interval_km")) {
        args.optInt("next_due_interval_km", 0).takeIf { it > 0 }
      } else {
        category.defaultKmInterval
      }
    val nextMonths =
      if (args.has("next_due_months") && !args.isNull("next_due_months")) {
        args.optInt("next_due_months", 0).takeIf { it > 0 }
      } else {
        category.defaultMonthsInterval
      }

    val draft =
      AiDraftPayload.CarMaintenanceLog(
        vehicleId = vehicle.id,
        vehicleName = vehicle.name,
        categoryName = category.name,
        itemTitle = itemTitle,
        costYuan = costYuan,
        odometerKm = odometerKm,
        dateMillis = dateMillis,
        dateText = dateText,
        locationShop = shop,
        notes = notes,
        nextDueIntervalKm = nextKm,
        nextDueMonths = nextMonths,
      )
    val action = AiPendingAction(payload = draft)

    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "awaiting_user_confirmation")
          .put("note", "已生成待审核草稿卡片，尚未写入数据库。请提示用户核对内容后点击「确认写入」。")
          .put("vehicle", vehicle.name)
          .put("category", category.label)
          .put("title", itemTitle)
          .put("cost_yuan", costYuan)
          .put("odometer_km", odometerKm)
          .put("date", dateText),
      badge = AiToolActionBadge("draft_car_maintenance_log", "待确认 · $itemTitle", PodScreen.CAR_CARE),
      pendingAction = action,
    )
  }

  private fun handleDraftCarOdometerUpdate(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val vehicle = resolveVehicle(vm, args.optString("vehicle_name", ""))
      ?: return ToolExecutionResult(
        jsonPayload =
          JSONObject()
            .put("status", "missing_vehicle")
            .put("message", "当前车库里还没有车辆档案，请先调用 draft_car_vehicle 创建车辆。"),
        badge = AiToolActionBadge("draft_car_odometer_update", "请先创建车辆档案", PodScreen.CAR_CARE),
      )
    val newKm = args.optInt("odometer_km", vehicle.currentOdometerKm).coerceAtLeast(0)
    val draft =
      AiDraftPayload.CarOdometerUpdate(
        vehicleId = vehicle.id,
        vehicleName = vehicle.name,
        previousKm = vehicle.currentOdometerKm,
        newOdometerKm = newKm,
      )
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "awaiting_user_confirmation")
          .put("note", "已生成里程更新草稿卡片，尚未写入。请提示用户确认。")
          .put("vehicle", vehicle.name)
          .put("previous_km", vehicle.currentOdometerKm)
          .put("new_km", newKm),
      badge = AiToolActionBadge("draft_car_odometer_update", "待确认 · 里程 ${newKm}km", PodScreen.CAR_CARE),
      pendingAction = AiPendingAction(payload = draft),
    )
  }

  private fun handleDraftCarVehicle(args: JSONObject): ToolExecutionResult {
    val name = args.optString("name", "").trim().ifBlank { "我的爱车" }
    val draft =
      AiDraftPayload.CarVehicle(
        name = name,
        plateNumber = args.optString("plate_number", "").trim().uppercase(),
        modelYear = args.optString("model_year", "").trim(),
        odometerKm = args.optInt("odometer_km", 0).coerceAtLeast(0),
        specsNote = args.optString("specs_note", "").trim(),
      )
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "awaiting_user_confirmation")
          .put("note", "已生成新增车辆档案草稿，尚未写入。请提示用户确认。")
          .put("name", draft.name)
          .put("plate_number", draft.plateNumber)
          .put("odometer_km", draft.odometerKm),
      badge = AiToolActionBadge("draft_car_vehicle", "待确认 · 新增 ${draft.name}", PodScreen.CAR_CARE),
      pendingAction = AiPendingAction(payload = draft),
    )
  }

  private fun handleDraftLocationWaypoint(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val telemetry = vm.outdoorState.value
    val name = args.optString("name", "").trim().ifBlank { "未命名航点" }
    val category = args.optString("category", "打卡点").trim().ifBlank { "打卡点" }
    val note = args.optString("note", "").trim()
    val lat = telemetry.latitude ?: 0.0
    val lon = telemetry.longitude ?: 0.0
    val alt = telemetry.gpsAltitudeMeters ?: telemetry.baroAltitudeMeters ?: 0.0
    val draft =
      AiDraftPayload.LocationWaypoint(
        name = name,
        category = category,
        note = note,
        latitude = lat,
        longitude = lon,
        altitude = alt,
        hasGpsFix = telemetry.hasLocationFix,
      )
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "awaiting_user_confirmation")
          .put("note", "已生成航点保存草稿，尚未写入。请提示用户核对名称与定位状态后确认。")
          .put("name", name)
          .put("category", category)
          .put("has_gps_fix", telemetry.hasLocationFix),
      badge = AiToolActionBadge("draft_location_waypoint", "待确认 · 航点 $name", PodScreen.OUTDOOR_LAB),
      pendingAction = AiPendingAction(payload = draft),
    )
  }

  private fun handleDraftWorkoutPlan(args: JSONObject): ToolExecutionResult {
    val work = args.optInt("work_seconds", 45).coerceIn(10, 300)
    val rest = args.optInt("rest_seconds", 15).coerceIn(5, 180)
    val rounds = args.optInt("rounds", 6).coerceIn(1, 30)
    val name = args.optString("name", "").trim().ifBlank { "训练 ${work}s/${rest}s × ${rounds}组" }
    val draft =
      AiDraftPayload.WorkoutPlan(
        name = name,
        workSeconds = work,
        restSeconds = rest,
        totalRounds = rounds,
      )
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "awaiting_user_confirmation")
          .put("note", "已生成训练计划草稿，尚未写入。请提示用户确认。")
          .put("name", name)
          .put("work_seconds", work)
          .put("rest_seconds", rest)
          .put("rounds", rounds),
      badge = AiToolActionBadge("draft_workout_plan", "待确认 · 计划 $name", PodScreen.PRODUCTIVITY),
      pendingAction = AiPendingAction(payload = draft),
    )
  }

  private fun handleDraftLifeProgressConfig(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val cur = vm.settings.value.lifeConfig
    val birthYear = args.optInt("birth_year", cur.birthYear).coerceIn(1900, 2100)
    val birthMonth = args.optInt("birth_month", cur.birthMonth).coerceIn(1, 12)
    val birthDay = args.optInt("birth_day", cur.birthDay).coerceIn(1, 31)
    val lifespan = args.optInt("expected_lifespan_years", cur.expectedLifespanYears).coerceIn(30, 120)
    val draft =
      AiDraftPayload.LifeProgressConfigDraft(
        birthYear = birthYear,
        birthMonth = birthMonth,
        birthDay = birthDay,
        expectedLifespanYears = lifespan,
      )
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "awaiting_user_confirmation")
          .put("note", "已生成人生进度设置草稿，尚未写入。请提示用户确认。")
          .put("birth_date", "$birthYear-$birthMonth-$birthDay")
          .put("expected_lifespan_years", lifespan),
      badge = AiToolActionBadge("draft_life_progress_config", "待确认 · 人生设置", PodScreen.LIFE_PROGRESS),
      pendingAction = AiPendingAction(payload = draft),
    )
  }

  private fun handleDraftHomeMotto(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val newMotto = args.optString("motto", "").trim().take(60)
    if (newMotto.isEmpty()) {
      return ToolExecutionResult(
        jsonPayload = JSONObject().put("error", "欢迎语内容不能为空"),
        badge = AiToolActionBadge("draft_home_motto", "内容为空"),
      )
    }
    val curMotto = vm.settings.value.homeMotto
    val draft = AiDraftPayload.HomeMottoDraft(previousMotto = curMotto, newMotto = newMotto)
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "awaiting_user_confirmation")
          .put("note", "已生成主页欢迎语草稿，尚未写入。请提示用户确认。")
          .put("new_motto", newMotto),
      badge = AiToolActionBadge("draft_home_motto", "待确认 · 欢迎语", PodScreen.MAIN_MENU),
      pendingAction = AiPendingAction(payload = draft),
    )
  }
}
