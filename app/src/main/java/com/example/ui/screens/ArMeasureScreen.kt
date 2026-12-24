package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ar.ArMeasureMath
import com.example.ar.ArPoint3D
import com.example.ar.MeasureUnit
import com.example.ar.ScreenPoint2D
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularMediumStyle
import com.example.ui.theme.TabularSmallStyle
import com.google.ar.core.Anchor
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.DepthPoint
import com.google.ar.core.Frame
import com.google.ar.core.HitResult
import com.google.ar.core.InstantPlacementPoint
import com.google.ar.core.Plane
import com.google.ar.core.Point
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.TrackingState
import io.github.sceneview.ar.ARSceneView
import io.github.sceneview.ar.node.AnchorNode
import io.github.sceneview.node.SphereNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberMaterialLoader
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private enum class ArAvailabilityUiState {
  CHECKING,
  SUPPORTED_INSTALLED,
  INSTALL_REQUIRED,
  UNSUPPORTED,
}

private data class PlacedArAnchor(
  val id: Long,
  val anchor: Anchor,
  val point3D: ArPoint3D,
)

private data class LockedArSegment(
  val id: Long,
  val start: PlacedArAnchor,
  val end: PlacedArAnchor,
  val isVerticalLocked: Boolean,
) {
  val distanceMeters: Float
    get() = ArMeasureMath.computeDistanceMeters(
      start = start.point3D,
      end = end.point3D,
      lockVertical = isVerticalLocked,
    )

  val midpoint: ArPoint3D
    get() = start.point3D.midpointTo(end.point3D)
}

@Composable
fun ArMeasureScreen(
  onBackToMenu: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  var permissionRequestedOnce by remember { mutableStateOf(false) }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasCameraPermission = granted
      permissionRequestedOnce = true
    }

  // Re-check permission on resume (for example, after returning from Settings)
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasCameraPermission =
          ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission && !permissionRequestedOnce) {
      permissionRequestedOnce = true
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  var availabilityCheckTrigger by remember { mutableIntStateOf(0) }
  var availabilityState by remember { mutableStateOf(ArAvailabilityUiState.CHECKING) }
  var installErrorText by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(availabilityCheckTrigger) {
    availabilityState = ArAvailabilityUiState.CHECKING
    availabilityState = checkArCoreAvailability(context)
  }

  Box(modifier = modifier.fillMaxSize()) {
    when {
      !hasCameraPermission -> {
        CameraPermissionGate(
          onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
          onOpenSettings = { openAppSettings(context) },
          onBackToMenu = onBackToMenu,
        )
      }
      availabilityState == ArAvailabilityUiState.CHECKING -> {
        ArCheckingCard()
      }
      availabilityState == ArAvailabilityUiState.UNSUPPORTED -> {
        ArCompatibilityCard(
          title = stringResource(R.string.ar_unsupported_title),
          description = stringResource(R.string.ar_unsupported_desc),
          primaryActionLabel = stringResource(R.string.ar_back_home),
          onPrimaryAction = onBackToMenu,
          secondaryActionLabel = stringResource(R.string.ar_retry_check),
          onSecondaryAction = { availabilityCheckTrigger++ },
          errorDetail = installErrorText,
        )
      }
      availabilityState == ArAvailabilityUiState.INSTALL_REQUIRED -> {
        val activity = remember(context) { context.findActivity() }
        ArCompatibilityCard(
          title = stringResource(R.string.ar_install_required_title),
          description = stringResource(R.string.ar_install_required_desc),
          primaryActionLabel = stringResource(R.string.ar_install_action),
          onPrimaryAction = {
            if (activity != null) {
              try {
                val status = ArCoreApk.getInstance().requestInstall(activity, true)
                if (status == ArCoreApk.InstallStatus.INSTALLED) {
                  installErrorText = null
                  availabilityCheckTrigger++
                }
              } catch (t: Throwable) {
                installErrorText = t.localizedMessage ?: "无法启动 ARCore 安装程序"
              }
            } else {
              installErrorText = "未找到可用 Activity 上下文"
            }
          },
          secondaryActionLabel = stringResource(R.string.ar_retry_check),
          onSecondaryAction = { availabilityCheckTrigger++ },
          errorDetail = installErrorText,
        )
      }
      else -> {
        ArLiveMeasurementWorkspace(onBackToMenu = onBackToMenu)
      }
    }
  }
}

