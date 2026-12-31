package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class ShellFinish(val label: String, val subtitle: String) {
  WHITE("极简纯白", "清爽留白 · 天空蓝点缀（默认）"),
  SILVER("暖纸米白", "柔和纸感 · 陶土暖棕"),
  SAND("薄雾鼠尾草", "低饱和自然 · 鼠尾草绿"),
  GRAPHITE("静谧暗夜", "深灰柔和 · 低眩光护眼"),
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
  // Refined modern sheet tokens
  val primaryContainer: Color,
  val primaryLip: Color,
  val secondaryContainer: Color,
  val secondaryLip: Color,
  val tertiaryContainer: Color,
  val tertiaryLip: Color,
  val limeAccent: Color,       // Repurposed to calm soft highlight tint (no neon lime)
  val limeLip: Color,
  val limeOnColor: Color,
  val surfaceRecessed: Color,
  val surfaceBright: Color,
  val outlineStrong: Color,
  val lipNeutral: Color,
  val inverseSurface: Color,
  val inverseLip: Color,
  val onInverseSurface: Color,
  // Legacy ClickWheel tokens
  val wheelOuter: Color,
  val wheelInnerRing: Color,
  val wheelCenter: Color,
  val wheelCenterPressed: Color,
  val wheelGlyph: Color,
  val wheelCenterGlyph: Color,
)

// 1. Minimalist White (Default): Pure Crisp White + Soft Neutral Pill Wells + Refined Sky Blue
val WhitePodPalette =
  PodPalette(
    isDarkLcd = false,
    shellTop = Color(0xFFFFFFFF),
    shellBottom = Color(0xFFFFFFFF),
    shellBorder = Color(0xFFECEEF2),
    shellHighlight = Color(0xFFFFFFFF),
    bezelOuter = Color(0xFFF7F9FC),
    bezelInner = Color(0xFFECEEF2),
    lcdBackground = Color(0xFFFFFFFF),
    lcdSurface = Color(0xFFFFFFFF),
    lcdSurfaceElevated = Color(0xFFF7F9FC),
    lcdTextPrimary = Color(0xFF14181F),
    lcdTextSecondary = Color(0xFF667085),
    lcdDivider = Color(0xFFECEEF2),
    accentPrimary = Color(0xFF0A72DE),       // Clean Sky Blue (matches home links)
    accentSecondary = Color(0xFF2E7D73),     // Muted Sage Teal
    accentPositive = Color(0xFF2A7B63),      // Calm Eucalyptus
    accentWarning = Color(0xFFBA7A2E),       // Soft Warm Ochre
    accentDanger = Color(0xFFC94A4A),        // Muted Terracotta Red
    primaryContainer = Color(0xFF1E7AE0),    // Crisp Sky Container (white icons readable)
    primaryLip = Color(0xFF0960BD),
    secondaryContainer = Color(0xFFEBF5F3),  // Whisper Sage Tint
    secondaryLip = Color(0xFFC5DFDA),
    tertiaryContainer = Color(0xFFFDF5E9),   // Whisper Warm Cream
    tertiaryLip = Color(0xFFEAD4B5),
    limeAccent = Color(0xFFEAF3FE),          // Calm Soft Sky Highlight (replaces neon lime)
    limeLip = Color(0xFFC2DCF9),
    limeOnColor = Color(0xFF0A5EC2),
    surfaceRecessed = Color(0xFFF2F4F7),     // Soft Search-Pill Gray
    surfaceBright = Color(0xFFFFFFFF),
    outlineStrong = Color(0xFFD0D5DD),
    lipNeutral = Color(0xFFE6E9EF),
    inverseSurface = Color(0xFF181E27),
    inverseLip = Color(0xFF10141B),
    onInverseSurface = Color(0xFFFFFFFF),
    wheelOuter = Color(0xFFF2F4F7),
    wheelInnerRing = Color(0xFFE2E6EC),
    wheelCenter = Color(0xFFFFFFFF),
    wheelCenterPressed = Color(0xFFF2F4F7),
    wheelGlyph = Color(0xFF475467),
    wheelCenterGlyph = Color(0xFF0A72DE),
  )

