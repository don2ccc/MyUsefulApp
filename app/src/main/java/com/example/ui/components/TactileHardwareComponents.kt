package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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
 * Raised tactile hardware surface with a solid bottom press lip and crisp top micro-bevel highlight.
 * When clickable, physically depresses down on press.
 */
@Composable
fun TactileCard(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(20.dp),
  faceColor: Color? = null,
  lipColor: Color? = null,
  borderColor: Color? = null,
  lipHeight: Dp = 3.dp,
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val palette = LocalPodPalette.current
  val resolvedFace = faceColor ?: palette.lcdSurface
  val resolvedLip = lipColor ?: palette.lipNeutral
  val resolvedBorder = borderColor ?: palette.lcdDivider

  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressOffset by animateDpAsState(
    targetValue = if (onClick != null && isPressed) (lipHeight - 1.dp).coerceAtLeast(1.dp) else 0.dp,
    animationSpec = spring(stiffness = 700f),
    label = "tactileCardPress",
  )

  Box(
    modifier =
      modifier
        .shadow(
          elevation = if (isPressed) 1.dp else 5.dp,
          shape = shape,
          ambientColor = Color.Black.copy(alpha = 0.08f),
          spotColor = Color.Black.copy(alpha = 0.10f),
        )
        .clip(shape)
        .background(resolvedLip)
        .padding(bottom = lipHeight),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .offset(y = pressOffset)
          .clip(shape)
          .background(resolvedFace)
          .border(1.dp, resolvedBorder, shape)
          .drawBehind {
            // Anodized top-left directional bevel sheen for studio lighting consistency
            val highlightStrong =
              if (palette.isDarkLcd) Color.White.copy(alpha = 0.14f)
              else Color.White.copy(alpha = 0.92f)
            val highlightSoft =
              if (palette.isDarkLcd) Color.White.copy(alpha = 0.02f)
              else Color.White.copy(alpha = 0.18f)
            drawLine(
              brush = Brush.horizontalGradient(
                colors = listOf(highlightStrong, highlightSoft),
                startX = 0f,
                endX = size.width,
              ),
              start = Offset(14.dp.toPx(), 1.dp.toPx()),
              end = Offset(size.width - 14.dp.toPx(), 1.dp.toPx()),
              strokeWidth = 1.25.dp.toPx(),
            )
            // Subtle dark-mode upper corner glow
            if (palette.isDarkLcd) {
              drawLine(
                color = palette.accentPrimary.copy(alpha = 0.12f),
                start = Offset(1.dp.toPx(), 16.dp.toPx()),
                end = Offset(1.dp.toPx(), size.height * 0.55f),
                strokeWidth = 1.dp.toPx(),
              )
            }
          }
          .then(
            if (onClick != null) {
              Modifier.clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
              )
            } else {
              Modifier
            }
          ),
      content = content,
    )
  }
}

