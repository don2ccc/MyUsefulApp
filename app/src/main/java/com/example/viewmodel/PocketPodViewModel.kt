package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.ai.AiChatMessage
import com.example.ai.AiChatRole
import com.example.ai.AiChatUiState
import com.example.ai.AiDraftPayload
import com.example.ai.AiDraftStatus
import com.example.ai.AiProviderType
import com.example.ai.MarmotAiClient
import com.example.ai.SecureAiKeyVault
import com.example.audio.MusicTheory
import com.example.audio.PitchDetector
import com.example.audio.PitchReading
import com.example.audio.PodAudioEngine
import com.example.audio.TimerCue
import com.example.data.CarCareDatabase
import com.example.data.CarCareRepository
import com.example.data.CarMaintenanceLogEntity
import com.example.data.CarPhotoStorage
import com.example.data.CareItemEntity
import com.example.data.CarePhotoStorage
import com.example.data.CareRecordEntity
import com.example.data.FamilyRecipeEntity
import com.example.data.FoodCatalog
import com.example.data.LifeProgressConfig
import com.example.data.LocationWaypointRecord
import com.example.data.LoveCareMath
import com.example.data.MedicationAnalytics
import com.example.data.MedicationDatabase
import com.example.data.MedicationIntakeLogEntity
import com.example.data.MedicationIntakeStatus
import com.example.data.MedicationPlanEntity
import com.example.data.MedicationProfileEntity
import com.example.data.MedicationRepository
import com.example.data.PantryDatabase
import com.example.data.PantryItemEntity
import com.example.data.PantryMath
import com.example.data.PantryPhotoStorage
import com.example.data.PantryRepository
import com.example.data.PodPreferencesRepository
import com.example.data.PodSettingsState
import com.example.data.VehicleEntity
import com.example.data.WorkoutPlan
import com.example.data.WorkoutRecord
import com.example.medication.MedicationReminderScheduler
import com.example.security.PrivacyAuthMode
import com.example.security.PrivacyLockConfig
import com.example.security.PrivacyLockTimeout
import com.example.sensors.MagneticDetectorManager
import com.example.sensors.MagneticDetectorState
import com.example.sensors.MagneticFieldMath
import com.example.sensors.OutdoorTelemetryManager
import com.example.sensors.OutdoorTelemetryState
import com.example.social.BombGuessOutcome
import com.example.social.LedMarqueeConfig
import com.example.social.SocialPartyMath
import com.example.transfer.LanDirectSender
import com.example.transfer.LanDiscoveryBeacon
import com.example.transfer.LanPeerDevice
import com.example.transfer.LanTransferCallbacks
import com.example.transfer.LanTransferMode
import com.example.transfer.LanTransferServer
import com.example.transfer.LanTransferUiState
import com.example.transfer.LanTransferUtils
import com.example.transfer.TransferLogItem
import com.example.transfer.TransferStatus
import com.example.transfer.resolveShareableFile
import com.example.ui.theme.ShellFinish
import com.example.update.AppUpdateChecker
import com.example.update.AppUpdateUiState
import com.example.update.AppUpdateUtils
import com.example.update.UpdateCheckStatus
import com.example.widget.LifeProgressWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class PodScreen(val title: String, val badge: String) {
  MAIN_MENU("Marmot Kit", "OS 2.6"),
  MUSIC_STUDIO("音乐助手", "AUDIO"),
  OUTDOOR_LAB("户外助手", "GNSS"),
  PRODUCTIVITY("锻炼助手", "WORKOUT"),
  AR_MEASURE("AR 测距仪", "AR"),
  MAGNET_DETECTOR("磁场探测", "MAG"),
  CAR_CARE("爱车养护", "AUTO"),
  MEDICATION_CARE("健康助手", "CARE"),
  PANTRY_CARE("家庭食库", "FOOD"),
  LAN_TRANSFER("口袋快传", "LAN"),
  SOCIAL_PARTY("社交场合", "PARTY"),
  LIFE_PROGRESS("人生进度", "LIFE"),
  SETTINGS("机身设置", "SETUP"),
}

enum class HomeViewMode(val label: String) {
  TODAY("今天"),
  TOOLS("工具"),
}

enum class MusicSubMode(val label: String) {
  TUNER("琴弦调音"),
  METRONOME("节拍器"),
}

enum class TunerInstrument(val label: String, val shortLabel: String) {
  GUITAR("标准吉他", "GUITAR"),
  UKULELE("尤克里里", "UKULELE"),
  CHROMATIC("半音阶", "CHROMATIC"),
}

enum class TimeSignature(val label: String, val beats: Int) {
  FOUR_FOUR("4/4", 4),
  THREE_FOUR("3/4", 3),
  TWO_FOUR("2/4", 2),
  SIX_EIGHT("6/8", 6),
}

enum class OutdoorPage(val label: String) {
  TELEMETRY("坐标海拔"),
  COMPASS("指南航点"),
  WAYPOINTS("位置航点簿"),
  ENVIRONMENT("气压卫星"),
}

enum class ProductivityTab(val label: String) {
  TIMER("效率计时"),
  HEALTH("健康训练"),
}

enum class ProductivitySubMode(val label: String) {
  WORKOUT("锻炼间隔"),
  FOCUS("专注倒计时"),
  HISTORY("训练记录"),
}

enum class HealthRhythmPhase(val actionLabel: String, val subtitle: String) {
  IDLE("准备就绪", "随时随地 隐形锻炼"),
  SQUEEZE("收缩 (紧绷)", "向上收紧核心发力"),
  RELAX("放松 (舒缓)", "缓慢呼气自然放松"),
  COMPLETED("训练完成", "挑战成功！健康+1"),
}

data class HealthTimerUiState(
  val totalDurationSeconds: Int = 120,
  val remainingSeconds: Int = 120,
  val isRunning: Boolean = false,
  val phase: HealthRhythmPhase = HealthRhythmPhase.IDLE,
  val actionRemainingSeconds: Int = 4,
  val currentStageName: String = "预热律动",
  val motivationalText: String = "吸气准备，随圆环律动隐形锻炼...",
  val isCompleted: Boolean = false,
)

enum class WorkoutPhase(val label: String) {
  IDLE("准备就绪"),
  PREP("预备"),
  WORK("训练中"),
  REST("休息恢复"),
  COMPLETED("训练完成"),
}

enum class WorkoutEditField(val label: String) {
  WORK("训练"),
  REST("休息"),
  ROUNDS("组数"),
}

data class TunerUiState(
  val instrument: TunerInstrument = TunerInstrument.GUITAR,
  val selectedStringIndex: Int = 0,
  val isMicListening: Boolean = false,
  val hasMicPermission: Boolean = false,
  val reading: PitchReading = PitchReading(null, "--", null, 0f, 0f, false),
  val targetStringCents: Float? = null,
) {
  val activeStrings: List<MusicTheory.InstrumentString>
    get() =
      when (instrument) {
        TunerInstrument.GUITAR -> MusicTheory.GUITAR_STANDARD
        TunerInstrument.UKULELE -> MusicTheory.UKULELE_STANDARD
        TunerInstrument.CHROMATIC -> emptyList()
      }

  val selectedString: MusicTheory.InstrumentString?
    get() = activeStrings.getOrNull(selectedStringIndex)
}

data class MetronomeUiState(
  val bpm: Int = 108,
  val isPlaying: Boolean = false,
  val timeSignature: TimeSignature = TimeSignature.FOUR_FOUR,
  val currentBeat: Int = 0,
)

data class WorkoutTimerUiState(
  val workSeconds: Int = 45,
  val restSeconds: Int = 15,
  val totalRounds: Int = 6,
  val currentRound: Int = 1,
  val phase: WorkoutPhase = WorkoutPhase.IDLE,
  val remainingSeconds: Int = 45,
  val isRunning: Boolean = false,
  val editField: WorkoutEditField = WorkoutEditField.WORK,
  val totalElapsedSeconds: Int = 0,
  val currentPlanName: String = "45s/15s 6组",
  val customPlans: List<WorkoutPlan> = emptyList(),
  val workoutRecords: List<WorkoutRecord> = emptyList(),
)

data class FocusTimerUiState(
  val durationMinutes: Int = 25,
  val remainingSeconds: Int = 25 * 60,
  val isRunning: Boolean = false,
  val isCompleted: Boolean = false,
)

enum class CarCareTab(val label: String) {
  RADAR("保养雷达"),
  LOGS("维保档案"),
  EXPENSES("账单备忘"),
}

data class CarCareUiState(
  val activeTab: CarCareTab = CarCareTab.RADAR,
  val vehicles: List<VehicleEntity> = emptyList(),
  val selectedVehicleId: Long? = null,
  val logs: List<CarMaintenanceLogEntity> = emptyList(),
) {
  val selectedVehicle: VehicleEntity?
    get() = vehicles.firstOrNull { it.id == selectedVehicleId } ?: vehicles.firstOrNull()
}

enum class HealthBranch(val label: String) {
  MEDICATION("用药守护"),
  LOVE_CARE("爱心关爱"),
}

enum class MedicationTab(val label: String) {
  TODAY("今日打卡"),
  REPORT("用药报表"),
  PROFILE("用药档案"),
}

data class MedicationUiState(
  val activeBranch: HealthBranch = HealthBranch.MEDICATION,
  val activeTab: MedicationTab = MedicationTab.TODAY,
  val profiles: List<MedicationProfileEntity> = emptyList(),
  val selectedProfileId: Long? = null,
  val plans: List<MedicationPlanEntity> = emptyList(),
  val logs: List<MedicationIntakeLogEntity> = emptyList(),
  val careItems: List<CareItemEntity> = emptyList(),
  val careRecords: List<CareRecordEntity> = emptyList(),
) {
  val selectedProfile: MedicationProfileEntity?
    get() = profiles.firstOrNull { it.id == selectedProfileId } ?: profiles.firstOrNull()
}

enum class PantryBranch(val label: String) {
  INVENTORY("冰箱库存"),
  RECIPES("家庭菜谱"),
}

data class PantryUiState(
  val activeBranch: PantryBranch = PantryBranch.INVENTORY,
  val items: List<PantryItemEntity> = emptyList(),
  val recipes: List<FamilyRecipeEntity> = emptyList(),
)

enum class SocialPartyTab(val label: String) {
  LED("弹幕"),
  DICE("骰子"),
  BOTTLE("转瓶"),
  BOMB("炸弹"),
}

data class SocialPartyUiState(
  val activeTab: SocialPartyTab = SocialPartyTab.LED,
  val isLedFullscreen: Boolean = false,
  val diceCount: Int = 2,
  val diceValues: List<Int> = listOf(6, 1),
  val isRollingDice: Boolean = false,
  val diceStealthCovered: Boolean = false,
  val isDiceHidden: Boolean = false,
  val diceHistory: List<List<Int>> = emptyList(),
  val bottleTargetAngle: Float = 0f,
  val bottleSpinCount: Int = 0,
  val bombMaxPreset: Int = 100,
  val bombSecret: Int = SocialPartyMath.pickBombNumber(1, 100),
  val bombMinBound: Int = 1,
  val bombMaxBound: Int = 100,
  val bombAttempts: Int = 0,
  val bombHitNumber: Int? = null,
  val bombStatusHint: String = "轮流输入区间内的数字，避开隐藏炸弹",
)

data class PodMainUiState(
  val currentScreen: PodScreen = PodScreen.MAIN_MENU,
  val homeViewMode: HomeViewMode = HomeViewMode.TODAY,
  val activeHomeCategory: String? = null,
  val mainMenuIndex: Int = 0,
  val settingsIndex: Int = 0,
  val musicSubMode: MusicSubMode = MusicSubMode.TUNER,
  val outdoorPage: OutdoorPage = OutdoorPage.TELEMETRY,
  val productivityTab: ProductivityTab = ProductivityTab.TIMER,
  val productivitySubMode: ProductivitySubMode = ProductivitySubMode.WORKOUT,
  val tuner: TunerUiState = TunerUiState(),
  val metronome: MetronomeUiState = MetronomeUiState(),
  val workout: WorkoutTimerUiState = WorkoutTimerUiState(),
  val focus: FocusTimerUiState = FocusTimerUiState(),
  val health: HealthTimerUiState = HealthTimerUiState(),
  val locationWaypoints: List<LocationWaypointRecord> = emptyList(),
  val carCare: CarCareUiState = CarCareUiState(),
  val medication: MedicationUiState = MedicationUiState(),
  val pantry: PantryUiState = PantryUiState(),
  val lanTransfer: LanTransferUiState = LanTransferUiState(),
  val socialParty: SocialPartyUiState = SocialPartyUiState(),
  val appUpdate: AppUpdateUiState =
    AppUpdateUiState(
      currentVersionName = BuildConfig.VERSION_NAME,
      currentVersionCode = BuildConfig.VERSION_CODE.toLong(),
    ),
  val hapticPulseCounter: Long = 0L,
)

class PocketPodViewModel(application: Application) : AndroidViewModel(application) {
  private val prefsRepo = PodPreferencesRepository(application)
  private val carCareRepo = CarCareRepository(CarCareDatabase.getInstance(application).carCareDao())
  private val medicationRepo = MedicationRepository(MedicationDatabase.getInstance(application).medicationDao())
  private val pantryRepo = PantryRepository(PantryDatabase.getInstance(application).pantryDao())
  private val aiKeyVault = SecureAiKeyVault(application)
  private val aiClient = MarmotAiClient()
  private val updateChecker = AppUpdateChecker()
  private val audioEngine = PodAudioEngine()
  private val pitchDetector = PitchDetector()
  val outdoorManager = OutdoorTelemetryManager(application)
  val magnetManager = MagneticDetectorManager(application)

  private val initialPrivacyEnabled = PodPreferencesRepository.isPrivacyLockEnabledSync(application)
  private val initialHideInRecents = PodPreferencesRepository.isHideInRecentsSync(application)