// 2. Warm Paper: Soft Linen Ivory + Muted Terracotta + Botanical Sage
val SilverPodPalette =
  PodPalette(
    isDarkLcd = false,
    shellTop = Color(0xFFFBF8F3),
    shellBottom = Color(0xFFFBF8F3),
    shellBorder = Color(0xFFECE5DA),
    shellHighlight = Color(0xFFFFFEFC),
    bezelOuter = Color(0xFFF4EFE7),
    bezelInner = Color(0xFFE5DCCE),
    lcdBackground = Color(0xFFFBF8F3),
    lcdSurface = Color(0xFFFFFFFF),
    lcdSurfaceElevated = Color(0xFFF6F2EB),
    lcdTextPrimary = Color(0xFF231D18),
    lcdTextSecondary = Color(0xFF7A6F63),
    lcdDivider = Color(0xFFEAE3D8),
    accentPrimary = Color(0xFFB35334),       // Muted Terracotta
    accentSecondary = Color(0xFF3E6F64),     // Soft Botanical Sage
    accentPositive = Color(0xFF3A725A),
    accentWarning = Color(0xFFB57C36),
    accentDanger = Color(0xFFB54944),
    primaryContainer = Color(0xFFB85C3E),
    primaryLip = Color(0xFF8C4128),
    secondaryContainer = Color(0xFFEDF4F1),
    secondaryLip = Color(0xFFC8DDD4),
    tertiaryContainer = Color(0xFFFBF2E4),
    tertiaryLip = Color(0xFFE8D3B5),
    limeAccent = Color(0xFFF9ECE6),          // Soft Blush Linen Highlight
    limeLip = Color(0xFFE7CABD),
    limeOnColor = Color(0xFF963F22),
    surfaceRecessed = Color(0xFFF2ECE2),
    surfaceBright = Color(0xFFFFFFFF),
    outlineStrong = Color(0xFFD2C7B7),
    lipNeutral = Color(0xFFE6DED1),
    inverseSurface = Color(0xFF28211B),
    inverseLip = Color(0xFF1A1511),
    onInverseSurface = Color(0xFFFFFCF7),
    wheelOuter = Color(0xFFF2ECE2),
    wheelInnerRing = Color(0xFFE0D7C9),
    wheelCenter = Color(0xFFFFFFFF),
    wheelCenterPressed = Color(0xFFF2ECE2),
    wheelGlyph = Color(0xFF5C5044),
    wheelCenterGlyph = Color(0xFFB35334),
  )

// 3. Sage Mist: Airy Mist-White + Calm Sage Pine + Warm Sand
val SandPodPalette =
  PodPalette(
    isDarkLcd = false,
    shellTop = Color(0xFFF6F9F6),
    shellBottom = Color(0xFFF6F9F6),
    shellBorder = Color(0xFFE2EAE3),
    shellHighlight = Color(0xFFFFFFFF),
    bezelOuter = Color(0xFFEDF3EE),
    bezelInner = Color(0xFFD7E2D8),
    lcdBackground = Color(0xFFF6F9F6),
    lcdSurface = Color(0xFFFFFFFF),
    lcdSurfaceElevated = Color(0xFFF0F5F1),
    lcdTextPrimary = Color(0xFF18241C),
    lcdTextSecondary = Color(0xFF607065),
    lcdDivider = Color(0xFFE3ECE4),
    accentPrimary = Color(0xFF2F7255),       // Serene Pine Sage
    accentSecondary = Color(0xFF2C6E72),     // Calm Stream Teal
    accentPositive = Color(0xFF2F7A52),
    accentWarning = Color(0xFFB67536),
    accentDanger = Color(0xFFB84C48),
    primaryContainer = Color(0xFF397E60),
    primaryLip = Color(0xFF255942),
    secondaryContainer = Color(0xFFE8F3F1),
    secondaryLip = Color(0xFFC2DDD7),
    tertiaryContainer = Color(0xFFFDF3E6),
    tertiaryLip = Color(0xFFEAD1B3),
    limeAccent = Color(0xFFE6F4EC),          // Soft Mint Mist Highlight
    limeLip = Color(0xFFBCDACA),
    limeOnColor = Color(0xFF215D42),
    surfaceRecessed = Color(0xFFECF2ED),
    surfaceBright = Color(0xFFFFFFFF),
    outlineStrong = Color(0xFFC4D1C6),
    lipNeutral = Color(0xFFDFE8E0),
    inverseSurface = Color(0xFF1B271F),
    inverseLip = Color(0xFF121A15),
    onInverseSurface = Color(0xFFF6FBF7),
    wheelOuter = Color(0xFFECF2ED),
    wheelInnerRing = Color(0xFFD3DFD5),
    wheelCenter = Color(0xFFFFFFFF),
    wheelCenterPressed = Color(0xFFECF2ED),
    wheelGlyph = Color(0xFF425247),
    wheelCenterGlyph = Color(0xFF2F7255),
  )

