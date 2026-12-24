package com.example.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.MusicTheory
import com.example.audio.PitchDetector
import com.example.audio.PitchReading
import com.example.audio.PodAudioEngine
import com.example.audio.TimerCue
import com.example.data.LocationWaypointRecord
import com.example.data.PodPreferencesRepository
import com.example.data.PodSettingsState
import com.example.data.WorkoutPlan
import com.example.data.WorkoutRecord
import com.example.sensors.OutdoorTelemetryManager
import com.example.sensors.OutdoorTelemetryState
import com.example.ui.theme.ShellFinish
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
  MAIN_MENU("PocketPod", "OS 2.6"),
  MUSIC_STUDIO("音乐助手", "AUDIO"),
  OUTDOOR_LAB("户外助手", "GNSS"),
  PRODUCTIVITY("锻炼助手", "WORKOUT"),
  AR_MEASURE("AR 测距仪", "AR"),
  SETTINGS("机身设置", "SETUP"),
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

data class PodMainUiState(
  val currentScreen: PodScreen = PodScreen.MAIN_MENU,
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
  val hapticPulseCounter: Long = 0L,
)

class PocketPodViewModel(application: Application) : AndroidViewModel(application) {
  private val prefsRepo = PodPreferencesRepository(application)
  private val audioEngine = PodAudioEngine()
  private val pitchDetector = PitchDetector()
  val outdoorManager = OutdoorTelemetryManager(application)

  val settings: StateFlow<PodSettingsState> =
    prefsRepo.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = PodSettingsState(),
    )

  val outdoorState: StateFlow<OutdoorTelemetryState> = outdoorManager.state

  private val _uiState = MutableStateFlow(PodMainUiState())
  val uiState: StateFlow<PodMainUiState> = _uiState.asStateFlow()

  private var micJob: Job? = null
  private var metronomeJob: Job? = null
  private var workoutJob: Job? = null
  private var focusJob: Job? = null
  private var healthJob: Job? = null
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
    outdoorManager.checkPermission()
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
  }

  fun goToMainMenu() {
    triggerFeedback()
    _uiState.update { it.copy(currentScreen = PodScreen.MAIN_MENU) }
  }

  fun selectMainMenuIndex(index: Int) {
    val clamped = index.coerceIn(0, 4)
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
        val next = (state.mainMenuIndex + delta).coerceIn(0, 4)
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
    val w = _uiState.value.workout
    if (w.phase != WorkoutPhase.IDLE) return
    var work = w.workSeconds
    var rest = w.restSeconds
    var rounds = w.totalRounds
    when (w.editField) {
      WorkoutEditField.WORK -> work = (work + delta * 5).coerceIn(10, 300)
      WorkoutEditField.REST -> rest = (rest + delta * 5).coerceIn(5, 180)
      WorkoutEditField.ROUNDS -> rounds = (rounds + delta).coerceIn(1, 30)
    }
    _uiState.update {
      it.copy(
        workout =
          it.workout.copy(
            workSeconds = work,
            restSeconds = rest,
            totalRounds = rounds,
            remainingSeconds = work,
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

  private fun pauseWorkoutTimer() {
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

  fun toggleFocusTimer() {
    triggerFeedback()
    if (_uiState.value.focus.isRunning) {
      focusJob?.cancel()
      focusJob = null
      _uiState.update { it.copy(focus = it.focus.copy(isRunning = false)) }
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

  override fun onCleared() {
    super.onCleared()
    micJob?.cancel()
    metronomeJob?.cancel()
    workoutJob?.cancel()
    focusJob?.cancel()
    healthJob?.cancel()
    outdoorManager.stopLocationUpdates()
    outdoorManager.stopSensors()
    audioEngine.release()
  }
}
