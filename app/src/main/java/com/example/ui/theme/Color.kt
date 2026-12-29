package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class ShellFinish(val label: String, val subtitle: String) {
  WHITE("Metallic", "冷调精密实验室（默认）"),
  SILVER("Warm Paper", "温暖手账食谱纸感"),
  SAND("Field Olive", "户外工装军绿"),
  GRAPHITE("Graphite", "深空石墨暗夜实验室"),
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
  // Stitch Tactile Hardware Tokens
  val primaryContainer: Color,
  val primaryLip: Color,
  val secondaryContainer: Color,
  val secondaryLip: Color,
  val tertiaryContainer: Color,
  val tertiaryLip: Color,
  val limeAccent: Color,
  val limeLip: Color,
  val limeOnColor: Color,
  val surfaceRecessed: Color,
  val surfaceBright: Color,
  val outlineStrong: Color,
  val lipNeutral: Color,
  val inverseSurface: Color,
  val inverseLip: Color,
  val onInverseSurface: Color,
  // Legacy ClickWheel tokens (kept for Settings/Wheel compatibility)
  val wheelOuter: Color,
  val wheelInnerRing: Color,
  val wheelCenter: Color,
  val wheelCenterPressed: Color,
  val wheelGlyph: Color,
  val wheelCenterGlyph: Color,
)

// 1. Metallic Lab (Default): Cool Anodized Aluminum + Electric Cobalt + Acid Mint + Reserved Lime
val WhitePodPalette =
  PodPalette(
    isDarkLcd = false,
    shellTop = Color(0xFFF3F5F9),
    shellBottom = Color(0xFFE7ECF4),
    shellBorder = Color(0xFFD2DAE6),
    shellHighlight = Color(0xFFFFFFFF),
    bezelOuter = Color(0xFFDCE2EC),
    bezelInner = Color(0xFFC8D1DE),
    lcdBackground = Color(0xFFF1F4F8),
    lcdSurface = Color(0xFFFFFFFF),
    lcdSurfaceElevated = Color(0xFFF8FAFD),
    lcdTextPrimary = Color(0xFF111622),
    lcdTextSecondary = Color(0xFF646D82),
    lcdDivider = Color(0xFFDDE3EE),
    accentPrimary = Color(0xFF0037B0),       // Electric Cobalt
    accentSecondary = Color(0xFF006A63),     // Deep Teal
    accentPositive = Color(0xFF0D7A6E),      // Refined Teal-Green
    accentWarning = Color(0xFFB45309),       // Signal Amber
    accentDanger = Color(0xFFB82121),        // Disciplined Signal Red
    primaryContainer = Color(0xFF1D4ED8),
    primaryLip = Color(0xFF002170),
    secondaryContainer = Color(0xFFAEF3E9),  // Soft Acid Mint
    secondaryLip = Color(0xFF0F5E57),
    tertiaryContainer = Color(0xFFFEF0C7),   // Soft Amber Paper
    tertiaryLip = Color(0xFF833B06),
    limeAccent = Color(0xFFC4F135),          // Strictly reserved for AI / Live / Action
    limeLip = Color(0xFF8BB512),
    limeOnColor = Color(0xFF162102),
    surfaceRecessed = Color(0xFFE5EAF2),
    surfaceBright = Color(0xFFFFFFFF),
    outlineStrong = Color(0xFF646D82),
    lipNeutral = Color(0xFFC8D1DF),
    inverseSurface = Color(0xFF111622),
    inverseLip = Color(0xFF04060A),
    onInverseSurface = Color(0xFFF7F9FC),
    wheelOuter = Color(0xFFE4E8EF),
    wheelInnerRing = Color(0xFFCBD4E1),
    wheelCenter = Color(0xFFFFFFFF),
    wheelCenterPressed = Color(0xFFE4E8EF),
    wheelGlyph = Color(0xFF475061),
    wheelCenterGlyph = Color(0xFF0037B0),
  )

