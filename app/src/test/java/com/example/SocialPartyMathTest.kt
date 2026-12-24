package com.example

import com.example.social.BombGuessOutcome
import com.example.social.SocialPartyMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class SocialPartyMathTest {

  @Test
  fun rollDice_respectsCountAndRange() {
    val rng = Random(42L)
    repeat(30) {
      val one = SocialPartyMath.rollDice(1, rng)
      assertEquals(1, one.size)
      assertTrue(one[0] in 1..6)

      val two = SocialPartyMath.rollDice(2, rng)
      assertEquals(2, two.size)
      assertTrue(two.all { it in 1..6 })
    }
    // Clamps invalid counts to 1..2
    assertEquals(1, SocialPartyMath.rollDice(0, rng).size)
    assertEquals(2, SocialPartyMath.rollDice(5, rng).size)
  }

  @Test
  fun numberBomb_narrowsBoundsAndDetectsHit() {
    val out = SocialPartyMath.evaluateNumberBombGuess(guess = 0, secret = 50, minBound = 1, maxBound = 100, currentAttempts = 0)
    assertTrue(out is BombGuessOutcome.OutOfRange)

    val low = SocialPartyMath.evaluateNumberBombGuess(guess = 30, secret = 50, minBound = 1, maxBound = 100, currentAttempts = 0)
    assertEquals(BombGuessOutcome.SafeNarrowed(nextMin = 31, nextMax = 100, attempts = 1), low)

    val high = SocialPartyMath.evaluateNumberBombGuess(guess = 70, secret = 50, minBound = 31, maxBound = 100, currentAttempts = 1)
    assertEquals(BombGuessOutcome.SafeNarrowed(nextMin = 31, nextMax = 69, attempts = 2), high)

    val hit = SocialPartyMath.evaluateNumberBombGuess(guess = 50, secret = 50, minBound = 31, maxBound = 69, currentAttempts = 2)
    assertEquals(BombGuessOutcome.HitBomb(bombNumber = 50, attempts = 3), hit)
  }

  @Test
  fun randomSpinDelta_alwaysMultiRotation() {
    val delta = SocialPartyMath.randomSpinDeltaDegrees(Random(7L))
    assertTrue(delta >= 4f * 360f)
    assertTrue(delta < 8f * 360f)
  }
}
