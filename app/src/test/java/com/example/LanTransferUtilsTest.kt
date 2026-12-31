package com.example

import com.example.transfer.LanTransferUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LanTransferUtilsTest {
  @Test
  fun sanitizeFileNameBlocksTraversalAndControlChars() {
    assertEquals("secret.txt", LanTransferUtils.sanitizeFileName("../../etc/secret.txt"))
    assertEquals("photo_1.jpg", LanTransferUtils.sanitizeFileName("C:\\temp\\photo:1.jpg"))
    assertEquals("hidden.png", LanTransferUtils.sanitizeFileName("...hidden.png"))
    assertTrue(LanTransferUtils.sanitizeFileName("   ").startsWith("marmot_file_"))
  }

  @Test
  fun escapeHtmlPreventsScriptInjection() {
    assertEquals(
      "&lt;script&gt;alert(&quot;x&quot;)&lt;/script&gt;",
      LanTransferUtils.escapeHtml("<script>alert(\"x\")</script>"),
    )
  }

  @Test
  fun isPrivateLanIpv4RestrictsToRfc1918() {
    assertTrue(LanTransferUtils.isPrivateLanIpv4("192.168.1.42"))
    assertTrue(LanTransferUtils.isPrivateLanIpv4("10.0.0.8"))
    assertTrue(LanTransferUtils.isPrivateLanIpv4("172.16.5.2"))
    assertTrue(LanTransferUtils.isPrivateLanIpv4("172.31.255.1"))

    assertFalse(LanTransferUtils.isPrivateLanIpv4("8.8.8.8"))
    assertFalse(LanTransferUtils.isPrivateLanIpv4("127.0.0.1"))
    assertFalse(LanTransferUtils.isPrivateLanIpv4("169.254.169.254"))
    assertFalse(LanTransferUtils.isPrivateLanIpv4("172.32.0.1"))
    assertFalse(LanTransferUtils.isPrivateLanIpv4("not.an.ip"))
  }

  @Test
  fun constantTimeEqualsAndQrGenerationWork() {
    val token = LanTransferUtils.generateSessionToken()
    assertTrue(LanTransferUtils.constantTimeEquals(token, token))
    val mutatedChar = if (token.last() == '0') '1' else '0'
    assertFalse(LanTransferUtils.constantTimeEquals(token, token.dropLast(1) + mutatedChar))

    val qr = LanTransferUtils.generateQrBitmap("http://192.168.1.10:40000/?t=$token", 256)
    assertNotNull(qr)
    assertEquals(256, qr!!.width)
    assertEquals(256, qr.height)
  }
}