// 2. Warm Paper (Editorial Cookbook & Desk Journal): Linen Cream + Espresso Ink + Roasted Amber + Sage
val SilverPodPalette =
  PodPalette(
    isDarkLcd = false,
    shellTop = Color(0xFFF5EFE6),
    shellBottom = Color(0xFFEAE1D3),
    shellBorder = Color(0xFFD5C8B5),
    shellHighlight = Color(0xFFFFFCF7),
    bezelOuter = Color(0xFFDED3C1),
    bezelInner = Color(0xFFC8BA9F),
    lcdBackground = Color(0xFFF3ECE1),
    lcdSurface = Color(0xFFFFFCF7),
    lcdSurfaceElevated = Color(0xFFFBF6EE),
    lcdTextPrimary = Color(0xFF231C16),
    lcdTextSecondary = Color(0xFF75685A),
    lcdDivider = Color(0xFFE2D8C8),
    accentPrimary = Color(0xFF9F3E19),       // Roasted Terracotta Espresso
    accentSecondary = Color(0xFF2B675B),     // Botanical Sage Teal
    accentPositive = Color(0xFF2E6F56),      // Forest Sage
    accentWarning = Color(0xFFB45309),       // Warm Honey Amber
    accentDanger = Color(0xFFA62626),
    primaryContainer = Color(0xFFB84D24),
    primaryLip = Color(0xFF6E270C),
    secondaryContainer = Color(0xFFC7E7DD),
    secondaryLip = Color(0xFF1D4B42),
    tertiaryContainer = Color(0xFFFBE9BE),
    tertiaryLip = Color(0xFF7A440B),
    limeAccent = Color(0xFFD6EE56),          // Warm Chartreuse Action Accent
    limeLip = Color(0xFF92AA1D),
    limeOnColor = Color(0xFF232904),
    surfaceRecessed = Color(0xFFE6DDD0),
    surfaceBright = Color(0xFFFFFDF9),
    outlineStrong = Color(0xFF837465),
    lipNeutral = Color(0xFFCEC2B0),
    inverseSurface = Color(0xFF231C16),
    inverseLip = Color(0xFF0E0B08),
    onInverseSurface = Color(0xFFFFFCF7),
    wheelOuter = Color(0xFFE6DDD0),
    wheelInnerRing = Color(0xFFCEC2B0),
    wheelCenter = Color(0xFFFFFCF7),
    wheelCenterPressed = Color(0xFFE6DDD0),
    wheelGlyph = Color(0xFF5A4E42),
    wheelCenterGlyph = Color(0xFF9F3E19),
  )

// 3. Field Olive (Tactical Outdoor Instrument): Matte Mist Green + Deep Olive + Signal Orange
val SandPodPalette =
  PodPalette(
    isDarkLcd = false,
    shellTop = Color(0xFFEAEEE7),
    shellBottom = Color(0xFFDCE2D6),
    shellBorder = Color(0xFFC3CCB9),
    shellHighlight = Color(0xFFF7F9F4),
    bezelOuter = Color(0xFFCFD7C7),
    bezelInner = Color(0xFFB9C3AF),
    lcdBackground = Color(0xFFE9EDE5),
    lcdSurface = Color(0xFFF8FAF6),
    lcdSurfaceElevated = Color(0xFFF1F5ED),
    lcdTextPrimary = Color(0xFF18221A),
    lcdTextSecondary = Color(0xFF5D6B5F),
    lcdDivider = Color(0xFFD4DDD0),
    accentPrimary = Color(0xFF2F5233),       // Tactical Field Olive
    accentSecondary = Color(0xFF1F635B),     // Deep Pine Teal
    accentPositive = Color(0xFF2B6B41),      // Moss Green
    accentWarning = Color(0xFFC94F18),       // High-Vis Signal Orange
    accentDanger = Color(0xFFAA241F),
    primaryContainer = Color(0xFF3E6A43),
    primaryLip = Color(0xFF1B331E),
    secondaryContainer = Color(0xFFC4E5D5),
    secondaryLip = Color(0xFF164741),
    tertiaryContainer = Color(0xFFFCE2D2),
    tertiaryLip = Color(0xFF83300A),
    limeAccent = Color(0xFFD4F248),          // Field Beacon Lime
    limeLip = Color(0xFF93AD1A),
    limeOnColor = Color(0xFF1B2403),
    surfaceRecessed = Color(0xFFDCE2D7),
    surfaceBright = Color(0xFFFCFDFA),
    outlineStrong = Color(0xFF667568),
    lipNeutral = Color(0xFFBEC8B6),
    inverseSurface = Color(0xFF18221A),
    inverseLip = Color(0xFF0A0F0B),
    onInverseSurface = Color(0xFFF4F7F2),
    wheelOuter = Color(0xFFDCE2D7),
    wheelInnerRing = Color(0xFFBEC8B6),
    wheelCenter = Color(0xFFF8FAF6),
    wheelCenterPressed = Color(0xFFDCE2D7),
    wheelGlyph = Color(0xFF3D4B3F),
    wheelCenterGlyph = Color(0xFFC94F18),
  )

