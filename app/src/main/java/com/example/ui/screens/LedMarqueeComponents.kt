package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.social.LedDisplayStyle
import com.example.social.LedMarqueeColorPreset
import com.example.social.LedMarqueeConfig
import com.example.social.LedSizeTier
import com.example.social.LedSpeedTier
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularSmallStyle
import kotlinx.coroutines.delay

@Composable
fun LedMarqueeControlTab(
  config: LedMarqueeConfig,
  onUpdateConfig: (LedMarqueeConfig) -> Unit,
  onLaunchFullscreen: () -> Unit,
) {
  val palette = LocalPodPalette.current
  var textDraft by remember(config.text) { mutableStateOf(config.text) }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // 1. Live Pure-Black OLED Preview Strip (Tap anywhere to launch full screen)
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(108.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(Color.Black)
          .border(1.5.dp, Color(0xFF262626), RoundedCornerShape(16.dp))
          .clickable { onLaunchFullscreen() }
          .testTag("led_preview_stage"),
    ) {
      LedMarqueeCanvasStage(
        config = config.copy(text = textDraft.ifBlank { LedMarqueeConfig.DEFAULT_TEXT }),
        isPaused = false,
        modifier = Modifier.fillMaxSize(),
      )

      // Minimal floating launch chip
      Surface(
        color = Color(0xCC161618),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Fullscreen,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = "点击全屏举牌",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
            color = Color.White,
          )
        }
      }
    }

    // 2. Text Input + Clear Button
    OutlinedTextField(
      value = textDraft,
      onValueChange = { updated ->
        val limited = updated.replace("\n", " ").take(80)
        textDraft = limited
        onUpdateConfig(config.copy(text = limited))
      },
      singleLine = true,
      label = { Text("输入弹幕内容（零广告秒开）") },
      placeholder = { Text(LedMarqueeConfig.DEFAULT_TEXT) },
      trailingIcon = {
        if (textDraft.isNotEmpty()) {
          IconButton(
            onClick = {
              textDraft = ""
              onUpdateConfig(config.copy(text = ""))
            },
            modifier = Modifier.testTag("led_clear_text_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "清空文字",
              modifier = Modifier.size(18.dp),
            )
          }
        }
      },
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedBorderColor = palette.accentPrimary,
          unfocusedBorderColor = palette.lcdDivider,
          focusedTextColor = palette.lcdTextPrimary,
          unfocusedTextColor = palette.lcdTextPrimary,
        ),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth().testTag("led_text_input"),
    )

    // 3. Quick Scenario Presets
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      items(LedMarqueeConfig.PRESET_PHRASES) { phrase ->
        val active = textDraft == phrase
        Surface(
          color = if (active) palette.accentPrimary else palette.lcdSurface,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.lcdDivider),
          modifier =
            Modifier.height(48.dp)
              .clip(RoundedCornerShape(999.dp))
              .clickable {
                textDraft = phrase
                onUpdateConfig(config.copy(text = phrase))
              },
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = phrase,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = if (active) palette.lcdBackground else palette.lcdTextPrimary,
              maxLines = 1,
            )
          }
        }
      }
    }

    // 4. High-Contrast Color & Display Controls Card
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Color Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "高对比灯色",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.lcdTextPrimary,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            LedMarqueeColorPreset.entries.forEach { preset ->
              val selected = config.colorPreset == preset
              val swatchColor = Color(preset.colorArgb)
              Box(
                modifier =
                  Modifier.size(48.dp)
                    .clip(CircleShape)
                    .clickable { onUpdateConfig(config.copy(colorPreset = preset)) }
                    .testTag("led_color_${preset.name.lowercase()}"),
                contentAlignment = Alignment.Center,
              ) {
                Box(
                  modifier =
                    Modifier.size(28.dp)
                      .clip(CircleShape)
                      .background(swatchColor)
                      .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) palette.accentPrimary else Color(0xFF4B5563),
                        shape = CircleShape,
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  if (selected) {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = preset.label,
                      tint = Color.Black,
                      modifier = Modifier.size(14.dp),
                    )
                  }
                }
              }
            }
          }
        }

        // Speed Pills
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "滚动速度",
            style = MaterialTheme.typography.labelSmall,
            color = palette.lcdTextSecondary,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            LedSpeedTier.entries.forEach { tier ->
              val selected = config.speed == tier
              Surface(
                color = if (selected) palette.accentPrimary else palette.lcdBackground,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (selected) palette.accentPrimary else palette.lcdDivider),
                modifier =
                  Modifier.weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onUpdateConfig(config.copy(speed = tier)) },
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = tier.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (selected) palette.lcdBackground else palette.lcdTextPrimary,
                  )
                }
              }
            }
          }
        }

        // Style & Size Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "灯效质感",
              style = MaterialTheme.typography.labelSmall,
              color = palette.lcdTextSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              LedDisplayStyle.entries.forEach { style ->
                val selected = config.style == style
                Surface(
                  color = if (selected) palette.accentSecondary else palette.lcdBackground,
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(1.dp, if (selected) palette.accentSecondary else palette.lcdDivider),
                  modifier =
                    Modifier.weight(1f)
                      .height(48.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .clickable { onUpdateConfig(config.copy(style = style)) },
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(
                      text = style.label,
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
                      color = if (selected) palette.lcdBackground else palette.lcdTextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }

          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "字体占比",
              style = MaterialTheme.typography.labelSmall,
              color = palette.lcdTextSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              LedSizeTier.entries.forEach { sizeTier ->
                val selected = config.size == sizeTier
                Surface(
                  color = if (selected) palette.accentPrimary else palette.lcdBackground,
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(1.dp, if (selected) palette.accentPrimary else palette.lcdDivider),
                  modifier =
                    Modifier.weight(1f)
                      .height(48.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .clickable { onUpdateConfig(config.copy(size = sizeTier)) },
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = sizeTier.label,
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
                      color = if (selected) palette.lcdBackground else palette.lcdTextPrimary,
                    )
                  }
                }
              }
            }
          }
        }

        // Hold Orientation & Blink Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            color = if (config.isLandscapeHold) palette.accentPrimary.copy(alpha = 0.14f) else palette.lcdBackground,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (config.isLandscapeHold) palette.accentPrimary else palette.lcdDivider),
            modifier =
              Modifier.weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onUpdateConfig(config.copy(isLandscapeHold = !config.isLandscapeHold)) },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.ScreenRotation,
                contentDescription = null,
                tint = if (config.isLandscapeHold) palette.accentPrimary else palette.lcdTextSecondary,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = if (config.isLandscapeHold) "全屏横屏举牌" else "全屏竖屏正向",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (config.isLandscapeHold) palette.accentPrimary else palette.lcdTextPrimary,
              )
            }
          }

          Surface(
            color = if (config.isBlinkEnabled) palette.accentWarning.copy(alpha = 0.16f) else palette.lcdBackground,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (config.isBlinkEnabled) palette.accentWarning else palette.lcdDivider),
            modifier =
              Modifier.weight(0.85f)
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onUpdateConfig(config.copy(isBlinkEnabled = !config.isBlinkEnabled)) },
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
              Text(
                text = if (config.isBlinkEnabled) "醒目闪烁: 开" else "醒目闪烁: 关",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (config.isBlinkEnabled) palette.accentWarning else palette.lcdTextPrimary,
              )
            }
          }
        }
      }
    }

    // 5. Primary Launch Button
    Button(
      onClick = onLaunchFullscreen,
      colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0E1014), contentColor = Color.White),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth().height(50.dp).testTag("led_launch_fullscreen_button"),
    ) {
      Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(20.dp))
      Spacer(Modifier.width(8.dp))
      Text(
        text = "全屏点亮弹幕灯牌",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
      )
    }

    Spacer(Modifier.height(6.dp))
  }
}

