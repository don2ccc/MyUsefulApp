package com.example

import com.example.ai.MarmotAiToolRegistry
import com.example.ai.SecureAiKeyVault
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecureAiKeyVaultTest {

  @Test
  fun validateHttpsEndpoint_blocksInsecureAndLocalUrls() {
    assertTrue(SecureAiKeyVault.validateHttpsEndpoint("http://api.openai.com/v1").isFailure)
    assertTrue(SecureAiKeyVault.validateHttpsEndpoint("https://localhost/v1").isFailure)
    assertTrue(SecureAiKeyVault.validateHttpsEndpoint("https://127.0.0.1:8080/v1").isFailure)
    assertTrue(SecureAiKeyVault.validateHttpsEndpoint("https://169.254.169.254/latest").isFailure)
    assertTrue(SecureAiKeyVault.validateHttpsEndpoint("").isFailure)

    val valid = SecureAiKeyVault.validateHttpsEndpoint("https://api.openai.com/v1/")
    assertTrue(valid.isSuccess)
    assertEquals("https://api.openai.com/v1", valid.getOrThrow())
  }

  @Test
  fun maskAndRedactSecrets_hideSensitiveTokens() {
    assertEquals("AIza••••9F2A", SecureAiKeyVault.maskKeyForDisplay("AIzaSyDummyToken1234569F2A"))
    assertEquals("••••••••", SecureAiKeyVault.maskKeyForDisplay("short"))

    val raw = "sk-proj-supersecret9876"
    val redacted = SecureAiKeyVault.redactSecrets("Auth failed using $raw on endpoint", raw)
    assertFalse(redacted.contains(raw))
    assertTrue(redacted.contains("sk-p••••9876"))
  }

  @Test
  fun toolRegistry_buildsValidGeminiAndOpenAiSchemas() {
    val geminiTools = MarmotAiToolRegistry.buildGeminiToolDeclarations()
    val openAiTools = MarmotAiToolRegistry.buildOpenAiTools()
    assertEquals(geminiTools.length(), openAiTools.length())
    assertTrue(geminiTools.length() >= 8)

    for (i in 0 until openAiTools.length()) {
      val item = openAiTools.getJSONObject(i)
      assertEquals("function", item.getString("type"))
      val fn = item.getJSONObject("function")
      assertTrue(fn.getString("name").isNotBlank())
      assertEquals("object", fn.getJSONObject("parameters").getString("type"))
    }
  }
}