/**
 * Physical keycap-style button with bottom press thickness and spring-loaded travel.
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
  lipHeight: Dp = 3.5.dp,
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
  val actualLip =
    when {
      !enabled -> palette.lcdDivider
      lipColor != null -> lipColor
      else -> palette.primaryLip
    }
  val actualContent =
    when {
      !enabled -> palette.lcdTextSecondary
      contentColor != null -> contentColor
      else -> Color.White
    }
  val actualBorder = borderColor ?: actualLip.copy(alpha = 0.25f)

  val pressOffset by animateDpAsState(
    targetValue = if (enabled && isPressed) (lipHeight - 1.dp).coerceAtLeast(1.dp) else 0.dp,
    animationSpec = spring(stiffness = 750f),
    label = "tactileBtnPress",
  )

  Box(
    modifier =
      modifier
        .height(height)
        .clip(shape)
        .background(actualLip)
        .padding(bottom = lipHeight),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .height(height - lipHeight)
          .offset(y = pressOffset)
          .clip(shape)
          .background(actualFace)
          .border(1.dp, actualBorder, shape)
          .drawBehind {
            drawLine(
              color = Color.White.copy(alpha = if (enabled) 0.26f else 0.08f),
              start = Offset(10.dp.toPx(), 1.dp.toPx()),
              end = Offset(size.width - 10.dp.toPx(), 1.dp.toPx()),
              strokeWidth = 1.dp.toPx(),
            )
          }
          .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
          )
          .padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = actualContent,
          modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(6.dp))
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
        color = actualContent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * Tactile square icon badge with micro-bevel top edge and bottom hardware lip.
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
    modifier =
      modifier
        .size(size)
        .clip(shape)
        .background(lipColor)
        .padding(bottom = 2.5.dp),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.matchParentSize()
          .clip(shape)
          .background(faceColor)
          .drawBehind {
            drawLine(
              color = Color.White.copy(alpha = 0.32f),
              start = Offset(6.dp.toPx(), 1.dp.toPx()),
              end = Offset(size.toPx() - 6.dp.toPx(), 1.dp.toPx()),
              strokeWidth = 1.dp.toPx(),
            )
          },
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(iconSize),
      )
    }
  }
}

/**
 * Concave recessed instrument well for numeric readouts, search input, segmented tracks, and grids.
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
        .background(bg)
        .border(1.dp, palette.lcdDivider.copy(alpha = 0.9f), shape)
        .drawBehind {
          // Subtle inner top shadow for concave depth
          drawLine(
            color = Color.Black.copy(alpha = if (palette.isDarkLcd) 0.45f else 0.08f),
            start = Offset(8.dp.toPx(), 1.dp.toPx()),
            end = Offset(size.width - 8.dp.toPx(), 1.dp.toPx()),
            strokeWidth = 2.dp.toPx(),
          )
          // Crisp lower rim reflection
          drawLine(
            color = Color.White.copy(alpha = if (palette.isDarkLcd) 0.06f else 0.72f),
            start = Offset(8.dp.toPx(), size.height - 1.dp.toPx()),
            end = Offset(size.width - 8.dp.toPx(), size.height - 1.dp.toPx()),
            strokeWidth = 1.dp.toPx(),
          )
        },
    content = content,
  )
}

/**
 * Tactile pill filter chip (dark active chip w/ bottom lip matching Stitch mockup).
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
  val face = if (selected) palette.inverseSurface else palette.lcdSurface
  val lip = if (selected) palette.inverseLip else palette.lipNeutral
  val textColor = if (selected) palette.onInverseSurface else palette.lcdTextSecondary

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
      modifier =
        Modifier.clip(shape)
          .background(lip)
          .padding(bottom = if (selected) 2.5.dp else 2.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.clip(shape)
            .background(face)
            .border(1.dp, if (selected) palette.inverseSurface else palette.lcdDivider, shape)
            .padding(horizontal = 14.dp, vertical = 7.dp),
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
          ),
          color = textColor,
          maxLines = 1,
        )
      }
    }
  }
}

/**
 * Tactile circular raised back button (48dp touch area wrapping a crisp 38dp hardware cap).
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
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        )
        .testTag("lcd_back_button"),
  ) {
    Box(
      modifier =
        Modifier.size(38.dp)
          .shadow(3.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.08f))
          .clip(CircleShape)
          .background(palette.lipNeutral)
          .padding(bottom = 2.5.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.matchParentSize()
            .clip(CircleShape)
            .background(palette.lcdSurface)
            .border(1.dp, palette.lcdDivider, CircleShape),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "返回主菜单",
          tint = palette.lcdTextPrimary,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

/**
 * Three-Stage Hardware Command Dock:
 * [ 今天 (Dynamic Bento Dashboard) ]  ( [AI] Voice Key )  [ 工具 (Full Matrix) ]
 * Tap the center Lime key to open AI Command Deck; long-press to jump straight into voice input.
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
  val centerPressOffset by animateDpAsState(
    targetValue = if (isCenterPressed) 3.dp else 0.dp,
    animationSpec = spring(stiffness = 780f),
    label = "aiKeyPress",
  )

  val isTodaySelected = currentScreen == PodScreen.MAIN_MENU && homeViewMode == HomeViewMode.TODAY
  val isToolsSelected =
    (currentScreen == PodScreen.MAIN_MENU && homeViewMode == HomeViewMode.TOOLS) ||
      currentScreen != PodScreen.MAIN_MENU

  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier.height(68.dp),
  ) {
    // Horizontal anodized pill track
    Box(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .shadow(
            elevation = 16.dp,
            shape = RoundedCornerShape(999.dp),
            ambientColor = Color.Black.copy(alpha = if (palette.isDarkLcd) 0.45f else 0.12f),
            spotColor = Color.Black.copy(alpha = if (palette.isDarkLcd) 0.50f else 0.16f),
          )
          .clip(RoundedCornerShape(999.dp))
          .background(palette.lipNeutral)
          .padding(bottom = 3.dp),
    ) {
      Row(
        modifier =
          Modifier.clip(RoundedCornerShape(999.dp))
            .background(palette.lcdSurface.copy(alpha = if (palette.isDarkLcd) 0.94f else 0.97f))
            .border(1.dp, palette.lcdDivider, RoundedCornerShape(999.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        DockTabPill(
          label = "今天",
          icon = Icons.Rounded.Today,
          selected = isTodaySelected,
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelectHomeMode(HomeViewMode.TODAY)
            onNavigate(PodScreen.MAIN_MENU)
          },
          modifier = Modifier.testTag("floating_nav_today"),
        )

        // Spacer reserved for raised center physical AI key
        Spacer(Modifier.width(66.dp))

        DockTabPill(
          label = "工具",
          icon = Icons.Rounded.GridView,
          selected = isToolsSelected,
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelectHomeMode(HomeViewMode.TOOLS)
            onNavigate(PodScreen.MAIN_MENU)
          },
          modifier = Modifier.testTag("floating_nav_tools"),
        )
      }
    }

    // Center Raised Fluorescent Lime AI Voice Hardware Key
    Box(
      modifier =
        Modifier.align(Alignment.TopCenter)
          .size(62.dp)
          .shadow(
            elevation = if (isCenterPressed) 4.dp else 12.dp,
            shape = CircleShape,
            ambientColor = palette.limeLip.copy(alpha = 0.45f),
            spotColor = palette.limeLip.copy(alpha = 0.55f),
          )
          .clip(CircleShape)
          .background(palette.limeLip)
          .padding(bottom = 4.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.matchParentSize()
            .offset(y = centerPressOffset)
            .clip(CircleShape)
            .background(
              Brush.verticalGradient(
                listOf(palette.limeAccent, palette.limeAccent.copy(alpha = 0.90f)),
              ),
            )
            .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape)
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
          contentDescription = "AI 语音指令台（轻点对话，长按说话）",
          tint = palette.limeOnColor,
          modifier = Modifier.size(25.dp),
        )
      }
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
  Box(
    modifier =
      modifier
        .height(48.dp)
        .clip(RoundedCornerShape(999.dp))
        .then(
          if (selected) {
            Modifier.background(palette.primaryLip).padding(bottom = 2.dp)
          } else {
            Modifier
          }
        )
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier =
        Modifier.height(if (selected) 46.dp else 48.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(if (selected) palette.accentPrimary else Color.Transparent)
          .padding(horizontal = 18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (selected) Color.White else palette.lcdTextSecondary,
        modifier = Modifier.size(17.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(
          fontSize = 12.5.sp,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
        ),
        color = if (selected) Color.White else palette.lcdTextSecondary,
        maxLines = 1,
      )
    }
  }
}