@Composable
private fun ArLiveMeasurementWorkspace(
  onBackToMenu: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val haptics = LocalHapticFeedback.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var unit by remember { mutableStateOf(MeasureUnit.METRIC) }
  var lockVertical by remember { mutableStateOf(false) }

  var sessionRef by remember { mutableStateOf<Session?>(null) }
  var sessionError by remember { mutableStateOf<String?>(null) }
  var isPlaneDetected by remember { mutableStateOf(false) }

  var viewportSize by remember { mutableStateOf(IntSize.Zero) }
  var latestHitResult by remember { mutableStateOf<HitResult?>(null) }
  var latestHitPoint by remember { mutableStateOf<ArPoint3D?>(null) }
  var latestVpMatrix by remember { mutableStateOf<FloatArray?>(null) }
  var frameTick by remember { mutableLongStateOf(0L) }

  var nextId by remember { mutableLongStateOf(1L) }
  var activeStartPoint by remember { mutableStateOf<PlacedArAnchor?>(null) }
  val lockedSegments = remember { mutableStateListOf<LockedArSegment>() }

  val engine = rememberEngine()
  val materialLoader = rememberMaterialLoader(engine)
  val sphereMaterial = remember(materialLoader) {
    materialLoader.createColorInstance(
      color = androidx.compose.ui.graphics.Color.White,
      metallic = 0.0f,
      roughness = 0.25f,
      reflectance = 0.4f,
    )
  }

  val viewMatrix = remember { FloatArray(16) }
  val projMatrix = remember { FloatArray(16) }

  fun detachAllAnchors() {
    activeStartPoint?.let {
      runCatching { it.anchor.detach() }
    }
    activeStartPoint = null
    lockedSegments.forEach { seg ->
      runCatching { seg.start.anchor.detach() }
      runCatching { seg.end.anchor.detach() }
    }
    lockedSegments.clear()
  }

  // Clean up anchors and session safely when leaving the screen or pausing
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
        latestHitResult = null
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      detachAllAnchors()
      sessionRef = null
      latestHitResult = null
    }
  }

  fun onAddPointClick() {
    val session = sessionRef ?: return
    val hitResult = latestHitResult ?: return
    val rawCandidate = latestHitPoint ?: return

    haptics.performHapticFeedback(HapticFeedbackType.LongPress)

    val currentStart = activeStartPoint
    if (currentStart == null) {
      // 1st click: place Anchor A
      val anchor =
        runCatching { hitResult.createAnchor() }.getOrNull() ?: return
      val pose = anchor.pose
      val pointA = ArPoint3D(pose.tx(), pose.ty(), pose.tz())
      activeStartPoint = PlacedArAnchor(id = nextId++, anchor = anchor, point3D = pointA)
    } else {
      // 2nd click: place Anchor B (respecting Vertical Height Lock X/Z alignment)
      val resolvedPointB =
        ArMeasureMath.resolveTargetPoint(
          startPoint = currentStart.point3D,
          candidatePoint = rawCandidate,
          lockVertical = lockVertical,
        )
      val anchorB =
        if (lockVertical) {
          val alignedPose = Pose.makeTranslation(resolvedPointB.x, resolvedPointB.y, resolvedPointB.z)
          runCatching { session.createAnchor(alignedPose) }
            .getOrElse { runCatching { hitResult.createAnchor() }.getOrNull() }
        } else {
          runCatching { hitResult.createAnchor() }.getOrNull()
        } ?: return

      val placedB = PlacedArAnchor(
        id = nextId++,
        anchor = anchorB,
        point3D = resolvedPointB,
      )
      lockedSegments.add(
        LockedArSegment(
          id = nextId++,
          start = currentStart,
          end = placedB,
          isVerticalLocked = lockVertical,
        )
      )
      activeStartPoint = null
    }
  }

  fun onUndoClick() {
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    val active = activeStartPoint
    if (active != null) {
      runCatching { active.anchor.detach() }
      activeStartPoint = null
      return
    }
    if (lockedSegments.isNotEmpty()) {
      val lastSeg = lockedSegments.removeAt(lockedSegments.lastIndex)
      runCatching { lastSeg.end.anchor.detach() }
      // Restore start point A as active so user can immediately re-aim B
      activeStartPoint = lastSeg.start
    }
  }

  fun onClearClick() {
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    detachAllAnchors()
  }

  // Unique list of active 3D anchors to render white spheres on
  val allRenderedAnchors = remember(activeStartPoint, lockedSegments.size) {
    buildList {
      lockedSegments.forEach { seg ->
        add(seg.start)
        add(seg.end)
      }
      activeStartPoint?.let { add(it) }
    }.distinctBy { it.id }
  }

  // Live preview target point
  val liveResolvedTarget = remember(activeStartPoint, latestHitPoint, lockVertical, frameTick) {
    val candidate = latestHitPoint ?: return@remember null
    ArMeasureMath.resolveTargetPoint(
      startPoint = activeStartPoint?.point3D,
      candidatePoint = candidate,
      lockVertical = lockVertical,
    )
  }

  val liveDistanceMeters = remember(activeStartPoint, liveResolvedTarget, lockVertical) {
    val start = activeStartPoint ?: return@remember null
    val end = liveResolvedTarget ?: return@remember null
    ArMeasureMath.computeDistanceMeters(start.point3D, end, lockVertical = lockVertical)
  }

  val statusText =
    when {
      sessionError != null -> stringResource(R.string.ar_status_session_error)
      latestHitPoint == null && !isPlaneDetected -> stringResource(R.string.ar_status_scanning)
      activeStartPoint != null && lockVertical -> stringResource(R.string.ar_status_point_a_locked_vertical)
      activeStartPoint != null -> stringResource(R.string.ar_status_point_a_locked)
      lockedSegments.isNotEmpty() -> stringResource(R.string.ar_status_measured)
      else -> stringResource(R.string.ar_status_ready_first)
    }

  if (sessionError != null) {
    ArCompatibilityCard(
      title = stringResource(R.string.ar_status_session_error),
      description = sessionError ?: "",
      primaryActionLabel = stringResource(R.string.ar_retry_check),
      onPrimaryAction = { sessionError = null },
      secondaryActionLabel = stringResource(R.string.ar_back_home),
      onSecondaryAction = onBackToMenu,
      errorDetail = null,
    )
    return
  }

  BoxWithConstraints(
    modifier =
      Modifier.fillMaxSize()
        .background(Color.Black)
        .onSizeChanged { viewportSize = it }
  ) {
    val widthPx = viewportSize.width.toFloat()
    val heightPx = viewportSize.height.toFloat()

    // 1. Live AR Camera + 3D Anchor Nodes
    ARSceneView(
      modifier = Modifier.fillMaxSize(),
      engine = engine,
      materialLoader = materialLoader,
      planeRenderer = true,
      sessionConfiguration = { session, config ->
        sessionRef = session
        config.planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
        config.instantPlacementMode = Config.InstantPlacementMode.LOCAL_Y_UP
        config.depthMode =
          if (session.isDepthModeSupported(Config.DepthMode.AUTOMATIC)) {
            Config.DepthMode.AUTOMATIC
          } else {
            Config.DepthMode.DISABLED
          }
        config.lightEstimationMode = Config.LightEstimationMode.ENVIRONMENTAL_HDR
      },
      onSessionFailed = { exception ->
        sessionError = exception.localizedMessage ?: "无法启动 AR 相机与追踪会话"
      },
      onSessionUpdated = { session, frame ->
        sessionRef = session
        if (widthPx > 0f && heightPx > 0f) {
          val cx = widthPx * 0.5f
          val cy = heightPx * 0.5f
          val hit = findBestCenterHit(frame, cx, cy)
          latestHitResult = hit
          latestHitPoint =
            hit?.hitPose?.let { pose -> ArPoint3D(pose.tx(), pose.ty(), pose.tz()) }

          if (!isPlaneDetected) {
            isPlaneDetected =
              session.getAllTrackables(Plane::class.java).any {
                it.trackingState == TrackingState.TRACKING
              }
          }

          if (frame.camera.trackingState == TrackingState.TRACKING) {
            frame.camera.getViewMatrix(viewMatrix, 0)
            frame.camera.getProjectionMatrix(projMatrix, 0, 0.05f, 100f)
            latestVpMatrix = ArMeasureMath.multiplyMat4ColumnMajor(projMatrix, viewMatrix)
          }
          frameTick++
        }
      },
    ) {
      // Render crisp white 3D sphere markers at each placed anchor
      allRenderedAnchors.forEach { placed ->
        if (placed.anchor.trackingState != TrackingState.STOPPED) {
          AnchorNode(anchor = placed.anchor) {
            SphereNode(
              radius = 0.014f,
              materialInstance = sphereMaterial,
            )
          }
        }
      }
    }

    // 2. 2D Projected Lines & Center Reticle Canvas Overlay
    val vp = latestVpMatrix
    val activeDotColor = if (latestHitPoint != null) Color.White else Color.White.copy(alpha = 0.55f)
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f) }

    val pulseTransition = rememberInfiniteTransition(label = "reticlePulse")
    val reticleScale by
      pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
          animation = tween(900),
          repeatMode = RepeatMode.Reverse,
        ),
        label = "reticleScale",
      )

    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width * 0.5f
      val cy = size.height * 0.5f

      // Draw locked measurement segments
      if (vp != null) {
        lockedSegments.forEach { seg ->
          val startPos = currentAnchorPoint(seg.start)
          val endPos =
            if (seg.isVerticalLocked) {
              val endActual = currentAnchorPoint(seg.end)
              ArPoint3D(startPos.x, endActual.y, startPos.z)
            } else {
              currentAnchorPoint(seg.end)
            }

          val p1 = ArMeasureMath.projectWorldToScreen(startPos, vp, size.width, size.height)
          val p2 = ArMeasureMath.projectWorldToScreen(endPos, vp, size.width, size.height)
          if (p1 != null && p2 != null) {
            // Subtle shadow line for contrast on light walls
            drawLine(
              color = Color.Black.copy(alpha = 0.42f),
              start = Offset(p1.x, p1.y),
              end = Offset(p2.x, p2.y),
              strokeWidth = 6.dp.toPx(),
              cap = StrokeCap.Round,
            )
            // Crisp white line
            drawLine(
              color = Color.White,
              start = Offset(p1.x, p1.y),
              end = Offset(p2.x, p2.y),
              strokeWidth = 3.dp.toPx(),
              cap = StrokeCap.Round,
            )
            drawCircle(
              color = Color.White,
              radius = 5.dp.toPx(),
              center = Offset(p1.x, p1.y),
            )
            drawCircle(
              color = Color.White,
              radius = 5.dp.toPx(),
              center = Offset(p2.x, p2.y),
            )
          }
        }

        // Draw live dynamic dashed line from Anchor A to current center hit point
        val start = activeStartPoint
        val liveEnd = liveResolvedTarget
        if (start != null && liveEnd != null) {
          val startWorld = currentAnchorPoint(start)
          val p1 = ArMeasureMath.projectWorldToScreen(startWorld, vp, size.width, size.height)
          val p2 = ArMeasureMath.projectWorldToScreen(liveEnd, vp, size.width, size.height)
          if (p1 != null && p2 != null) {
            drawLine(
              color = Color.Black.copy(alpha = 0.45f),
              start = Offset(p1.x, p1.y),
              end = Offset(p2.x, p2.y),
              strokeWidth = 5.5.dp.toPx(),
              cap = StrokeCap.Round,
              pathEffect = dashEffect,
            )
            drawLine(
              color = if (lockVertical) Color(0xFF7CE8FF) else Color.White,
              start = Offset(p1.x, p1.y),
              end = Offset(p2.x, p2.y),
              strokeWidth = 2.8.dp.toPx(),
              cap = StrokeCap.Round,
              pathEffect = dashEffect,
            )
            drawCircle(
              color = Color.White,
              radius = 5.5.dp.toPx(),
              center = Offset(p1.x, p1.y),
            )
            drawCircle(
              color = if (lockVertical) Color(0xFF7CE8FF) else Color.White,
              radius = 4.5.dp.toPx(),
              center = Offset(p2.x, p2.y),
            )
          }
        }
      }

      // Draw Center White Crosshair Reticle
      val ringRadius = 18.dp.toPx() * (if (latestHitPoint != null) 1f else reticleScale)
      drawCircle(
        color = Color.Black.copy(alpha = 0.35f),
        radius = ringRadius,
        center = Offset(cx, cy),
        style = Stroke(width = 3.dp.toPx()),
      )
      drawCircle(
        color = activeDotColor,
        radius = ringRadius,
        center = Offset(cx, cy),
        style = Stroke(
          width = 1.6.dp.toPx(),
          pathEffect = if (latestHitPoint != null) null else PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f),
        ),
      )

      val crossArm = 9.dp.toPx()
      val crossGap = 4.dp.toPx()
      val crossColor = activeDotColor
      // Horizontal arms
      drawLine(crossColor, Offset(cx - crossArm, cy), Offset(cx - crossGap, cy), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
      drawLine(crossColor, Offset(cx + crossGap, cy), Offset(cx + crossArm, cy), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
      // Vertical arms
      drawLine(crossColor, Offset(cx, cy - crossArm), Offset(cx, cy - crossGap), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
      drawLine(crossColor, Offset(cx, cy + crossGap), Offset(cx, cy + crossArm), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
      // Center pinpoint dot
      drawCircle(
        color = if (latestHitPoint != null) Color.White else Color.White.copy(alpha = 0.65f),
        radius = 2.4.dp.toPx(),
        center = Offset(cx, cy),
      )
    }

    // 3. Floating Midpoint Distance Labels
    if (vp != null && widthPx > 0f && heightPx > 0f) {
      lockedSegments.forEach { seg ->
        val startWorld = currentAnchorPoint(seg.start)
        val endWorld =
          if (seg.isVerticalLocked) {
            val e = currentAnchorPoint(seg.end)
            ArPoint3D(startWorld.x, e.y, startWorld.z)
          } else {
            currentAnchorPoint(seg.end)
          }
        val midWorld = startWorld.midpointTo(endWorld)
        val midScreen = ArMeasureMath.projectWorldToScreen(midWorld, vp, widthPx, heightPx)
        if (midScreen != null) {
          val dist = ArMeasureMath.computeDistanceMeters(startWorld, endWorld, seg.isVerticalLocked)
          FloatingDistanceBadge(
            text = ArMeasureMath.formatDistance(dist, unit),
            isVertical = seg.isVerticalLocked,
            isLive = false,
            screenPos = midScreen,
            viewportWidth = widthPx,
            viewportHeight = heightPx,
          )
        }
      }

      val activeStart = activeStartPoint
      val liveEnd = liveResolvedTarget
      val liveDist = liveDistanceMeters
      if (activeStart != null && liveEnd != null && liveDist != null) {
        val midWorld = currentAnchorPoint(activeStart).midpointTo(liveEnd)
        val midScreen = ArMeasureMath.projectWorldToScreen(midWorld, vp, widthPx, heightPx)
        if (midScreen != null) {
          FloatingDistanceBadge(
            text = ArMeasureMath.formatDistance(liveDist, unit),
            isVertical = lockVertical,
            isLive = true,
            screenPos = midScreen,
            viewportWidth = widthPx,
            viewportHeight = heightPx,
          )
        }
      }
    }

    // 4. Top HUD: Minimal Status Pill + Vertical Lock Switch + Unit Toggle
    Column(
      modifier =
        Modifier.align(Alignment.TopCenter)
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Minimal AR Status Capsule
      Surface(
        color = Color(0xCC111419),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
        modifier = Modifier.testTag("ar_status_pill"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier =
              Modifier.size(8.dp)
                .clip(CircleShape)
                .background(
                  when {
                    activeStartPoint != null -> Color(0xFF38BDF8)
                    latestHitPoint != null -> Color(0xFF34D399)
                    else -> Color(0xFFFBBF24)
                  }
                )
          )
          Text(
            text = statusText,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      // Top Controls Row: Vertical Lock + Unit Switcher
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Vertical Height Lock Toggle ("锁定垂直")
        val lockBg by animateColorAsState(
          targetValue = if (lockVertical) Color(0xD90284C7) else Color(0xB8111419),
          label = "lockBg",
        )
        Surface(
          color = lockBg,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = if (lockVertical) 0.5f else 0.2f)),
          modifier =
            Modifier.height(48.dp)
              .clip(RoundedCornerShape(999.dp))
              .clickable {
                lockVertical = !lockVertical
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
              .testTag("ar_vertical_lock_toggle"),
        ) {
          Row(
            modifier = Modifier.padding(start = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Height,
              contentDescription = stringResource(R.string.ar_lock_vertical),
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.ar_lock_vertical),
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = Color.White,
            )
            Switch(
              checked = lockVertical,
              onCheckedChange = {
                lockVertical = it
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
              colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF38BDF8),
                uncheckedThumbColor = Color.White.copy(alpha = 0.85f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.22f),
              ),
            )
          }
        }

        // Unit Switcher ("m/cm" <-> "ft/in")
        Surface(
          color = Color(0xB8111419),
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
          modifier =
            Modifier.height(48.dp)
              .clip(RoundedCornerShape(999.dp))
              .clickable {
                unit = if (unit == MeasureUnit.METRIC) MeasureUnit.IMPERIAL else MeasureUnit.METRIC
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
              .testTag("ar_unit_toggle"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.SwapHoriz,
              contentDescription = "切换单位",
              tint = Color(0xFF7CE8FF),
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = unit.shortLabel,
              style = TabularSmallStyle.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
              color = Color.White,
            )
          }
        }
      }

      // Live Distance Readout Pill when Point A is active
      if (liveDistanceMeters != null) {
        Surface(
          color = Color(0xCC0F172A),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = if (lockVertical) "垂直高度" else "实时距离",
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFF93C5FD),
            )
            Text(
              text = ArMeasureMath.formatDistance(liveDistanceMeters, unit),
              style = TabularMediumStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
              color = Color.White,
            )
          }
        }
      }
    }

    // 5. Bottom Control Bar: Undo | + Add Point | Clear
    val canUndo = activeStartPoint != null || lockedSegments.isNotEmpty()
    val canClear = activeStartPoint != null || lockedSegments.isNotEmpty()
    val canAddPoint = latestHitPoint != null && latestHitResult != null

    Row(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 16.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Undo Button
      ArAuxiliaryPillButton(
        label = stringResource(R.string.ar_undo),
        icon = Icons.AutoMirrored.Rounded.Undo,
        enabled = canUndo,
        onClick = { onUndoClick() },
        modifier = Modifier.testTag("ar_undo_button"),
      )

      // Center Circular "+ 添加点" Button
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Box(
          modifier =
            Modifier.size(72.dp)
              .clip(CircleShape)
              .background(Color(0x88000000))
              .border(
                width = 3.dp,
                color = if (canAddPoint) Color.White else Color.White.copy(alpha = 0.35f),
                shape = CircleShape,
              )
              .clickable(enabled = canAddPoint) { onAddPointClick() }
              .testTag("ar_add_point_button"),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier.size(56.dp)
                .clip(CircleShape)
                .background(if (canAddPoint) Color.White else Color.White.copy(alpha = 0.3f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = stringResource(R.string.ar_add_point),
              tint = Color(0xFF0F172A),
              modifier = Modifier.size(30.dp),
            )
          }
        }
        Surface(
          color = Color(0xAA0F172A),
          shape = RoundedCornerShape(999.dp),
        ) {
          Text(
            text = "+ ${stringResource(R.string.ar_add_point)}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          )
        }
      }

      // Clear Button
      ArAuxiliaryPillButton(
        label = stringResource(R.string.ar_clear),
        icon = Icons.Rounded.DeleteSweep,
        enabled = canClear,
        onClick = { onClearClick() },
        modifier = Modifier.testTag("ar_clear_button"),
      )
    }
  }
}

