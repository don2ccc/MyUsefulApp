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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.screens.ArMeasureScreen
import com.example.ui.screens.MusicStudioScreen
import com.example.ui.screens.OutdoorLabScreen
import com.example.ui.screens.ProductivityScreen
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

    // Outer metallic anodized chassis background filling 100% edge-to-edge
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(listOf(palette.shellTop, palette.shellBottom))
          )
          .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Full-screen LCD Glass Container
        LcdBezelContainer(
          screenTitle = uiState.currentScreen.title,
          screenBadge = uiState.currentScreen.badge,
          showBackButton = uiState.currentScreen != PodScreen.MAIN_MENU,
          onBackClick = { viewModel.goToMainMenu() },
          isMetronomeActive = uiState.metronome.isPlaying,
          isTimerActive = uiState.workout.isRunning || uiState.focus.isRunning || uiState.health.isRunning,
          isGpsLocked = outdoorState.hasLocationFix,
          modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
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

        // Modern Tactile Bottom Navigation Bar
        PodBottomNavigationBar(
          currentScreen = uiState.currentScreen,
          onSelectScreen = { screen ->
            viewModel.openScreen(screen)
          },
          isMetronomeActive = uiState.metronome.isPlaying,
          isTimerActive = uiState.workout.isRunning || uiState.focus.isRunning || uiState.health.isRunning,
          isGpsLocked = outdoorState.hasLocationFix,
        )
      }
    }
  }
}

@Composable
private fun PodBottomNavigationBar(
  currentScreen: PodScreen,
  onSelectScreen: (PodScreen) -> Unit,
  isMetronomeActive: Boolean,
  isTimerActive: Boolean,
  isGpsLocked: Boolean,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  val items = remember {
    listOf(
      Triple("音乐", Icons.Rounded.MusicNote, PodScreen.MUSIC_STUDIO),
      Triple("户外", Icons.Rounded.Explore, PodScreen.OUTDOOR_LAB),
      Triple("测距", Icons.Rounded.Straighten, PodScreen.AR_MEASURE),
      Triple("锻炼", Icons.Rounded.FitnessCenter, PodScreen.PRODUCTIVITY),
      Triple("设置", Icons.Rounded.Settings, PodScreen.SETTINGS),
    )
  }

  Surface(
    color = palette.lcdSurface.copy(alpha = 0.95f),
    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
    tonalElevation = 6.dp,
    shadowElevation = 8.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 8.dp),
      horizontalArrangement = Arrangement.SpaceAround,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      items.forEach { (label, icon, screen) ->
        val selected = currentScreen == screen
        val activeColor = palette.accentPrimary
        val inactiveColor = palette.lcdTextSecondary

        Box(
          modifier =
            Modifier.weight(1f)
              .clip(RoundedCornerShape(12.dp))
              .background(if (selected) activeColor.copy(alpha = 0.16f) else Color.Transparent)
              .clickable { onSelectScreen(screen) }
              .padding(vertical = 6.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Box(contentAlignment = Alignment.TopEnd) {
              Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) activeColor else inactiveColor,
                modifier = Modifier.size(22.dp),
              )
              // Status dot indicator for running background tasks
              val showDot = when (screen) {
                PodScreen.MUSIC_STUDIO -> isMetronomeActive
                PodScreen.PRODUCTIVITY -> isTimerActive
                PodScreen.OUTDOOR_LAB -> isGpsLocked
                else -> false
              }
              if (showDot) {
                Box(
                  modifier =
                    Modifier.size(6.dp)
                      .clip(CircleShape)
                      .background(if (screen == PodScreen.PRODUCTIVITY) palette.accentSecondary else palette.accentPositive)
                )
              }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = label,
              style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
              ),
              color = if (selected) activeColor else inactiveColor,
            )
          }
        }
      }
    }
  }
}