  val settings: StateFlow<PodSettingsState> =
    prefsRepo.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue =
        PodSettingsState(
          privacyLock =
            PrivacyLockConfig(
              enabled = initialPrivacyEnabled,
              hideInRecents = initialHideInRecents,
            )
        ),
    )

  private val _isAppLocked = MutableStateFlow(initialPrivacyEnabled)
  val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

  private var isAuthPromptInFlight = false
  private var lastBackgroundedAtElapsedMs: Long? = null

  val outdoorState: StateFlow<OutdoorTelemetryState> = outdoorManager.state
  val magnetState: StateFlow<MagneticDetectorState> = magnetManager.state

  private val _uiState = MutableStateFlow(PodMainUiState())
  val uiState: StateFlow<PodMainUiState> = _uiState.asStateFlow()

  private val _aiState = MutableStateFlow(AiChatUiState(vault = aiKeyVault.readSnapshot()))
  val aiState: StateFlow<AiChatUiState> = _aiState.asStateFlow()

  private var micJob: Job? = null
  private var metronomeJob: Job? = null
  private var workoutJob: Job? = null
  private var focusJob: Job? = null
  private var healthJob: Job? = null
  private var magnetFeedbackJob: Job? = null
  private var diceRollJob: Job? = null
  private var aiSendJob: Job? = null
  private var tapTimestamps = ArrayDeque<Long>()

  init {
    viewModelScope.launch {
      settings.collect { st ->
        _uiState.update { ui ->
          val updatedWorkout =
            if (ui.workout.phase == WorkoutPhase.IDLE && !ui.workout.isRunning) {
              ui.workout.copy(
                workSeconds = st.workoutWorkSeconds,
                restSeconds = st.workoutRestSeconds,
                totalRounds = st.workoutRounds,
                remainingSeconds = st.workoutWorkSeconds,
              )
            } else ui.workout
          val updatedFocus =
            if (!ui.focus.isRunning && !ui.focus.isCompleted && ui.focus.remainingSeconds == ui.focus.durationMinutes * 60) {
              ui.focus.copy(
                durationMinutes = st.focusMinutes,
                remainingSeconds = st.focusMinutes * 60,
              )
            } else ui.focus
          ui.copy(workout = updatedWorkout, focus = updatedFocus)
        }
      }
    }
    viewModelScope.launch {
      prefsRepo.customPlansFlow.collect { customList ->
        _uiState.update { ui ->
          ui.copy(workout = ui.workout.copy(customPlans = customList))
        }
      }
    }
    viewModelScope.launch {
      prefsRepo.workoutRecordsFlow.collect { recordsList ->
        _uiState.update { ui ->
          ui.copy(workout = ui.workout.copy(workoutRecords = recordsList))
        }
      }
    }
    viewModelScope.launch {
      prefsRepo.locationWaypointsFlow.collect { waypointsList ->
        _uiState.update { ui ->
          ui.copy(locationWaypoints = waypointsList)
        }
      }
    }
    viewModelScope.launch {
      carCareRepo.vehiclesFlow.collect { vehiclesList ->
        _uiState.update { ui ->
          val nextSelectedId =
            ui.carCare.selectedVehicleId?.takeIf { id -> vehiclesList.any { it.id == id } }
              ?: vehiclesList.firstOrNull()?.id
          ui.copy(
            carCare = ui.carCare.copy(vehicles = vehiclesList, selectedVehicleId = nextSelectedId)
          )
        }
      }
    }
    viewModelScope.launch {
      carCareRepo.allLogsFlow.collect { logsList ->
        _uiState.update { ui ->
          ui.copy(carCare = ui.carCare.copy(logs = logsList))
        }
      }
    }
    viewModelScope.launch {
      medicationRepo.profilesFlow.collect { profilesList ->
        _uiState.update { ui ->
          val nextSelectedId =
            ui.medication.selectedProfileId?.takeIf { id -> profilesList.any { it.id == id } }
              ?: profilesList.firstOrNull()?.id
          ui.copy(
            medication = ui.medication.copy(profiles = profilesList, selectedProfileId = nextSelectedId)
          )
        }
      }
    }
    viewModelScope.launch {
      medicationRepo.allPlansFlow.collect { plansList ->
        _uiState.update { ui ->
          ui.copy(medication = ui.medication.copy(plans = plansList))
        }
      }
    }
    viewModelScope.launch {
      medicationRepo.allLogsFlow.collect { logsList ->
        _uiState.update { ui ->
          ui.copy(medication = ui.medication.copy(logs = logsList))
        }
      }
    }
    viewModelScope.launch {
      medicationRepo.careItemsFlow.collect { itemsList ->
        _uiState.update { ui ->
          ui.copy(medication = ui.medication.copy(careItems = itemsList))
        }
      }
    }
    viewModelScope.launch {
      medicationRepo.careRecordsFlow.collect { recordsList ->
        _uiState.update { ui ->
          ui.copy(medication = ui.medication.copy(careRecords = recordsList))
        }
      }
    }
    viewModelScope.launch {
      pantryRepo.pantryItemsFlow.collect { list ->
        _uiState.update { ui ->
          ui.copy(pantry = ui.pantry.copy(items = list))
        }
      }
    }
    viewModelScope.launch {
      pantryRepo.recipesFlow.collect { list ->
        _uiState.update { ui ->
          ui.copy(pantry = ui.pantry.copy(recipes = list))
        }
      }
    }
    outdoorManager.checkPermission()
    viewModelScope.launch {
      delay(1800L)
      maybeAutoCheckForAppUpdate()
    }
  }

  private fun triggerFeedback() {
    if (settings.value.wheelClickSound) {
      audioEngine.playWheelClick()
    }
    if (settings.value.hapticsEnabled) {
      _uiState.update { it.copy(hapticPulseCounter = it.hapticPulseCounter + 1) }
    }
  }

  // --- Navigation ---

  fun openScreen(screen: PodScreen) {
    triggerFeedback()
    _uiState.update { it.copy(currentScreen = screen) }
    if (screen == PodScreen.OUTDOOR_LAB) {
      outdoorManager.startSensors()
      if (outdoorManager.checkPermission()) {
        outdoorManager.startLocationUpdates()
      }
    }
    if (screen == PodScreen.MAGNET_DETECTOR) {
      startMagnetDetection()
    } else {
      stopMagnetDetection()
    }
  }

  fun goToMainMenu() {
    triggerFeedback()
    stopMagnetDetection()
    _uiState.update { it.copy(currentScreen = PodScreen.MAIN_MENU) }
  }

  fun selectHomeCategory(categoryName: String?) {
    _uiState.update { it.copy(activeHomeCategory = categoryName) }
  }

  fun startMagnetDetection() {
    magnetManager.startScanning()
    if (magnetFeedbackJob?.isActive == true) return
    magnetFeedbackJob =
      viewModelScope.launch {
        while (isActive) {
          val st = magnetState.value
          if (st.hasSensor && st.isScanning && !st.isCalibrating) {
            val intervalMs = MagneticFieldMath.computeGeigerIntervalMs(st.deltaUt, st.thresholdUt)
            if (intervalMs != null) {
              val intensity = ((st.deltaUt - st.thresholdUt * 0.5f) / (st.thresholdUt * 3f)).coerceIn(0f, 1f)
              if (st.audioFeedbackEnabled) {
                audioEngine.playGeigerTick(intensity)
              }
              if (st.hapticFeedbackEnabled && settings.value.hapticsEnabled) {
                _uiState.update { it.copy(hapticPulseCounter = it.hapticPulseCounter + 1) }
              }
              delay(intervalMs)
            } else {
              delay(90L)
            }
          } else {
            delay(120L)
          }
        }
      }
  }

  fun stopMagnetDetection() {
    magnetFeedbackJob?.cancel()
    magnetFeedbackJob = null
    magnetManager.stopScanning()
  }

  fun selectMainMenuIndex(index: Int) {
    val clamped = index.coerceIn(0, 7)
    if (clamped != _uiState.value.mainMenuIndex) {
      triggerFeedback()
      _uiState.update { it.copy(mainMenuIndex = clamped) }
    }
  }

  // --- Click Wheel Hardware Events ---

  fun onWheelStep(delta: Int) {
    if (delta == 0) return
    val state = _uiState.value
    when (state.currentScreen) {
      PodScreen.MAIN_MENU -> {
        val next = (state.mainMenuIndex + delta).coerceIn(0, 7)
        if (next != state.mainMenuIndex) {
          triggerFeedback()
          _uiState.update { it.copy(mainMenuIndex = next) }
        }
      }
      PodScreen.MUSIC_STUDIO -> {
        when (state.musicSubMode) {
          MusicSubMode.TUNER -> {
            val strings = state.tuner.activeStrings
            if (strings.isNotEmpty()) {
              val nextIdx = (state.tuner.selectedStringIndex + delta).coerceIn(0, strings.lastIndex)
              if (nextIdx != state.tuner.selectedStringIndex) {
                triggerFeedback()
                _uiState.update {
                  it.copy(tuner = it.tuner.copy(selectedStringIndex = nextIdx))
                }
              }
            } else {
              // In Chromatic mode, dial A4 reference pitch
              adjustA4Pitch(delta)
            }
          }
          MusicSubMode.METRONOME -> {
            val nextBpm = (state.metronome.bpm + delta).coerceIn(40, 220)
            if (nextBpm != state.metronome.bpm) {
              triggerFeedback()
              _uiState.update { it.copy(metronome = it.metronome.copy(bpm = nextBpm)) }
            }
          }
        }
      }
      PodScreen.OUTDOOR_LAB -> {
        val pages = OutdoorPage.entries
        val curIdx = pages.indexOf(state.outdoorPage)
        val nextIdx = (curIdx + delta).coerceIn(0, pages.lastIndex)
        if (nextIdx != curIdx) {
          triggerFeedback()
          _uiState.update { it.copy(outdoorPage = pages[nextIdx]) }
        }
      }
      PodScreen.PRODUCTIVITY -> {
        when (state.productivitySubMode) {
          ProductivitySubMode.WORKOUT -> {
            if (state.workout.phase == WorkoutPhase.IDLE && !state.workout.isRunning) {
              triggerFeedback()
              adjustWorkoutField(delta)
            }
          }
          ProductivitySubMode.FOCUS -> {
            if (!state.focus.isRunning) {
              val nextMin = (state.focus.durationMinutes + delta).coerceIn(1, 90)
              if (nextMin != state.focus.durationMinutes) {
                triggerFeedback()
                setFocusMinutes(nextMin)
              }
            }
          }
          ProductivitySubMode.HISTORY -> {}
        }
      }
      PodScreen.AR_MEASURE -> {}
      PodScreen.MAGNET_DETECTOR -> {
        val nextThreshold = magnetState.value.thresholdUt + delta * 5f
        magnetManager.setThresholdUt(nextThreshold)
      }
      PodScreen.CAR_CARE -> {}
      PodScreen.MEDICATION_CARE -> {}
      PodScreen.PANTRY_CARE -> {}
      PodScreen.LAN_TRANSFER -> {}
      PodScreen.SOCIAL_PARTY -> {}
      PodScreen.LIFE_PROGRESS -> {}
      PodScreen.SETTINGS -> {
        val next = (state.settingsIndex + delta).coerceIn(0, 3)
        if (next != state.settingsIndex) {
          triggerFeedback()
          _uiState.update { it.copy(settingsIndex = next) }
        }
      }
    }
  }

  fun onWheelCenter() {
    val state = _uiState.value
    when (state.currentScreen) {
      PodScreen.MAIN_MENU -> {
        val target =
          when (state.mainMenuIndex) {
            0 -> PodScreen.MUSIC_STUDIO
            1 -> PodScreen.OUTDOOR_LAB
            2 -> PodScreen.PRODUCTIVITY
            3 -> PodScreen.AR_MEASURE
            4 -> PodScreen.MAGNET_DETECTOR
            5 -> PodScreen.CAR_CARE
            6 -> PodScreen.MEDICATION_CARE
            7 -> PodScreen.PANTRY_CARE
            8 -> PodScreen.LAN_TRANSFER
            9 -> PodScreen.SOCIAL_PARTY
            10 -> PodScreen.LIFE_PROGRESS
            else -> PodScreen.SETTINGS
          }
        openScreen(target)
      }
      PodScreen.MUSIC_STUDIO -> {
        when (state.musicSubMode) {
          MusicSubMode.TUNER -> {
            val str = state.tuner.selectedString
            if (str != null) {
              pluckString(str)
            } else {
              // Play A4 reference in chromatic mode
              triggerFeedback()
              audioEngine.playPluckedString(settings.value.a4ReferenceHz.toDouble())
            }
          }
          MusicSubMode.METRONOME -> toggleMetronome()
        }
      }
      PodScreen.OUTDOOR_LAB -> {
        triggerFeedback()
        if (outdoorState.value.pinnedWaypoint == null) {
          outdoorManager.pinCurrentWaypoint()
        } else {
          outdoorManager.clearWaypoint()
        }
      }
      PodScreen.PRODUCTIVITY -> {
        if (state.productivityTab == ProductivityTab.HEALTH) {
          toggleHealthTimer()
        } else {
          when (state.productivitySubMode) {
            ProductivitySubMode.WORKOUT -> {
              if (state.workout.phase == WorkoutPhase.IDLE && !state.workout.isRunning) {
                cycleWorkoutEditField()
              } else {
                toggleWorkoutTimer()
              }
            }
            ProductivitySubMode.FOCUS -> toggleFocusTimer()
            ProductivitySubMode.HISTORY -> {}
          }
        }
      }
      PodScreen.AR_MEASURE -> {}
      PodScreen.MAGNET_DETECTOR -> {
        triggerFeedback()
        magnetManager.calibrateBaseline()
      }
      PodScreen.CAR_CARE -> {}
      PodScreen.MEDICATION_CARE -> {}
      PodScreen.PANTRY_CARE -> {}
      PodScreen.LAN_TRANSFER -> {}
      PodScreen.SOCIAL_PARTY -> {
        when (state.socialParty.activeTab) {
          SocialPartyTab.LED -> setLedFullscreen(!state.socialParty.isLedFullscreen)
          SocialPartyTab.DICE -> rollDice()
          SocialPartyTab.BOTTLE -> spinBottle()
          SocialPartyTab.BOMB -> {}
        }
      }
      PodScreen.LIFE_PROGRESS -> {}
      PodScreen.SETTINGS -> {
        triggerFeedback()
        cycleSelectedSetting(1)
      }
    }
  }

  fun onWheelPrev() {
    val state = _uiState.value
    when (state.currentScreen) {
      PodScreen.MAIN_MENU -> onWheelStep(-1)
      PodScreen.MUSIC_STUDIO -> {
        when (state.musicSubMode) {
          MusicSubMode.TUNER -> cycleTunerInstrument(-1)
          MusicSubMode.METRONOME -> cycleTimeSignature(-1)
        }
      }
      PodScreen.OUTDOOR_LAB -> onWheelStep(-1)
      PodScreen.PRODUCTIVITY -> {
        val modes = ProductivitySubMode.entries
        val curIdx = modes.indexOf(state.productivitySubMode)
        val nextIdx = (curIdx - 1 + modes.size) % modes.size
        setProductivitySubMode(modes[nextIdx])
      }
      PodScreen.AR_MEASURE -> {}
      PodScreen.MAGNET_DETECTOR -> onWheelStep(-1)
      PodScreen.CAR_CARE -> {
        val tabs = CarCareTab.entries
        val curIdx = tabs.indexOf(state.carCare.activeTab)
        setCarCareTab(tabs[(curIdx - 1 + tabs.size) % tabs.size])
      }
      PodScreen.MEDICATION_CARE -> {
        if (state.medication.activeBranch == HealthBranch.MEDICATION) {
          val tabs = MedicationTab.entries
          val curIdx = tabs.indexOf(state.medication.activeTab)
          setMedicationTab(tabs[(curIdx - 1 + tabs.size) % tabs.size])
        }
      }
      PodScreen.PANTRY_CARE -> {
        val branches = PantryBranch.entries
        val curIdx = branches.indexOf(state.pantry.activeBranch)
        setPantryBranch(branches[(curIdx - 1 + branches.size) % branches.size])
      }
      PodScreen.LAN_TRANSFER -> {}
      PodScreen.SOCIAL_PARTY -> {
        val tabs = SocialPartyTab.entries
        val curIdx = tabs.indexOf(state.socialParty.activeTab)
        setSocialTab(tabs[(curIdx - 1 + tabs.size) % tabs.size])
      }
      PodScreen.LIFE_PROGRESS -> {}
      PodScreen.SETTINGS -> {
        triggerFeedback()
        cycleSelectedSetting(-1)
      }
    }
  }

  fun onWheelNext() {
    val state = _uiState.value
    when (state.currentScreen) {
      PodScreen.MAIN_MENU -> onWheelStep(1)
      PodScreen.MUSIC_STUDIO -> {
        when (state.musicSubMode) {
          MusicSubMode.TUNER -> cycleTunerInstrument(1)
          MusicSubMode.METRONOME -> cycleTimeSignature(1)
        }
      }
      PodScreen.OUTDOOR_LAB -> onWheelStep(1)
      PodScreen.PRODUCTIVITY -> {
        val modes = ProductivitySubMode.entries
        val curIdx = modes.indexOf(state.productivitySubMode)
        val nextIdx = (curIdx + 1) % modes.size
        setProductivitySubMode(modes[nextIdx])
      }
      PodScreen.AR_MEASURE -> {}
      PodScreen.MAGNET_DETECTOR -> onWheelStep(1)
      PodScreen.CAR_CARE -> {
        val tabs = CarCareTab.entries
        val curIdx = tabs.indexOf(state.carCare.activeTab)
        setCarCareTab(tabs[(curIdx + 1) % tabs.size])
      }
      PodScreen.MEDICATION_CARE -> {
        if (state.medication.activeBranch == HealthBranch.MEDICATION) {
          val tabs = MedicationTab.entries
          val curIdx = tabs.indexOf(state.medication.activeTab)
          setMedicationTab(tabs[(curIdx + 1) % tabs.size])
        }
      }
      PodScreen.PANTRY_CARE -> {
        val branches = PantryBranch.entries
        val curIdx = branches.indexOf(state.pantry.activeBranch)
        setPantryBranch(branches[(curIdx + 1) % branches.size])
      }
      PodScreen.LAN_TRANSFER -> {}
      PodScreen.SOCIAL_PARTY -> {
        val tabs = SocialPartyTab.entries
        val curIdx = tabs.indexOf(state.socialParty.activeTab)
        setSocialTab(tabs[(curIdx + 1) % tabs.size])
      }
      PodScreen.LIFE_PROGRESS -> {}
      PodScreen.SETTINGS -> {
        triggerFeedback()
        cycleSelectedSetting(1)
      }
    }
  }

  fun onWheelPlayPause() {
    val state = _uiState.value
    when (state.currentScreen) {
      PodScreen.MAIN_MENU -> {
        // Quick toggle metronome if playing, else enter current menu item
        if (state.metronome.isPlaying) {
          toggleMetronome()
        } else {
          onWheelCenter()
        }
      }
      PodScreen.MUSIC_STUDIO -> {
        when (state.musicSubMode) {
          MusicSubMode.TUNER -> {
            if (state.tuner.hasMicPermission) {
              toggleMicListening()
            } else {
              state.tuner.selectedString?.let { pluckString(it) }
            }
          }
          MusicSubMode.METRONOME -> toggleMetronome()
        }
      }
      PodScreen.OUTDOOR_LAB -> {
        triggerFeedback()
        if (outdoorState.value.isTrackingGps) {
          outdoorManager.stopLocationUpdates()
        } else if (outdoorManager.checkPermission()) {
          outdoorManager.startLocationUpdates()
        }
      }
      PodScreen.PRODUCTIVITY -> {
        if (state.productivityTab == ProductivityTab.HEALTH) {
          toggleHealthTimer()
        } else {
          when (state.productivitySubMode) {
            ProductivitySubMode.WORKOUT -> toggleWorkoutTimer()
            ProductivitySubMode.FOCUS -> toggleFocusTimer()
            ProductivitySubMode.HISTORY -> {}
          }
        }
      }
      PodScreen.AR_MEASURE -> {}
      PodScreen.MAGNET_DETECTOR -> {
        triggerFeedback()
        magnetManager.calibrateBaseline()
      }
      PodScreen.CAR_CARE -> {}
      PodScreen.MEDICATION_CARE -> {}
      PodScreen.PANTRY_CARE -> {}
      PodScreen.LAN_TRANSFER -> {}
      PodScreen.SOCIAL_PARTY -> {}
      PodScreen.LIFE_PROGRESS -> {}
      PodScreen.SETTINGS -> {
        triggerFeedback()
        cycleSelectedSetting(1)
      }
    }
  }

  // --- Music Studio: Tuner & Metronome ---

  fun setMusicSubMode(mode: MusicSubMode) {
    if (_uiState.value.musicSubMode != mode) {
      triggerFeedback()
      _uiState.update { it.copy(musicSubMode = mode) }
    }
  }

  fun setTunerInstrument(instrument: TunerInstrument) {
    triggerFeedback()
    _uiState.update {
      it.copy(
        tuner = it.tuner.copy(instrument = instrument, selectedStringIndex = 0, targetStringCents = null)
      )
    }
  }

  private fun cycleTunerInstrument(dir: Int) {
    val items = TunerInstrument.entries
    val cur = items.indexOf(_uiState.value.tuner.instrument)
    val next = (cur + dir + items.size) % items.size
    setTunerInstrument(items[next])
  }

  fun selectTunerString(index: Int) {
    triggerFeedback()
    val strings = _uiState.value.tuner.activeStrings
    if (index in strings.indices) {
      _uiState.update { it.copy(tuner = it.tuner.copy(selectedStringIndex = index)) }
      audioEngine.playPluckedString(strings[index].frequency(settings.value.a4ReferenceHz))
    }
  }

  fun pluckString(string: MusicTheory.InstrumentString) {
    triggerFeedback()
    audioEngine.playPluckedString(string.frequency(settings.value.a4ReferenceHz))
  }

  fun onMicPermissionChanged(granted: Boolean) {
    _uiState.update { it.copy(tuner = it.tuner.copy(hasMicPermission = granted)) }
    if (granted && !_uiState.value.tuner.isMicListening) {
      startMicListening()
    }
  }

  fun toggleMicListening() {
    triggerFeedback()
    if (_uiState.value.tuner.isMicListening) {
      stopMicListening()
    } else {
      startMicListening()
    }
  }

  private fun startMicListening() {
    if (!_uiState.value.tuner.hasMicPermission) return
    micJob?.cancel()
    _uiState.update { it.copy(tuner = it.tuner.copy(isMicListening = true)) }
    micJob =
      viewModelScope.launch {
        pitchDetector
          .observePitch { settings.value.a4ReferenceHz }
          .collect { reading ->
            _uiState.update { ui ->
              val strings = ui.tuner.activeStrings
              val detectedHz = reading.frequencyHz
              var nextStringIdx = ui.tuner.selectedStringIndex
              var targetCents: Float? = null
              if (detectedHz != null && reading.isConfident && strings.isNotEmpty()) {
                val nearest =
                  MusicTheory.findNearestString(detectedHz, strings, settings.value.a4ReferenceHz)
                if (nearest != null) {
                  nextStringIdx = strings.indexOf(nearest).coerceAtLeast(0)
                  targetCents =
                    MusicTheory.centsBetween(
                      detectedHz,
                      nearest.frequency(settings.value.a4ReferenceHz),
                    )
                }
              }
              ui.copy(
                tuner =
                  ui.tuner.copy(
                    reading = reading,
                    selectedStringIndex = nextStringIdx,
                    targetStringCents = targetCents,
                  )
              )
            }
          }
      }
  }

  fun stopMicListening() {
    micJob?.cancel()
    micJob = null
    _uiState.update {
      it.copy(
        tuner =
          it.tuner.copy(
            isMicListening = false,
            reading = PitchReading(null, "--", null, 0f, 0f, false),
            targetStringCents = null,
          )
      )
    }
  }

  fun setMetronomeBpm(bpm: Int) {
    val clamped = bpm.coerceIn(40, 220)
    _uiState.update { it.copy(metronome = it.metronome.copy(bpm = clamped)) }
  }

  fun setTimeSignature(sig: TimeSignature) {
    triggerFeedback()
    _uiState.update {
      it.copy(metronome = it.metronome.copy(timeSignature = sig, currentBeat = 0))
    }
  }

  private fun cycleTimeSignature(dir: Int) {
    val items = TimeSignature.entries
    val cur = items.indexOf(_uiState.value.metronome.timeSignature)
    val next = (cur + dir + items.size) % items.size
    setTimeSignature(items[next])
  }

  fun tapTempo() {
    triggerFeedback()
    val now = SystemClock.elapsedRealtime()
    if (tapTimestamps.isNotEmpty() && now - tapTimestamps.last() > 2000L) {
      tapTimestamps.clear()
    }
    tapTimestamps.addLast(now)
    if (tapTimestamps.size > 5) tapTimestamps.removeFirst()
    if (tapTimestamps.size >= 2) {
      val intervals =
        tapTimestamps.zipWithNext { a, b -> (b - a).toDouble() }
      val avgMs = intervals.average()
      if (avgMs > 0) {
        val bpm = (60000.0 / avgMs).toInt().coerceIn(40, 220)
        setMetronomeBpm(bpm)
      }
    }
  }

  fun toggleMetronome() {
    if (_uiState.value.metronome.isPlaying) {
      stopMetronome()
    } else {
      startMetronome()
    }
  }

  private fun startMetronome() {
    metronomeJob?.cancel()
    _uiState.update { it.copy(metronome = it.metronome.copy(isPlaying = true, currentBeat = 0)) }
    metronomeJob =
      viewModelScope.launch {
        var beatIdx = 0
        var nextBeatTimeMs = SystemClock.elapsedRealtime()
        while (isActive) {
          val mState = _uiState.value.metronome
          val beats = mState.timeSignature.beats
          val currentBeat = beatIdx % beats
          _uiState.update { it.copy(metronome = it.metronome.copy(currentBeat = currentBeat)) }
          audioEngine.playMetronomeTick(accent = currentBeat == 0)

          val intervalMs = (60_000.0 / mState.bpm).toLong()
          nextBeatTimeMs += intervalMs
          val sleepMs = (nextBeatTimeMs - SystemClock.elapsedRealtime()).coerceAtLeast(10L)
          beatIdx++
          delay(sleepMs)
        }
      }
  }

  fun stopMetronome() {
    metronomeJob?.cancel()
    metronomeJob = null
    _uiState.update { it.copy(metronome = it.metronome.copy(isPlaying = false, currentBeat = 0)) }
  }

  // --- Outdoor Lab ---

  fun setOutdoorPage(page: OutdoorPage) {
    if (_uiState.value.outdoorPage != page) {
      triggerFeedback()
      _uiState.update { it.copy(outdoorPage = page) }
    }
  }

  fun onLocationPermissionChanged(granted: Boolean) {
    outdoorManager.checkPermission()
    if (granted) {
      outdoorManager.startLocationUpdates()
    }
  }

  fun saveLocationWaypoint(name: String, category: String, note: String) {
    triggerFeedback()
    val telemetry = outdoorState.value
    val lat = telemetry.latitude ?: 0.0
    val lon = telemetry.longitude ?: 0.0
    val alt = telemetry.gpsAltitudeMeters ?: telemetry.baroAltitudeMeters ?: 0.0
    val waypoint = LocationWaypointRecord(
      name = name.ifBlank { category },
      category = category,
      note = note,
      latitude = lat,
      longitude = lon,
      altitude = alt,
    )
    viewModelScope.launch {
      prefsRepo.saveLocationWaypoint(waypoint, _uiState.value.locationWaypoints)
    }
  }

  fun saveLocationWaypointRecord(waypoint: LocationWaypointRecord) {
    triggerFeedback()
    viewModelScope.launch {
      prefsRepo.saveLocationWaypoint(waypoint, _uiState.value.locationWaypoints)
    }
  }

  fun deleteLocationWaypoint(waypointId: String) {
    triggerFeedback()
    viewModelScope.launch {
      prefsRepo.deleteLocationWaypoint(waypointId, _uiState.value.locationWaypoints)
    }
  }

  fun clearLocationWaypoints() {
    triggerFeedback()
    viewModelScope.launch {
      prefsRepo.clearLocationWaypoints()
    }
  }

  fun pinWaypointAsCompassTarget(waypoint: LocationWaypointRecord) {
    triggerFeedback()
    outdoorManager.pinWaypoint(waypoint.latitude, waypoint.longitude, waypoint.name)
    setOutdoorPage(OutdoorPage.COMPASS)
  }

  // --- Productivity: Workout Interval, Focus & Health Training ---

  fun setProductivityTab(tab: ProductivityTab) {
    if (_uiState.value.productivityTab != tab) {
      triggerFeedback()
      _uiState.update { it.copy(productivityTab = tab) }
    }
  }

  fun setProductivitySubMode(mode: ProductivitySubMode) {
    if (_uiState.value.productivitySubMode != mode) {
      triggerFeedback()
      _uiState.update { it.copy(productivitySubMode = mode) }
    }
  }

  fun toggleHealthTimer() {
    triggerFeedback()
    if (_uiState.value.health.isRunning) {
      pauseHealthTimer()
    } else {
      startOrResumeHealthTimer()
    }
  }

  private fun startOrResumeHealthTimer() {
    val h = _uiState.value.health
    val startRemaining = if (h.isCompleted || h.remainingSeconds <= 0) 120 else h.remainingSeconds
    val elapsed0 = (120 - startRemaining).coerceIn(0, 119)
    val (stage0, cycleLen0, squeezeLen0) =
      when {
        elapsed0 < 30 -> Triple("预热复苏", 8, 4)
        elapsed0 < 70 -> Triple("节奏提升", 6, 3)
        elapsed0 < 100 -> Triple("快速提拉", 3, 2)
        else -> Triple("终极持久", 7, 5)
      }
    val pos0 = elapsed0 % cycleLen0
    val squeeze0 = pos0 < squeezeLen0
    val phase0 = if (squeeze0) HealthRhythmPhase.SQUEEZE else HealthRhythmPhase.RELAX
    val actionRem0 = if (squeeze0) squeezeLen0 - pos0 else cycleLen0 - pos0

    if (pos0 == 0 || h.phase == HealthRhythmPhase.IDLE || h.isCompleted) {
      audioEngine.playTimerCue(if (squeeze0) TimerCue.WORK_START else TimerCue.REST_START)
    }

    _uiState.update {
      it.copy(
        health =
          it.health.copy(
            remainingSeconds = startRemaining,
            isRunning = true,
            isCompleted = false,
            phase = phase0,
            actionRemainingSeconds = actionRem0,
            currentStageName = stage0,
          )
      )
    }

    healthJob?.cancel()
    healthJob =
      viewModelScope.launch {
        while (isActive) {
          delay(1000L)
          val state = _uiState.value.health
          if (!state.isRunning) break

          val nextSec = state.remainingSeconds - 1
          val elapsedSec = 120 - nextSec

          if (nextSec <= 0) {
            audioEngine.playTimerCue(TimerCue.COMPLETE)
            _uiState.update {
              it.copy(
                health =
                  it.health.copy(
                    remainingSeconds = 0,
                    isRunning = false,
                    isCompleted = true,
                    phase = HealthRhythmPhase.COMPLETED,
                    motivationalText = "🎉 太棒了！2分钟健康律动圆满完成！",
                  )
              )
            }
            break
          }

          val (stageName, cycleLen, squeezeLen) =
            when {
              elapsedSec < 30 -> Triple("预热复苏", 8, 4)
              elapsedSec < 70 -> Triple("节奏提升", 6, 3)
              elapsedSec < 100 -> Triple("快速提拉", 3, 2)
              else -> Triple("终极持久", 7, 5)
            }

          val cyclePos = elapsedSec % cycleLen
          val isSqueeze = cyclePos < squeezeLen
          val phase = if (isSqueeze) HealthRhythmPhase.SQUEEZE else HealthRhythmPhase.RELAX
          val actionRemaining = if (isSqueeze) squeezeLen - cyclePos else cycleLen - cyclePos

          if (cyclePos == 0) {
            audioEngine.playTimerCue(TimerCue.WORK_START)
          } else if (cyclePos == squeezeLen) {
            audioEngine.playTimerCue(TimerCue.REST_START)
          }

          val motive =
            when {
              elapsedSec < 15 -> "吸气准备，随圆环律动隐形锻炼..."
              elapsedSec < 30 -> "保持呼吸顺畅，体表无痕优雅健身..."
              elapsedSec < 45 -> "节奏非常棒！盆底肌肉力量正在激活..."
              elapsedSec < 60 -> "坚持过半！隐形锻炼，随时随地守护健康..."
              elapsedSec < 75 -> "保持律动发力，享受掌控身体的自信..."
              elapsedSec < 90 -> "进入快速提拉模式！跟紧节奏快收快放..."
              elapsedSec < 105 -> "胜利在望！最后冲刺，坚持就是胜利..."
              else -> "最后持久蓄力，挑战极限！加油！"
            }

          _uiState.update {
            it.copy(
              health =
                it.health.copy(
                  remainingSeconds = nextSec,
                  phase = phase,
                  actionRemainingSeconds = actionRemaining,
                  currentStageName = stageName,
                  motivationalText = motive,
                )
            )
          }
        }
      }
  }

  fun pauseHealthTimer() {
    healthJob?.cancel()
    healthJob = null
    _uiState.update { it.copy(health = it.health.copy(isRunning = false)) }
  }

  fun resetHealthTimer() {
    triggerFeedback()
    healthJob?.cancel()
    healthJob = null
    _uiState.update {
      it.copy(
        health = HealthTimerUiState()
      )
    }
  }

  fun selectWorkoutEditField(field: WorkoutEditField) {
    triggerFeedback()
    _uiState.update { it.copy(workout = it.workout.copy(editField = field)) }
  }

  private fun cycleWorkoutEditField() {
    triggerFeedback()
    val fields = WorkoutEditField.entries
    val cur = fields.indexOf(_uiState.value.workout.editField)
    val next = fields[(cur + 1) % fields.size]
    _uiState.update { it.copy(workout = it.workout.copy(editField = next)) }
  }

  fun adjustWorkoutField(delta: Int) {
    adjustSpecificWorkoutField(_uiState.value.workout.editField, delta)
  }

  fun adjustSpecificWorkoutField(field: WorkoutEditField, delta: Int) {
    val w = _uiState.value.workout
    if (w.phase != WorkoutPhase.IDLE) return
    triggerFeedback()
    var work = w.workSeconds
    var rest = w.restSeconds
    var rounds = w.totalRounds
    when (field) {
      WorkoutEditField.WORK -> work = (work + delta * 5).coerceIn(10, 300)
      WorkoutEditField.REST -> rest = (rest + delta * 5).coerceIn(5, 180)
      WorkoutEditField.ROUNDS -> rounds = (rounds + delta).coerceIn(1, 30)
    }
    _uiState.update {
      it.copy(
        workout =
          it.workout.copy(
            editField = field,
            workSeconds = work,
            restSeconds = rest,
            totalRounds = rounds,
            remainingSeconds = work,
            currentPlanName = "自定义 ${work}s/${rest}s ${rounds}组",
          )
      )
    }
    viewModelScope.launch { prefsRepo.setWorkoutConfig(work, rest, rounds) }
  }

  fun saveCurrentWorkoutPlan(name: String) {
    triggerFeedback()
    val w = _uiState.value.workout
    val planName = name.ifBlank { "训练 ${w.workSeconds}s/${w.restSeconds}s × ${w.totalRounds}组" }
    val plan =
      WorkoutPlan(
        name = planName,
        workSeconds = w.workSeconds,
        restSeconds = w.restSeconds,
        totalRounds = w.totalRounds,
        isCustom = true,
      )
    _uiState.update { it.copy(workout = it.workout.copy(currentPlanName = planName)) }
    viewModelScope.launch {
      prefsRepo.saveCustomWorkoutPlan(plan, _uiState.value.workout.customPlans)
    }
  }

  fun saveWorkoutPlanPreset(name: String, workSeconds: Int, restSeconds: Int, totalRounds: Int) {
    triggerFeedback()
    val w = workSeconds.coerceIn(10, 300)
    val r = restSeconds.coerceIn(5, 180)
    val rounds = totalRounds.coerceIn(1, 30)
    val planName = name.trim().ifBlank { "训练 ${w}s/${r}s × ${rounds}组" }
    val plan =
      WorkoutPlan(
        name = planName,
        workSeconds = w,
        restSeconds = r,
        totalRounds = rounds,
        isCustom = true,
      )
    viewModelScope.launch {
      prefsRepo.saveCustomWorkoutPlan(plan, _uiState.value.workout.customPlans)
    }
  }

  fun deleteWorkoutPlan(planId: String) {
    triggerFeedback()
    viewModelScope.launch {
      prefsRepo.deleteCustomWorkoutPlan(planId, _uiState.value.workout.customPlans)
    }
  }

  fun applyWorkoutPlan(plan: WorkoutPlan) {
    triggerFeedback()
    workoutJob?.cancel()
    _uiState.update {
      it.copy(
        workout =
          it.workout.copy(
            workSeconds = plan.workSeconds,
            restSeconds = plan.restSeconds,
            totalRounds = plan.totalRounds,
            currentRound = 1,
            phase = WorkoutPhase.IDLE,
            remainingSeconds = plan.workSeconds,
            isRunning = false,
            totalElapsedSeconds = 0,
            currentPlanName = plan.name,
          )
      )
    }
    viewModelScope.launch { prefsRepo.setWorkoutConfig(plan.workSeconds, plan.restSeconds, plan.totalRounds) }
  }

  fun clearWorkoutRecords() {
    triggerFeedback()
    viewModelScope.launch {
      prefsRepo.clearWorkoutRecords()
    }
  }

  fun applyWorkoutPreset(workSec: Int, restSec: Int, rounds: Int) {
    triggerFeedback()
    workoutJob?.cancel()
    _uiState.update {
      it.copy(
        workout =
          it.workout.copy(
            workSeconds = workSec,
            restSeconds = restSec,
            totalRounds = rounds,
            currentRound = 1,
            phase = WorkoutPhase.IDLE,
            remainingSeconds = workSec,
            isRunning = false,
            totalElapsedSeconds = 0,
          )
      )
    }
    viewModelScope.launch { prefsRepo.setWorkoutConfig(workSec, restSec, rounds) }
  }

  fun toggleWorkoutTimer() {
    triggerFeedback()
    val w = _uiState.value.workout
    if (w.isRunning) {
      pauseWorkoutTimer()
    } else {
      startOrResumeWorkoutTimer()
    }
  }

  private fun startOrResumeWorkoutTimer() {
    val current = _uiState.value.workout
    if (current.phase == WorkoutPhase.IDLE || current.phase == WorkoutPhase.COMPLETED) {
      _uiState.update {
        it.copy(
          workout =
            it.workout.copy(
              phase = WorkoutPhase.PREP,
              remainingSeconds = 3,
              currentRound = 1,
              isRunning = true,
              totalElapsedSeconds = 0,
            )
        )
      }
      audioEngine.playTimerCue(TimerCue.COUNTDOWN_TICK)
    } else {
      _uiState.update { it.copy(workout = it.workout.copy(isRunning = true)) }
    }

    workoutJob?.cancel()
    workoutJob =
      viewModelScope.launch {
        while (isActive) {
          delay(1000L)
          val w = _uiState.value.workout
          if (!w.isRunning) break

          val nextSec = w.remainingSeconds - 1
          val nextElapsed = if (w.phase == WorkoutPhase.WORK || w.phase == WorkoutPhase.REST) w.totalElapsedSeconds + 1 else w.totalElapsedSeconds

          if (nextSec > 0) {
            if (nextSec <= 3) {
              audioEngine.playTimerCue(TimerCue.COUNTDOWN_TICK)
            }
            _uiState.update {
              it.copy(
                workout =
                  it.workout.copy(
                    remainingSeconds = nextSec,
                    totalElapsedSeconds = nextElapsed,
                  )
              )
            }
          } else {
            // Phase transition
            when (w.phase) {
              WorkoutPhase.PREP -> {
                audioEngine.playTimerCue(TimerCue.WORK_START)
                _uiState.update {
                  it.copy(
                    workout =
                      it.workout.copy(
                        phase = WorkoutPhase.WORK,
                        remainingSeconds = w.workSeconds,
                        currentRound = 1,
                      )
                  )
                }
              }
              WorkoutPhase.WORK -> {
                if (w.currentRound >= w.totalRounds) {
                  audioEngine.playTimerCue(TimerCue.COMPLETE)
                  val record =
                    WorkoutRecord(
                      planName = w.currentPlanName.ifBlank { "${w.workSeconds}s/${w.restSeconds}s ${w.totalRounds}组" },
                      workSeconds = w.workSeconds,
                      restSeconds = w.restSeconds,
                      totalRounds = w.totalRounds,
                      totalElapsedSeconds = nextElapsed,
                    )
                  _uiState.update {
                    it.copy(
                      workout =
                        it.workout.copy(
                          phase = WorkoutPhase.COMPLETED,
                          remainingSeconds = 0,
                          isRunning = false,
                          totalElapsedSeconds = nextElapsed,
                        )
                    )
                  }
                  viewModelScope.launch {
                    prefsRepo.addWorkoutRecord(record, _uiState.value.workout.workoutRecords)
                  }
                  break
                } else {
                  audioEngine.playTimerCue(TimerCue.REST_START)
                  _uiState.update {
                    it.copy(
                      workout =
                        it.workout.copy(
                          phase = WorkoutPhase.REST,
                          remainingSeconds = w.restSeconds,
                          totalElapsedSeconds = nextElapsed,
                        )
                    )
                  }
                }
              }
              WorkoutPhase.REST -> {
                audioEngine.playTimerCue(TimerCue.WORK_START)
                _uiState.update {
                  it.copy(
                    workout =
                      it.workout.copy(
                        phase = WorkoutPhase.WORK,
                        currentRound = w.currentRound + 1,
                        remainingSeconds = w.workSeconds,
                        totalElapsedSeconds = nextElapsed,
                      )
                  )
                }
              }
              else -> break
            }
          }
        }
      }
  }

  fun pauseWorkoutTimer() {
    workoutJob?.cancel()
    workoutJob = null
    _uiState.update { it.copy(workout = it.workout.copy(isRunning = false)) }
  }

  fun resetWorkoutTimer() {
    triggerFeedback()
    workoutJob?.cancel()
    workoutJob = null
    _uiState.update {
      it.copy(
        workout =
          it.workout.copy(
            phase = WorkoutPhase.IDLE,
            currentRound = 1,
            remainingSeconds = it.workout.workSeconds,
            isRunning = false,
            totalElapsedSeconds = 0,
          )
      )
    }
  }

  fun setFocusMinutes(minutes: Int) {
    val clamped = minutes.coerceIn(1, 90)
    focusJob?.cancel()
    _uiState.update {
      it.copy(
        focus =
          it.focus.copy(
            durationMinutes = clamped,
            remainingSeconds = clamped * 60,
            isRunning = false,
            isCompleted = false,
          )
      )
    }
    viewModelScope.launch { prefsRepo.setFocusMinutes(clamped) }
  }

  fun pauseFocusTimer() {
    focusJob?.cancel()
    focusJob = null
    _uiState.update { it.copy(focus = it.focus.copy(isRunning = false)) }
  }

  fun toggleFocusTimer() {
    triggerFeedback()
    if (_uiState.value.focus.isRunning) {
      pauseFocusTimer()
    } else {
      val startRemaining =
        if (_uiState.value.focus.isCompleted || _uiState.value.focus.remainingSeconds <= 0) {
          _uiState.value.focus.durationMinutes * 60
        } else {
          _uiState.value.focus.remainingSeconds
        }
      _uiState.update {
        it.copy(
          focus =
            it.focus.copy(
              remainingSeconds = startRemaining,
              isRunning = true,
              isCompleted = false,
            )
        )
      }
      focusJob?.cancel()
      focusJob =
        viewModelScope.launch {
          while (isActive) {
            delay(1000L)
            val f = _uiState.value.focus
            if (!f.isRunning) break
            val next = f.remainingSeconds - 1
            if (next <= 0) {
              audioEngine.playTimerCue(TimerCue.COMPLETE)
              _uiState.update {
                it.copy(
                  focus =
                    it.focus.copy(
                      remainingSeconds = 0,
                      isRunning = false,
                      isCompleted = true,
                    )
                )
              }
              break
            } else {
              if (next <= 3) audioEngine.playTimerCue(TimerCue.COUNTDOWN_TICK)
              _uiState.update { it.copy(focus = it.focus.copy(remainingSeconds = next)) }
            }
          }
        }
    }
  }

  fun resetFocusTimer() {
    triggerFeedback()
    focusJob?.cancel()
    focusJob = null
    _uiState.update {
      it.copy(
        focus =
          it.focus.copy(
            remainingSeconds = it.focus.durationMinutes * 60,
            isRunning = false,
            isCompleted = false,
          )
      )
    }
  }

  // --- Settings ---

  fun selectSettingsIndex(index: Int) {
    _uiState.update { it.copy(settingsIndex = index.coerceIn(0, 3)) }
  }

  fun setShellFinish(finish: ShellFinish) {
    triggerFeedback()
    viewModelScope.launch { prefsRepo.setShellFinish(finish) }
  }

  fun toggleWheelClickSound() {
    val next = !settings.value.wheelClickSound
    viewModelScope.launch {
      prefsRepo.setWheelClickSound(next)
      if (next) audioEngine.playWheelClick()
    }
  }

  fun toggleHaptics() {
    val next = !settings.value.hapticsEnabled
    viewModelScope.launch { prefsRepo.setHapticsEnabled(next) }
  }

  fun adjustA4Pitch(delta: Int) {
    val next = (settings.value.a4ReferenceHz + delta).coerceIn(432, 446)
    if (next != settings.value.a4ReferenceHz) {
      triggerFeedback()
      viewModelScope.launch { prefsRepo.setA4ReferenceHz(next) }
    }
  }

  fun applyDeviceSettings(
    shellFinish: ShellFinish? = null,
    wheelClickSound: Boolean? = null,
    hapticsEnabled: Boolean? = null,
    a4ReferenceHz: Int? = null,
  ) {
    viewModelScope.launch {
      shellFinish?.let { prefsRepo.setShellFinish(it) }
      wheelClickSound?.let { prefsRepo.setWheelClickSound(it) }
      hapticsEnabled?.let { prefsRepo.setHapticsEnabled(it) }
      a4ReferenceHz?.let { prefsRepo.setA4ReferenceHz(it.coerceIn(432, 446)) }
    }
  }

  fun setHomeMotto(motto: String) {
    triggerFeedback()
    viewModelScope.launch { prefsRepo.setHomeMotto(motto) }
  }

  // --- Car Care & Maintenance ---

  fun setCarCareTab(tab: CarCareTab) {
    if (_uiState.value.carCare.activeTab != tab) {
      triggerFeedback()
      _uiState.update { it.copy(carCare = it.carCare.copy(activeTab = tab)) }
    }
  }

  fun selectCarVehicle(vehicleId: Long) {
    if (_uiState.value.carCare.selectedVehicleId != vehicleId) {
      triggerFeedback()
      _uiState.update { it.copy(carCare = it.carCare.copy(selectedVehicleId = vehicleId)) }
    }
  }

  fun saveCarVehicle(
    id: Long,
    name: String,
    plateNumber: String,
    modelYear: String,
    odometerKm: Int,
    specsNote: String,
  ) {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) return
    triggerFeedback()
    val existing = _uiState.value.carCare.vehicles.firstOrNull { it.id == id }
    val entity =
      VehicleEntity(
        id = id,
        name = cleanName,
        plateNumber = plateNumber.trim().uppercase(),
        modelYear = modelYear.trim(),
        currentOdometerKm = odometerKm.coerceAtLeast(0),
        specsNote = specsNote.trim(),
        photoPath = existing?.photoPath,
        createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis(),
      )
    viewModelScope.launch {
      val savedId = carCareRepo.saveVehicle(entity)
      _uiState.update { it.copy(carCare = it.carCare.copy(selectedVehicleId = savedId)) }
    }
  }

  fun updateCarOdometer(vehicleId: Long, odometerKm: Int) {
    triggerFeedback()
    viewModelScope.launch {
      carCareRepo.updateVehicleOdometer(vehicleId, odometerKm.coerceAtLeast(0))
    }
  }

  fun updateCarPhoto(vehicleId: Long, sourceUri: Uri?) {
    val existingPhotoPath = _uiState.value.carCare.vehicles.firstOrNull { it.id == vehicleId }?.photoPath
    val appContext = getApplication<Application>()
    triggerFeedback()
    viewModelScope.launch {
      if (sourceUri == null) {
        carCareRepo.updateVehiclePhoto(vehicleId, null)
        CarPhotoStorage.deleteVehiclePhotoFile(appContext, existingPhotoPath)
      } else {
        val savedPath =
          CarPhotoStorage.saveVehiclePhoto(
            context = appContext,
            vehicleId = vehicleId,
            sourceUri = sourceUri,
            oldPhotoPath = existingPhotoPath,
          )
        if (savedPath != null) {
          carCareRepo.updateVehiclePhoto(vehicleId, savedPath)
        }
      }
    }
  }

  fun deleteCarVehicle(vehicleId: Long) {
    val existingPhotoPath = _uiState.value.carCare.vehicles.firstOrNull { it.id == vehicleId }?.photoPath
    val appContext = getApplication<Application>()
    triggerFeedback()
    viewModelScope.launch {
      carCareRepo.deleteVehicle(vehicleId)
      CarPhotoStorage.deleteVehiclePhotoFile(appContext, existingPhotoPath)
    }
  }

  fun saveCarMaintenanceLog(log: CarMaintenanceLogEntity) {
    if (log.title.isBlank()) return
    triggerFeedback()
    viewModelScope.launch {
      carCareRepo.saveLog(log)
      val vehicle = _uiState.value.carCare.vehicles.firstOrNull { it.id == log.vehicleId }
      if (vehicle != null && log.odometerKm > vehicle.currentOdometerKm) {
        carCareRepo.updateVehicleOdometer(vehicle.id, log.odometerKm)
      }
    }
  }

  fun deleteCarMaintenanceLog(logId: Long) {
    triggerFeedback()
    viewModelScope.launch {
      carCareRepo.deleteLog(logId)
    }
  }

  // --- Medication Care & Reminders ---

  fun setMedicationTab(tab: MedicationTab) {
    if (_uiState.value.medication.activeTab != tab) {
      triggerFeedback()
      _uiState.update { it.copy(medication = it.medication.copy(activeTab = tab)) }
    }
  }

  fun selectMedicationProfile(profileId: Long) {
    if (_uiState.value.medication.selectedProfileId != profileId) {
      triggerFeedback()
      _uiState.update { it.copy(medication = it.medication.copy(selectedProfileId = profileId)) }
    }
  }

  fun saveMedicationProfile(
    id: Long,
    name: String,
    relation: String,
    conditions: String,
    allergyNote: String,
    doctorNote: String,
  ) {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) return
    triggerFeedback()
    val existing = _uiState.value.medication.profiles.firstOrNull { it.id == id }
    val entity =
      MedicationProfileEntity(
        id = id,
        name = cleanName,
        relation = relation.trim().ifEmpty { "本人" },
        conditions = conditions.trim(),
        allergyNote = allergyNote.trim(),
        doctorNote = doctorNote.trim(),
        createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis(),
      )
    viewModelScope.launch {
      val savedId = medicationRepo.saveProfile(entity)
      _uiState.update { it.copy(medication = it.medication.copy(selectedProfileId = savedId)) }
    }
  }

  fun deleteMedicationProfile(profileId: Long) {
    val appContext = getApplication<Application>()
    val profilePlans = _uiState.value.medication.plans.filter { it.profileId == profileId }
    triggerFeedback()
    viewModelScope.launch {
      profilePlans.forEach { MedicationReminderScheduler.cancelPlanReminder(appContext, it.id) }
      medicationRepo.deleteProfile(profileId)
    }
  }

  fun saveMedicationPlan(plan: MedicationPlanEntity) {
    if (plan.name.isBlank()) return
    val appContext = getApplication<Application>()
    triggerFeedback()
    viewModelScope.launch {
      val savedId = medicationRepo.savePlan(plan)
      val savedPlan = plan.copy(id = savedId)
      MedicationReminderScheduler.ensureNotificationChannel(appContext)
      if (savedPlan.isEnabled) {
        MedicationReminderScheduler.scheduleNextReminder(appContext, savedPlan)
      } else {
        MedicationReminderScheduler.cancelPlanReminder(appContext, savedId)
      }
    }
  }

  fun setMedicationPlanEnabled(planId: Long, enabled: Boolean) {
    val appContext = getApplication<Application>()
    triggerFeedback()
    viewModelScope.launch {
      medicationRepo.setPlanEnabled(planId, enabled)
      val plan = medicationRepo.getPlanById(planId)
      if (plan != null && enabled) {
        MedicationReminderScheduler.scheduleNextReminder(appContext, plan)
      } else {
        MedicationReminderScheduler.cancelPlanReminder(appContext, planId)
      }
    }
  }

  fun restockMedicationPlan(planId: Long, delta: Int) {
    triggerFeedback()
    viewModelScope.launch {
      val plan = medicationRepo.getPlanById(planId) ?: return@launch
      val current = plan.remainingStock ?: 0
      medicationRepo.updatePlanStock(planId, (current + delta).coerceAtLeast(0))
    }
  }

  fun deleteMedicationPlan(planId: Long) {
    val appContext = getApplication<Application>()
    triggerFeedback()
    viewModelScope.launch {
      MedicationReminderScheduler.cancelPlanReminder(appContext, planId)
      medicationRepo.deletePlan(planId)
    }
  }

  fun recordMedicationDose(
    plan: MedicationPlanEntity,
    dateKey: String,
    scheduledTimeText: String,
    status: MedicationIntakeStatus,
  ) {
    triggerFeedback()
    viewModelScope.launch {
      medicationRepo.recordDose(
        plan = plan,
        dateKey = dateKey,
        scheduledTimeText = scheduledTimeText,
        status = status,
      )
    }
  }

  fun undoMedicationDoseLog(log: MedicationIntakeLogEntity) {
    triggerFeedback()
    viewModelScope.launch {
      medicationRepo.undoDoseLog(log)
    }
  }

  fun deleteMedicationLog(logId: Long) {
    triggerFeedback()
    viewModelScope.launch {
      medicationRepo.deleteLog(logId)
    }
  }

  // --- Health Assistant Branch & Love Care ---

  fun setHealthBranch(branch: HealthBranch) {
    if (_uiState.value.medication.activeBranch != branch) {
      triggerFeedback()
      _uiState.update { it.copy(medication = it.medication.copy(activeBranch = branch)) }
    }
  }

  fun saveCareItem(item: CareItemEntity) {
    if (item.title.isBlank()) return
    val appContext = getApplication<Application>()
    triggerFeedback()
    viewModelScope.launch {
      val savedId = medicationRepo.saveCareItem(item)
      val savedItem = item.copy(id = savedId)
      MedicationReminderScheduler.ensureNotificationChannel(appContext)
      if (savedItem.isEnabled) {
        MedicationReminderScheduler.scheduleCareReminder(appContext, savedItem)
      } else {
        MedicationReminderScheduler.cancelCareReminder(appContext, savedId)
      }
    }
  }

  fun setCareItemEnabled(itemId: Long, enabled: Boolean) {
    val appContext = getApplication<Application>()
    triggerFeedback()
    viewModelScope.launch {
      medicationRepo.setCareItemEnabled(itemId, enabled)
      val item = medicationRepo.getCareItemById(itemId)
      if (item != null && enabled) {
        MedicationReminderScheduler.scheduleCareReminder(appContext, item)
      } else {
        MedicationReminderScheduler.cancelCareReminder(appContext, itemId)
      }
    }
  }

  fun deleteCareItem(itemId: Long) {
    val appContext = getApplication<Application>()
    triggerFeedback()
    viewModelScope.launch {
      MedicationReminderScheduler.cancelCareReminder(appContext, itemId)
      val photoPaths = medicationRepo.getCarePhotoPathsForItem(itemId)
      medicationRepo.deleteCareItem(itemId)
      photoPaths.forEach { CarePhotoStorage.deleteCarePhotoFile(appContext, it) }
    }
  }

  fun recordCareCheckIn(item: CareItemEntity, note: String, photoPath: String?) {
    val appContext = getApplication<Application>()
    val now = System.currentTimeMillis()
    triggerFeedback()
    viewModelScope.launch {
      val (_, nextDue) =
        medicationRepo.recordCareCheckIn(
          item = item,
          note = note,
          photoPath = photoPath,
          recordedAtMillis = now,
        )
      if (item.isEnabled) {
        MedicationReminderScheduler.scheduleCareReminder(
          appContext,
          item.copy(lastDoneAtMillis = now, nextDueAtMillis = nextDue),
        )
      }
    }
  }

  fun deleteCareRecord(record: CareRecordEntity) {
    val appContext = getApplication<Application>()
    triggerFeedback()
    viewModelScope.launch {
      medicationRepo.deleteCareRecord(record.id)
      CarePhotoStorage.deleteCarePhotoFile(appContext, record.photoPath)
    }
  }

  // --- Social Party Mini-Tools ---

  fun setSocialTab(tab: SocialPartyTab) {
    if (_uiState.value.socialParty.activeTab != tab) {
      triggerFeedback()
      _uiState.update { it.copy(socialParty = it.socialParty.copy(activeTab = tab)) }
    }
  }

  fun setDiceCount(count: Int) {
    val clamped = count.coerceIn(1, 2)
    if (_uiState.value.socialParty.diceCount != clamped) {
      triggerFeedback()
      val initial = SocialPartyMath.rollDice(clamped)
      _uiState.update {
        it.copy(
          socialParty =
            it.socialParty.copy(
              diceCount = clamped,
              diceValues = initial,
              isDiceHidden = false,
            )
        )
      }
    }
  }

  fun toggleDiceStealth() {
    triggerFeedback()
    _uiState.update { ui ->
      val nextStealth = !ui.socialParty.diceStealthCovered
      ui.copy(
        socialParty =
          ui.socialParty.copy(
            diceStealthCovered = nextStealth,
            isDiceHidden = if (!nextStealth) false else ui.socialParty.isDiceHidden,
          )
      )
    }
  }

  fun revealDice() {
    triggerFeedback()
    _uiState.update {
      it.copy(socialParty = it.socialParty.copy(isDiceHidden = false))
    }
  }

  fun rollDice() {
    val count = _uiState.value.socialParty.diceCount
    val covered = _uiState.value.socialParty.diceStealthCovered
    diceRollJob?.cancel()
    _uiState.update {
      it.copy(
        socialParty =
          it.socialParty.copy(
            isRollingDice = true,
            isDiceHidden = covered,
          )
      )
    }
    diceRollJob =
      viewModelScope.launch {
        val frameCount = 8
        for (i in 0 until frameCount) {
          val preview = SocialPartyMath.rollDice(count)
          _uiState.update {
            it.copy(socialParty = it.socialParty.copy(diceValues = preview))
          }
          if (settings.value.wheelClickSound) {
            audioEngine.playDiceKnock(pitchShift = 0.85f + (i % 3) * 0.14f)
          }
          if (settings.value.hapticsEnabled && i % 2 == 0) {
            _uiState.update { it.copy(hapticPulseCounter = it.hapticPulseCounter + 1) }
          }
          delay(50L + i * 10L)
        }
        val finalResult = SocialPartyMath.rollDice(count)
        if (settings.value.wheelClickSound) {
          audioEngine.playDiceKnock(pitchShift = 1.15f)
        }
        _uiState.update { ui ->
          val nextHistory = (listOf(finalResult) + ui.socialParty.diceHistory).take(6)
          ui.copy(
            hapticPulseCounter =
              if (settings.value.hapticsEnabled) ui.hapticPulseCounter + 1 else ui.hapticPulseCounter,
            socialParty =
              ui.socialParty.copy(
                diceValues = finalResult,
                isRollingDice = false,
                isDiceHidden = covered,
                diceHistory = nextHistory,
              ),
          )
        }
      }
  }

  fun spinBottle() {
    triggerFeedback()
    val delta = SocialPartyMath.randomSpinDeltaDegrees()
    _uiState.update { ui ->
      ui.copy(
        socialParty =
          ui.socialParty.copy(
            bottleTargetAngle = ui.socialParty.bottleTargetAngle + delta,
            bottleSpinCount = ui.socialParty.bottleSpinCount + 1,
          )
      )
    }
  }

  fun resetNumberBomb(maxPreset: Int = _uiState.value.socialParty.bombMaxPreset) {
    triggerFeedback()
    val safeMax = maxPreset.coerceIn(20, 999)
    _uiState.update { ui ->
      ui.copy(
        socialParty =
          ui.socialParty.copy(
            bombMaxPreset = safeMax,
            bombSecret = SocialPartyMath.pickBombNumber(1, safeMax),
            bombMinBound = 1,
            bombMaxBound = safeMax,
            bombAttempts = 0,
            bombHitNumber = null,
            bombStatusHint = "轮流输入 1 ~ $safeMax 的数字，避开炸弹",
          )
      )
    }
  }

  fun submitBombGuess(guess: Int) {
    val s = _uiState.value.socialParty
    if (s.bombHitNumber != null) return
    when (
      val outcome =
        SocialPartyMath.evaluateNumberBombGuess(
          guess = guess,
          secret = s.bombSecret,
          minBound = s.bombMinBound,
          maxBound = s.bombMaxBound,
          currentAttempts = s.bombAttempts,
        )
    ) {
      is BombGuessOutcome.OutOfRange -> {
        triggerFeedback()
        _uiState.update {
          it.copy(
            socialParty =
              it.socialParty.copy(
                bombStatusHint = "请输入 ${outcome.minBound} ~ ${outcome.maxBound} 之间的数字"
              )
          )
        }
      }
      is BombGuessOutcome.SafeNarrowed -> {
        triggerFeedback()
        _uiState.update {
          it.copy(
            socialParty =
              it.socialParty.copy(
                bombMinBound = outcome.nextMin,
                bombMaxBound = outcome.nextMax,
                bombAttempts = outcome.attempts,
                bombStatusHint = "安全！范围缩至 ${outcome.nextMin} ~ ${outcome.nextMax}",
              )
          )
        }
      }
      is BombGuessOutcome.HitBomb -> {
        if (settings.value.wheelClickSound) {
          audioEngine.playBombBoom()
        }
        _uiState.update { ui ->
          ui.copy(
            hapticPulseCounter =
              if (settings.value.hapticsEnabled) ui.hapticPulseCounter + 1 else ui.hapticPulseCounter,
            socialParty =
              ui.socialParty.copy(
                bombAttempts = outcome.attempts,
                bombHitNumber = outcome.bombNumber,
                bombStatusHint = "BOOM! 第 ${outcome.attempts} 步踩中炸弹 ${outcome.bombNumber}",
              ),
          )
        }
      }
    }
  }

  // --- LED Marquee & Life Progress ---

  fun saveLedMarqueeConfig(config: LedMarqueeConfig) {
    viewModelScope.launch {
      prefsRepo.saveLedMarqueeConfig(config)
    }
  }

  fun setLedFullscreen(active: Boolean) {
    triggerFeedback()
    _uiState.update {
      it.copy(socialParty = it.socialParty.copy(isLedFullscreen = active))
    }
  }

  fun saveLifeProgressConfig(config: LifeProgressConfig) {
    viewModelScope.launch {
      prefsRepo.saveLifeProgressConfig(config)
      LifeProgressWidgetProvider.updateAllWidgets(getApplication())
    }
  }

  // --- Marmot AI Assistant & Key Vault ---

  fun setAiOverlayOpen(open: Boolean) {
    triggerFeedback()
    _aiState.update {
      it.copy(
        isOverlayOpen = open,
        vault = aiKeyVault.readSnapshot(),
      )
    }
  }

  fun clearAiChatHistory() {
    triggerFeedback()
    aiSendJob?.cancel()
    _aiState.update {
      it.copy(
        isSending = false,
        activeToolStatus = null,
        messages = emptyList(),
      )
    }
  }

  fun saveAiConfig(
    provider: AiProviderType,
    modelId: String,
    baseUrl: String,
    newApiKeyOrNull: String?,
  ) {
    triggerFeedback()
    val res = aiKeyVault.saveConfig(provider, modelId, baseUrl, newApiKeyOrNull)
    res.fold(
      onSuccess = { snapshot ->
        _aiState.update {
          it.copy(
            vault = snapshot,
            testStatusMessage =
              if (snapshot.hasApiKey) "已使用 Android Keystore AES-256 加密保存（${snapshot.maskedKey}）"
              else "已更新模型配置（尚未输入 API Key）",
          )
        }
      },
      onFailure = { err ->
        _aiState.update {
          it.copy(testStatusMessage = err.message ?: "保存失败，请检查输入格式")
        }
      },
    )
  }

  fun clearAiApiKey() {
    triggerFeedback()
    val snapshot = aiKeyVault.clearApiKey()
    _aiState.update {
      it.copy(
        vault = snapshot,
        testStatusMessage = "已安全清除本地保存的 API Key",
      )
    }
  }

  fun testAiConnection() {
    val snapshot = aiKeyVault.readSnapshot()
    val rawKey = aiKeyVault.readRawApiKey()
    if (rawKey.isNullOrBlank()) {
      _aiState.update { it.copy(testStatusMessage = "请先保存有效的 API Key") }
      return
    }
    triggerFeedback()
    _aiState.update { it.copy(isTestingConnection = true, testStatusMessage = "正在通过 HTTPS 测试接口连通性…") }
    viewModelScope.launch {
      val result = aiClient.testConnection(snapshot, rawKey)
      _aiState.update { st ->
        st.copy(
          isTestingConnection = false,
          testStatusMessage =
            result.fold(
              onSuccess = { msg -> msg },
              onFailure = { err -> err.message ?: "测试失败" },
            ),
        )
      }
    }
  }

  fun sendAiPrompt(prompt: String) {
    val trimmed = prompt.trim()
    if (trimmed.isEmpty() || _aiState.value.isSending) return
    val rawKey = aiKeyVault.readRawApiKey()
    val snapshot = aiKeyVault.readSnapshot()
    if (rawKey.isNullOrBlank()) {
      _aiState.update {
        it.copy(
          messages =
            it.messages +
              AiChatMessage(role = AiChatRole.USER, text = trimmed) +
              AiChatMessage(
                role = AiChatRole.ASSISTANT,
                text = "尚未配置 API Key，请先点击右上角钥匙图标前往「机身设置」输入并加密保存你的密钥。",
                isError = true,
              ),
        )
      }
      return
    }

    val historyBefore = _aiState.value.messages
    val userMsg = AiChatMessage(role = AiChatRole.USER, text = trimmed)
    _aiState.update {
      it.copy(
        isSending = true,
        activeToolStatus = null,
        messages = historyBefore + userMsg,
      )
    }

    aiSendJob?.cancel()
    aiSendJob =
      viewModelScope.launch {
        var shouldMinimize = false
        try {
          val reply =
            aiClient.runConversationTurn(
              snapshot = snapshot,
              rawApiKey = rawKey,
              history = historyBefore,
              userPrompt = trimmed,
              onToolStepStatus = { status ->
                _aiState.update { it.copy(activeToolStatus = status) }
              },
              executeTool = { name, args ->
                val result = PocketPodAiHandler.executeTool(this@PocketPodViewModel, name, args)
                if (result.autoMinimizeOverlay) {
                  shouldMinimize = true
                }
                result
              },
            ).getOrThrow()

          _aiState.update {
            it.copy(
              isSending = false,
              activeToolStatus = null,
              isOverlayOpen = if (shouldMinimize) false else it.isOverlayOpen,
              messages =
                it.messages +
                  AiChatMessage(
                    role = AiChatRole.ASSISTANT,
                    text = reply.text,
                    toolActions = reply.executedBadges,
                    pendingActions = reply.pendingActions,
                  ),
            )
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          _aiState.update {
            it.copy(
              isSending = false,
              activeToolStatus = null,
              messages =
                it.messages +
                  AiChatMessage(
                    role = AiChatRole.ASSISTANT,
                    text = e.message ?: "请求失败，请检查网络连接或 API Key 配置",
                    isError = true,
                  ),
            )
          }
        }
      }
  }

  fun updateAiDraftPayload(
    messageId: String,
    actionId: String,
    updatedPayload: AiDraftPayload,
  ) {
    _aiState.update { st ->
      st.copy(
        messages =
          st.messages.map { msg ->
            if (msg.id != messageId) {
              msg
            } else {
              msg.copy(
                pendingActions =
                  msg.pendingActions.map { action ->
                    if (action.id == actionId && action.status == AiDraftStatus.PENDING) {
                      action.copy(payload = updatedPayload)
                    } else {
                      action
                    }
                  }
              )
            }
          }
      )
    }
  }

  fun confirmAiDraft(
    messageId: String,
    actionId: String,
    overridePayload: AiDraftPayload? = null,
  ) {
    val msg = _aiState.value.messages.firstOrNull { it.id == messageId } ?: return
    val action = msg.pendingActions.firstOrNull { it.id == actionId } ?: return
    if (action.status != AiDraftStatus.PENDING) return

    val payload = overridePayload ?: action.payload
    val resultNote = commitAiDraftPayload(payload)

    _aiState.update { st ->
      st.copy(
        messages =
          st.messages.map { item ->
            if (item.id != messageId) {
              item
            } else {
              item.copy(
                pendingActions =
                  item.pendingActions.map { pa ->
                    if (pa.id == actionId) {
                      pa.copy(
                        payload = payload,
                        status = AiDraftStatus.CONFIRMED,
                        resultNote = resultNote,
                      )
                    } else {
                      pa
                    }
                  }
              )
            }
          }
      )
    }
  }

  fun cancelAiDraft(messageId: String, actionId: String) {
    triggerFeedback()
    _aiState.update { st ->
      st.copy(
        messages =
          st.messages.map { item ->
            if (item.id != messageId) {
              item
            } else {
              item.copy(
                pendingActions =
                  item.pendingActions.map { pa ->
                    if (pa.id == actionId && pa.status == AiDraftStatus.PENDING) {
                      pa.copy(
                        status = AiDraftStatus.CANCELLED,
                        resultNote = "已放弃本次写入，未修改本地数据",
                      )
                    } else {
                      pa
                    }
                  }
              )
            }
          }
      )
    }
  }

  private fun commitAiDraftPayload(payload: AiDraftPayload): String {
    return when (payload) {
      is AiDraftPayload.CarMaintenanceLog -> {
        saveCarMaintenanceLog(
          CarMaintenanceLogEntity(
            vehicleId = payload.vehicleId,
            categoryName = payload.categoryName,
            title = payload.itemTitle.trim().ifBlank { payload.category.label },
            odometerKm = payload.odometerKm.coerceAtLeast(0),
            serviceDateMillis = payload.dateMillis,
            locationShop = payload.locationShop.trim(),
            costYuan = payload.costYuan.coerceAtLeast(0.0),
            notes = payload.notes.trim(),
            nextDueIntervalKm = payload.nextDueIntervalKm?.takeIf { it > 0 },
            nextDueMonths = payload.nextDueMonths?.takeIf { it > 0 },
          )
        )
        selectCarVehicle(payload.vehicleId)
        setCarCareTab(CarCareTab.LOGS)
        "已写入「${payload.vehicleName}」维保记录"
      }
      is AiDraftPayload.CarOdometerUpdate -> {
        updateCarOdometer(payload.vehicleId, payload.newOdometerKm)
        selectCarVehicle(payload.vehicleId)
        "已更新「${payload.vehicleName}」里程至 ${payload.newOdometerKm} km"
      }
      is AiDraftPayload.CarVehicle -> {
        saveCarVehicle(
          id = 0L,
          name = payload.name,
          plateNumber = payload.plateNumber,
          modelYear = payload.modelYear,
          odometerKm = payload.odometerKm,
          specsNote = payload.specsNote,
        )
        "已新增车辆「${payload.name}」"
      }
      is AiDraftPayload.LocationWaypoint -> {
        saveLocationWaypointRecord(
          LocationWaypointRecord(
            name = payload.name.trim().ifBlank { payload.category },
            category = payload.category.trim().ifBlank { "打卡点" },
            note = payload.note.trim(),
            latitude = payload.latitude,
            longitude = payload.longitude,
            altitude = payload.altitude,
          )
        )
        setOutdoorPage(OutdoorPage.WAYPOINTS)
        "已保存航点「${payload.name}」"
      }
      is AiDraftPayload.WorkoutPlan -> {
        saveWorkoutPlanPreset(
          name = payload.name,
          workSeconds = payload.workSeconds,
          restSeconds = payload.restSeconds,
          totalRounds = payload.totalRounds,
        )
        "已保存训练计划「${payload.name}」"
      }
      is AiDraftPayload.LifeProgressConfigDraft -> {
        val current = settings.value.lifeConfig
        saveLifeProgressConfig(
          current.copy(
            birthYear = payload.birthYear.coerceIn(1900, 2100),
            birthMonth = payload.birthMonth.coerceIn(1, 12),
            birthDay = payload.birthDay.coerceIn(1, 31),
            expectedLifespanYears = payload.expectedLifespanYears.coerceIn(30, 120),
            pinOnHome = payload.pinOnHome ?: current.pinOnHome,
          )
        )
        "已更新人生进度与桌面小组件"
      }
      is AiDraftPayload.HomeMottoDraft -> {
        setHomeMotto(payload.newMotto.trim())
        "已更新主页欢迎语"
      }
      is AiDraftPayload.MedicationProfileDraft -> {
        saveMedicationProfile(
          id = 0L,
          name = payload.name,
          relation = payload.relation,
          conditions = payload.conditions,
          allergyNote = payload.allergyNote,
          doctorNote = payload.doctorNote,
        )
        setHealthBranch(HealthBranch.MEDICATION)
        setMedicationTab(MedicationTab.PROFILE)
        "已新建健康档案「${payload.name}」"
      }
      is AiDraftPayload.MedicationPlanDraft -> {
        saveMedicationPlan(
          MedicationPlanEntity(
            profileId = payload.profileId,
            name = payload.name.trim(),
            dosageText = payload.dosageText.trim().ifBlank { "1 片" },
            conditionTag = payload.conditionTag.trim().ifBlank { "日常保健" },
            mealTimingName = payload.mealTimingName,
            timesCsv = payload.timesCsv,
            daysOfWeekCsv = payload.daysOfWeekCsv,
            remainingStock = payload.remainingStock,
            notes = payload.notes.trim(),
            isEnabled = true,
          )
        )
        selectMedicationProfile(payload.profileId)
        setHealthBranch(HealthBranch.MEDICATION)
        setMedicationTab(MedicationTab.TODAY)
        "已添加用药计划「${payload.name}」并开启提醒"
      }
      is AiDraftPayload.MedicationIntakeDraft -> {
        val plan = _uiState.value.medication.plans.firstOrNull { it.id == payload.planId }
        if (plan != null) {
          recordMedicationDose(
            plan = plan,
            dateKey = payload.dateKey,
            scheduledTimeText = payload.scheduledTimeText,
            status = payload.status,
          )
          selectMedicationProfile(plan.profileId)
          setHealthBranch(HealthBranch.MEDICATION)
          setMedicationTab(MedicationTab.TODAY)
          "已记录「${plan.name}」${payload.scheduledTimeText} ${payload.status.label}"
        } else {
          "未找到对应药品计划，请重新查询后再试"
        }
      }
      is AiDraftPayload.CareItemDraft -> {
        val nextDue =
          LoveCareMath.computeInitialNextDueMillis(
            intervalDays = payload.intervalDays.coerceIn(1, 365),
            reminderTimeText = payload.reminderTimeText,
            startToday = payload.startToday,
          )
        saveCareItem(
          CareItemEntity(
            title = payload.titleText.trim().ifBlank { payload.category.label },
            personName = payload.personName.trim().ifBlank { "孩子" },
            categoryName = payload.categoryName,
            intervalDays = payload.intervalDays.coerceIn(1, 365),
            reminderTimeText = payload.reminderTimeText,
            nextDueAtMillis = nextDue,
            notes = payload.notes.trim(),
            isEnabled = true,
          )
        )
        setHealthBranch(HealthBranch.LOVE_CARE)
        "已新建关爱提醒「${payload.titleText}」（每 ${payload.intervalDays} 天）"
      }
      is AiDraftPayload.CareCheckInDraft -> {
        val item = _uiState.value.medication.careItems.firstOrNull { it.id == payload.itemId }
        if (item != null) {
          recordCareCheckIn(item = item, note = payload.note, photoPath = null)
          setHealthBranch(HealthBranch.LOVE_CARE)
          "已完成「${item.title}」打卡，下次提醒已顺延"
        } else {
          "未找到对应关爱事项，请重新查询后再试"
        }
      }
      is AiDraftPayload.MedicationRestockDraft -> {
        val plan = _uiState.value.medication.plans.firstOrNull { it.id == payload.planId }
        if (plan != null) {
          val delta = payload.addDelta.coerceIn(1, 500)
          restockMedicationPlan(plan.id, delta)
          selectMedicationProfile(plan.profileId)
          setHealthBranch(HealthBranch.MEDICATION)
          setMedicationTab(MedicationTab.PROFILE)
          "已为「${plan.name}」补充 $delta 份库存"
        } else {
          "未找到对应药品计划，请重新查询后再试"
        }
      }
      is AiDraftPayload.DeviceSettingsDraft -> {
        val finish = payload.shellFinishName?.let { name -> runCatching { ShellFinish.valueOf(name) }.getOrNull() }
        applyDeviceSettings(
          shellFinish = finish,
          wheelClickSound = payload.wheelClickSound,
          hapticsEnabled = payload.hapticsEnabled,
          a4ReferenceHz = payload.a4ReferenceHz,
        )
        "已应用新的机身设置"
      }
      is AiDraftPayload.PantryBatchDraft -> {
        val now = System.currentTimeMillis()
        payload.items.forEach { draft ->
          val catalog = draft.catalogKey?.let { key -> FoodCatalog.entries.firstOrNull { it.key == key } }
            ?: FoodCatalog.findMatch(draft.name)
          val shelfDays = draft.shelfLifeDays.coerceIn(1, 1825)
          savePantryItem(
            PantryItemEntity(
              name = draft.name.trim(),
              categoryName = draft.categoryName,
              storageZoneName = draft.storageZoneName,
              quantity = draft.quantity.coerceAtLeast(0.1),
              unit = draft.unit.trim().ifBlank { "份" },
              addedAtMillis = now,
              expiryAtMillis = PantryMath.computeExpiryMillis(now, shelfDays),
              shelfLifeDays = shelfDays,
              caloriesPer100g = draft.caloriesPer100g ?: catalog?.caloriesPer100g,
              proteinG = draft.proteinG ?: catalog?.proteinG,
              carbsG = draft.carbsG ?: catalog?.carbsG,
              fatG = draft.fatG ?: catalog?.fatG,
              nutritionTag = draft.nutritionTag.ifBlank { catalog?.nutritionTag.orEmpty() },
              notes = draft.notes.trim(),
              catalogKey = catalog?.key,
            )
          )
        }
        setPantryBranch(PantryBranch.INVENTORY)
        if (payload.items.size == 1) {
          "已放入「${payload.items.first().name}」"
        } else {
          "已批量放入 ${payload.items.size} 种食材"
        }
      }
      is AiDraftPayload.PantryConsumeDraft -> {
        payload.items.forEach { entry ->
          if (entry.removeAll || entry.remainingAfter <= 0.001) {
            deletePantryItem(entry.itemId)
          } else {
            adjustPantryItemQuantity(entry.itemId, -entry.consumeDelta)
          }
        }
        setPantryBranch(PantryBranch.INVENTORY)
        "已更新 ${payload.items.size} 种食材库存"
      }
      is AiDraftPayload.FamilyRecipeDraft -> {
        saveFamilyRecipe(
          FamilyRecipeEntity(
            title = payload.dishTitle.trim(),
            categoryName = payload.categoryName,
            ingredientsText = payload.ingredientsText.trim(),
            stepsText = payload.stepsText.trim(),
            cookMinutes = payload.cookMinutes.coerceIn(1, 480),
            servings = payload.servings.coerceIn(1, 20),
            rating = payload.rating.coerceIn(1, 5),
            tipsNote = payload.tipsNote.trim(),
            isFavorite = payload.isFavorite,
          )
        )
        setPantryBranch(PantryBranch.RECIPES)
        "已将「${payload.dishTitle}」收入家庭菜谱本"
      }
    }
  }

  // --- Household Pantry & Family Recipes ---

  fun setPantryBranch(branch: PantryBranch) {
    triggerFeedback()
    _uiState.update { it.copy(pantry = it.pantry.copy(activeBranch = branch)) }
  }

  fun savePantryItem(item: PantryItemEntity) {
    if (item.name.isBlank()) return
    triggerFeedback()
    viewModelScope.launch {
      pantryRepo.savePantryItem(item)
    }
  }

  fun adjustPantryItemQuantity(itemId: Long, delta: Double) {
    triggerFeedback()
    viewModelScope.launch {
      pantryRepo.adjustQuantity(itemId, delta)
    }
  }

  fun deletePantryItem(itemId: Long) {
    triggerFeedback()
    viewModelScope.launch {
      pantryRepo.deletePantryItem(itemId)
    }
  }

  fun saveFamilyRecipe(recipe: FamilyRecipeEntity) {
    if (recipe.title.isBlank()) return
    triggerFeedback()
    viewModelScope.launch {
      pantryRepo.saveRecipe(recipe)
    }
  }

  fun toggleRecipeFavorite(recipeId: Long, favorite: Boolean) {
    triggerFeedback()
    viewModelScope.launch {
      pantryRepo.setRecipeFavorite(recipeId, favorite)
    }
  }

  fun markRecipeCooked(recipeId: Long) {
    triggerFeedback()
    viewModelScope.launch {
      pantryRepo.markRecipeCooked(recipeId)
    }
  }

  fun deleteFamilyRecipe(recipeId: Long) {
    triggerFeedback()
    viewModelScope.launch {
      val existing = pantryRepo.getRecipeById(recipeId)
      if (existing?.photoPath != null) {
        PantryPhotoStorage.deleteRecipePhotoFile(getApplication(), existing.photoPath)
      }
      pantryRepo.deleteRecipe(recipeId)
    }
  }

  fun openAiWithOptionalPrompt(prompt: String?) {
    setAiOverlayOpen(true)
    if (!prompt.isNullOrBlank()) {
      sendAiPrompt(prompt)
    }
  }

  fun setHomeViewMode(mode: HomeViewMode) {
    triggerFeedback()
    _uiState.update { it.copy(homeViewMode = mode) }
  }

  fun openAiVoiceImmediately() {
    triggerFeedback()
    _aiState.update {
      it.copy(
        isOverlayOpen = true,
        autoStartVoiceToken = it.autoStartVoiceToken + 1L,
      )
    }
  }

  fun performImmediateAiDiceRoll(count: Int, stealthCovered: Boolean): List<Int> {
    val safeCount = count.coerceIn(1, 2)
    val rolled = SocialPartyMath.rollDice(safeCount)
    if (settings.value.wheelClickSound) {
      audioEngine.playDiceKnock(pitchShift = 1.1f)
    }
    _uiState.update { ui ->
      val nextHistory = (listOf(rolled) + ui.socialParty.diceHistory).take(6)
      ui.copy(
        hapticPulseCounter = if (settings.value.hapticsEnabled) ui.hapticPulseCounter + 1 else ui.hapticPulseCounter,
        socialParty =
          ui.socialParty.copy(
            diceCount = safeCount,
            diceValues = rolled,
            diceStealthCovered = stealthCovered,
            isDiceHidden = stealthCovered,
            isRollingDice = false,
            diceHistory = nextHistory,
          ),
      )
    }
    return rolled
  }

  private fun cycleSelectedSetting(dir: Int) {
    when (_uiState.value.settingsIndex) {
      0 -> {
        val finishes = ShellFinish.entries
        val cur = finishes.indexOf(settings.value.shellFinish)
        val next = finishes[(cur + dir + finishes.size) % finishes.size]
        viewModelScope.launch { prefsRepo.setShellFinish(next) }
      }
      1 -> toggleWheelClickSound()
      2 -> toggleHaptics()
      3 -> adjustA4Pitch(dir)
    }
  }

  // --- Privacy Lock & Verification ---

  fun setAuthPromptInFlight(inFlight: Boolean) {
    isAuthPromptInFlight = inFlight
  }

  fun unlockApp() {
    lastBackgroundedAtElapsedMs = null
    _isAppLocked.value = false
  }

  fun lockAppNow() {
    if (settings.value.privacyLock.enabled || PodPreferencesRepository.isPrivacyLockEnabledSync(getApplication())) {
      lastBackgroundedAtElapsedMs = null
      _isAppLocked.value = true
    }
  }

  fun onAppMovedToBackground() {
    if (isAuthPromptInFlight) return
    val enabled = settings.value.privacyLock.enabled || PodPreferencesRepository.isPrivacyLockEnabledSync(getApplication())
    if (enabled) {
      lastBackgroundedAtElapsedMs = SystemClock.elapsedRealtime()
    }
  }

  fun onAppReturnedToForeground() {
    if (isAuthPromptInFlight) return
    val cfg = settings.value.privacyLock
    val enabled = cfg.enabled || PodPreferencesRepository.isPrivacyLockEnabledSync(getApplication())
    if (!enabled) {
      _isAppLocked.value = false
      lastBackgroundedAtElapsedMs = null
      return
    }
    val bgAt = lastBackgroundedAtElapsedMs ?: return
    val elapsed = SystemClock.elapsedRealtime() - bgAt
    if (elapsed >= cfg.lockTimeout.timeoutMillis) {
      _isAppLocked.value = true
    }
    lastBackgroundedAtElapsedMs = null
  }

  fun savePrivacyLockConfig(
    enabled: Boolean,
    authMode: PrivacyAuthMode,
    lockTimeout: PrivacyLockTimeout,
    hideInRecents: Boolean,
  ) {
    viewModelScope.launch {
      prefsRepo.savePrivacyLockConfig(
        enabled = enabled,
        authMode = authMode,
        lockTimeout = lockTimeout,
        hideInRecents = hideInRecents,
      )
      if (!enabled) {
        _isAppLocked.value = false
        lastBackgroundedAtElapsedMs = null
      }
    }
  }

  fun savePrivacyPasscode(pin: String) {
    viewModelScope.launch {
      prefsRepo.savePrivacyPasscode(pin)
    }
  }

  fun clearPrivacyPasscode() {
    viewModelScope.launch {
      prefsRepo.clearPrivacyPasscode()
    }
  }

  suspend fun verifyPrivacyPasscode(pin: String): Boolean =
    prefsRepo.verifyPrivacyPasscode(pin)

  // --- Pocket Fast Transfer (Zero-Data LAN Transfer) ---

  private var lanServer: LanTransferServer? = null
  private var lanBeacon: LanDiscoveryBeacon? = null

  fun enterLanTransferScreen() {
    refreshLanNetwork()
    if (lanBeacon == null) {
      lanBeacon =
        LanDiscoveryBeacon { peer ->
          _uiState.update { ui ->
            val now = System.currentTimeMillis()
            val fresh =
              (ui.lanTransfer.nearbyPeers.filter { it.id != peer.id && now - it.lastSeenMillis < 10_000L } + peer)
                .sortedBy { it.deviceName }
            ui.copy(lanTransfer = ui.lanTransfer.copy(nearbyPeers = fresh))
          }
        }.also { it.start() }
    }
  }

  fun leaveLanTransferScreen() {
    // Keep server running if actively transferring? Stop beacon discovery cleanly
    lanBeacon?.stop()
    lanBeacon = null
    if (!_uiState.value.lanTransfer.isServerRunning) {
      stopLanServerInternal()
    }
  }

  fun refreshLanNetwork() {
    val ip = LanTransferUtils.findLocalLanIp()
    _uiState.update { ui ->
      val lt = ui.lanTransfer
      val nextUrl =
        if (lt.isServerRunning && ip != null && lt.serverPort > 0) {
          "http://$ip:${lt.serverPort}/?t=${lt.sessionToken}"
        } else {
          lt.shareUrl
        }
      ui.copy(
        lanTransfer =
          lt.copy(
            localIp = ip,
            shareUrl = nextUrl,
            statusMessage =
              if (ip == null) "请先连接同一 Wi-Fi，或开启手机热点让对方连入"
              else if (lt.isServerRunning) lt.statusMessage
              else null,
            isError = ip == null,
          )
      )
    }
  }

  fun setLanTransferMode(mode: LanTransferMode) {
    if (_uiState.value.lanTransfer.mode == mode) return
    if (_uiState.value.lanTransfer.isServerRunning) {
      stopLanServerInternal()
    }
    _uiState.update { ui ->
      ui.copy(
        lanTransfer =
          ui.lanTransfer.copy(
            mode = mode,
            statusMessage = null,
            isError = false,
          )
      )
    }
    lanBeacon?.advertiseMode = mode
  }

  fun addLanShareUris(uris: List<android.net.Uri>) {
    viewModelScope.launch(Dispatchers.IO) {
      val resolved = uris.map { resolveShareableFile(getApplication(), it) }
      _uiState.update { ui ->
        val existingUris = ui.lanTransfer.selectedFiles.map { it.uri }.toSet()
        val dedup = resolved.filterNot { it.uri in existingUris }
        ui.copy(
          lanTransfer =
            ui.lanTransfer.copy(
              selectedFiles = ui.lanTransfer.selectedFiles + dedup,
              statusMessage = null,
              isError = false,
            )
        )
      }
    }
  }

  fun removeLanShareFile(fileId: String) {
    _uiState.update { ui ->
      ui.copy(
        lanTransfer =
          ui.lanTransfer.copy(
            selectedFiles = ui.lanTransfer.selectedFiles.filterNot { it.id == fileId }
          )
      )
    }
  }

  fun clearLanShareFiles() {
    _uiState.update { ui ->
      ui.copy(lanTransfer = ui.lanTransfer.copy(selectedFiles = emptyList()))
    }
  }

  fun clearLanTransfers() {
    _uiState.update { ui ->
      ui.copy(
        lanTransfer =
          ui.lanTransfer.copy(
            transfers = emptyList(),
            totalTransferredBytes = 0L,
            currentSpeedBytesPerSec = 0.0,
          )
      )
    }
  }

  fun toggleLanServer() {
    if (_uiState.value.lanTransfer.isServerRunning) {
      stopLanServerInternal()
      return
    }
    val ip = LanTransferUtils.findLocalLanIp()
    if (ip == null) {
      _uiState.update { ui ->
        ui.copy(
          lanTransfer =
            ui.lanTransfer.copy(
              localIp = null,
              statusMessage = "未检测到局域网 Wi-Fi / 热点 IP，请先连接同一网络",
              isError = true,
            )
        )
      }
      return
    }
    val mode = _uiState.value.lanTransfer.mode
    if (mode == LanTransferMode.SEND && _uiState.value.lanTransfer.selectedFiles.isEmpty()) {
      _uiState.update { ui ->
        ui.copy(
          lanTransfer =
            ui.lanTransfer.copy(
              statusMessage = "请先选择至少一个照片、视频或文件",
              isError = true,
            )
        )
      }
      return
    }

    val token = LanTransferUtils.generateSessionToken()
    val pin = LanTransferUtils.generatePairingCode()
    val server =
      LanTransferServer(
        context = getApplication(),
        mode = mode,
        sharedFilesProvider = { _uiState.value.lanTransfer.selectedFiles },
        sessionToken = token,
        pairingCode = pin,
        callbacks =
          object : LanTransferCallbacks {
            override fun onTransferUpdated(item: TransferLogItem) {
              updateLanTransferItem(item)
            }

            override fun onStatus(message: String, isError: Boolean) {
              _uiState.update { ui ->
                ui.copy(lanTransfer = ui.lanTransfer.copy(statusMessage = message, isError = isError))
              }
            }
          },
      )

    runCatching {
      val port = server.start()
      lanServer = server
      lanBeacon?.advertisePort = port
      lanBeacon?.advertiseMode = mode
      val url = "http://$ip:$port/?t=$token"
      _uiState.update { ui ->
        ui.copy(
          lanTransfer =
            ui.lanTransfer.copy(
              isServerRunning = true,
              localIp = ip,
              serverPort = port,
              sessionToken = token,
              pairingCode = pin,
              shareUrl = url,
              statusMessage = "局域网快传通道已开启，仅在同一 Wi-Fi 内有效",
              isError = false,
            )
        )
      }
    }.onFailure { err ->
      server.stop()
      _uiState.update { ui ->
        ui.copy(
          lanTransfer =
            ui.lanTransfer.copy(
              isServerRunning = false,
              statusMessage = "启动失败：${err.localizedMessage ?: "端口不可用"}",
              isError = true,
            )
        )
      }
    }
  }

  private fun stopLanServerInternal() {
    lanServer?.stop()
    lanServer = null
    lanBeacon?.advertisePort = 0
    _uiState.update { ui ->
      ui.copy(
        lanTransfer =
          ui.lanTransfer.copy(
            isServerRunning = false,
            serverPort = 0,
            sessionToken = "",
            pairingCode = "",
            shareUrl = "",
            currentSpeedBytesPerSec = 0.0,
            statusMessage = "快传通道已关闭，临时链接已失效",
            isError = false,
          )
      )
    }
  }

  fun sendLanFilesToPeer(peer: LanPeerDevice, pairingPin: String) {
    val files = _uiState.value.lanTransfer.selectedFiles
    if (files.isEmpty()) return
    viewModelScope.launch(Dispatchers.IO) {
      var successCount = 0
      var lastErr: String? = null
      for (file in files) {
        val result =
          LanDirectSender.pushFile(
            context = getApplication(),
            peerIp = peer.ip,
            peerPort = peer.port,
            pairingPin = pairingPin,
            file = file,
            onProgress = { item -> updateLanTransferItem(item) },
          )
        if (result.isSuccess) successCount++ else lastErr = result.exceptionOrNull()?.localizedMessage
      }
      _uiState.update { ui ->
        ui.copy(
          lanTransfer =
            ui.lanTransfer.copy(
              statusMessage =
                if (successCount == files.size) "已直推全部 $successCount 个文件到 ${peer.deviceName}"
                else "成功 $successCount/${files.size} 个${lastErr?.let { " · $it" } ?: ""}",
              isError = successCount < files.size,
            )
        )
      }
    }
  }

  private fun updateLanTransferItem(item: TransferLogItem) {
    _uiState.update { ui ->
      val prev = ui.lanTransfer.transfers
      val idx = prev.indexOfFirst { it.id == item.id }
      val nextList =
        if (idx >= 0) prev.toMutableList().apply { set(idx, item) }
        else (listOf(item) + prev).take(40)
      val activeSpeed = nextList.filter { it.status == TransferStatus.ACTIVE }.sumOf { it.speedBytesPerSec }
      val totalDone = nextList.sumOf { it.transferredBytes }
      ui.copy(
        lanTransfer =
          ui.lanTransfer.copy(
            transfers = nextList,
            currentSpeedBytesPerSec = activeSpeed,
            totalTransferredBytes = totalDone,
          )
      )
    }
  }

  // --- GitHub Releases Update Notifier ---

  private var appUpdateCheckJob: Job? = null

  private suspend fun maybeAutoCheckForAppUpdate() {
    val cfg = prefsRepo.readAppUpdateConfig()
    if (!cfg.autoCheckEnabled) return
    val now = System.currentTimeMillis()
    if (cfg.lastCheckEpochMs > 0L && now - cfg.lastCheckEpochMs < AppUpdateUtils.AUTO_CHECK_COOLDOWN_MS) {
      return
    }
    runAppUpdateCheck(manual = false)
  }

  fun checkForAppUpdateNow() {
    runAppUpdateCheck(manual = true)
  }

  suspend fun checkForAppUpdateForAi(): AppUpdateUiState {
    val cfg = prefsRepo.readAppUpdateConfig()
    _uiState.update { ui -> ui.copy(appUpdate = ui.appUpdate.copy(status = UpdateCheckStatus.Checking)) }
    val outcome = updateChecker.fetchLatestRelease(cfg.repoSlug)
    val now = System.currentTimeMillis()
    prefsRepo.setLastUpdateCheckEpochMs(now)
    applyUpdateFetchOutcome(outcome = outcome, nowMs = now, skippedTag = cfg.skippedTag, showDialogIfNew = false)
    return _uiState.value.appUpdate
  }

  private fun runAppUpdateCheck(manual: Boolean) {
    if (appUpdateCheckJob?.isActive == true) return
    appUpdateCheckJob =
      viewModelScope.launch {
        val cfg = prefsRepo.readAppUpdateConfig()
        _uiState.update { ui ->
          ui.copy(appUpdate = ui.appUpdate.copy(status = UpdateCheckStatus.Checking))
        }
        val outcome = updateChecker.fetchLatestRelease(cfg.repoSlug)
        val now = System.currentTimeMillis()
        if (manual || outcome !is AppUpdateChecker.FetchOutcome.Failure) {
          prefsRepo.setLastUpdateCheckEpochMs(now)
        }
        applyUpdateFetchOutcome(
          outcome = outcome,
          nowMs = now,
          skippedTag = if (manual) "" else cfg.skippedTag,
          showDialogIfNew = true,
          silentOnError = !manual,
        )
      }
  }

  private fun applyUpdateFetchOutcome(
    outcome: AppUpdateChecker.FetchOutcome,
    nowMs: Long,
    skippedTag: String,
    showDialogIfNew: Boolean,
    silentOnError: Boolean = false,
  ) {
    val currentVer = BuildConfig.VERSION_NAME
    _uiState.update { ui ->
      val prev = ui.appUpdate
      val next =
        when (outcome) {
          is AppUpdateChecker.FetchOutcome.Success -> {
            val rel = outcome.release
            if (AppUpdateUtils.isNewerVersion(rel.tagName, currentVer)) {
              val isSkipped = skippedTag.isNotBlank() && skippedTag == rel.tagName
              prev.copy(
                status = UpdateCheckStatus.Available(rel),
                availableRelease = rel,
                showUpdateDialog = showDialogIfNew && !isSkipped,
                lastCheckEpochMs = nowMs,
              )
            } else {
              prev.copy(
                status = UpdateCheckStatus.UpToDate(currentVer),
                availableRelease = null,
                showUpdateDialog = false,
                lastCheckEpochMs = nowMs,
              )
            }
          }
          AppUpdateChecker.FetchOutcome.NoPublishedRelease ->
            prev.copy(
              status = UpdateCheckStatus.UpToDate(currentVer),
              availableRelease = null,
              showUpdateDialog = false,
              lastCheckEpochMs = nowMs,
            )
          is AppUpdateChecker.FetchOutcome.Failure ->
            if (silentOnError) {
              prev.copy(status = UpdateCheckStatus.Idle)
            } else {
              prev.copy(
                status = UpdateCheckStatus.Error(outcome.userMessage),
                lastCheckEpochMs = nowMs,
              )
            }
        }
      ui.copy(appUpdate = next)
    }
  }

  fun dismissAppUpdateDialog() {
    _uiState.update { ui ->
      ui.copy(appUpdate = ui.appUpdate.copy(showUpdateDialog = false))
    }
  }

  fun showAppUpdateDialog() {
    _uiState.update { ui ->
      if (ui.appUpdate.availableRelease != null) {
        ui.copy(appUpdate = ui.appUpdate.copy(showUpdateDialog = true))
      } else {
        ui
      }
    }
  }

  fun skipAppUpdateVersion(tagName: String) {
    viewModelScope.launch {
      prefsRepo.setSkippedUpdateTag(tagName)
      _uiState.update { ui ->
        ui.copy(appUpdate = ui.appUpdate.copy(showUpdateDialog = false))
      }
    }
  }

  fun clearSkippedAppUpdateVersion() {
    viewModelScope.launch {
      prefsRepo.setSkippedUpdateTag("")
    }
  }

  fun setAppUpdateAutoCheck(enabled: Boolean) {
    viewModelScope.launch {
      prefsRepo.setUpdateAutoCheckEnabled(enabled)
    }
  }

  fun saveAppUpdateRepoSlug(repoSlug: String) {
    viewModelScope.launch {
      prefsRepo.setUpdateRepoSlug(repoSlug)
      runAppUpdateCheck(manual = true)
    }
  }

  override fun onCleared() {
    super.onCleared()
    micJob?.cancel()
    metronomeJob?.cancel()
    workoutJob?.cancel()
    focusJob?.cancel()
    healthJob?.cancel()
    magnetFeedbackJob?.cancel()
    diceRollJob?.cancel()
    aiSendJob?.cancel()
    appUpdateCheckJob?.cancel()
    lanBeacon?.stop()
    lanServer?.stop()
    outdoorManager.stopLocationUpdates()
    outdoorManager.stopSensors()
    magnetManager.stopScanning()
    audioEngine.release()
  }
}
