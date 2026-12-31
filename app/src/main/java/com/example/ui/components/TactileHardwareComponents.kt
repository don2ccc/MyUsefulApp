package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalPodPalette
import com.example.viewmodel.HomeViewMode
import com.example.viewmodel.PodScreen

/**
 * Clean, airy sheet card matching the minimalist home design:
 * crisp flat surface, delicate hairline border, ultra-soft ambient lift, and gentle press scale.
 */
@Composable
fun TactileCard(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(18.dp),
  faceColor: Color? = null,
  lipColor: Color? = null,
  borderColor: Color? = null,
  lipHeight: Dp = 0.dp,
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val palette = LocalPodPalette.current
  val resolvedFace = faceColor ?: palette.lcdSurface
  val resolvedBorder = borderColor ?: palette.lcdDivider

  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (onClick != null && isPressed) 0.985f else 1f,
    animationSpec = spring(stiffness = 700f),
    label = "modernCardScale",
  )

  Box(
    modifier =
      modifier
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .shadow(
          elevation = if (palette.isDarkLcd) 0.dp else if (isPressed) 1.dp else 3.dp,
          shape = shape,
          ambientColor = Color.Black.copy(alpha = 0.035f),
          spotColor = Color.Black.copy(alpha = 0.045f),
        )
        .clip(shape)
        .background(resolvedFace)
        .border(1.dp, resolvedBorder, shape)
        .then(
          if (onClick != null) {
            Modifier.clickable(
              interactionSource = interactionSource,
              onClick = onClick,
            )
          } else {
            Modifier
          }
        ),
    content = content,
  )
}

/**
 * Clean modern primary/secondary button with smooth press scale and zero chunky plastic lip.
 */
@Composable
fun TactileButton(
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  faceColor: Color? = null,
  lipColor: Color? = null,
  contentColor: Color? = null,
  borderColor: Color? = null,
  lipHeight: Dp = 0.dp,
  height: Dp = 48.dp,
  cornerRadius: Dp = 14.dp,
  enabled: Boolean = true,
) {
  val palette = LocalPodPalette.current
  val shape = RoundedCornerShape(cornerRadius)
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val actualFace =
    when {
      !enabled -> palette.surfaceRecessed
      faceColor != null -> faceColor
      else -> palette.accentPrimary
    }
  val actualContent =
    when {
      !enabled -> palette.lcdTextSecondary
      contentColor != null -> contentColor
      else -> Color.White
    }
  val actualBorder =
    when {
      !enabled -> palette.lcdDivider
      borderColor != null -> borderColor
      faceColor == palette.lcdSurface -> palette.lcdDivider
      else -> Color.Transparent
    }

  val scale by animateFloatAsState(
    targetValue = if (enabled && isPressed) 0.975f else 1f,
    animationSpec = spring(stiffness = 750f),
    label = "modernBtnScale",
  )

  Row(
    modifier =
      modifier
        .height(height)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(shape)
        .background(actualFace)
        .then(
          if (actualBorder != Color.Transparent) Modifier.border(1.dp, actualBorder, shape)
          else Modifier
        )
        .clickable(
          enabled = enabled,
          interactionSource = interactionSource,
          indication = null,
          onClick = onClick,
        )
        .padding(horizontal = 16.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = actualContent,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(7.dp))
    }
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
      color = actualContent,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * Clean flat rounded icon tile without beveled plastic lips.
 */
@Composable
fun TactileIconBadge(
  icon: ImageVector,
  faceColor: Color,
  lipColor: Color,
  iconTint: Color,
  modifier: Modifier = Modifier,
  size: Dp = 40.dp,
  cornerRadius: Dp = 12.dp,
  iconSize: Dp = 20.dp,
) {
  val shape = RoundedCornerShape(cornerRadius)
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .size(size)
        .clip(shape)
        .background(faceColor),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = iconTint,
      modifier = Modifier.size(iconSize),
    )
  }
}

/**
 * Soft flat pill/container well (matches the home search pill aesthetic).
 */
@Composable
fun RecessedInstrumentWell(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 14.dp,
  backgroundColor: Color? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val palette = LocalPodPalette.current
  val shape = RoundedCornerShape(cornerRadius)
  val bg = backgroundColor ?: palette.surfaceRecessed

  Box(
    modifier =
      modifier
        .clip(shape)
        .background(bg),
    content = content,
  )
}