@Composable
private fun FloatingDistanceBadge(
  text: String,
  isVertical: Boolean,
  isLive: Boolean,
  screenPos: ScreenPoint2D,
  viewportWidth: Float,
  viewportHeight: Float,
) {
  val density = LocalDensity.current
  val marginPx = with(density) { 48.dp.toPx() }
  val badgeWidthApproxPx = with(density) { 96.dp.toPx() }
  val badgeHeightApproxPx = with(density) { 30.dp.toPx() }

  val clampedX = screenPos.x.coerceIn(marginPx, (viewportWidth - marginPx).coerceAtLeast(marginPx))
  val clampedY = screenPos.y.coerceIn(marginPx * 1.8f, (viewportHeight - marginPx * 2.2f).coerceAtLeast(marginPx * 1.8f))

  Surface(
    color = if (isLive) Color(0xD90284C7) else Color(0xE6FFFFFF),
    shape = RoundedCornerShape(999.dp),
    border = BorderStroke(
      1.dp,
      if (isLive) Color.White.copy(alpha = 0.6f) else Color.Black.copy(alpha = 0.14f),
    ),
    shadowElevation = 4.dp,
    modifier =
      Modifier.offset {
        IntOffset(
          x = (clampedX - badgeWidthApproxPx * 0.5f).roundToInt(),
          y = (clampedY - badgeHeightApproxPx * 0.5f).roundToInt(),
        )
      },
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (isVertical) {
        Icon(
          imageVector = Icons.Rounded.Height,
          contentDescription = null,
          tint = if (isLive) Color.White else Color(0xFF0284C7),
          modifier = Modifier.size(13.dp),
        )
      }
      Text(
        text = text,
        style = TabularSmallStyle.copy(fontWeight = FontWeight.Bold, fontSize = 12.5.sp),
        color = if (isLive) Color.White else Color(0xFF0F172A),
      )
    }
  }
}

