package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalPodPalette
import com.example.ui.theme.TabularDisplayStyle
import com.example.ui.theme.TabularMediumStyle
import com.example.ui.theme.TabularSmallStyle
import com.example.viewmodel.SocialPartyTab
import com.example.viewmodel.SocialPartyUiState

@Composable
fun SocialPartyScreen(
  state: SocialPartyUiState,
  ledConfig: com.example.social.LedMarqueeConfig,
  onSelectTab: (SocialPartyTab) -> Unit,
  onUpdateLedConfig: (com.example.social.LedMarqueeConfig) -> Unit,
  onLaunchLedFullscreen: () -> Unit,
  onSetDiceCount: (Int) -> Unit,
  onToggleDiceStealth: () -> Unit,
  onRevealDice: () -> Unit,
  onRollDice: () -> Unit,
  onSpinBottle: () -> Unit,
  onResetBomb: (Int) -> Unit,
  onSubmitBombGuess: (Int) -> Unit,
) {
  val palette = LocalPodPalette.current

  Column(
    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // 4-Pill Submode Switcher (48.dp touch target height)
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(palette.lcdSurface)
          .border(1.dp, palette.lcdDivider, RoundedCornerShape(14.dp))
          .padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      SocialPartyTab.entries.forEach { tab ->
        val selected = state.activeTab == tab
        Box(
          modifier =
            Modifier.weight(1f)
              .height(48.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(if (selected) palette.accentPrimary else Color.Transparent)
              .clickable { onSelectTab(tab) }
              .testTag("social_tab_${tab.name.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = tab.label,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) palette.lcdBackground else palette.lcdTextSecondary,
          )
        }
      }
    }

    AnimatedContent(
      targetState = state.activeTab,
      transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
      label = "socialTabTransition",
      modifier = Modifier.weight(1f).fillMaxWidth(),
    ) { activeTab ->
      when (activeTab) {
        SocialPartyTab.LED ->
          LedMarqueeControlTab(
            config = ledConfig,
            onUpdateConfig = onUpdateLedConfig,
            onLaunchFullscreen = onLaunchLedFullscreen,
          )
        SocialPartyTab.DICE ->
          DiceRollerTabContent(
            state = state,
            onSetDiceCount = onSetDiceCount,
            onToggleStealth = onToggleDiceStealth,
            onRevealDice = onRevealDice,
            onRollDice = onRollDice,
          )
        SocialPartyTab.BOTTLE ->
          SpinBottleTabContent(
            state = state,
            onSpinBottle = onSpinBottle,
          )
        SocialPartyTab.BOMB ->
          NumberBombTabContent(
            state = state,
            onResetBomb = onResetBomb,
            onSubmitGuess = onSubmitBombGuess,
          )
      }
    }
  }
}

