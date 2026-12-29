package com.example.viewmodel

import com.example.ai.AiDraftFormatters
import com.example.ai.AiDraftPayload
import com.example.ai.AiPendingAction
import com.example.ai.AiToolActionBadge
import com.example.ai.ToolExecutionResult
import com.example.data.CarCareAdvisor
import com.example.data.CarServiceCategory
import com.example.data.CareCategory
import com.example.data.CareItemEntity
import com.example.data.DoseDisplayStatus
import com.example.data.FoodCatalog
import com.example.data.FoodCategory
import com.example.data.FreshnessStatus
import com.example.data.LoveCareMath
import com.example.data.MedicationAnalytics
import com.example.data.MedicationIntakeStatus
import com.example.data.MedicationMealTiming
import com.example.data.MedicationPlanEntity
import com.example.data.MedicationProfileEntity
import com.example.data.PantryMath
import com.example.data.RecipeCategory
import com.example.data.StorageZone
import com.example.data.VehicleEntity
import com.example.life.LifeProgressMath
import com.example.social.LedDisplayStyle
import com.example.social.LedMarqueeColorPreset
import com.example.social.LedMarqueeConfig
import com.example.social.LedSizeTier
import com.example.social.LedSpeedTier
import com.example.ui.theme.ShellFinish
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
        "spin_bottle" -> handleSpinBottle(vm)
        "control_number_bomb" -> handleControlNumberBomb(vm, args)
        "control_metronome" -> handleControlMetronome(vm, args)
        "control_tuner" -> handleControlTuner(vm, args)
        "navigate_to_waypoint" -> handleNavigateToWaypoint(vm, args)
        "start_timer" -> handleStartTimer(vm, args)
        "get_productivity_summary" -> handleProductivitySummary(vm)
        "get_magnet_detector_summary" -> handleMagnetDetectorSummary(vm)
        "control_magnet_detector" -> handleControlMagnetDetector(vm, args)
        "get_life_progress_summary" -> handleLifeProgressSummary(vm)
        "get_car_care_summary" -> handleCarCareSummary(vm)
        "get_saved_waypoints_summary" -> handleWaypointsSummary(vm)
        "get_medication_summary" -> handleMedicationSummary(vm)
        "get_love_care_summary" -> handleLoveCareSummary(vm)
        "draft_car_maintenance_log" -> handleDraftCarMaintenanceLog(vm, args)
        "draft_car_odometer_update" -> handleDraftCarOdometerUpdate(vm, args)
        "draft_car_vehicle" -> handleDraftCarVehicle(args)
        "draft_location_waypoint" -> handleDraftLocationWaypoint(vm, args)
        "draft_workout_plan" -> handleDraftWorkoutPlan(args)
        "draft_life_progress_config" -> handleDraftLifeProgressConfig(vm, args)
        "draft_home_motto" -> handleDraftHomeMotto(vm, args)
        "draft_device_settings" -> handleDraftDeviceSettings(vm, args)
        "draft_medication_profile" -> handleDraftMedicationProfile(args)
        "draft_medication_plan" -> handleDraftMedicationPlan(vm, args)
        "draft_medication_intake" -> handleDraftMedicationIntake(vm, args)
        "draft_medication_restock" -> handleDraftMedicationRestock(vm, args)
        "draft_care_item" -> handleDraftCareItem(args)
        "draft_care_check_in" -> handleDraftCareCheckIn(vm, args)
        "get_pantry_summary" -> handlePantrySummary(vm, args)
        "lookup_food_info" -> handleLookupFoodInfo(args)
        "get_family_recipes_summary" -> handleFamilyRecipesSummary(vm, args)
        "draft_pantry_items_batch" -> handleDraftPantryBatch(args)
        "draft_pantry_consume" -> handleDraftPantryConsume(vm, args)
        "draft_family_recipe" -> handleDraftFamilyRecipe(args)
        "get_lan_transfer_summary" -> handleLanTransferSummary(vm)
        "check_app_update" -> handleCheckAppUpdate(vm)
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
      PodScreen.PANTRY_CARE ->
        when (subTab) {
          "RECIPES" -> vm.setPantryBranch(PantryBranch.RECIPES)
          "INVENTORY" -> vm.setPantryBranch(PantryBranch.INVENTORY)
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
    val cur = vm.uiState.value.metronome
    val action = args.optString("action", "").uppercase()
    val shouldStop = action == "STOP" || (action.isEmpty() && args.has("auto_start") && !args.optBoolean("auto_start", true))
    val bpm = if (args.has("bpm")) args.optInt("bpm", cur.bpm).coerceIn(40, 220) else cur.bpm
    val sig =
      if (args.has("time_signature")) {
        TimeSignature.entries.firstOrNull { it.label == args.optString("time_signature") } ?: cur.timeSignature
      } else {
        cur.timeSignature
      }

    vm.openScreen(PodScreen.MUSIC_STUDIO)
    vm.setMusicSubMode(MusicSubMode.METRONOME)
    vm.setMetronomeBpm(bpm)
    vm.setTimeSignature(sig)
    if (shouldStop) {
      vm.stopMetronome()
    } else if (!vm.uiState.value.metronome.isPlaying) {
      vm.toggleMetronome()
    }

    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("bpm", bpm)
          .put("time_signature", sig.label)
          .put("is_playing", vm.uiState.value.metronome.isPlaying),
      badge =
        AiToolActionBadge(
          "control_metronome",
          if (shouldStop) "已停止节拍器" else "节拍器 ${bpm} BPM (${sig.label})",
          PodScreen.MUSIC_STUDIO,
        ),
    )
  }

  private fun handleControlTuner(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    vm.openScreen(PodScreen.MUSIC_STUDIO)
    vm.setMusicSubMode(MusicSubMode.TUNER)
    if (args.has("a4_hz")) {
      val targetHz = args.optInt("a4_hz", vm.settings.value.a4ReferenceHz).coerceIn(432, 446)
      vm.applyDeviceSettings(a4ReferenceHz = targetHz)
    }
    val instrument =
      if (args.has("instrument")) {
        runCatching { TunerInstrument.valueOf(args.optString("instrument").uppercase()) }.getOrNull()
          ?: vm.uiState.value.tuner.instrument
      } else {
        vm.uiState.value.tuner.instrument
      }
    vm.setTunerInstrument(instrument)

    val strings = vm.uiState.value.tuner.activeStrings
    var playedLabel: String? = null
    if (strings.isNotEmpty() && args.has("string_number")) {
      val num = args.optInt("string_number", 1).coerceIn(1, strings.size)
      val idx = strings.size - num
      vm.selectTunerString(idx)
      playedLabel = "${num}弦 ${strings[idx].label}"
    } else if (args.optBoolean("pluck_tone", false) && strings.isNotEmpty()) {
      val idx = vm.uiState.value.tuner.selectedStringIndex.coerceIn(0, strings.lastIndex)
      vm.pluckString(strings[idx])
      playedLabel = strings[idx].label
    }

    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("instrument", instrument.label)
          .put("a4_hz", vm.settings.value.a4ReferenceHz)
          .put("played_string", playedLabel ?: ""),
      badge =
        AiToolActionBadge(
          "control_tuner",
          if (playedLabel != null) "调音 · ${instrument.label} $playedLabel" else "调音器 · ${instrument.label}",
          PodScreen.MUSIC_STUDIO,
        ),
    )
  }

  private fun handleSpinBottle(vm: PocketPodViewModel): ToolExecutionResult {
    vm.openScreen(PodScreen.SOCIAL_PARTY)
    vm.setSocialTab(SocialPartyTab.BOTTLE)
    vm.spinBottle()
    return ToolExecutionResult(
      jsonPayload = JSONObject().put("status", "spinning").put("spin_count", vm.uiState.value.socialParty.bottleSpinCount),
      badge = AiToolActionBadge("spin_bottle", "已转动酒瓶", PodScreen.SOCIAL_PARTY),
    )
  }

  private fun handleControlNumberBomb(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val action = args.optString("action", "RESET").uppercase()
    vm.openScreen(PodScreen.SOCIAL_PARTY)
    vm.setSocialTab(SocialPartyTab.BOMB)
    return if (action == "GUESS" && args.has("guess")) {
      val guess = args.optInt("guess", 50)
      vm.submitBombGuess(guess)
      val s = vm.uiState.value.socialParty
      ToolExecutionResult(
        jsonPayload =
          JSONObject()
            .put("guess", guess)
            .put("min_bound", s.bombMinBound)
            .put("max_bound", s.bombMaxBound)
            .put("attempts", s.bombAttempts)
            .put("hit_bomb", s.bombHitNumber != null)
            .put("hint", s.bombStatusHint),
        badge =
          AiToolActionBadge(
            "control_number_bomb",
            if (s.bombHitNumber != null) "踩中炸弹 ${s.bombHitNumber}!" else "已猜 $guess · 范围 ${s.bombMinBound}~${s.bombMaxBound}",
            PodScreen.SOCIAL_PARTY,
          ),
      )
    } else {
      val maxNum = args.optInt("max_number", vm.uiState.value.socialParty.bombMaxPreset).coerceIn(20, 999)
      vm.resetNumberBomb(maxNum)
      ToolExecutionResult(
        jsonPayload = JSONObject().put("status", "reset").put("range", "1~$maxNum"),
        badge = AiToolActionBadge("control_number_bomb", "已开新局 1~$maxNum", PodScreen.SOCIAL_PARTY),
      )
    }
  }

  private fun handleNavigateToWaypoint(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val query = args.optString("query", "").trim().lowercase()
    val waypoints = vm.uiState.value.locationWaypoints
    val matched =
      waypoints.firstOrNull {
        it.name.lowercase().contains(query) ||
          it.category.lowercase().contains(query) ||
          it.note.lowercase().contains(query)
      }
        ?: return ToolExecutionResult(
          jsonPayload =
            JSONObject()
              .put("status", "not_found")
              .put("message", "未找到匹配「$query」的已保存航点（当前共有 ${waypoints.size} 个）。"),
          badge = AiToolActionBadge("navigate_to_waypoint", "未找到匹配航点", PodScreen.OUTDOOR_LAB),
        )
    vm.openScreen(PodScreen.OUTDOOR_LAB)
    vm.pinWaypointAsCompassTarget(matched)
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "navigating")
          .put("name", matched.name)
          .put("category", matched.category)
          .put("lat", matched.latitude)
          .put("lon", matched.longitude),
      badge = AiToolActionBadge("navigate_to_waypoint", "导航至 · ${matched.name}", PodScreen.OUTDOOR_LAB),
    )
  }

  private fun handleStartTimer(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val mode = args.optString("mode", "FOCUS").uppercase()
    val action = args.optString("action", "START").uppercase()
    vm.openScreen(PodScreen.PRODUCTIVITY)
    return when (mode) {
      "HEALTH_RHYTHM" -> {
        vm.setProductivityTab(ProductivityTab.HEALTH)
        when (action) {
          "PAUSE" -> vm.pauseHealthTimer()
          "RESET" -> vm.resetHealthTimer()
          else -> if (!vm.uiState.value.health.isRunning) vm.toggleHealthTimer()
        }
        val label = when (action) { "PAUSE" -> "已暂停健康律动"; "RESET" -> "已重置健康律动"; else -> "已开启 2 分钟健康律动" }
        ToolExecutionResult(
          jsonPayload = JSONObject().put("mode", "HEALTH_RHYTHM").put("action", action).put("running", vm.uiState.value.health.isRunning),
          badge = AiToolActionBadge("start_timer", label, PodScreen.PRODUCTIVITY),
        )
      }
      "WORKOUT" -> {
        vm.setProductivityTab(ProductivityTab.TIMER)
        vm.setProductivitySubMode(ProductivitySubMode.WORKOUT)
        when (action) {
          "PAUSE" -> vm.pauseWorkoutTimer()
          "RESET" -> vm.resetWorkoutTimer()
          else -> {
            val planQuery = args.optString("plan_name", "").trim().lowercase()
            val matchedPlan =
              if (planQuery.isNotEmpty()) {
                vm.uiState.value.workout.customPlans.firstOrNull { it.name.lowercase().contains(planQuery) }
              } else {
                null
              }
            if (matchedPlan != null) {
              vm.applyWorkoutPlan(matchedPlan)
            } else if (args.has("work_seconds") || args.has("rest_seconds") || args.has("rounds")) {
              val w = args.optInt("work_seconds", vm.uiState.value.workout.workSeconds).coerceIn(10, 300)
              val r = args.optInt("rest_seconds", vm.uiState.value.workout.restSeconds).coerceIn(5, 180)
              val rounds = args.optInt("rounds", vm.uiState.value.workout.totalRounds).coerceIn(1, 30)
              vm.applyWorkoutPreset(w, r, rounds)
            }
            if (!vm.uiState.value.workout.isRunning) vm.toggleWorkoutTimer()
          }
        }
        val wState = vm.uiState.value.workout
        val label =
          when (action) {
            "PAUSE" -> "已暂停锻炼计时"
            "RESET" -> "已重置锻炼计时"
            else -> "锻炼 · ${wState.currentPlanName}"
          }
        ToolExecutionResult(
          jsonPayload =
            JSONObject()
              .put("mode", "WORKOUT")
              .put("action", action)
              .put("plan", wState.currentPlanName)
              .put("running", wState.isRunning),
          badge = AiToolActionBadge("start_timer", label, PodScreen.PRODUCTIVITY),
        )
      }
      else -> {
        vm.setProductivityTab(ProductivityTab.TIMER)
        vm.setProductivitySubMode(ProductivitySubMode.FOCUS)
        when (action) {
          "PAUSE" -> vm.pauseFocusTimer()
          "RESET" -> vm.resetFocusTimer()
          else -> {
            val mins = args.optInt("focus_minutes", vm.uiState.value.focus.durationMinutes).coerceIn(1, 90)
            vm.setFocusMinutes(mins)
            if (!vm.uiState.value.focus.isRunning) vm.toggleFocusTimer()
          }
        }
        val fState = vm.uiState.value.focus
        val label =
          when (action) {
            "PAUSE" -> "已暂停专注计时"
            "RESET" -> "已重置专注计时"
            else -> "已开启专注 ${fState.durationMinutes} 分钟"
          }
        ToolExecutionResult(
          jsonPayload =
            JSONObject()
              .put("mode", "FOCUS")
              .put("action", action)
              .put("minutes", fState.durationMinutes)
              .put("running", fState.isRunning),
          badge = AiToolActionBadge("start_timer", label, PodScreen.PRODUCTIVITY),
        )
      }
    }
  }

  private fun handleProductivitySummary(vm: PocketPodViewModel): ToolExecutionResult {
    val w = vm.uiState.value.workout
    val f = vm.uiState.value.focus
    val h = vm.uiState.value.health
    val plansArr = JSONArray()
    w.customPlans.forEach { p ->
      plansArr.put(
        JSONObject()
          .put("name", p.name)
          .put("work_sec", p.workSeconds)
          .put("rest_sec", p.restSeconds)
          .put("rounds", p.totalRounds)
      )
    }
    val recordsArr = JSONArray()
    w.workoutRecords.take(8).forEach { r ->
      recordsArr.put(
        JSONObject()
          .put("plan", r.planName)
          .put("rounds", r.totalRounds)
          .put("total_sec", r.totalElapsedSeconds)
          .put("completed_at", r.formattedDate())
      )
    }
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("custom_plan_count", w.customPlans.size)
          .put("custom_plans", plansArr)
          .put("record_count", w.workoutRecords.size)
          .put("recent_records", recordsArr)
          .put("workout_running", w.isRunning)
          .put("focus_running", f.isRunning)
          .put("focus_remaining_sec", f.remainingSeconds)
          .put("health_running", h.isRunning),
      badge = AiToolActionBadge("get_productivity_summary", "已读取 ${w.customPlans.size} 个训练计划", PodScreen.PRODUCTIVITY),
    )
  }

  private fun handleMagnetDetectorSummary(vm: PocketPodViewModel): ToolExecutionResult {
    val st = vm.magnetState.value
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("has_sensor", st.hasSensor)
          .put("is_scanning", st.isScanning)
          .put("total_ut", st.totalUt)
          .put("baseline_ut", st.baselineUt)
          .put("delta_ut", st.deltaUt)
          .put("peak_delta_ut", st.peakDeltaUt)
          .put("threshold_ut", st.thresholdUt)
          .put("alert_level", st.alertLevel.name)
          .put("audio_feedback", st.audioFeedbackEnabled)
          .put("haptic_feedback", st.hapticFeedbackEnabled),
      badge = AiToolActionBadge("get_magnet_detector_summary", "磁场 Δ${st.deltaUt.toInt()} µT", PodScreen.MAGNET_DETECTOR),
    )
  }

  private fun handleControlMagnetDetector(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    vm.openScreen(PodScreen.MAGNET_DETECTOR)
    if (args.has("threshold_ut")) {
      vm.magnetManager.setThresholdUt(args.optDouble("threshold_ut", 25.0).toFloat())
    }
    if (args.optBoolean("calibrate_baseline", false)) {
      vm.magnetManager.calibrateBaseline()
    }
    if (args.optBoolean("reset_peak", false)) {
      vm.magnetManager.resetPeak()
    }
    if (args.has("audio_feedback")) {
      val want = args.optBoolean("audio_feedback")
      if (vm.magnetState.value.audioFeedbackEnabled != want) vm.magnetManager.toggleAudioFeedback()
    }
    if (args.has("haptic_feedback")) {
      val want = args.optBoolean("haptic_feedback")
      if (vm.magnetState.value.hapticFeedbackEnabled != want) vm.magnetManager.toggleHapticFeedback()
    }
    val st = vm.magnetState.value
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("threshold_ut", st.thresholdUt)
          .put("audio_feedback", st.audioFeedbackEnabled)
          .put("haptic_feedback", st.hapticFeedbackEnabled)
          .put("is_calibrating", st.isCalibrating),
      badge = AiToolActionBadge("control_magnet_detector", "磁场阈值 ${st.thresholdUt.toInt()} µT", PodScreen.MAGNET_DETECTOR),
    )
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
      val recentLogsArr = JSONArray()
      vehicleLogs.sortedByDescending { it.serviceDateMillis }.take(5).forEach { log ->
        recentLogsArr.put(
          JSONObject()
            .put("title", log.title)
            .put("category", log.category.label)
            .put("cost_yuan", log.costYuan)
            .put("odometer_km", log.odometerKm)
            .put("date", AiDraftFormatters.formatDate(log.serviceDateMillis))
            .put("shop", log.locationShop)
        )
      }
      vehiclesArr.put(
        JSONObject()
          .put("name", vehicle.name)
          .put("plate", vehicle.plateNumber)
          .put("odometer_km", vehicle.currentOdometerKm)
          .put("total_spend_yuan", expenseSummary.totalSpendYuan)
          .put("log_count", vehicleLogs.size)
          .put("alerts", JSONArray(alerts))
          .put("recent_logs", recentLogsArr),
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
    val pinOnHome = if (args.has("pin_on_home")) args.optBoolean("pin_on_home") else null
    val draft =
      AiDraftPayload.LifeProgressConfigDraft(
        birthYear = birthYear,
        birthMonth = birthMonth,
        birthDay = birthDay,
        expectedLifespanYears = lifespan,
        pinOnHome = pinOnHome,
      )
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "awaiting_user_confirmation")
          .put("note", "已生成人生进度设置草稿，尚未写入。请提示用户确认。")
          .put("birth_date", "$birthYear-$birthMonth-$birthDay")
          .put("expected_lifespan_years", lifespan)
          .put("pin_on_home", pinOnHome ?: cur.pinOnHome),
      badge = AiToolActionBadge("draft_life_progress_config", "待确认 · 人生设置", PodScreen.LIFE_PROGRESS),
      pendingAction = AiPendingAction(payload = draft),
    )
  }

  private fun handleDraftDeviceSettings(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val finishName =
      if (args.has("shell_finish")) {
        runCatching { ShellFinish.valueOf(args.optString("shell_finish").uppercase()).name }.getOrNull()
      } else {
        null
      }
    val clickSound = if (args.has("wheel_click_sound")) args.optBoolean("wheel_click_sound") else null
    val haptics = if (args.has("haptics_enabled")) args.optBoolean("haptics_enabled") else null
    val a4Hz = if (args.has("a4_reference_hz")) args.optInt("a4_reference_hz", vm.settings.value.a4ReferenceHz).coerceIn(432, 446) else null
    if (finishName == null && clickSound == null && haptics == null && a4Hz == null) {
      return ToolExecutionResult(
        jsonPayload = JSONObject().put("error", "未提供任何要修改的机身设置项"),
        badge = AiToolActionBadge("draft_device_settings", "无设置变更"),
      )
    }
    val draft =
      AiDraftPayload.DeviceSettingsDraft(
        shellFinishName = finishName,
        wheelClickSound = clickSound,
        hapticsEnabled = haptics,
        a4ReferenceHz = a4Hz,
      )
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "awaiting_user_confirmation")
          .put("note", "已生成机身设置草稿，尚未生效。请提示用户点击「确认写入」。"),
      badge = AiToolActionBadge("draft_device_settings", "待确认 · 机身设置", PodScreen.SETTINGS),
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

  private fun resolveMedicationProfile(vm: PocketPodViewModel, query: String): MedicationProfileEntity? {
    val med = vm.uiState.value.medication
    if (med.profiles.isEmpty()) return null
    val q = query.trim().lowercase()
    if (q.isNotEmpty()) {
      med.profiles.firstOrNull {
        it.name.lowercase().contains(q) || it.relation.lowercase().contains(q)
      }?.let { return it }
    }
    val selectedId = med.selectedProfileId
    return med.profiles.firstOrNull { it.id == selectedId } ?: med.profiles.first()
  }

  private fun resolveMedicationPlan(
    vm: PocketPodViewModel,
    profileId: Long?,
    planQuery: String,
  ): MedicationPlanEntity? {
    val allPlans = vm.uiState.value.medication.plans
    val scoped = if (profileId != null) allPlans.filter { it.profileId == profileId } else allPlans
    val pool = scoped.ifEmpty { allPlans }
    if (pool.isEmpty()) return null
    val q = planQuery.trim().lowercase()
    if (q.isNotEmpty()) {
      pool.firstOrNull { it.name.lowercase().contains(q) || it.conditionTag.lowercase().contains(q) }
        ?.let { return it }
    }
    return null
  }

  private fun resolveCareItem(vm: PocketPodViewModel, query: String): CareItemEntity? {
    val items = vm.uiState.value.medication.careItems
    if (items.isEmpty()) return null
    val q = query.trim().lowercase()
    if (q.isNotEmpty()) {
      items.firstOrNull {
        it.title.lowercase().contains(q) ||
          it.personName.lowercase().contains(q) ||
          it.category.label.lowercase().contains(q)
      }?.let { return it }
    }
    return items.firstOrNull { it.isEnabled } ?: items.first()
  }

  private fun handleMedicationSummary(vm: PocketPodViewModel): ToolExecutionResult {
    val med = vm.uiState.value.medication
    val profilesArr = JSONArray()
    val now = System.currentTimeMillis()
    var totalToday = 0
    var takenToday = 0

    med.profiles.forEach { profile ->
      val pPlans = med.plans.filter { it.profileId == profile.id }
      val pLogs = med.logs.filter { it.profileId == profile.id }
      val schedule = MedicationAnalytics.buildDaySchedule(pPlans, pLogs, now)
      val report = MedicationAnalytics.computeAdherenceReport(pPlans, pLogs, windowDays = 7, nowMillis = now)
      totalToday += schedule.size
      takenToday += schedule.count { it.status == DoseDisplayStatus.TAKEN }

      val dosesArr = JSONArray()
      schedule.forEach { d ->
        dosesArr.put(
          JSONObject()
            .put("plan", d.plan.name)
            .put("dosage", d.plan.dosageText)
            .put("time", d.scheduledTimeText)
            .put("meal", d.plan.mealTiming.label)
            .put("status", d.status.label)
        )
      }

      val lowStockArr = JSONArray()
      report.byMedication.filter { it.isLowStock }.forEach { row ->
        lowStockArr.put("${row.plan.name} (余 ${row.plan.remainingStock})")
      }

      profilesArr.put(
        JSONObject()
          .put("name", profile.name)
          .put("relation", profile.relation)
          .put("conditions", profile.conditions)
          .put("plan_count", pPlans.size)
          .put("today_taken", schedule.count { it.status == DoseDisplayStatus.TAKEN })
          .put("today_total", schedule.size)
          .put("adherence_7d_percent", report.adherencePercent)
          .put("streak_days", report.streakDays)
          .put("today_schedule", dosesArr)
          .put("low_stock_alerts", lowStockArr)
      )
    }

    val payload =
      JSONObject()
        .put("profile_count", med.profiles.size)
        .put("today_taken_total", takenToday)
        .put("today_expected_total", totalToday)
        .put("profiles", profilesArr)

    return ToolExecutionResult(
      jsonPayload = payload,
      badge =
        AiToolActionBadge(
          "get_medication_summary",
          if (med.profiles.isEmpty()) "尚未建立用药档案" else "今日服药 $takenToday/$totalToday",
          PodScreen.MEDICATION_CARE,
        ),
    )
  }

  private fun handleLoveCareSummary(vm: PocketPodViewModel): ToolExecutionResult {
    val med = vm.uiState.value.medication
    val now = System.currentTimeMillis()
    val itemsArr = JSONArray()
    med.careItems.forEach { item ->
      itemsArr.put(
        JSONObject()
          .put("title", item.title)
          .put("person", item.personName)
          .put("category", item.category.label)
          .put("interval_days", item.intervalDays)
          .put("reminder_time", item.reminderTimeText)
          .put("enabled", item.isEnabled)
          .put("due_status", LoveCareMath.dueStatusOf(item, now).label)
          .put("next_due", LoveCareMath.formatRelativeDue(item, now))
      )
    }

    val recordsArr = JSONArray()
    med.careRecords.take(10).forEach { r ->
      recordsArr.put(
        JSONObject()
          .put("title", r.itemTitleSnapshot)
          .put("person", r.personSnapshot)
          .put("time", LoveCareMath.formatShortDateTime(r.recordedAtMillis))
          .put("note", r.note)
          .put("has_photo", !r.photoPath.isNullOrBlank())
      )
    }

    val payload =
      JSONObject()
        .put("item_count", med.careItems.size)
        .put("items", itemsArr)
        .put("record_count", med.careRecords.size)
        .put("recent_records", recordsArr)

    return ToolExecutionResult(
      jsonPayload = payload,
      badge =
        AiToolActionBadge(
          "get_love_care_summary",
          "已读取 ${med.careItems.size} 项关爱提醒",
          PodScreen.MEDICATION_CARE,
        ),
    )
  }

  private fun handleDraftMedicationProfile(args: JSONObject): ToolExecutionResult {
    val name = args.optString("name", "").trim().ifBlank { "本人" }
    val draft =
      AiDraftPayload.MedicationProfileDraft(
        name = name,
        relation = args.optString("relation", "本人").trim().ifBlank { "本人" },
        conditions = args.optString("conditions", "").trim(),
        allergyNote = args.optString("allergy_note", "").trim(),
        doctorNote = args.optString("doctor_note", "").trim(),
      )
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "awaiting_user_confirmation")
          .put("note", "已生成健康档案草稿，尚未写入。请提示用户核对后点击「确认写入」。")
          .put("name", draft.name)
          .put("relation", draft.relation),
      badge = AiToolActionBadge("draft_medication_profile", "待确认 · 档案 ${draft.name}", PodScreen.MEDICATION_CARE),
      pendingAction = AiPendingAction(payload = draft),
    )
  }

  private fun handleDraftMedicationPlan(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val profile = resolveMedicationProfile(vm, args.optString("profile_name", ""))
      ?: return ToolExecutionResult(
        jsonPayload =
          JSONObject()
            .put("status", "missing_profile")
            .put("message", "当前用药守护还没有健康档案，请先调用 draft_medication_profile 创建档案后再添药。"),
        badge = AiToolActionBadge("draft_medication_plan", "请先创建健康档案", PodScreen.MEDICATION_CARE),
      )

    val name = args.optString("name", "").trim().ifBlank { "每日用药" }
    val dosage = args.optString("dosage_text", "1 片").trim().ifBlank { "1 片" }
    val conditionTag =
      args.optString("condition_tag", "").trim().ifBlank {
        profile.conditionList.firstOrNull() ?: "高血压"
      }
    val mealTiming = MedicationMealTiming.fromName(args.optString("meal_timing", "AFTER_MEAL").uppercase())
    val validTimes =
      args.optString("times_csv", "08:00")
        .split(',', '，')
        .map { it.trim() }
        .filter { Regex("""^\d{2}:\d{2}$""").matches(it) }
        .distinct()
        .sorted()
        .ifEmpty { listOf("08:00") }
    val daysCsv =
      args.optString("days_of_week_csv", "1,2,3,4,5,6,7")
        .split(',', '，')
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 1..7 }
        .distinct()
        .sorted()
        .ifEmpty { listOf(1, 2, 3, 4, 5, 6, 7) }
        .joinToString(",")
    val stock =
      if (args.has("remaining_stock") && !args.isNull("remaining_stock")) {
        args.optInt("remaining_stock", 0).takeIf { it >= 0 }
      } else {
        null
      }

    val draft =
      AiDraftPayload.MedicationPlanDraft(
        profileId = profile.id,
        profileName = profile.name,
        name = name,
        dosageText = dosage,
        conditionTag = conditionTag,
        mealTimingName = mealTiming.name,
        timesCsv = validTimes.joinToString(","),
        daysOfWeekCsv = daysCsv,
        remainingStock = stock,
        notes = args.optString("notes", "").trim(),
      )
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "awaiting_user_confirmation")
          .put("note", "已生成用药计划草稿卡片，尚未写入。请提示用户核对剂量与提醒时间后点击「确认写入」。")
          .put("profile", profile.name)
          .put("name", name)
          .put("times", draft.timesCsv),
      badge = AiToolActionBadge("draft_medication_plan", "待确认 · $name", PodScreen.MEDICATION_CARE),
      pendingAction = AiPendingAction(payload = draft),
    )
  }

  private fun handleDraftMedicationIntake(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val profileQuery = args.optString("profile_name", "")
    val profile = if (profileQuery.isNotBlank()) resolveMedicationProfile(vm, profileQuery) else vm.uiState.value.medication.selectedProfile
    val planQuery = args.optString("plan_name", "")
    val plan = resolveMedicationPlan(vm, profile?.id, planQuery)
      ?: return ToolExecutionResult(
        jsonPayload =
          JSONObject()
            .put("status", "missing_plan")
            .put("message", "未找到匹配的用药计划「$planQuery」，请先查询 get_medication_summary 或调用 draft_medication_plan 添加药品。"),
        badge = AiToolActionBadge("draft_medication_intake", "未找到匹配药品", PodScreen.MEDICATION_CARE),
      )

    val ownerProfile = vm.uiState.value.medication.profiles.firstOrNull { it.id == plan.profileId }
    val (_, dateKey) = AiDraftFormatters.parseDateOrDefault(args.optString("date", ""))
    val requestedTime = args.optString("scheduled_time", "").trim()
    val chosenTime =
      if (Regex("""^\d{2}:\d{2}$""").matches(requestedTime)) {
        requestedTime
      } else {
        val pLogs = vm.uiState.value.medication.logs.filter { it.planId == plan.id && it.dateKey == dateKey }
        plan.reminderTimes.firstOrNull { t -> pLogs.none { it.scheduledTimeText == t } }
          ?: plan.reminderTimes.firstOrNull()
          ?: "08:00"
      }
    val status = MedicationIntakeStatus.fromName(args.optString("status", "TAKEN").uppercase())

    val draft =
      AiDraftPayload.MedicationIntakeDraft(
        profileId = plan.profileId,
        profileName = ownerProfile?.name ?: "本人",
        planId = plan.id,
        planName = plan.name,
        dosageText = plan.dosageText,
        dateKey = dateKey,
        scheduledTimeText = chosenTime,
        statusName = status.name,
      )
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "awaiting_user_confirmation")
          .put("note", "已生成服药打卡草稿，尚未写入。请提示用户确认。")
          .put("plan", plan.name)
          .put("time", chosenTime)
          .put("date", dateKey)
          .put("intake_status", status.label),
      badge = AiToolActionBadge("draft_medication_intake", "待确认 · ${plan.name}", PodScreen.MEDICATION_CARE),
      pendingAction = AiPendingAction(payload = draft),
    )
  }

  private fun handleDraftCareItem(args: JSONObject): ToolExecutionResult {
    val category = CareCategory.fromName(args.optString("category", "ORTHODONTIC").uppercase())
    val title = args.optString("title", "").trim().ifBlank { category.label }
    val person = args.optString("person_name", "孩子").trim().ifBlank { "孩子" }
    val intervalDays = args.optInt("interval_days", category.defaultIntervalDays).coerceIn(1, 365)
    val rawTime = args.optString("reminder_time", category.defaultTimeText).trim()
    val reminderTime =
      if (Regex("""^\d{2}:\d{2}$""").matches(rawTime)) rawTime else category.defaultTimeText
    val startToday = args.optBoolean("start_today", true)

    val draft =
      AiDraftPayload.CareItemDraft(
        titleText = title,
        personName = person,
        categoryName = category.name,
        intervalDays = intervalDays,
        reminderTimeText = reminderTime,
        notes = args.optString("notes", "").trim(),
        startToday = startToday,
      )
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "awaiting_user_confirmation")
          .put("note", "已生成爱心关爱提醒草稿，尚未写入。请提示用户核对周期和时间后点击「确认写入」。")
          .put("title", title)
          .put("person", person)
          .put("interval_days", intervalDays)
          .put("reminder_time", reminderTime),
      badge = AiToolActionBadge("draft_care_item", "待确认 · $title", PodScreen.MEDICATION_CARE),
      pendingAction = AiPendingAction(payload = draft),
    )
  }

  private fun handleDraftCareCheckIn(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val query = args.optString("item_title", "")
    val item = resolveCareItem(vm, query)
      ?: return ToolExecutionResult(
        jsonPayload =
          JSONObject()
            .put("status", "missing_care_item")
            .put("message", "当前爱心关爱还没有任何提醒事项，请先调用 draft_care_item 创建后再打卡。"),
        badge = AiToolActionBadge("draft_care_check_in", "请先创建关爱事项", PodScreen.MEDICATION_CARE),
      )

    val note = args.optString("note", "").trim()
    val draft =
      AiDraftPayload.CareCheckInDraft(
        itemId = item.id,
        itemTitle = item.title,
        personName = item.personName,
        intervalDays = item.intervalDays,
        note = note,
      )
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "awaiting_user_confirmation")
          .put("note", "已生成爱心关爱打卡草稿，尚未写入。确认后会自动顺延下次提醒；如需要拍照留档，请提示用户前往「爱心关爱」页面使用拍照打卡。")
          .put("title", item.title)
          .put("person", item.personName)
          .put("note_text", note),
      badge = AiToolActionBadge("draft_care_check_in", "待确认 · 打卡 ${item.title}", PodScreen.MEDICATION_CARE),
      pendingAction = AiPendingAction(payload = draft),
    )
  }

  private fun handleDraftMedicationRestock(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val profileQuery = args.optString("profile_name", "")
    val profile = if (profileQuery.isNotBlank()) resolveMedicationProfile(vm, profileQuery) else vm.uiState.value.medication.selectedProfile
    val planQuery = args.optString("plan_name", "")
    val plan = resolveMedicationPlan(vm, profile?.id, planQuery)
      ?: return ToolExecutionResult(
        jsonPayload =
          JSONObject()
            .put("status", "missing_plan")
            .put("message", "未找到匹配的用药计划「$planQuery」，请先查询 get_medication_summary。"),
        badge = AiToolActionBadge("draft_medication_restock", "未找到匹配药品", PodScreen.MEDICATION_CARE),
      )
    val ownerProfile = vm.uiState.value.medication.profiles.firstOrNull { it.id == plan.profileId }
    val addCount = args.optInt("add_count", 30).coerceIn(1, 500)
    val draft =
      AiDraftPayload.MedicationRestockDraft(
        profileId = plan.profileId,
        profileName = ownerProfile?.name ?: "本人",
        planId = plan.id,
        planName = plan.name,
        currentStock = plan.remainingStock,
        addDelta = addCount,
      )
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "awaiting_user_confirmation")
          .put("note", "已生成余药补充草稿，尚未写入。请提示用户确认。")
          .put("plan", plan.name)
          .put("add_count", addCount),
      badge = AiToolActionBadge("draft_medication_restock", "待确认 · 补药 +$addCount", PodScreen.MEDICATION_CARE),
      pendingAction = AiPendingAction(payload = draft),
    )
  }

  // --- Household Pantry & Family Recipe Book ---

  private fun handlePantrySummary(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val allItems = vm.uiState.value.pantry.items
    val zoneStr = args.optString("zone", "ALL").uppercase()
    val onlyExpiring = args.optBoolean("only_expiring", false)
    val now = System.currentTimeMillis()
    val filtered =
      allItems.filter { item ->
        val zOk = zoneStr == "ALL" || zoneStr.isBlank() || item.storageZoneName == zoneStr
        val eOk = !onlyExpiring || PantryMath.freshnessStatus(item.expiryAtMillis, now) != FreshnessStatus.FRESH
        zOk && eOk
      }
    val overview = PantryMath.computeOverview(allItems, now)
    val arr = JSONArray()
    filtered.forEach { item ->
      val status = PantryMath.freshnessStatus(item.expiryAtMillis, now)
      arr.put(
        JSONObject()
          .put("id", item.id)
          .put("name", item.name)
          .put("zone", item.storageZone.label)
          .put("category", item.category.label)
          .put("quantity", item.quantity)
          .put("unit", item.unit)
          .put("freshness", PantryMath.freshnessLabel(item.expiryAtMillis, now))
          .put("status", status.name)
          .put("expiry_date", PantryMath.formatFullDate(item.expiryAtMillis))
          .put("nutrition_tag", item.nutritionTag)
          .put("kcal_per_100g", item.caloriesPer100g ?: JSONObject.NULL)
          .put("protein_g", item.proteinG ?: JSONObject.NULL),
      )
    }
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("total_items", overview.totalItems)
          .put("expiring_soon_count", overview.expiringSoonCount)
          .put("expired_count", overview.expiredCount)
          .put("high_protein_count", overview.highProteinCount)
          .put("produce_count", overview.produceCount)
          .put("staple_count", overview.stapleCount)
          .put("items", arr),
      badge = AiToolActionBadge("get_pantry_summary", "已读取 ${filtered.size} 种食材", PodScreen.PANTRY_CARE),
    )
  }

  private fun handleLookupFoodInfo(args: JSONObject): ToolExecutionResult {
    val q = args.optString("query", "").trim()
    val matches = FoodCatalog.search(q).take(6)
    val arr = JSONArray()
    matches.forEach { e ->
      arr.put(
        JSONObject()
          .put("name", e.name)
          .put("category", e.category.label)
          .put("default_zone", e.defaultZone.label)
          .put("default_unit", e.defaultUnit)
          .put("fridge_days", e.shelfLifeFridgeDays)
          .put("freezer_days", e.shelfLifeFreezerDays ?: JSONObject.NULL)
          .put("pantry_days", e.shelfLifePantryDays ?: JSONObject.NULL)
          .put("kcal_per_100g", e.caloriesPer100g)
          .put("protein_g", e.proteinG)
          .put("carbs_g", e.carbsG)
          .put("fat_g", e.fatG)
          .put("nutrition_tag", e.nutritionTag)
          .put("storage_tip", e.storageTip),
      )
    }
    return ToolExecutionResult(
      jsonPayload = JSONObject().put("query", q).put("match_count", matches.size).put("results", arr),
      badge = AiToolActionBadge("lookup_food_info", "已查到 ${matches.size} 种食材参考", PodScreen.PANTRY_CARE),
    )
  }

  private fun handleFamilyRecipesSummary(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val q = args.optString("query", "").trim().lowercase()
    val pantry = vm.uiState.value.pantry.items
    val recipes =
      vm.uiState.value.pantry.recipes.filter { r ->
        q.isEmpty() || r.title.lowercase().contains(q) || r.ingredientsText.lowercase().contains(q)
      }
    val arr = JSONArray()
    recipes.forEach { r ->
      val m = PantryMath.matchRecipeWithPantry(r, pantry)
      arr.put(
        JSONObject()
          .put("id", r.id)
          .put("title", r.title)
          .put("category", r.category.label)
          .put("cook_minutes", r.cookMinutes)
          .put("rating", r.rating)
          .put("is_favorite", r.isFavorite)
          .put("cook_count", r.cookCount)
          .put("ingredients", JSONArray(r.ingredientLines()))
          .put("matched_count", m.matchedCount)
          .put("total_ingredients", m.totalCount)
          .put("all_ready", m.isAllReady)
          .put("missing", JSONArray(m.missingIngredients))
          .put("tips_note", r.tipsNote),
      )
    }
    return ToolExecutionResult(
      jsonPayload = JSONObject().put("recipe_count", recipes.size).put("recipes", arr),
      badge = AiToolActionBadge("get_family_recipes_summary", "已读取 ${recipes.size} 道家庭菜谱", PodScreen.PANTRY_CARE),
    )
  }

  private fun handleDraftPantryBatch(args: JSONObject): ToolExecutionResult {
    val arr = args.optJSONArray("items") ?: JSONArray()
    val entries = mutableListOf<AiDraftPayload.PantryItemDraftEntry>()
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      val rawName = obj.optString("name", "").trim()
      if (rawName.isEmpty()) continue
      val catalog = FoodCatalog.findMatch(rawName)
      val zone =
        obj.optString("zone", "").takeIf { it.isNotBlank() }?.let { StorageZone.fromName(it) }
          ?: catalog?.defaultZone
          ?: StorageZone.FRIDGE
      val category =
        obj.optString("category", "").takeIf { it.isNotBlank() }?.let { FoodCategory.fromName(it) }
          ?: catalog?.category
          ?: FoodCategory.OTHER
      val qty = if (obj.has("quantity")) obj.optDouble("quantity", 1.0).coerceAtLeast(0.1) else 1.0
      val unit = obj.optString("unit", "").trim().ifBlank { catalog?.defaultUnit ?: "份" }
      val shelfDays =
        if (obj.has("shelf_life_days") && obj.optInt("shelf_life_days", 0) > 0) {
          obj.optInt("shelf_life_days").coerceIn(1, 1825)
        } else {
          catalog?.shelfLifeForZone(zone) ?: when (zone) {
            StorageZone.FREEZER -> 90
            StorageZone.PANTRY -> 30
            StorageZone.CONDIMENT -> 180
            StorageZone.FRIDGE -> 7
          }
        }
      val notes = obj.optString("notes", "").trim().ifBlank { catalog?.storageTip.orEmpty() }
      entries.add(
        AiDraftPayload.PantryItemDraftEntry(
          name = rawName,
          categoryName = category.name,
          storageZoneName = zone.name,
          quantity = qty,
          unit = unit,
          shelfLifeDays = shelfDays,
          notes = notes,
          catalogKey = catalog?.key,
          caloriesPer100g = catalog?.caloriesPer100g,
          proteinG = catalog?.proteinG,
          carbsG = catalog?.carbsG,
          fatG = catalog?.fatG,
          nutritionTag = catalog?.nutritionTag.orEmpty(),
        ),
      )
    }
    if (entries.isEmpty()) {
      return ToolExecutionResult(
        jsonPayload = JSONObject().put("status", "empty").put("message", "未提取到有效食材，请重试。"),
        badge = AiToolActionBadge("draft_pantry_items_batch", "未提取到食材", PodScreen.PANTRY_CARE),
      )
    }
    val draft = AiDraftPayload.PantryBatchDraft(items = entries)
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "awaiting_user_confirmation")
          .put("count", entries.size)
          .put("note", "已整理 ${entries.size} 种食材并补全参考保鲜期/营养信息，尚未写入。请提示用户核对后点击「确认写入」。"),
      badge = AiToolActionBadge("draft_pantry_items_batch", "待确认 · ${entries.size} 种食材", PodScreen.PANTRY_CARE),
      pendingAction = AiPendingAction(payload = draft),
    )
  }

  private fun handleDraftPantryConsume(vm: PocketPodViewModel, args: JSONObject): ToolExecutionResult {
    val pantry = vm.uiState.value.pantry.items
    val arr = args.optJSONArray("items") ?: JSONArray()
    val entries = mutableListOf<AiDraftPayload.PantryConsumeEntry>()
    val missingNames = mutableListOf<String>()
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      val q = obj.optString("name", "").trim()
      if (q.isEmpty()) continue
      val matched =
        pantry.firstOrNull { it.name.equals(q, ignoreCase = true) }
          ?: pantry.firstOrNull { it.name.contains(q, ignoreCase = true) || q.contains(it.name, ignoreCase = true) }
      if (matched == null) {
        missingNames.add(q)
        continue
      }
      val removeAll = obj.optBoolean("remove_all", false)
      val delta =
        if (removeAll) matched.quantity
        else if (obj.has("consume_quantity")) obj.optDouble("consume_quantity", 1.0).coerceAtLeast(0.1)
        else matched.quantity.coerceAtMost(1.0)
      entries.add(
        AiDraftPayload.PantryConsumeEntry(
          itemId = matched.id,
          name = matched.name,
          unit = matched.unit,
          currentQuantity = matched.quantity,
          consumeDelta = delta,
          removeAll = removeAll || delta >= matched.quantity - 0.001,
        ),
      )
    }
    if (entries.isEmpty()) {
      return ToolExecutionResult(
        jsonPayload =
          JSONObject()
            .put("status", "not_found")
            .put("missing", JSONArray(missingNames))
            .put("message", "在冰箱库存中未找到匹配食材，请先调用 get_pantry_summary 确认名称。"),
        badge = AiToolActionBadge("draft_pantry_consume", "未找到匹配食材", PodScreen.PANTRY_CARE),
      )
    }
    val draft = AiDraftPayload.PantryConsumeDraft(items = entries)
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "awaiting_user_confirmation")
          .put("count", entries.size)
          .put("missing", JSONArray(missingNames))
          .put("note", "已生成扣减/移除草稿，尚未修改库存。请提示用户确认。"),
      badge = AiToolActionBadge("draft_pantry_consume", "待确认 · 消耗 ${entries.size} 项", PodScreen.PANTRY_CARE),
      pendingAction = AiPendingAction(payload = draft),
    )
  }

  private fun handleDraftFamilyRecipe(args: JSONObject): ToolExecutionResult {
    val title = args.optString("title", "").trim().ifBlank { "家常新菜" }
    val category = RecipeCategory.fromName(args.optString("category", "HOME_COOK"))
    val ingredients = args.optString("ingredients", "").trim()
    val steps = args.optString("steps", "").trim()
    val minutes = args.optInt("cook_minutes", 20).coerceIn(1, 480)
    val servings = args.optInt("servings", 2).coerceIn(1, 20)
    val rating = args.optInt("rating", 5).coerceIn(1, 5)
    val tips = args.optString("tips_note", "").trim()
    val fav = args.optBoolean("is_favorite", false)
    val draft =
      AiDraftPayload.FamilyRecipeDraft(
        dishTitle = title,
        categoryName = category.name,
        ingredientsText = ingredients,
        stepsText = steps,
        cookMinutes = minutes,
        servings = servings,
        rating = rating,
        tipsNote = tips,
        isFavorite = fav,
      )
    return ToolExecutionResult(
      jsonPayload =
        JSONObject()
          .put("status", "awaiting_user_confirmation")
          .put("title", title)
          .put("note", "已整理好家庭菜谱草稿，尚未写入。请提示用户核对步骤后点击「确认写入」。"),
      badge = AiToolActionBadge("draft_family_recipe", "待确认 · 菜谱 $title", PodScreen.PANTRY_CARE),
      pendingAction = AiPendingAction(payload = draft),
    )
  }

  private fun handleLanTransferSummary(vm: PocketPodViewModel): ToolExecutionResult {
    val lt = vm.uiState.value.lanTransfer
    val payload =
      JSONObject()
        .put("is_server_running", lt.isServerRunning)
        .put("mode", lt.mode.label)
        .put("local_ip", lt.localIp ?: "未检测到局域网 IP")
        .put("selected_file_count", lt.selectedFiles.size)
        .put("nearby_peer_count", lt.nearbyPeers.size)
        .put("transfer_count", lt.transfers.size)
        .put("total_transferred_bytes", lt.totalTransferredBytes)
        .put("note", "安全说明：出于隐私保护，配对码与临时会话链接不在 AI 工具中返回，请引导用户在口袋快传页面查看。")
    return ToolExecutionResult(
      jsonPayload = payload,
      badge =
        AiToolActionBadge(
          toolName = "get_lan_transfer_summary",
          summaryLabel = if (lt.isServerRunning) "快传通道已开启" else "快传待机中",
          targetScreen = PodScreen.LAN_TRANSFER,
        ),
    )
  }

  private suspend fun handleCheckAppUpdate(vm: PocketPodViewModel): ToolExecutionResult {
    val state = vm.checkForAppUpdateForAi()
    val payload = JSONObject().put("current_version", state.currentVersionName)
    val badgeText: String
    when (val st = state.status) {
      is com.example.update.UpdateCheckStatus.Available -> {
        payload
          .put("has_update", true)
          .put("latest_version", st.release.normalizedVersion)
          .put("release_title", st.release.title)
          .put("published_at", st.release.publishedAt)
          .put("has_apk_asset", !st.release.apkDownloadUrl.isNullOrBlank())
          .put("note", "检测到新版本，可引导用户前往「机身设置 → 版本与更新提醒」打开官方 GitHub 发布页下载。")
        badgeText = "发现新版本 ${st.release.normalizedVersion}"
      }
      is com.example.update.UpdateCheckStatus.UpToDate -> {
        payload.put("has_update", false).put("note", "当前已是最新版本。")
        badgeText = "已是最新版本"
      }
      is com.example.update.UpdateCheckStatus.Error -> {
        payload.put("has_update", false).put("error", st.message)
        badgeText = "检查更新失败"
      }
      else -> {
        payload.put("has_update", false)
        badgeText = "检查更新完成"
      }
    }
    return ToolExecutionResult(
      jsonPayload = payload,
      badge =
        AiToolActionBadge(
          toolName = "check_app_update",
          summaryLabel = badgeText,
          targetScreen = PodScreen.SETTINGS,
        ),
    )
  }
}
