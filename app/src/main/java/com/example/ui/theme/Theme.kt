package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalPodPalette = staticCompositionLocalOf { WhitePodPalette }

@Composable
fun PocketPodTheme(
  finish: ShellFinish = ShellFinish.WHITE,
  content: @Composable () -> Unit,
) {
  val podPalette = paletteForFinish(finish)
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !podPalette.isDarkLcd
        controller.isAppearanceLightNavigationBars = !podPalette.isDarkLcd
      }
    }
  }

  val colorScheme =
    if (podPalette.isDarkLcd) {
      darkColorScheme(
        primary = podPalette.accentPrimary,
        secondary = podPalette.accentSecondary,
        tertiary = podPalette.accentPositive,
        background = podPalette.shellBottom,
        surface = podPalette.lcdSurface,
        surfaceVariant = podPalette.lcdSurfaceElevated,
        onPrimary = podPalette.lcdBackground,
        onSecondary = podPalette.lcdBackground,
        onBackground = podPalette.lcdTextPrimary,
        onSurface = podPalette.lcdTextPrimary,
        onSurfaceVariant = podPalette.lcdTextSecondary,
        outline = podPalette.lcdDivider,
        error = podPalette.accentDanger,
      )
    } else {
      lightColorScheme(
        primary = podPalette.accentPrimary,
        secondary = podPalette.accentSecondary,
        tertiary = podPalette.accentPositive,
        background = podPalette.shellBottom,
        surface = podPalette.lcdSurface,
        surfaceVariant = podPalette.lcdSurfaceElevated,
        onPrimary = podPalette.lcdSurfaceElevated,
        onSecondary = podPalette.lcdSurfaceElevated,
        onBackground = podPalette.lcdTextPrimary,
        onSurface = podPalette.lcdTextPrimary,
        onSurfaceVariant = podPalette.lcdTextSecondary,
        outline = podPalette.lcdDivider,
        error = podPalette.accentDanger,
      )
    }

  CompositionLocalProvider(LocalPodPalette provides podPalette) {
    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
  }
}
