package com.example

import android.content.Intent
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PodPreferencesRepository
import com.example.medication.MedicationReminderScheduler
import com.example.ui.components.LcdBezelContainer
import com.example.ui.components.MarmotAiFloatingButton
import com.example.ui.components.MarmotAiGlassChatOverlay
import com.example.ui.components.MarmotMinimalHomeScreen
import com.example.ui.components.PodMainMenuScreen
import com.example.ui.components.PodSettingsScreen
import com.example.ui.components.PrivacyLockOverlay
import com.example.ui.components.TactileFloatingNavBar
import com.example.ui.screens.ArMeasureScreen
import com.example.ui.screens.CarCareScreen
import com.example.ui.screens.FullscreenLedMarqueeOverlay
import com.example.ui.screens.LanTransferScreen
import com.example.ui.screens.LifeProgressScreen
import com.example.ui.screens.MagneticDetectorScreen
import com.example.ui.screens.MedicationScreen
import com.example.ui.screens.MusicStudioScreen
import com.example.ui.screens.OutdoorLabScreen
import com.example.ui.screens.PantryScreen
import com.example.ui.screens.ProductivityScreen
import com.example.ui.screens.SocialPartyScreen
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.PocketPodTheme
import com.example.viewmodel.HealthBranch
import com.example.viewmodel.MusicSubMode
import com.example.viewmodel.OutdoorPage
import com.example.viewmodel.PantryBranch
import com.example.viewmodel.PocketPodViewModel
import com.example.viewmodel.PodScreen
import com.example.viewmodel.ProductivitySubMode
import com.example.viewmodel.ProductivityTab
import com.example.viewmodel.SocialPartyTab
import com.example.widget.LifeProgressWidgetProvider

class MainActivity : FragmentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    if (PodPreferencesRepository.isHideInRecentsSync(this)) {
      window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
    enableEdgeToEdge()
    val vm = ViewModelProvider(this)[PocketPodViewModel::class.java]
    handleWidgetIntent(intent, vm)
    setContent {
      PocketPodApp(viewModel = vm)
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    val vm = ViewModelProvider(this)[PocketPodViewModel::class.java]
    handleWidgetIntent(intent, vm)
  }

  private fun handleWidgetIntent(intent: Intent?, vm: PocketPodViewModel) {
    val target = intent?.getStringExtra(LifeProgressWidgetProvider.EXTRA_OPEN_SCREEN)
    when (target) {
      LifeProgressWidgetProvider.TARGET_LIFE_PROGRESS -> vm.openScreen(PodScreen.LIFE_PROGRESS)
      MedicationReminderScheduler.TARGET_MEDICATION_CARE -> {
        val branchExtra = intent.getStringExtra(MedicationReminderScheduler.EXTRA_HEALTH_BRANCH)
        if (branchExtra == MedicationReminderScheduler.BRANCH_LOVE_CARE) {
          vm.setHealthBranch(HealthBranch.LOVE_CARE)
        } else {
          vm.setHealthBranch(HealthBranch.MEDICATION)
        }
        vm.openScreen(PodScreen.MEDICATION_CARE)
      }
    }
  }
}