@Composable
private fun ArAuxiliaryPillButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = if (enabled) Color(0xCC111419) else Color(0x66111419),
    shape = RoundedCornerShape(999.dp),
    border = BorderStroke(1.dp, Color.White.copy(alpha = if (enabled) 0.28f else 0.10f)),
    modifier =
      modifier
        .height(48.dp)
        .clip(RoundedCornerShape(999.dp))
        .clickable(enabled = enabled, onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (enabled) Color.White else Color.White.copy(alpha = 0.35f),
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = if (enabled) Color.White else Color.White.copy(alpha = 0.35f),
      )
    }
  }
}

@Composable
private fun CameraPermissionGate(
  onRequestPermission: () -> Unit,
  onOpenSettings: () -> Unit,
  onBackToMenu: () -> Unit,
) {
  val palette = LocalPodPalette.current
  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(20.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(20.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(56.dp)
              .clip(CircleShape)
              .background(palette.accentPrimary.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.CameraAlt,
            contentDescription = null,
            tint = palette.accentPrimary,
            modifier = Modifier.size(28.dp),
          )
        }
        Text(
          text = stringResource(R.string.ar_permission_title),
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),
          color = palette.lcdTextPrimary,
          textAlign = TextAlign.Center,
        )
        Text(
          text = stringResource(R.string.ar_permission_desc),
          style = MaterialTheme.typography.bodyMedium,
          color = palette.lcdTextSecondary,
          textAlign = TextAlign.Center,
        )
        Button(
          onClick = onRequestPermission,
          colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ar_grant_camera_button"),
        ) {
          Text(text = stringResource(R.string.ar_grant_camera))
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onOpenSettings,
            modifier = Modifier.weight(1f).height(48.dp).testTag("ar_open_settings_button"),
          ) {
            Text(text = stringResource(R.string.ar_open_settings))
          }
          OutlinedButton(
            onClick = onBackToMenu,
            modifier = Modifier.weight(1f).height(48.dp).testTag("ar_permission_back_button"),
          ) {
            Text(text = stringResource(R.string.ar_back_home))
          }
        }
      }
    }
  }
}

