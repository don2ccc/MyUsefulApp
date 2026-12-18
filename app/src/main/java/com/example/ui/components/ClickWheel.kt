package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPodPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class WheelZone {
  NONE,
  CENTER,
  MENU,
  PREV,
  NEXT,
  PLAY_PAUSE,
}

@Composable
fun RetroClickWheel(
  isPlayingSomething: Boolean,
  onWheelStep: (Int) -> Unit,
  onMenuClick: () -> Unit,
  onPrevClick: () -> Unit,
  onNextClick: () -> Unit,
  onPlayPauseClick: () -> Unit,
  onCenterClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  val touchSlop = LocalViewConfiguration.current.touchSlop

  val currentStep by rememberUpdatedState(onWheelStep)
  val currentMenu by rememberUpdatedState(onMenuClick)
  val currentPrev by rememberUpdatedState(onPrevClick)
  val currentNext by rememberUpdatedState(onNextClick)
  val currentPlayPause by rememberUpdatedState(onPlayPauseClick)
  val currentCenter by rememberUpdatedState(onCenterClick)

  var pressedZone by remember { mutableStateOf(WheelZone.NONE) }
  var activeTouchAngle by remember { mutableStateOf<Float?>(null) }

  val centerScale by
    animateFloatAsState(
      targetValue = if (pressedZone == WheelZone.CENTER) 0.93f else 1f,
      animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
      label = "centerScale",
    )

  val wheelScale by
    animateFloatAsState(
      targetValue =
        if (pressedZone != WheelZone.NONE && pressedZone != WheelZone.CENTER) 0.985f else 1f,
      animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
      label = "wheelScale",
    )

  BoxWithConstraints(
    modifier =
      modifier
        .aspectRatio(1f)
        .testTag("retro_click_wheel")
        .semantics {
          contentDescription = "iPod 旋转点击轮盘"
          role = Role.Button
        },
    contentAlignment = Alignment.Center,
  ) {
    val diameterPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
    val wheelSizeDp = maxWidth

    Box(
      modifier =
        Modifier.fillMaxSize()
          .graphicsLayer {
            scaleX = wheelScale
            scaleY = wheelScale
          }
          .pointerInput(Unit) {
            awaitEachGesture {
              val down = awaitFirstDown(requireUnconsumed = false)
              val w = size.width.toFloat()
              val h = size.height.toFloat()
              val cx = w / 2f
              val cy = h / 2f
              val outerR = minOf(cx, cy)
              val centerR = outerR * 0.36f

              val dx0 = down.position.x - cx
              val dy0 = down.position.y - cy
              val dist0 = hypot(dx0, dy0)

              if (dist0 > outerR * 1.04f) return@awaitEachGesture

              val isCenterTouch = dist0 <= centerR
              val initialAngle = atan2(dy0, dx0)
              val zoneForTap =
                if (isCenterTouch) {
                  WheelZone.CENTER
                } else {
                  classifyRingZone(initialAngle)
                }

              pressedZone = zoneForTap
              if (!isCenterTouch) activeTouchAngle = initialAngle

              var prevAngle = initialAngle
              var accumulatedAngle = 0f
              var totalMovedPx = 0f
              var didRotate = false
              val stepThresholdRad = (20.0 * PI / 180.0).toFloat()

              while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                  change.consume()
                  break
                }

                val dx = change.position.x - cx
                val dy = change.position.y - cy
                val stepMove = hypot(change.position.x - change.previousPosition.x, change.position.y - change.previousPosition.y)
                totalMovedPx += stepMove

                if (!isCenterTouch && totalMovedPx > touchSlop) {
                  val dist = hypot(dx, dy)
                  if (dist > centerR * 0.7f) {
                    val angle = atan2(dy, dx)
                    activeTouchAngle = angle
                    var delta = angle - prevAngle
                    if (delta > PI) delta -= (2 * PI).toFloat()
                    if (delta < -PI) delta += (2 * PI).toFloat()
                    prevAngle = angle
                    accumulatedAngle += delta

                    while (abs(accumulatedAngle) >= stepThresholdRad) {
                      didRotate = true
                      pressedZone = WheelZone.NONE
                      if (accumulatedAngle > 0f) {
                        currentStep(1)
                        accumulatedAngle -= stepThresholdRad
                      } else {
                        currentStep(-1)
                        accumulatedAngle += stepThresholdRad
                      }
                    }
                  }
                }
                change.consume()
              }

              if (!didRotate && totalMovedPx <= touchSlop * 1.4f) {
                when (zoneForTap) {
                  WheelZone.CENTER -> currentCenter()
                  WheelZone.MENU -> currentMenu()
                  WheelZone.PREV -> currentPrev()
                  WheelZone.NEXT -> currentNext()
                  WheelZone.PLAY_PAUSE -> currentPlayPause()
                  WheelZone.NONE -> {}
                }
              }
              pressedZone = WheelZone.NONE
              activeTouchAngle = null
            }
          },
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerR = size.minDimension / 2f
        val innerR = outerR * 0.365f

        // Soft ambient drop shadow beneath wheel
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent),
              center = center + Offset(0f, outerR * 0.04f),
              radius = outerR * 1.02f,
            ),
          radius = outerR * 1.02f,
          center = center + Offset(0f, outerR * 0.04f),
        )

        // Outer metallic bevel ring
        drawCircle(
          color = palette.wheelInnerRing,
          radius = outerR * 0.985f,
          center = center,
        )

        // Main tactile click wheel surface with subtle directional sheen
        drawCircle(
          brush =
            Brush.linearGradient(
              colors =
                listOf(
                  palette.wheelOuter.copy(alpha = 0.98f),
                  palette.wheelOuter,
                  palette.wheelInnerRing.copy(alpha = 0.45f),
                ),
              start = Offset(0f, 0f),
              end = Offset(size.width, size.height),
            ),
          radius = outerR * 0.96f,
          center = center,
        )

        // Subtle machined concentric micro-grooves on touch ring
        val grooveStart = innerR * 1.12f
        val grooveEnd = outerR * 0.92f
        val rings = 6
        for (i in 1..rings) {
          val r = grooveStart + (grooveEnd - grooveStart) * (i.toFloat() / (rings + 1))
          drawCircle(
            color = palette.wheelGlyph.copy(alpha = 0.06f),
            radius = r,
            center = center,
            style = Stroke(width = 1.dp.toPx()),
          )
        }

        // Active touch arc feedback while rotating
        activeTouchAngle?.let { angRad ->
          val deg = Math.toDegrees(angRad.toDouble()).toFloat()
          drawArc(
            color = palette.accentPrimary.copy(alpha = 0.35f),
            startAngle = deg - 18f,
            sweepAngle = 36f,
            useCenter = false,
            style = Stroke(width = (outerR - innerR) * 0.16f, cap = StrokeCap.Round),
            topLeft = Offset(center.x - (outerR * 0.68f), center.y - (outerR * 0.68f)),
            size = androidx.compose.ui.geometry.Size(outerR * 1.36f, outerR * 1.36f),
          )
        }

        // Recessed ring moat around center button
        drawCircle(
          color = palette.wheelInnerRing,
          radius = innerR * 1.03f,
          center = center,
        )

        // Center select button
        val scaledCenterR = innerR * centerScale
        drawCircle(
          brush =
            Brush.radialGradient(
              colors =
                if (pressedZone == WheelZone.CENTER) {
                  listOf(palette.wheelCenterPressed, palette.wheelCenter)
                } else {
                  listOf(
                    palette.wheelCenter.copy(alpha = 0.92f),
                    palette.wheelCenter,
                    palette.wheelInnerRing.copy(alpha = 0.6f),
                  )
                },
              center = center - Offset(scaledCenterR * 0.2f, scaledCenterR * 0.2f),
              radius = scaledCenterR * 1.25f,
            ),
          radius = scaledCenterR,
          center = center,
        )

        // Center button inner subtle ring
        drawCircle(
          color = palette.wheelCenterGlyph.copy(alpha = if (pressedZone == WheelZone.CENTER) 0.55f else 0.22f),
          radius = scaledCenterR * 0.32f,
          center = center,
          style = Stroke(width = 1.6.dp.toPx()),
        )
      }

      // Cardinal glyphs positioned cleanly along the ring radius
      val glyphRadiusFactor = 0.34f
      val labelAlphaTop = if (pressedZone == WheelZone.MENU) 1f else 0.85f
      val labelAlphaLeft = if (pressedZone == WheelZone.PREV) 1f else 0.85f
      val labelAlphaRight = if (pressedZone == WheelZone.NEXT) 1f else 0.85f
      val labelAlphaBottom = if (pressedZone == WheelZone.PLAY_PAUSE) 1f else 0.85f

      // Top: MENU
      Text(
        text = "MENU",
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (wheelSizeDp.value * 0.056f).coerceIn(11f, 15f).sp,
        letterSpacing = 1.4.sp,
        color =
          (if (pressedZone == WheelZone.MENU) palette.accentPrimary else palette.wheelGlyph).copy(
            alpha = labelAlphaTop
          ),
        modifier =
          Modifier.offset {
              IntOffset(0, -(diameterPx * glyphRadiusFactor).roundToInt())
            }
            .testTag("wheel_label_menu"),
      )

      // Left: Prev
      Icon(
        imageVector = Icons.Rounded.FastRewind,
        contentDescription = null,
        tint =
          (if (pressedZone == WheelZone.PREV) palette.accentPrimary else palette.wheelGlyph).copy(
            alpha = labelAlphaLeft
          ),
        modifier =
          Modifier.size((wheelSizeDp * 0.11f).coerceIn(20.dp, 28.dp)).offset {
            IntOffset(-(diameterPx * glyphRadiusFactor).roundToInt(), 0)
          },
      )

      // Right: Next
      Icon(
        imageVector = Icons.Rounded.FastForward,
        contentDescription = null,
        tint =
          (if (pressedZone == WheelZone.NEXT) palette.accentPrimary else palette.wheelGlyph).copy(
            alpha = labelAlphaRight
          ),
        modifier =
          Modifier.size((wheelSizeDp * 0.11f).coerceIn(20.dp, 28.dp)).offset {
            IntOffset((diameterPx * glyphRadiusFactor).roundToInt(), 0)
          },
      )

      // Bottom: Play / Pause
      Icon(
        imageVector = if (isPlayingSomething) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
        contentDescription = null,
        tint =
          (if (pressedZone == WheelZone.PLAY_PAUSE || isPlayingSomething) palette.accentPrimary
            else palette.wheelGlyph)
            .copy(alpha = labelAlphaBottom),
        modifier =
          Modifier.size((wheelSizeDp * 0.115f).coerceIn(20.dp, 30.dp)).offset {
            IntOffset(0, (diameterPx * glyphRadiusFactor).roundToInt())
          },
      )
    }
  }
}

private fun classifyRingZone(angleRad: Float): WheelZone {
  val deg = Math.toDegrees(angleRad.toDouble())
  return when {
    deg in -135.0..-45.0 -> WheelZone.MENU
    deg in -45.0..45.0 -> WheelZone.NEXT
    deg in 45.0..135.0 -> WheelZone.PLAY_PAUSE
    else -> WheelZone.PREV
  }
}