// 4. Quiet Night: Soft Charcoal Slate + Serene Sky Blue + Low-Glare Dividers
val GraphitePodPalette =
  PodPalette(
    isDarkLcd = true,
    shellTop = Color(0xFF0F131A),
    shellBottom = Color(0xFF0F131A),
    shellBorder = Color(0xFF212836),
    shellHighlight = Color(0xFF2F384A),
    bezelOuter = Color(0xFF0C1016),
    bezelInner = Color(0xFF1B222E),
    lcdBackground = Color(0xFF0F131A),
    lcdSurface = Color(0xFF171C26),
    lcdSurfaceElevated = Color(0xFF1E2532),
    lcdTextPrimary = Color(0xFFF0F3F8),
    lcdTextSecondary = Color(0xFF939FB5),
    lcdDivider = Color(0xFF232B3A),
    accentPrimary = Color(0xFF66A6FF),       // Calm Sky Blue
    accentSecondary = Color(0xFF6EC4B8),     // Soft Sage Mint
    accentPositive = Color(0xFF63C49E),
    accentWarning = Color(0xFFE5B567),
    accentDanger = Color(0xFFE87C78),
    primaryContainer = Color(0xFF2D6CC4),
    primaryLip = Color(0xFF1E4F94),
    secondaryContainer = Color(0xFF1A3533),
    secondaryLip = Color(0xFF234744),
    tertiaryContainer = Color(0xFF33281A),
    tertiaryLip = Color(0xFF453622),
    limeAccent = Color(0xFF1B2B40),          // Calm Deep Sky Highlight (replaces neon lime)
    limeLip = Color(0xFF2A415E),
    limeOnColor = Color(0xFF88BEFF),
    surfaceRecessed = Color(0xFF1D2430),
    surfaceBright = Color(0xFF222A38),
    outlineStrong = Color(0xFF364154),
    lipNeutral = Color(0xFF202836),
    inverseSurface = Color(0xFFF0F3F8),
    inverseLip = Color(0xFFC5CEDE),
    onInverseSurface = Color(0xFF12161E),
    wheelOuter = Color(0xFF1C222E),
    wheelInnerRing = Color(0xFF262F3F),
    wheelCenter = Color(0xFF171C26),
    wheelCenterPressed = Color(0xFF10141C),
    wheelGlyph = Color(0xFFAAB5C8),
    wheelCenterGlyph = Color(0xFF66A6FF),
  )

fun paletteForFinish(finish: ShellFinish): PodPalette =
  when (finish) {
    ShellFinish.WHITE -> WhitePodPalette
    ShellFinish.GRAPHITE -> GraphitePodPalette
    ShellFinish.SILVER -> SilverPodPalette
    ShellFinish.SAND -> SandPodPalette
  }