@Composable
private fun ArCheckingCard() {
  val palette = LocalPodPalette.current
  Column(
    modifier = Modifier.fillMaxSize().padding(24.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    CircularProgressIndicator(color = palette.accentPrimary)
    Spacer(modifier = Modifier.height(14.dp))
    Text(
      text = stringResource(R.string.ar_checking_availability),
      style = MaterialTheme.typography.bodyMedium,
      color = palette.lcdTextSecondary,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun ArCompatibilityCard(
  title: String,
  description: String,
  primaryActionLabel: String,
  onPrimaryAction: () -> Unit,
  secondaryActionLabel: String,
  onSecondaryAction: () -> Unit,
  errorDetail: String?,
) {
  val palette = LocalPodPalette.current
  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(20.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(20.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(56.dp)
              .clip(CircleShape)
              .background(palette.accentSecondary.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = palette.accentSecondary,
            modifier = Modifier.size(28.dp),
          )
        }
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),
          color = palette.lcdTextPrimary,
          textAlign = TextAlign.Center,
        )
        Text(
          text = description,
          style = MaterialTheme.typography.bodyMedium,
          color = palette.lcdTextSecondary,
          textAlign = TextAlign.Center,
        )
        if (!errorDetail.isNullOrBlank()) {
          Text(
            text = errorDetail,
            style = MaterialTheme.typography.labelSmall,
            color = palette.accentDanger,
            textAlign = TextAlign.Center,
          )
        }
        Button(
          onClick = onPrimaryAction,
          colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ar_compat_primary_button"),
        ) {
          Text(text = primaryActionLabel)
        }
        OutlinedButton(
          onClick = onSecondaryAction,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ar_compat_secondary_button"),
        ) {
          Text(text = secondaryActionLabel)
        }
      }
    }
  }
}