@Composable
private fun DiceRollerTabContent(
  state: SocialPartyUiState,
  onSetDiceCount: (Int) -> Unit,
  onToggleStealth: () -> Unit,
  onRevealDice: () -> Unit,
  onRollDice: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val diceBounce by animateFloatAsState(
    targetValue = if (state.isRollingDice) 0.94f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "diceScale",
  )

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.SpaceBetween,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Top Controls: 1 or 2 Dice + Stealth Cover Toggle
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier =
          Modifier.clip(RoundedCornerShape(12.dp))
            .background(palette.lcdSurface)
            .border(1.dp, palette.lcdDivider, RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        listOf(1 to "1 颗", 2 to "2 颗").forEach { (count, label) ->
          val active = state.diceCount == count
          Box(
            modifier =
              Modifier.height(42.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (active) palette.accentPrimary else Color.Transparent)
                .clickable { onSetDiceCount(count) }
                .padding(horizontal = 14.dp)
                .testTag("dice_count_$count"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = label,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Bold,
              color = if (active) palette.lcdBackground else palette.lcdTextPrimary,
            )
          }
        }
      }

      Surface(
        color = if (state.diceStealthCovered) palette.accentSecondary.copy(alpha = 0.16f) else palette.lcdSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (state.diceStealthCovered) palette.accentSecondary else palette.lcdDivider),
        modifier = Modifier.height(48.dp).clickable(onClick = onToggleStealth).testTag("dice_stealth_toggle"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = if (state.diceStealthCovered) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            contentDescription = null,
            tint = if (state.diceStealthCovered) palette.accentSecondary else palette.lcdTextSecondary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = if (state.diceStealthCovered) "盖盅隐藏" else "明面显示",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (state.diceStealthCovered) palette.accentSecondary else palette.lcdTextPrimary,
          )
        }
      }
    }

    // Center Dice Stage
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
      modifier = Modifier.padding(vertical = 12.dp),
    ) {
      if (state.isDiceHidden && !state.isRollingDice) {
        // Covered Dice Cup Card - tap to reveal
        Surface(
          color = palette.lcdSurface,
          shape = RoundedCornerShape(24.dp),
          border = BorderStroke(1.5.dp, palette.accentSecondary.copy(alpha = 0.55f)),
          modifier =
            Modifier.size(width = 220.dp, height = 144.dp)
              .clickable(onClick = onRevealDice)
              .testTag("dice_cup_reveal"),
        ) {
          Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = palette.accentSecondary, modifier = Modifier.size(32.dp))
            Spacer(Modifier.height(8.dp))
            Text("骰盅已盖住", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.lcdTextPrimary)
            Text("点一下揭晓真实点数", fontSize = 11.5.sp, color = palette.lcdTextSecondary)
          }
        }
      } else {
        Row(
          horizontalArrangement = Arrangement.spacedBy(18.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.scale(diceBounce),
        ) {
          state.diceValues.take(state.diceCount).forEachIndexed { idx, value ->
            DieFaceCanvas(
              value = value,
              isRolling = state.isRollingDice,
              tiltDegrees = if (state.isRollingDice) (if (idx == 0) -8f else 9f) else 0f,
            )
          }
        }

        val totalSum = state.diceValues.take(state.diceCount).sum()
        val isDoubles = state.diceCount == 2 && state.diceValues.size >= 2 && state.diceValues[0] == state.diceValues[1]
        val summaryText =
          when {
            state.isRollingDice -> "随机掷骰中..."
            isDoubles -> "豹子双 ${state.diceValues[0]} · 总点数 $totalSum"
            state.diceCount == 2 -> "总点数 $totalSum"
            else -> "点数 $totalSum"
          }

        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(10.dp))
              .background(if (isDoubles && !state.isRollingDice) palette.accentWarning.copy(alpha = 0.16f) else palette.lcdSurface)
              .border(1.dp, if (isDoubles && !state.isRollingDice) palette.accentWarning else palette.lcdDivider, RoundedCornerShape(10.dp))
              .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
          Text(
            text = summaryText,
            style = TabularMediumStyle.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Bold),
            color = if (isDoubles && !state.isRollingDice) palette.accentWarning else palette.lcdTextPrimary,
          )
        }
      }
    }

    // Bottom History + Roll CTA
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      if (state.diceHistory.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(state.diceHistory) { roll ->
            val label = if (roll.size == 2) "${roll[0]}+${roll[1]}=${roll.sum()}" else "${roll[0]}"
            Box(
              modifier =
                Modifier.clip(RoundedCornerShape(8.dp))
                  .background(palette.lcdSurface)
                  .border(1.dp, palette.lcdDivider, RoundedCornerShape(8.dp))
                  .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
              Text(label, style = TabularSmallStyle, color = palette.lcdTextSecondary)
            }
          }
        }
      }

      Button(
        onClick = onRollDice,
        enabled = !state.isRollingDice,
        colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("roll_dice_button"),
      ) {
        Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(
          text = if (state.isRollingDice) "正在摇骰..." else "摇一摇 / 掷骰子",
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun DieFaceCanvas(
  value: Int,
  isRolling: Boolean,
  tiltDegrees: Float,
) {
  val palette = LocalPodPalette.current
  val faceSurface = palette.lcdSurfaceElevated
  val borderCol = if (isRolling) palette.accentPrimary else palette.lcdDivider
  val pipPrimary = palette.lcdTextPrimary
  val pipCrimson = Color(0xFFC94A4A)

  Surface(
    color = faceSurface,
    shape = RoundedCornerShape(24.dp),
    border = BorderStroke(2.dp, borderCol),
    shadowElevation = 4.dp,
    modifier = Modifier.size(116.dp).rotate(tiltDegrees),
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
      val w = size.width
      val h = size.height
      val c = Offset(w / 2f, h / 2f)
      val q1 = 0.18f
      val q3 = 0.82f

      val coords: List<Offset> =
        when (value.coerceIn(1, 6)) {
          1 -> listOf(c)
          2 -> listOf(Offset(w * q1, h * q1), Offset(w * q3, h * q3))
          3 -> listOf(Offset(w * q1, h * q1), c, Offset(w * q3, h * q3))
          4 ->
            listOf(
              Offset(w * q1, h * q1),
              Offset(w * q3, h * q1),
              Offset(w * q1, h * q3),
              Offset(w * q3, h * q3),
            )
          5 ->
            listOf(
              Offset(w * q1, h * q1),
              Offset(w * q3, h * q1),
              c,
              Offset(w * q1, h * q3),
              Offset(w * q3, h * q3),
            )
          else ->
            listOf(
              Offset(w * q1, h * q1),
              Offset(w * q3, h * q1),
              Offset(w * q1, h * 0.5f),
              Offset(w * q3, h * 0.5f),
              Offset(w * q1, h * q3),
              Offset(w * q3, h * q3),
            )
        }

      val pipRadius = if (value == 1) w * 0.16f else w * 0.105f
      val pipColor = if (value == 1 || value == 4) pipCrimson else pipPrimary
      coords.forEach { pt ->
        drawCircle(color = pipColor, radius = pipRadius, center = pt)
      }
    }
  }
}

@Composable
private fun SpinBottleTabContent(
  state: SocialPartyUiState,
  onSpinBottle: () -> Unit,
) {
  val palette = LocalPodPalette.current
  val animatedAngle by animateFloatAsState(
    targetValue = state.bottleTargetAngle,
    animationSpec = tween(durationMillis = 2500, easing = CubicBezierEasing(0.10f, 0.85f, 0.22f, 1.0f)),
    label = "bottleSpinAngle",
  )

  Column(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.SpaceBetween,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Surface(
      color = palette.lcdSurface,
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.dp, palette.lcdDivider),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("把手机平放在餐桌或聚会中央", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = palette.lcdTextPrimary)
        Text("点击旋转，随机停在某位朋友方向（谁买单 / 谁喝 / 真心话大冒险）", fontSize = 11.5.sp, color = palette.lcdTextSecondary)
      }
    }

    Box(
      modifier = Modifier.size(230.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.44f
        drawCircle(
          color = palette.lcdSurface,
          radius = radius,
          center = center,
        )
        drawCircle(
          color = palette.lcdDivider,
          radius = radius,
          center = center,
          style = Stroke(width = 2.dp.toPx()),
        )
        // 12 radial seat markers
        for (i in 0 until 12) {
          val rad = Math.toRadians(i * 30.0)
          val inner = Offset(
            x = center.x + (radius * 0.86f * kotlin.math.cos(rad)).toFloat(),
            y = center.y + (radius * 0.86f * kotlin.math.sin(rad)).toFloat(),
          )
          val outer = Offset(
            x = center.x + (radius * 0.96f * kotlin.math.cos(rad)).toFloat(),
            y = center.y + (radius * 0.96f * kotlin.math.sin(rad)).toFloat(),
          )
          drawLine(
            color = palette.lcdTextSecondary.copy(alpha = 0.45f),
            start = inner,
            end = outer,
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
      }

      // Rotating tactile pointer needle
      Canvas(modifier = Modifier.size(165.dp).rotate(animatedAngle)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        val headPath =
          Path().apply {
            moveTo(cx, h * 0.06f)
            lineTo(cx + w * 0.10f, cy)
            lineTo(cx - w * 0.10f, cy)
            close()
          }
        drawPath(
          path = headPath,
          brush = Brush.verticalGradient(listOf(palette.accentPrimary, palette.accentSecondary)),
        )

        drawRoundRect(
          color = palette.lcdTextSecondary.copy(alpha = 0.35f),
          topLeft = Offset(cx - w * 0.055f, cy),
          size = Size(w * 0.11f, h * 0.34f),
          cornerRadius = CornerRadius(12f, 12f),
        )

        drawCircle(
          color = palette.lcdSurfaceElevated,
          radius = w * 0.08f,
          center = Offset(cx, cy),
        )
        drawCircle(
          color = palette.accentPrimary,
          radius = w * 0.04f,
          center = Offset(cx, cy),
        )
      }
    }

    Button(
      onClick = onSpinBottle,
      colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth().height(54.dp).testTag("spin_bottle_button"),
    ) {
      Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(20.dp))
      Spacer(Modifier.width(8.dp))
      Text(
        text = if (state.bottleSpinCount == 0) "转动指针" else "再转一次 (第 ${state.bottleSpinCount} 次)",
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
private fun NumberBombTabContent(
  state: SocialPartyUiState,
  onResetBomb: (Int) -> Unit,
  onSubmitGuess: (Int) -> Unit,
) {
  val palette = LocalPodPalette.current
  var guessInput by remember(state.bombSecret, state.bombAttempts) { mutableStateOf("") }
  val isBoom = state.bombHitNumber != null

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.SpaceBetween,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Range Preset Chips
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(50, 100, 300).forEach { maxVal ->
          val active = state.bombMaxPreset == maxVal
          Surface(
            color = if (active) palette.accentPrimary else palette.lcdSurface,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.lcdDivider),
            modifier = Modifier.height(42.dp).clickable { onResetBomb(maxVal) },
          ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.Center) {
              Text(
                text = "1~$maxVal",
                style = TabularSmallStyle.copy(fontWeight = FontWeight.Bold),
                color = if (active) palette.lcdBackground else palette.lcdTextPrimary,
              )
            }
          }
        }
      }

      Surface(
        color = palette.lcdSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, palette.lcdDivider),
        modifier = Modifier.height(42.dp).clickable { onResetBomb(state.bombMaxPreset) }.testTag("reset_bomb_button"),
      ) {
        Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Icon(Icons.Rounded.Refresh, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
          Text("新开一局", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.accentPrimary)
        }
      }
    }

    // Center Safe Range Hero Card
    Surface(
      color = if (isBoom) palette.accentDanger.copy(alpha = 0.14f) else palette.lcdSurface,
      shape = RoundedCornerShape(22.dp),
      border = BorderStroke(1.5.dp, if (isBoom) palette.accentDanger else palette.lcdDivider),
      modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (isBoom) {
          Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = palette.accentDanger, modifier = Modifier.size(40.dp))
          Text(
            text = "BOOM! ${state.bombHitNumber}",
            style = TabularDisplayStyle.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold),
            color = palette.accentDanger,
          )
        } else {
          Text("当前安全区间", style = MaterialTheme.typography.labelSmall, color = palette.lcdTextSecondary)
          Text(
            text = "${state.bombMinBound}  —  ${state.bombMaxBound}",
            style = TabularDisplayStyle.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold),
            color = palette.lcdTextPrimary,
          )
        }
        Text(
          text = state.bombStatusHint,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Medium,
          color = if (isBoom) palette.accentDanger else palette.accentPrimary,
        )
        Text(
          text = "已安全报数 ${state.bombAttempts} 次",
          style = TabularSmallStyle,
          color = palette.lcdTextSecondary,
        )
      }
    }

    // Input + Submit
    if (isBoom) {
      Button(
        onClick = { onResetBomb(state.bombMaxPreset) },
        colors = ButtonDefaults.buttonColors(containerColor = palette.accentDanger),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("bomb_play_again_button"),
      ) {
        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text("再来一局", fontSize = 15.sp, fontWeight = FontWeight.Bold)
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = guessInput,
          onValueChange = { input -> guessInput = input.filter { it.isDigit() }.take(3) },
          placeholder = { Text("输入 ${state.bombMinBound}~${state.bombMaxBound}") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
          keyboardActions =
            KeyboardActions(
              onDone = {
                guessInput.toIntOrNull()?.let { num ->
                  onSubmitGuess(num)
                  guessInput = ""
                }
              }
            ),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).testTag("bomb_guess_input"),
        )
        Button(
          enabled = guessInput.toIntOrNull() != null,
          onClick = {
            guessInput.toIntOrNull()?.let { num ->
              onSubmitGuess(num)
              guessInput = ""
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.height(56.dp).testTag("bomb_submit_button"),
        ) {
          Text("报数", fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}
