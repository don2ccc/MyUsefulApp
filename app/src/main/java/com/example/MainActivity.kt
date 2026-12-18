package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.LcdBezelContainer
import com.example.ui.components.PodMainMenuScreen
import com.example.ui.components.PodSettingsScreen
import com.example.ui.components.RetroClickWheel
import com.example.ui.screens.MusicStudioScreen
import com.example.ui.screens.OutdoorLabScreen
import com.example.ui.screens.ProductivityScreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.PocketPodTheme
import com.example.viewmodel.PocketPodViewModel
import com.example.viewmodel.PodScreen

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: PocketPodViewModel = viewModel()
      PocketPodApp(viewModel = viewModel)
    }
  }
}

@Composable
fun PocketPodApp(viewModel: PocketPodViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val outdoorState by viewModel.outdoorState.collectAsStateWithLifecycle()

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
          if (uiState.currentScreen == PodScreen.OUTDOOR_LAB) {
            viewModel.outdoorManager.startSensors()
            if (viewModel.outdoorManager.checkPermission()) {
              viewModel.outdoorManager.startLocationUpdates()
            }
          }
        }
        Lifecycle.Event.ON_STOP -> {
          viewModel.outdoorManager.stopLocationUpdates()
          viewModel.outdoorManager.stopSensors()
        }
        else -> {}
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  BackHandler(enabled = uiState.currentScreen != PodScreen.MAIN_MENU) {
    viewModel.goToMainMenu()
  }

  PocketPodTheme(finish = settings.shellFinish) {
    val palette = LocalPodPalette.current
    val isPlayingSomething =
      uiState.metronome.isPlaying || uiState.workout.isRunning || uiState.focus.isRunning

    // Outer metallic anodized iPod chassis
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(listOf(palette.shellTop, palette.shellBottom))
          )
          .drawBehind {
            // Subtle brushed horizontal grain lines
            val step = 4.dp.toPx()
            var y = 0f
            while (y < size.height) {
              drawLine(
                color = Color.White.copy(alpha = if (palette.isDarkLcd) 0.012f else 0.045f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f,
              )
              y += step
            }
          }
          .windowInsetsPadding(WindowInsets.safeDrawing),
      contentAlignment = Alignment.Center,
    ) {
      BoxWithConstraints(
        modifier =
          Modifier.fillMaxSize()
            .widthIn(max = 920.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp)
      ) {
        val boxMaxWidth = maxWidth
        val boxMaxHeight = maxHeight
        val isWideDeck = boxMaxWidth >= 600.dp && boxMaxWidth > boxMaxHeight

        val lcdContent: @Composable (Modifier) -> Unit = { lcdMod ->
          LcdBezelContainer(
            screenTitle = uiState.currentScreen.title,
            screenBadge = uiState.currentScreen.badge,
            showBackButton = uiState.currentScreen != PodScreen.MAIN_MENU,
            onBackClick = { viewModel.goToMainMenu() },
            isMetronomeActive = uiState.metronome.isPlaying,
            isTimerActive = uiState.workout.isRunning || uiState.focus.isRunning,
            isGpsLocked = outdoorState.hasLocationFix,
            modifier = lcdMod,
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
                  PodMainMenuScreen(
                    uiState = uiState,
                    outdoorState = outdoorState,
                    settings = settings,
                    onSelectIndex = viewModel::selectMainMenuIndex,
                    onOpenScreen = viewModel::openScreen,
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
                PodScreen.SETTINGS ->
                  PodSettingsScreen(
                    selectedIndex = uiState.settingsIndex,
                    settings = settings,
                    onSelectIndex = viewModel::selectSettingsIndex,
                    onSetShellFinish = viewModel::setShellFinish,
                    onToggleClickSound = viewModel::toggleWheelClickSound,
                    onToggleHaptics = viewModel::toggleHaptics,
                    onAdjustA4 = viewModel::adjustA4Pitch,
                  )
              }
            }
          }
        }

        if (isWideDeck) {
          // Landscape / Tablet Split Hardware Deck
          Row(
            modifier =
              Modifier.fillMaxSize()
                .clip(RoundedCornerShape(30.dp))
                .border(1.dp, palette.shellHighlight.copy(alpha = 0.35f), RoundedCornerShape(30.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            lcdContent(Modifier.weight(1.25f).fillMaxHeight())
            Column(
              modifier = Modifier.weight(0.85f).fillMaxHeight(),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              val wheelDiameter = minOf(boxMaxHeight * 0.72f, boxMaxWidth * 0.34f).coerceIn(190.dp, 280.dp)
              RetroClickWheel(
                isPlayingSomething = isPlayingSomething,
                onWheelStep = viewModel::onWheelStep,
                onMenuClick = viewModel::goToMainMenu,
                onPrevClick = viewModel::onWheelPrev,
                onNextClick = viewModel::onWheelNext,
                onPlayPauseClick = viewModel::onWheelPlayPause,
                onCenterClick = viewModel::onWheelCenter,
                modifier = Modifier.size(wheelDiameter),
              )
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = "POCKETPOD · FIELD & STUDIO",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                letterSpacing = 1.6.sp,
                color = palette.wheelGlyph.copy(alpha = 0.55f),
              )
            }
          }
        } else {
          // Classic Vertical Handheld iPod Proportions
          val wheelDiameter = minOf(maxWidth * 0.72f, maxHeight * 0.38f).coerceIn(200.dp, 276.dp)
          Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            lcdContent(Modifier.weight(1f).fillMaxWidth())

            Spacer(modifier = Modifier.height(14.dp))

            RetroClickWheel(
              isPlayingSomething = isPlayingSomething,
              onWheelStep = viewModel::onWheelStep,
              onMenuClick = viewModel::goToMainMenu,
              onPrevClick = viewModel::onWheelPrev,
              onNextClick = viewModel::onWheelNext,
              onPlayPauseClick = viewModel::onWheelPlayPause,
              onCenterClick = viewModel::onWheelCenter,
              modifier = Modifier.size(wheelDiameter),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
              text = "POCKETPOD · CLASSIC UTILITY",
              fontFamily = JetBrainsMonoFamily,
              fontSize = 9.5.sp,
              letterSpacing = 1.8.sp,
              color = palette.wheelGlyph.copy(alpha = 0.55f),
            )
          }
        }
      }
    }
  }
}