@Composable
fun PocketPodApp(viewModel: PocketPodViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val aiState by viewModel.aiState.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val outdoorState by viewModel.outdoorState.collectAsStateWithLifecycle()
  val magnetState by viewModel.magnetState.collectAsStateWithLifecycle()
  val isAppLocked by viewModel.isAppLocked.collectAsStateWithLifecycle()

  val context = LocalContext.current
  LaunchedEffect(settings.privacyLock.enabled, settings.privacyLock.hideInRecents) {
    val window = (context as? FragmentActivity)?.window ?: return@LaunchedEffect
    if (settings.privacyLock.enabled && settings.privacyLock.hideInRecents) {
      window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    } else {
      window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
  }

  val haptics = LocalHapticFeedback.current
  LaunchedEffect(uiState.hapticPulseCounter) {
    if (uiState.hapticPulseCounter > 0L && settings.hapticsEnabled) {
      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner, uiState.currentScreen) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_START -> {
          viewModel.onAppReturnedToForeground()
          if (uiState.currentScreen == PodScreen.OUTDOOR_LAB) {
            viewModel.outdoorManager.startSensors()
            if (viewModel.outdoorManager.checkPermission()) {
              viewModel.outdoorManager.startLocationUpdates()
            }
          } else if (uiState.currentScreen == PodScreen.MAGNET_DETECTOR) {
            viewModel.startMagnetDetection()
          }
        }
        Lifecycle.Event.ON_STOP -> {
          viewModel.onAppMovedToBackground()
          viewModel.outdoorManager.stopLocationUpdates()
          viewModel.outdoorManager.stopSensors()
          viewModel.stopMagnetDetection()
        }
        else -> {}
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  BackHandler(enabled = uiState.currentScreen != PodScreen.MAIN_MENU && !aiState.isOverlayOpen && !isAppLocked) {
    viewModel.goToMainMenu()
  }

  PocketPodTheme(finish = settings.shellFinish) {
    val palette = LocalPodPalette.current
    val density = LocalDensity.current
    val targetBlurPx = with(density) { 20.dp.toPx() }
    val animatedBlurPx by animateFloatAsState(
      targetValue = if (aiState.isOverlayOpen) targetBlurPx else 0f,
      animationSpec = tween(220),
      label = "aiBackdropBlur",
    )

    // Outer root holding blurred app shell + crisp foreground Marmot FAB & frosted AI chat overlay
    Box(modifier = Modifier.fillMaxSize()) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .graphicsLayer {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && animatedBlurPx > 0.5f) {
                renderEffect =
                  RenderEffect.createBlurEffect(
                    animatedBlurPx,
                    animatedBlurPx,
                    Shader.TileMode.CLAMP,
                  ).asComposeRenderEffect()
              }
            }
            .background(
              if (uiState.currentScreen == PodScreen.MAIN_MENU) {
                Brush.verticalGradient(
                  listOf(
                    if (palette.isDarkLcd) palette.lcdBackground else palette.lcdSurface,
                    if (palette.isDarkLcd) palette.lcdBackground else palette.lcdSurface,
                  )
                )
              } else {
                Brush.verticalGradient(listOf(palette.shellTop, palette.shellBottom))
              }
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
      ) {
        Column(modifier = Modifier.fillMaxSize()) {
        // Dynamic header reflecting the exact standalone tool opened from Level-2 menu
        val (headerTitle, headerBadge) =
          when (uiState.currentScreen) {
            PodScreen.MEDICATION_CARE ->
              if (uiState.medication.activeBranch == HealthBranch.LOVE_CARE) "爱心关爱" to "CARE"
              else "用药守护" to "MED"
            PodScreen.PANTRY_CARE ->
              if (uiState.pantry.activeBranch == PantryBranch.RECIPES) "家庭菜谱本" to "RECIPES"
              else "家庭食库" to "PANTRY"
            PodScreen.OUTDOOR_LAB ->
              when (uiState.outdoorPage) {
                OutdoorPage.TELEMETRY -> "坐标海拔" to "GNSS"
                OutdoorPage.COMPASS -> "指南航点" to "COMPASS"
                OutdoorPage.WAYPOINTS -> "位置航点簿" to "POINTS"
                OutdoorPage.ENVIRONMENT -> "气压卫星" to "ENV"
              }
            PodScreen.PRODUCTIVITY ->
              when {
                uiState.productivityTab == ProductivityTab.HEALTH -> "健康律动" to "RHYTHM"
                uiState.productivitySubMode == ProductivitySubMode.FOCUS -> "专注倒计时" to "FOCUS"
                uiState.productivitySubMode == ProductivitySubMode.HISTORY -> "训练记录" to "LOGS"
                else -> "间歇训练" to "HIIT"
              }
            PodScreen.MUSIC_STUDIO ->
              when (uiState.musicSubMode) {
                MusicSubMode.TUNER -> "琴弦调音" to "TUNER"
                MusicSubMode.METRONOME -> "精准节拍器" to "BPM"
              }
            PodScreen.SOCIAL_PARTY ->
              when (uiState.socialParty.activeTab) {
                SocialPartyTab.LED -> "LED 手持弹幕" to "LED"
                SocialPartyTab.DICE -> "摇骰子" to "DICE"
                SocialPartyTab.BOTTLE -> "转瓶指人" to "SPIN"
                SocialPartyTab.BOMB -> "数字炸弹" to "BOMB"
              }
            else -> uiState.currentScreen.title to uiState.currentScreen.badge
          }

        // Airy Full-Bleed Hardware Container
        LcdBezelContainer(
          screenTitle = headerTitle,
          screenBadge = headerBadge,
          showBackButton = uiState.currentScreen != PodScreen.MAIN_MENU,
          onBackClick = { viewModel.goToMainMenu() },
          showSettingsButton = uiState.currentScreen != PodScreen.SETTINGS,
          onSettingsClick = { viewModel.openScreen(PodScreen.SETTINGS) },
          isMetronomeActive = uiState.metronome.isPlaying,
          isTimerActive = uiState.workout.isRunning || uiState.focus.isRunning || uiState.health.isRunning,
          isGpsLocked = outdoorState.hasLocationFix,
          hasUpdateBadge = uiState.appUpdate.hasUpdateBadge,
          modifier = Modifier.fillMaxSize(),
        ) {
          AnimatedContent(
            targetState = uiState.currentScreen,
            transitionSpec = {
              fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140))
            },
            label = "podScreenTransition",
          ) { screen ->
            when (screen) {
              PodScreen.MAIN_MENU ->
                MarmotMinimalHomeScreen(
                  uiState = uiState,
                  outdoorState = outdoorState,
                  settings = settings,
                  onOpenScreen = viewModel::openScreen,
                  onUpdateMotto = viewModel::setHomeMotto,
                  onOpenOutdoorPage = { page ->
                    viewModel.setOutdoorPage(page)
                    viewModel.openScreen(PodScreen.OUTDOOR_LAB)
                  },
                  onOpenHealthBranch = { branch ->
                    viewModel.setHealthBranch(branch)
                    viewModel.openScreen(PodScreen.MEDICATION_CARE)
                  },
                  onOpenPantryBranch = { branch ->
                    viewModel.setPantryBranch(branch)
                    viewModel.openScreen(PodScreen.PANTRY_CARE)
                  },
                  onOpenMusicSubMode = { subMode ->
                    viewModel.setMusicSubMode(subMode)
                    viewModel.openScreen(PodScreen.MUSIC_STUDIO)
                  },
                  onOpenProductivity = { tab, subMode ->
                    viewModel.setProductivityTab(tab)
                    viewModel.setProductivitySubMode(subMode)
                    viewModel.openScreen(PodScreen.PRODUCTIVITY)
                  },
                  onOpenSocialTab = { socialTab ->
                    viewModel.setSocialTab(socialTab)
                    viewModel.openScreen(PodScreen.SOCIAL_PARTY)
                  },
                  onOpenAiWithPrompt = viewModel::openAiWithOptionalPrompt,
                  onOpenAiVoice = viewModel::openAiVoiceImmediately,
                  activeCategoryName = uiState.activeHomeCategory,
                  onSelectCategoryName = viewModel::selectHomeCategory,
                )
              PodScreen.MUSIC_STUDIO ->
                MusicStudioScreen(
                  subMode = uiState.musicSubMode,
                  tunerState = uiState.tuner,
                  metronomeState = uiState.metronome,
                  a4RefHz = settings.a4ReferenceHz,
                  onSelectSubMode = viewModel::setMusicSubMode,
                  onSelectInstrument = viewModel::setTunerInstrument,
                  onSelectString = viewModel::selectTunerString,
                  onPluckSelected = {
                    val str = uiState.tuner.selectedString
                    if (str != null) {
                      viewModel.pluckString(str)
                    } else {
                      viewModel.onWheelCenter()
                    }
                  },
                  onMicPermissionChanged = viewModel::onMicPermissionChanged,
                  onToggleMic = viewModel::toggleMicListening,
                  onAdjustBpm = { delta ->
                    viewModel.setMetronomeBpm(uiState.metronome.bpm + delta)
                  },
                  onSelectTimeSignature = viewModel::setTimeSignature,
                  onToggleMetronome = viewModel::toggleMetronome,
                  onTapTempo = viewModel::tapTempo,
                )
              PodScreen.OUTDOOR_LAB ->
                OutdoorLabScreen(
                  page = uiState.outdoorPage,
                  telemetry = outdoorState,
                  waypoints = uiState.locationWaypoints,
                  onSelectPage = viewModel::setOutdoorPage,
                  onLocationPermissionChanged = viewModel::onLocationPermissionChanged,
                  onToggleWaypoint = {
                    if (outdoorState.pinnedWaypoint == null) {
                      viewModel.outdoorManager.pinCurrentWaypoint()
                    } else {
                      viewModel.outdoorManager.clearWaypoint()
                    }
                  },
                  onToggleGpsTracking = {
                    if (outdoorState.isTrackingGps) {
                      viewModel.outdoorManager.stopLocationUpdates()
                    } else if (viewModel.outdoorManager.checkPermission()) {
                      viewModel.outdoorManager.startLocationUpdates()
                    }
                  },
                  onSaveWaypoint = viewModel::saveLocationWaypoint,
                  onDeleteWaypoint = viewModel::deleteLocationWaypoint,
                  onPinAsTarget = viewModel::pinWaypointAsCompassTarget,
                )
              PodScreen.PRODUCTIVITY ->
                ProductivityScreen(
                  tab = uiState.productivityTab,
                  subMode = uiState.productivitySubMode,
                  workout = uiState.workout,
                  focus = uiState.focus,
                  health = uiState.health,
                  onSelectTab = viewModel::setProductivityTab,
                  onSelectSubMode = viewModel::setProductivitySubMode,
                  onSelectWorkoutField = viewModel::selectWorkoutEditField,
                  onAdjustWorkoutField = viewModel::adjustWorkoutField,
                  onAdjustSpecificField = viewModel::adjustSpecificWorkoutField,
                  onApplyWorkoutPreset = viewModel::applyWorkoutPreset,
                  onApplyWorkoutPlan = viewModel::applyWorkoutPlan,
                  onSaveWorkoutPlan = viewModel::saveCurrentWorkoutPlan,
                  onDeleteWorkoutPlan = viewModel::deleteWorkoutPlan,
                  onClearWorkoutHistory = viewModel::clearWorkoutRecords,
                  onToggleWorkout = viewModel::toggleWorkoutTimer,
                  onResetWorkout = viewModel::resetWorkoutTimer,
                  onSetFocusMinutes = viewModel::setFocusMinutes,
                  onToggleFocus = viewModel::toggleFocusTimer,
                  onResetFocus = viewModel::resetFocusTimer,
                  onToggleHealth = viewModel::toggleHealthTimer,
                  onResetHealth = viewModel::resetHealthTimer,
                )
              PodScreen.AR_MEASURE ->
                ArMeasureScreen(
                  onBackToMenu = viewModel::goToMainMenu,
                )
              PodScreen.MAGNET_DETECTOR ->
                MagneticDetectorScreen(
                  state = magnetState,
                  onCalibrateBaseline = viewModel.magnetManager::calibrateBaseline,
                  onResetPeak = viewModel.magnetManager::resetPeak,
                  onThresholdChange = viewModel.magnetManager::setThresholdUt,
                  onToggleAudio = viewModel.magnetManager::toggleAudioFeedback,
                  onToggleHaptic = viewModel.magnetManager::toggleHapticFeedback,
                )
              PodScreen.CAR_CARE ->
                CarCareScreen(
                  state = uiState.carCare,
                  onSelectTab = viewModel::setCarCareTab,
                  onSelectVehicle = viewModel::selectCarVehicle,
                  onSaveVehicle = viewModel::saveCarVehicle,
                  onUpdateOdometer = viewModel::updateCarOdometer,
                  onUpdateVehiclePhoto = viewModel::updateCarPhoto,
                  onDeleteVehicle = viewModel::deleteCarVehicle,
                  onSaveLog = viewModel::saveCarMaintenanceLog,
                  onDeleteLog = viewModel::deleteCarMaintenanceLog,
                )
              PodScreen.MEDICATION_CARE ->
                MedicationScreen(
                  state = uiState.medication,
                  onSelectBranch = viewModel::setHealthBranch,
                  onSelectTab = viewModel::setMedicationTab,
                  onSelectProfile = viewModel::selectMedicationProfile,
                  onSaveProfile = viewModel::saveMedicationProfile,
                  onDeleteProfile = viewModel::deleteMedicationProfile,
                  onSavePlan = viewModel::saveMedicationPlan,
                  onTogglePlanEnabled = viewModel::setMedicationPlanEnabled,
                  onRestockPlan = viewModel::restockMedicationPlan,
                  onDeletePlan = viewModel::deleteMedicationPlan,
                  onRecordDose = viewModel::recordMedicationDose,
                  onUndoDoseLog = viewModel::undoMedicationDoseLog,
                  onDeleteLog = viewModel::deleteMedicationLog,
                  onSaveCareItem = viewModel::saveCareItem,
                  onToggleCareItemEnabled = viewModel::setCareItemEnabled,
                  onDeleteCareItem = viewModel::deleteCareItem,
                  onRecordCareCheckIn = viewModel::recordCareCheckIn,
                  onDeleteCareRecord = viewModel::deleteCareRecord,
                )
              PodScreen.PANTRY_CARE ->
                PantryScreen(
                  state = uiState.pantry,
                  onSelectBranch = viewModel::setPantryBranch,
                  onSaveItem = viewModel::savePantryItem,
                  onAdjustQuantity = viewModel::adjustPantryItemQuantity,
                  onDeleteItem = viewModel::deletePantryItem,
                  onSaveRecipe = viewModel::saveFamilyRecipe,
                  onToggleRecipeFavorite = viewModel::toggleRecipeFavorite,
                  onMarkRecipeCooked = viewModel::markRecipeCooked,
                  onDeleteRecipe = viewModel::deleteFamilyRecipe,
                  onOpenAiVoice = viewModel::openAiWithOptionalPrompt,
                )
              PodScreen.LAN_TRANSFER ->
                LanTransferScreen(
                  state = uiState.lanTransfer,
                  onSelectMode = viewModel::setLanTransferMode,
                  onAddUris = viewModel::addLanShareUris,
                  onRemoveFile = viewModel::removeLanShareFile,
                  onClearFiles = viewModel::clearLanShareFiles,
                  onToggleServer = viewModel::toggleLanServer,
                  onRefreshNetwork = viewModel::refreshLanNetwork,
                  onEnterScreen = viewModel::enterLanTransferScreen,
                  onLeaveScreen = viewModel::leaveLanTransferScreen,
                  onSendToPeer = viewModel::sendLanFilesToPeer,
                  onClearTransfers = viewModel::clearLanTransfers,
                )
              PodScreen.SOCIAL_PARTY ->
                SocialPartyScreen(
                  state = uiState.socialParty,
                  ledConfig = settings.ledConfig,
                  onSelectTab = viewModel::setSocialTab,
                  onUpdateLedConfig = viewModel::saveLedMarqueeConfig,
                  onLaunchLedFullscreen = { viewModel.setLedFullscreen(true) },
                  onSetDiceCount = viewModel::setDiceCount,
                  onToggleDiceStealth = viewModel::toggleDiceStealth,
                  onRevealDice = viewModel::revealDice,
                  onRollDice = viewModel::rollDice,
                  onSpinBottle = viewModel::spinBottle,
                  onResetBomb = viewModel::resetNumberBomb,
                  onSubmitBombGuess = viewModel::submitBombGuess,
                )
              PodScreen.LIFE_PROGRESS ->
                LifeProgressScreen(
                  config = settings.lifeConfig,
                  onSaveConfig = viewModel::saveLifeProgressConfig,
                )
              PodScreen.SETTINGS ->
                PodSettingsScreen(
                  selectedIndex = uiState.settingsIndex,
                  settings = settings,
                  aiState = aiState,
                  onSelectIndex = viewModel::selectSettingsIndex,
                  onSetShellFinish = viewModel::setShellFinish,
                  onToggleClickSound = viewModel::toggleWheelClickSound,
                  onToggleHaptics = viewModel::toggleHaptics,
                  onAdjustA4 = viewModel::adjustA4Pitch,
                  onSaveAiConfig = viewModel::saveAiConfig,
                  onClearAiKey = viewModel::clearAiApiKey,
                  onTestAiConnection = viewModel::testAiConnection,
                  onSavePrivacyLockConfig = viewModel::savePrivacyLockConfig,
                  onSavePrivacyPasscode = viewModel::savePrivacyPasscode,
                  onClearPrivacyPasscode = viewModel::clearPrivacyPasscode,
                  onVerifyPrivacyPasscode = viewModel::verifyPrivacyPasscode,
                  onSetAuthPromptInFlight = viewModel::setAuthPromptInFlight,
                  onLockNow = viewModel::lockAppNow,
                  appUpdateState = uiState.appUpdate,
                  onCheckUpdateNow = viewModel::checkForAppUpdateNow,
                  onSetUpdateAutoCheck = viewModel::setAppUpdateAutoCheck,
                  onSaveUpdateRepoSlug = viewModel::saveAppUpdateRepoSlug,
                  onClearSkippedUpdateTag = viewModel::clearSkippedAppUpdateVersion,
                  onShowUpdateAvailableDialog = viewModel::showAppUpdateDialog,
                )
            }
          }
        }
      }
      }

      if (uiState.socialParty.isLedFullscreen) {
        FullscreenLedMarqueeOverlay(
          config = settings.ledConfig,
          onUpdateConfig = viewModel::saveLedMarqueeConfig,
          onExit = { viewModel.setLedFullscreen(false) },
        )
      }

      // Three-Stage Hardware Command Dock (shown on main sub-tools; hidden on clean minimal home)
      val showFloatingDock =
        !aiState.isOverlayOpen &&
          !uiState.socialParty.isLedFullscreen &&
          (uiState.currentScreen == PodScreen.OUTDOOR_LAB ||
            uiState.currentScreen == PodScreen.MUSIC_STUDIO ||
            uiState.currentScreen == PodScreen.LIFE_PROGRESS ||
            uiState.currentScreen == PodScreen.PANTRY_CARE ||
            uiState.currentScreen == PodScreen.MEDICATION_CARE ||
            uiState.currentScreen == PodScreen.CAR_CARE)

      AnimatedVisibility(
        visible = showFloatingDock,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(140)),
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(bottom = 12.dp),
      ) {
        TactileFloatingNavBar(
          currentScreen = uiState.currentScreen,
          homeViewMode = uiState.homeViewMode,
          onSelectHomeMode = viewModel::setHomeViewMode,
          onOpenAi = { viewModel.setAiOverlayOpen(true) },
          onOpenAiVoice = { viewModel.openAiVoiceImmediately() },
          onNavigate = { target ->
            if (target == PodScreen.MAIN_MENU) {
              viewModel.selectHomeCategory(null)
            }
            viewModel.openScreen(target)
          },
        )
      }

      // Secondary corner AI trigger ONLY on full-screen/sub-tools without the dock (and NOT on minimal home)
      AnimatedVisibility(
        visible =
          !aiState.isOverlayOpen &&
            !uiState.socialParty.isLedFullscreen &&
            !showFloatingDock &&
            uiState.currentScreen != PodScreen.MAIN_MENU,
        enter = scaleIn(tween(180)) + fadeIn(tween(180)),
        exit = scaleOut(tween(140)) + fadeOut(tween(140)),
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(end = 16.dp, bottom = 18.dp),
      ) {
        MarmotAiFloatingButton(
          onClick = { viewModel.setAiOverlayOpen(true) },
        )
      }

      // Foreground Frosted Glass Chat Dialog
      MarmotAiGlassChatOverlay(
        visible = aiState.isOverlayOpen,
        aiState = aiState,
        onClose = { viewModel.setAiOverlayOpen(false) },
        onOpenSettings = {
          viewModel.setAiOverlayOpen(false)
          viewModel.openScreen(PodScreen.SETTINGS)
        },
        onSendMessage = viewModel::sendAiPrompt,
        onClearHistory = viewModel::clearAiChatHistory,
        onJumpToScreen = { targetScreen ->
          viewModel.setAiOverlayOpen(false)
          viewModel.openScreen(targetScreen)
        },
        onConfirmDraft = viewModel::confirmAiDraft,
        onCancelDraft = viewModel::cancelAiDraft,
        onUpdateDraft = viewModel::updateAiDraftPayload,
      )

      // GitHub Release Update Reminder Dialog (hidden while privacy lock is active)
      val availableRelease = uiState.appUpdate.availableRelease
      if (uiState.appUpdate.showUpdateDialog && availableRelease != null && !isAppLocked) {
        com.example.ui.components.AppUpdateAvailableDialog(
          currentVersionName = uiState.appUpdate.currentVersionName,
          release = availableRelease,
          onDismiss = viewModel::dismissAppUpdateDialog,
          onSkipVersion = viewModel::skipAppUpdateVersion,
        )
      }

      // Topmost Privacy Lock Shield (covers dock, FAB, AI overlay & all app screens)
      AnimatedVisibility(
        visible = isAppLocked,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(180)),
      ) {
        PrivacyLockOverlay(
          config = settings.privacyLock,
          onUnlockSuccess = viewModel::unlockApp,
          onVerifyPin = viewModel::verifyPrivacyPasscode,
          onSetPromptInFlight = viewModel::setAuthPromptInFlight,
          onMoveToBackground = {
            (context as? FragmentActivity)?.moveTaskToBack(true)
          },
        )
      }
    }
  }
}