// 4. Graphite OLED (Dark Instrument Lab): Obsidian Base + Luminous Cobalt + Mint + Lime Pulse
val GraphitePodPalette =
  PodPalette(
    isDarkLcd = true,
    shellTop = Color(0xFF111620),
    shellBottom = Color(0xFF080B10),
    shellBorder = Color(0xFF242D3E),
    shellHighlight = Color(0xFF3E4B63),
    bezelOuter = Color(0xFF07090D),
    bezelInner = Color(0xFF10151E),
    lcdBackground = Color(0xFF0A0E14),
    lcdSurface = Color(0xFF131924),
    lcdSurfaceElevated = Color(0xFF1B2433),
    lcdTextPrimary = Color(0xFFF2F5FA),
    lcdTextSecondary = Color(0xFF8B96AA),
    lcdDivider = Color(0xFF232C3D),
    accentPrimary = Color(0xFF4C7EFF),       // Luminous Electric Cobalt
    accentSecondary = Color(0xFF5EEAD4),     // Luminous Acid Mint
    accentPositive = Color(0xFF4CE0C6),
    accentWarning = Color(0xFFF59E0B),       // Luminous Signal Amber
    accentDanger = Color(0xFFF87171),
    primaryContainer = Color(0xFF2563EB),
    primaryLip = Color(0xFF152C6B),
    secondaryContainer = Color(0xFF103735),
    secondaryLip = Color(0xFF081E1D),
    tertiaryContainer = Color(0xFF3A2407),
    tertiaryLip = Color(0xFF211403),
    limeAccent = Color(0xFFC4F135),
    limeLip = Color(0xFF84AB10),
    limeOnColor = Color(0xFF141F02),
    surfaceRecessed = Color(0xFF070A0F),
    surfaceBright = Color(0xFF212C3E),
    outlineStrong = Color(0xFF4A5870),
    lipNeutral = Color(0xFF04060A),
    inverseSurface = Color(0xFFF2F5FA),
    inverseLip = Color(0xFFB8C4D8),
    onInverseSurface = Color(0xFF0E131D),
    wheelOuter = Color(0xFF1B2433),
    wheelInnerRing = Color(0xFF0F141D),
    wheelCenter = Color(0xFF131924),
    wheelCenterPressed = Color(0xFF0A0E14),
    wheelGlyph = Color(0xFFB5BFC9),
    wheelCenterGlyph = Color(0xFFC4F135),
  )

fun paletteForFinish(finish: ShellFinish): PodPalette =
  when (finish) {
    ShellFinish.WHITE -> WhitePodPalette
    ShellFinish.GRAPHITE -> GraphitePodPalette
    ShellFinish.SILVER -> SilverPodPalette
    ShellFinish.SAND -> SandPodPalette
  }