@Composable
fun LedMarqueeCanvasStage(
  config: LedMarqueeConfig,
  isPaused: Boolean,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val textMeasurer = rememberTextMeasurer()
  val displayText = config.text.ifBlank { LedMarqueeConfig.DEFAULT_TEXT }
  val textColor = Color(config.colorPreset.colorArgb)

  val blinkTransition = rememberInfiniteTransition(label = "ledBlink")
  val blinkAlpha by
    blinkTransition.animateFloat(
      initialValue = 1f,
      targetValue = if (config.isBlinkEnabled) 0.22f else 1f,
      animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
      label = "ledBlinkAlpha",
    )

  BoxWithConstraints(modifier = modifier.background(Color.Black)) {
    val stageWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
    val stageHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
    val targetTextHeightPx = stageHeightPx * config.size.heightFraction
    val baseFontSizeSp = with(density) { (targetTextHeightPx * 0.84f).toSp() }

    val baseStyle =
      TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = baseFontSizeSp,
        color = textColor,
        letterSpacing = 2.sp,
      )
    val baseLayout =
      remember(displayText, baseStyle) {
        textMeasurer.measure(text = displayText, style = baseStyle, maxLines = 1, softWrap = false)
      }

    // For static centered mode, auto-fit horizontally if phrase is wider than viewport
    val staticScale =
      if (config.speed == LedSpeedTier.STATIC && baseLayout.size.width > stageWidthPx * 0.92f) {
        (stageWidthPx * 0.92f) / baseLayout.size.width.toFloat().coerceAtLeast(1f)
      } else {
        1f
      }

    val effectiveLayout =
      remember(displayText, baseStyle, staticScale) {
        if (staticScale < 0.99f) {
          textMeasurer.measure(
            text = displayText,
            style = baseStyle.copy(fontSize = baseFontSizeSp * staticScale),
            maxLines = 1,
            softWrap = false,
          )
        } else {
          baseLayout
        }
      }

    val textWidthPx = effectiveLayout.size.width.toFloat().coerceAtLeast(1f)
    val textHeightPx = effectiveLayout.size.height.toFloat().coerceAtLeast(1f)
    val gapPx = stageWidthPx * 0.35f
    val loopSpanPx = textWidthPx + gapPx
    val speedPxPerSec = with(density) { config.speed.dpPerSecond.dp.toPx() }

    var scrollOffsetPx by remember(displayText, config.speed) { mutableFloatStateOf(0f) }

    LaunchedEffect(config.speed, isPaused, loopSpanPx) {
      if (config.speed == LedSpeedTier.STATIC || isPaused) return@LaunchedEffect
      var lastNanos = withFrameNanos { it }
      while (true) {
        val nowNanos = withFrameNanos { it }
        val dtSec = ((nowNanos - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
        lastNanos = nowNanos
        scrollOffsetPx = (scrollOffsetPx + speedPxPerSec * dtSec) % loopSpanPx
      }
    }

    val dotStepPx = with(density) { 5.dp.toPx() }.coerceAtLeast(4f)
    val gridStrokePx = (dotStepPx * 0.28f).coerceAtLeast(1.2f)

    Canvas(
      modifier =
        Modifier.fillMaxSize().drawWithContent {
          drawContent()
        }
    ) {
      drawRect(Color.Black)
      val yTop = ((size.height - textHeightPx) / 2f)

      clipRect {
        if (config.speed == LedSpeedTier.STATIC) {
          val xCentered = (size.width - textWidthPx) / 2f
          drawText(
            textLayoutResult = effectiveLayout,
            color = textColor.copy(alpha = blinkAlpha),
            topLeft = Offset(xCentered, yTop),
          )
        } else {
          // Seamless dual-pass horizontal wrap scrolling
          var x = -scrollOffsetPx
          if (x + textWidthPx < 0f) {
            x += loopSpanPx
          }
          drawText(
            textLayoutResult = effectiveLayout,
            color = textColor.copy(alpha = blinkAlpha),
            topLeft = Offset(x, yTop),
          )
          val xNext = x + loopSpanPx
          if (xNext < size.width) {
            drawText(
              textLayoutResult = effectiveLayout,
              color = textColor.copy(alpha = blinkAlpha),
              topLeft = Offset(xNext, yTop),
            )
          }
        }

        // Physical LED dot-matrix pixel grid mask on pure black background
        if (config.style == LedDisplayStyle.DOT_MATRIX) {
          var gx = 0f
          while (gx < size.width) {
            drawLine(
              color = Color.Black.copy(alpha = 0.72f),
              start = Offset(gx, 0f),
              end = Offset(gx, size.height),
              strokeWidth = gridStrokePx,
            )
            gx += dotStepPx
          }
          var gy = 0f
          while (gy < size.height) {
            drawLine(
              color = Color.Black.copy(alpha = 0.72f),
              start = Offset(0f, gy),
              end = Offset(size.width, gy),
              strokeWidth = gridStrokePx,
            )
            gy += dotStepPx
          }
        }
      }
    }
  }
}

@Composable
fun FullscreenLedMarqueeOverlay(
  config: LedMarqueeConfig,
  onUpdateConfig: (LedMarqueeConfig) -> Unit,
  onExit: () -> Unit,
) {
  val view = LocalView.current
  var isPaused by remember { mutableStateOf(false) }
  var showControls by remember { mutableStateOf(true) }

  BackHandler { onExit() }

  // Keep screen awake and boost display brightness cleanly while holding sign
  DisposableEffect(view) {
    val window = (view.context as? Activity)?.window
    val prevBrightness = window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    if (window != null) {
      window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
      val lp = window.attributes
      lp.screenBrightness = 0.96f
      window.attributes = lp
    }
    onDispose {
      if (window != null) {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val lp = window.attributes
        lp.screenBrightness = prevBrightness
        window.attributes = lp
      }
    }
  }

  // Auto-hide minimalist controls after 2.8 seconds so OLED display is completely unobstructed
  LaunchedEffect(showControls, isPaused) {
    if (showControls && !isPaused) {
      delay(2800L)
      showControls = false
    }
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color.Black)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
        ) {
          showControls = !showControls
        }
        .testTag("led_fullscreen_overlay"),
  ) {
    if (config.isLandscapeHold) {
      // Custom layout swaps width & height and rotates 90 degrees so the marquee spans the entire long edge
      Layout(
        content = {
          LedMarqueeCanvasStage(
            config = config,
            isPaused = isPaused,
            modifier = Modifier.fillMaxSize(),
          )
        },
        modifier = Modifier.fillMaxSize(),
      ) { measurables, constraints ->
        val rotatedConstraints =
          Constraints.fixed(
            width = constraints.maxHeight,
            height = constraints.maxWidth,
          )
        val placeable = measurables.first().measure(rotatedConstraints)
        layout(constraints.maxWidth, constraints.maxHeight) {
          val dx = (constraints.maxWidth - placeable.width) / 2
          val dy = (constraints.maxHeight - placeable.height) / 2
          placeable.placeWithLayer(dx, dy) {
            rotationZ = 90f
          }
        }
      }
    } else {
      LedMarqueeCanvasStage(
        config = config,
        isPaused = isPaused,
        modifier = Modifier.fillMaxSize(),
      )
    }

    AnimatedVisibility(
      visible = showControls,
      enter = fadeIn(tween(180)),
      exit = fadeOut(tween(240)),
      modifier = Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
    ) {
      Surface(
        color = Color(0xCC18181B),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = { isPaused = !isPaused },
            modifier = Modifier.testTag("led_fullscreen_pause"),
          ) {
            Icon(
              imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
              contentDescription = if (isPaused) "继续滚动" else "暂停滚动",
              tint = Color.White,
              modifier = Modifier.size(20.dp),
            )
          }

          IconButton(
            onClick = { onUpdateConfig(config.copy(isLandscapeHold = !config.isLandscapeHold)) },
            modifier = Modifier.testTag("led_fullscreen_rotate"),
          ) {
            Icon(
              imageVector = Icons.Rounded.ScreenRotation,
              contentDescription = "切换横竖屏方向",
              tint = Color.White,
              modifier = Modifier.size(20.dp),
            )
          }

          IconButton(
            onClick = onExit,
            modifier = Modifier.testTag("led_fullscreen_exit"),
          ) {
            Icon(
              imageVector = Icons.Rounded.FullscreenExit,
              contentDescription = "退出全屏弹幕",
              tint = Color(0xFFFB7185),
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }
  }
}
