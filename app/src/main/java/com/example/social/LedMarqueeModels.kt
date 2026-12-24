package com.example.social

enum class LedMarqueeColorPreset(val label: String, val colorArgb: Long) {
  WHITE("纯白", 0xFFFFFFFF),
  AMBER("琥珀", 0xFFFFB300),
  NEON_GREEN("莹绿", 0xFF4ADE80),
  ICE_CYAN("冰蓝", 0xFF38BDF8),
  CORAL_RED("炽红", 0xFFFB7185),
}

enum class LedDisplayStyle(val label: String) {
  DOT_MATRIX("LED 点阵"),
  CRISP_TEXT("高清大字"),
}

enum class LedSpeedTier(val label: String, val dpPerSecond: Float) {
  STATIC("静止", 0f),
  SLOW("慢速", 75f),
  NORMAL("适中", 145f),
  FAST("快速", 235f),
  TURBO("极速", 350f),
}

enum class LedSizeTier(val label: String, val heightFraction: Float) {
  COMPACT("常规", 0.52f),
  LARGE("大字", 0.70f),
  MAX("巨幕", 0.86f),
}

data class LedMarqueeConfig(
  val text: String = DEFAULT_TEXT,
  val colorPreset: LedMarqueeColorPreset = LedMarqueeColorPreset.WHITE,
  val style: LedDisplayStyle = LedDisplayStyle.DOT_MATRIX,
  val speed: LedSpeedTier = LedSpeedTier.NORMAL,
  val size: LedSizeTier = LedSizeTier.LARGE,
  val isLandscapeHold: Boolean = true,
  val isBlinkEnabled: Boolean = false,
) {
  companion object {
    const val DEFAULT_TEXT = "接机 · 在这里等你"
    val PRESET_PHRASES =
      listOf(
        "接机 · 在这里等你",
        "麻烦让一下 谢谢",
        "现场太吵 手机打字聊",
        "请保持安全车距",
        "后车请勿开远光灯",
        "干杯 CHEERS!",
      )
  }
}
