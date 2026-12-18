package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class ShellFinish(val label: String, val subtitle: String) {
  WHITE("White", "经典纯白机身"),
  SILVER("Silver", "经典阳极银机身"),
  SAND("Titanium", "暖沙钛金机身"),
  GRAPHITE("Graphite", "深空黑铝制机身"),
}

@Immutable
data class PodPalette(
  val isDarkLcd: Boolean,
  val shellTop: Color,
  val shellBottom: Color,
  val shellBorder: Color,
  val shellHighlight: Color,
  val bezelOuter: Color,
  val bezelInner: Color,
  val lcdBackground: Color,
  val lcdSurface: Color,
  val lcdSurfaceElevated: Color,
  val lcdTextPrimary: Color,
  val lcdTextSecondary: Color,
  val lcdDivider: Color,
  val accentPrimary: Color,
  val accentSecondary: Color,
  val accentPositive: Color,
  val accentWarning: Color,
  val accentDanger: Color,
  val wheelOuter: Color,
  val wheelInnerRing: Color,
  val wheelCenter: Color,
  val wheelCenterPressed: Color,
  val wheelGlyph: Color,
  val wheelCenterGlyph: Color,
)

val GraphitePodPalette =
  PodPalette(
    isDarkLcd = true,
    shellTop = Color(0xFF23262D),
    shellBottom = Color(0xFF121418),
    shellBorder = Color(0xFF343842),
    shellHighlight = Color(0xFF3E434E),
    bezelOuter = Color(0xFF0B0C0E),
    bezelInner = Color(0xFF17191E),
    lcdBackground = Color(0xFF0E1116),
    lcdSurface = Color(0xFF161A22),
    lcdSurfaceElevated = Color(0xFF1E242E),
    lcdTextPrimary = Color(0xFFF1F3F5),
    lcdTextSecondary = Color(0xFF8E97A4),
    lcdDivider = Color(0xFF272D38),
    accentPrimary = Color(0xFFE09F5A),   // Warm Amber
    accentSecondary = Color(0xFF72B5A4), // Muted Sage Teal
    accentPositive = Color(0xFF6BBF8A),  // Soft Emerald
    accentWarning = Color(0xFFD9A05B),
    accentDanger = Color(0xFFD4726A),    // Muted Terracotta
    wheelOuter = Color(0xFF282B33),
    wheelInnerRing = Color(0xFF1A1C21),
    wheelCenter = Color(0xFF1C1F25),
    wheelCenterPressed = Color(0xFF14161B),
    wheelGlyph = Color(0xFFB5BCC7),
    wheelCenterGlyph = Color(0xFFE09F5A),
  )

val SilverPodPalette =
  PodPalette(
    isDarkLcd = false,
    shellTop = Color(0xFFE3E6EB),
    shellBottom = Color(0xFFC5CAD3),
    shellBorder = Color(0xFFF3F5F8),
    shellHighlight = Color(0xFFFFFFFF),
    bezelOuter = Color(0xFF22262C),
    bezelInner = Color(0xFF121519),
    lcdBackground = Color(0xFFEEF2F6),
    lcdSurface = Color(0xFFE2E8EF),
    lcdSurfaceElevated = Color(0xFFFFFFFF),
    lcdTextPrimary = Color(0xFF1B222C),
    lcdTextSecondary = Color(0xFF5D6878),
    lcdDivider = Color(0xFFCDD5DF),
    accentPrimary = Color(0xFF3E6385),   // Classic Slate Blue
    accentSecondary = Color(0xFF4D8A78), // Calm Sage
    accentPositive = Color(0xFF3E8E63),
    accentWarning = Color(0xFFC47F3B),
    accentDanger = Color(0xFFB8544D),
    wheelOuter = Color(0xFFF5F7FA),
    wheelInnerRing = Color(0xFFD0D5DD),
    wheelCenter = Color(0xFFD9DDE4),
    wheelCenterPressed = Color(0xFFC2C8D1),
    wheelGlyph = Color(0xFF555E6B),
    wheelCenterGlyph = Color(0xFF3E6385),
  )

val SandPodPalette =
  PodPalette(
    isDarkLcd = false,
    shellTop = Color(0xFFD5CCC0),
    shellBottom = Color(0xFFB5AA9B),
    shellBorder = Color(0xFFE6DFD5),
    shellHighlight = Color(0xFFF0EBE3),
    bezelOuter = Color(0xFF29241F),
    bezelInner = Color(0xFF181512),
    lcdBackground = Color(0xFFF5F0E7),
    lcdSurface = Color(0xFFE9E2D5),
    lcdSurfaceElevated = Color(0xFFFAF7F2),
    lcdTextPrimary = Color(0xFF2A251F),
    lcdTextSecondary = Color(0xFF756B5E),
    lcdDivider = Color(0xFFD8CFC0),
    accentPrimary = Color(0xFFC26D47),   // Warm Terracotta
    accentSecondary = Color(0xFF608568), // Olive Sage
    accentPositive = Color(0xFF548A5E),
    accentWarning = Color(0xFFC4863D),
    accentDanger = Color(0xFFB55449),
    wheelOuter = Color(0xFFEDE7DC),
    wheelInnerRing = Color(0xFFC7BEB0),
    wheelCenter = Color(0xFFD0C7B9),
    wheelCenterPressed = Color(0xFFB8AEA0),
    wheelGlyph = Color(0xFF5C5347),
    wheelCenterGlyph = Color(0xFFC26D47),
  )

val WhitePodPalette =
  PodPalette(
    isDarkLcd = false,
    shellTop = Color(0xFFFFFFFF),
    shellBottom = Color(0xFFF2F4F8),
    shellBorder = Color(0xFFE1E5EC),
    shellHighlight = Color(0xFFFFFFFF),
    bezelOuter = Color(0xFFE4E8EF),
    bezelInner = Color(0xFFD5DBE4),
    lcdBackground = Color(0xFFFFFFFF),
    lcdSurface = Color(0xFFF4F6FA),
    lcdSurfaceElevated = Color(0xFFFFFFFF),
    lcdTextPrimary = Color(0xFF181D24),
    lcdTextSecondary = Color(0xFF667080),
    lcdDivider = Color(0xFFE3E8F0),
    accentPrimary = Color(0xFF2E5C8A),   // Classic iPod Slate-Cobalt
    accentSecondary = Color(0xFF3E8473), // Muted Sage Teal
    accentPositive = Color(0xFF35875E),
    accentWarning = Color(0xFFC47E35),
    accentDanger = Color(0xFFBA524B),
    wheelOuter = Color(0xFFECEFF4),
    wheelInnerRing = Color(0xFFD4DAE3),
    wheelCenter = Color(0xFFFFFFFF),
    wheelCenterPressed = Color(0xFFE5E9F0),
    wheelGlyph = Color(0xFF636D7C),
    wheelCenterGlyph = Color(0xFF2E5C8A),
  )

fun paletteForFinish(finish: ShellFinish): PodPalette =
  when (finish) {
    ShellFinish.WHITE -> WhitePodPalette
    ShellFinish.GRAPHITE -> GraphitePodPalette
    ShellFinish.SILVER -> SilverPodPalette
    ShellFinish.SAND -> SandPodPalette
  }
