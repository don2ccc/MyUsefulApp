package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class ShellFinish(val label: String, val subtitle: String) {
  WHITE("Metallic", "冷调金属灰（默认）"),
  SILVER("Silver", "阳极银雾面"),
  SAND("Titanium", "冷钛灰"),
  GRAPHITE("Graphite", "深空石墨夜色"),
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

// Default Stitch Theme: Cool Metallic Gray + Electric Cobalt / Acid Mint / Lime / Signal Amber
val WhitePodPalette =
  PodPalette(
    isDarkLcd = false,
    shellTop = Color(0xFFF4F6F9),
    shellBottom = Color(0xFFEBEFF5),
    shellBorder = Color(0xFFD5DCE6),
    shellHighlight = Color(0xFFFFFFFF),
    bezelOuter = Color(0xFFDCE2EC),
    bezelInner = Color(0xFFC8D1DE),
    lcdBackground = Color(0xFFF4F6F9),
    lcdSurface = Color(0xFFFFFFFF),
    lcdSurfaceElevated = Color(0xFFF7F9FC),
    lcdTextPrimary = Color(0xFF141923),
    lcdTextSecondary = Color(0xFF6B7285),
    lcdDivider = Color(0xFFE0E5EE),
    accentPrimary = Color(0xFF0037B0),       // Electric Cobalt
    accentSecondary = Color(0xFF006A63),     // Deep Teal
    accentPositive = Color(0xFF006A63),      // Deep Teal (paired w/ Acid Mint)
    accentWarning = Color(0xFFB45309),       // Signal Amber
    accentDanger = Color(0xFFBA1A1A),        // Crisp Signal Error
    primaryContainer = Color(0xFF1D4ED8),
    primaryLip = Color(0xFF002170),          // Cobalt Lip
    secondaryContainer = Color(0xFF99EFE5),  // Acid Mint
    secondaryLip = Color(0xFF004C47),
    tertiaryContainer = Color(0xFFFEF3C7),   // Soft Amber Container
    tertiaryLip = Color(0xFF833B06),
    limeAccent = Color(0xFFC4F135),          // Fluorescent Lime
    limeLip = Color(0xFF8DB814),
    limeOnColor = Color(0xFF182402),
    surfaceRecessed = Color(0xFFE4E8EF),     // Recessed Instrument Well
    surfaceBright = Color(0xFFFFFFFF),
    outlineStrong = Color(0xFF6B7285),
    lipNeutral = Color(0xFFCBD4E1),
    inverseSurface = Color(0xFF141923),
    inverseLip = Color(0xFF06080C),
    onInverseSurface = Color(0xFFF7F9FC),
    wheelOuter = Color(0xFFE4E8EF),
    wheelInnerRing = Color(0xFFCBD4E1),
    wheelCenter = Color(0xFFFFFFFF),
    wheelCenterPressed = Color(0xFFE4E8EF),
    wheelGlyph = Color(0xFF475061),
    wheelCenterGlyph = Color(0xFF0037B0),
  )

val SilverPodPalette =
  WhitePodPalette.copy(
    shellTop = Color(0xFFECEFF4),
    shellBottom = Color(0xFFE0E5EE),
    lcdBackground = Color(0xFFECEFF4),
    lcdSurface = Color(0xFFF7F9FC),
    surfaceRecessed = Color(0xFFDCE2EB),
    lipNeutral = Color(0xFFC0C9D8),
  )

// Cool Titanium Gray (no warm terracotta!)
val SandPodPalette =
  WhitePodPalette.copy(
    shellTop = Color(0xFFE8ECF2),
    shellBottom = Color(0xFFD8DEE8),
    lcdBackground = Color(0xFFECEFF4),
    lcdSurface = Color(0xFFF8FAFC),
    surfaceRecessed = Color(0xFFD9E0EA),
    accentPrimary = Color(0xFF1D4ED8),
    primaryLip = Color(0xFF0F2D8A),
    lipNeutral = Color(0xFFBDC6D4),
  )

// Dark Graphite Mode harmonized with Cobalt / Lime / Acid Mint / Amber
val GraphitePodPalette =
  PodPalette(
    isDarkLcd = true,
    shellTop = Color(0xFF141923),
    shellBottom = Color(0xFF0B0E14),
    shellBorder = Color(0xFF283040),
    shellHighlight = Color(0xFF394356),
    bezelOuter = Color(0xFF090C11),
    bezelInner = Color(0xFF12161F),
    lcdBackground = Color(0xFF0E1219),
    lcdSurface = Color(0xFF161C27),
    lcdSurfaceElevated = Color(0xFF1E2635),
    lcdTextPrimary = Color(0xFFF4F6F9),
    lcdTextSecondary = Color(0xFF8E98AB),
    lcdDivider = Color(0xFF262F40),
    accentPrimary = Color(0xFF3B6EF5),       // Bright Cobalt for Dark Surface
    accentSecondary = Color(0xFF5EEAD4),     // Luminous Acid Mint
    accentPositive = Color(0xFF5EEAD4),
    accentWarning = Color(0xFFF59E0B),       // Luminous Signal Amber
    accentDanger = Color(0xFFF87171),
    primaryContainer = Color(0xFF1D4ED8),
    primaryLip = Color(0xFF1E3A8A),
    secondaryContainer = Color(0xFF113B38),
    secondaryLip = Color(0xFF0A2422),
    tertiaryContainer = Color(0xFF3F2808),
    tertiaryLip = Color(0xFF261804),
    limeAccent = Color(0xFFC4F135),
    limeLip = Color(0xFF8DB814),
    limeOnColor = Color(0xFF182402),
    surfaceRecessed = Color(0xFF0A0D13),
    surfaceBright = Color(0xFF20293A),
    outlineStrong = Color(0xFF475569),
    lipNeutral = Color(0xFF070A0F),
    inverseSurface = Color(0xFFF4F6F9),
    inverseLip = Color(0xFFCBD4E1),
    onInverseSurface = Color(0xFF141923),
    wheelOuter = Color(0xFF1E2635),
    wheelInnerRing = Color(0xFF12161F),
    wheelCenter = Color(0xFF161C27),
    wheelCenterPressed = Color(0xFF0E1219),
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