/**
 * Clean Waze-inspired rounded pill filter chip (48dp touch target).
 */
@Composable
fun TactileChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  val shape = RoundedCornerShape(999.dp)
  val face = if (selected) palette.limeAccent else palette.lcdSurface
  val border = if (selected) palette.limeLip else palette.lcdDivider
  val textColor = if (selected) palette.limeOnColor else palette.lcdTextPrimary

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .height(48.dp)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.clip(shape)
          .background(face)
          .border(1.dp, border, shape)
          .padding(horizontal = 15.dp, vertical = 8.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(
          fontSize = 13.sp,
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        ),
        color = textColor,
        maxLines = 1,
      )
    }
  }
}

/**
 * Clean minimalist back arrow button (48dp touch target).
 */
@Composable
fun TactileBackCircleButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .size(48.dp)
        .clip(CircleShape)
        .clickable(onClick = onClick)
        .testTag("lcd_back_button"),
  ) {
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
      contentDescription = "返回",
      tint = palette.lcdTextPrimary,
      modifier = Modifier.size(22.dp),
    )
  }
}

/**
 * Clean floating pill bar for sub-tool screens:
 * [ 首页 ]   ( 语音 AI )   [ 设置 / 工具 ]
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TactileFloatingNavBar(
  currentScreen: PodScreen,
  homeViewMode: HomeViewMode = HomeViewMode.TODAY,
  onSelectHomeMode: (HomeViewMode) -> Unit = {},
  onOpenAi: () -> Unit = {},
  onOpenAiVoice: () -> Unit = {},
  onNavigate: (PodScreen) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  val haptics = LocalHapticFeedback.current
  val centerInteraction = remember { MutableInteractionSource() }
  val isCenterPressed by centerInteraction.collectIsPressedAsState()
  val centerScale by animateFloatAsState(
    targetValue = if (isCenterPressed) 0.94f else 1f,
    animationSpec = spring(stiffness = 780f),
    label = "aiKeyScale",
  )

  val isHomeSelected = currentScreen == PodScreen.MAIN_MENU

  Surface(
    shape = RoundedCornerShape(999.dp),
    color = palette.lcdSurface.copy(alpha = if (palette.isDarkLcd) 0.94f else 0.96f),
    border = BorderStroke(1.dp, palette.lcdDivider),
    shadowElevation = 8.dp,
    modifier = modifier.height(58.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      DockTabPill(
        label = "首页",
        icon = Icons.Rounded.Today,
        selected = isHomeSelected,
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onSelectHomeMode(HomeViewMode.TODAY)
          onNavigate(PodScreen.MAIN_MENU)
        },
        modifier = Modifier.testTag("floating_nav_today"),
      )

      // Center Calm Sky-Blue AI Voice Key
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(48.dp)
            .graphicsLayer {
              scaleX = centerScale
              scaleY = centerScale
            }
            .clip(CircleShape)
            .background(palette.accentPrimary)
            .combinedClickable(
              interactionSource = centerInteraction,
              indication = null,
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenAi()
              },
              onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onOpenAiVoice()
              },
            )
            .testTag("floating_ai_voice_key"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Mic,
          contentDescription = "AI 语音助手（轻点对话，长按说话）",
          tint = Color.White,
          modifier = Modifier.size(22.dp),
        )
      }

      DockTabPill(
        label = "全部",
        icon = Icons.Rounded.GridView,
        selected = !isHomeSelected,
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onSelectHomeMode(HomeViewMode.TOOLS)
          onNavigate(PodScreen.MAIN_MENU)
        },
        modifier = Modifier.testTag("floating_nav_tools"),
      )
    }
  }
}

@Composable
private fun DockTabPill(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalPodPalette.current
  Row(
    modifier =
      modifier
        .height(48.dp)
        .clip(RoundedCornerShape(999.dp))
        .background(if (selected) palette.limeAccent else Color.Transparent)
        .clickable(onClick = onClick)
        .padding(horizontal = 16.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = if (selected) palette.limeOnColor else palette.lcdTextSecondary,
      modifier = Modifier.size(18.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium.copy(
        fontSize = 13.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      ),
      color = if (selected) palette.limeOnColor else palette.lcdTextSecondary,
      maxLines = 1,
    )
  }
}
