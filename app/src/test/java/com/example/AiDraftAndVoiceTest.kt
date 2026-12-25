package com.example

import com.example.ai.AiDraftFormatters
import com.example.ai.MarmotAiToolRegistry
import com.example.ui.components.mergeSpeechDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiDraftAndVoiceTest {

  @Test
  fun parseDateOrDefault_acceptsValidIsoDateAndRejectsInvalid() {
    val fallbackMillis = 1_735_000_000_000L
    val (_, validText) = AiDraftFormatters.parseDateOrDefault("2026-12-24", fallbackMillis)
    assertEquals("2026-12-24", validText)

    val (invalidMillis, invalidText) = AiDraftFormatters.parseDateOrDefault("2026-13-40", fallbackMillis)
    assertEquals(fallbackMillis, invalidMillis)
    assertEquals(AiDraftFormatters.formatDate(fallbackMillis), invalidText)
  }

  @Test
  fun formatYuan_stripsTrailingZeroes() {
    assertEquals("¥700", AiDraftFormatters.formatYuan(700.0))
    assertEquals("¥700.50", AiDraftFormatters.formatYuan(700.5))
    assertEquals("¥0", AiDraftFormatters.formatYuan(-10.0))
  }

  @Test
  fun mergeSpeechDraft_handlesChineseAndAsciiSpacing() {
    assertEquals("今天保养汽车", mergeSpeechDraft("", "今天保养汽车"))
    assertEquals("今天保养汽车，花了700元", mergeSpeechDraft("今天保养汽车，", "花了700元"))
    assertEquals("hello world", mergeSpeechDraft("hello", "world"))
    assertEquals("123 4", mergeSpeechDraft("123", "4567", maxLength = 5))
    assertEquals("今天保养", mergeSpeechDraft("今天", "保养汽车", maxLength = 4))
  }

  @Test
  fun toolRegistry_includesAllWritableDraftToolsForGeminiAndOpenAi() {
    val geminiDecls = MarmotAiToolRegistry.buildGeminiToolDeclarations()
    val geminiNames = (0 until geminiDecls.length()).map { geminiDecls.getJSONObject(it).getString("name") }.toSet()
    val expectedDraftTools =
      listOf(
        "draft_car_maintenance_log",
        "draft_car_odometer_update",
        "draft_car_vehicle",
        "draft_location_waypoint",
        "draft_workout_plan",
        "draft_life_progress_config",
        "draft_home_motto",
      )
    expectedDraftTools.forEach { name ->
      assertTrue("Missing Gemini tool $name", geminiNames.contains(name))
    }

    val openAiTools = MarmotAiToolRegistry.buildOpenAiTools()
    assertEquals(geminiDecls.length(), openAiTools.length())
  }
}
