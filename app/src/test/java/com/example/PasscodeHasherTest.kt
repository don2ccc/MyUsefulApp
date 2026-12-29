package com.example

import com.example.security.PasscodeHasher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PasscodeHasherTest {
  @Test
  fun hashAndVerifyMatchesCorrectPin() {
    val token = PasscodeHasher.hashPin("2580")
    assertTrue(PasscodeHasher.verifyPin("2580", token))
    assertFalse(PasscodeHasher.verifyPin("2581", token))
    assertFalse(PasscodeHasher.verifyPin("02580", token))
  }

  @Test
  fun hashUsesRandomSaltPerInvocation() {
    val t1 = PasscodeHasher.hashPin("123456")
    val t2 = PasscodeHasher.hashPin("123456")
    assertNotEquals(t1, t2)
    assertTrue(PasscodeHasher.verifyPin("123456", t1))
    assertTrue(PasscodeHasher.verifyPin("123456", t2))
  }

  @Test
  fun rejectsInvalidFormatAndTamperedToken() {
    assertFalse(PasscodeHasher.isValidPinFormat("123"))
    assertFalse(PasscodeHasher.isValidPinFormat("1234567"))
    assertFalse(PasscodeHasher.isValidPinFormat("12a4"))
    assertTrue(PasscodeHasher.isValidPinFormat("0000"))

    val token = PasscodeHasher.hashPin("9876")
    assertFalse(PasscodeHasher.verifyPin("9876", null))
    assertFalse(PasscodeHasher.verifyPin("9876", "invalid"))
    assertFalse(PasscodeHasher.verifyPin("9876", token.dropLast(2) + "AA"))
  }
}