private suspend fun checkArCoreAvailability(context: Context): ArAvailabilityUiState {
  return try {
    repeat(8) {
      val availability = ArCoreApk.getInstance().checkAvailability(context)
      if (!availability.isTransient) {
        return when (availability) {
          ArCoreApk.Availability.SUPPORTED_INSTALLED -> ArAvailabilityUiState.SUPPORTED_INSTALLED
          ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD,
          ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED -> ArAvailabilityUiState.INSTALL_REQUIRED
          else -> ArAvailabilityUiState.UNSUPPORTED
        }
      }
      delay(200L)
    }
    ArAvailabilityUiState.UNSUPPORTED
  } catch (_: Throwable) {
    ArAvailabilityUiState.UNSUPPORTED
  }
}

private fun findBestCenterHit(frame: Frame, cx: Float, cy: Float): HitResult? {
  if (frame.camera.trackingState != TrackingState.TRACKING) {
    return null
  }
  val surfaceHits = runCatching { frame.hitTest(cx, cy) }.getOrNull().orEmpty()
  val preferredHit =
    surfaceHits.firstOrNull { hit ->
      val trackable = hit.trackable
      when (trackable) {
        is Plane ->
          trackable.trackingState == TrackingState.TRACKING &&
            trackable.isPoseInPolygon(hit.hitPose)
        is Point ->
          trackable.trackingState == TrackingState.TRACKING &&
            trackable.orientationMode == Point.OrientationMode.ESTIMATED_SURFACE_NORMAL
        is DepthPoint ->
          trackable.trackingState == TrackingState.TRACKING
        else -> false
      }
    }
  if (preferredHit != null) {
    return preferredHit
  }

  // Fallback to Instant Placement for low-texture walls or smooth surfaces
  val instantHits =
    runCatching { frame.hitTestInstantPlacement(cx, cy, 1.5f) }.getOrNull().orEmpty()
  return instantHits.firstOrNull { it.trackable is InstantPlacementPoint }
}

private fun currentAnchorPoint(placed: PlacedArAnchor): ArPoint3D {
  return if (placed.anchor.trackingState == TrackingState.TRACKING) {
    val pose = placed.anchor.pose
    ArPoint3D(pose.tx(), pose.ty(), pose.tz())
  } else {
    placed.point3D
  }
}

private fun openAppSettings(context: Context) {
  val intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
      data = Uri.fromParts("package", context.packageName, null)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  runCatching { context.startActivity(intent) }
}

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }
