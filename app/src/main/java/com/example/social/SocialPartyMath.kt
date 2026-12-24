package com.example.social

import java.security.SecureRandom
import java.util.Random

sealed class BombGuessOutcome {
  data class OutOfRange(val minBound: Int, val maxBound: Int) : BombGuessOutcome()
  data class SafeNarrowed(val nextMin: Int, val nextMax: Int, val attempts: Int) : BombGuessOutcome()
  data class HitBomb(val bombNumber: Int, val attempts: Int) : BombGuessOutcome()
}

object SocialPartyMath {
  private val secureRandom: SecureRandom by lazy { SecureRandom() }

  /**
   * Generates [count] (1 or 2) unbiased uniform die faces in 1..6 using SecureRandom.
   */
  fun rollDice(count: Int, random: Random = secureRandom): List<Int> {
    val safeCount = count.coerceIn(1, 2)
    return List(safeCount) { random.nextInt(6) + 1 }
  }

  /**
   * Generates a random secret bomb number strictly within [minBound..maxBound].
   */
  fun pickBombNumber(minBound: Int, maxBound: Int, random: Random = secureRandom): Int {
    val span = (maxBound - minBound + 1).coerceAtLeast(1)
    return minBound + random.nextInt(span)
  }

  /**
   * Generates a random spin delta in degrees (4 to 7 full rotations + random final angle).
   */
  fun randomSpinDeltaDegrees(random: Random = secureRandom): Float {
    val extraTurns = 4 + random.nextInt(4) // 4..7 full turns
    val angleOffset = random.nextFloat() * 360f
    return extraTurns * 360f + angleOffset
  }

  /**
   * Evaluates a Number Bomb guess against [secret] and current [minBound..maxBound].
   */
  fun evaluateNumberBombGuess(
    guess: Int,
    secret: Int,
    minBound: Int,
    maxBound: Int,
    currentAttempts: Int,
  ): BombGuessOutcome {
    if (guess < minBound || guess > maxBound) {
      return BombGuessOutcome.OutOfRange(minBound, maxBound)
    }
    val nextAttempts = currentAttempts + 1
    if (guess == secret) {
      return BombGuessOutcome.HitBomb(secret, nextAttempts)
    }
    val nextMin = if (guess < secret) maxOf(minBound, guess + 1) else minBound
    val nextMax = if (guess > secret) minOf(maxBound, guess - 1) else maxBound
    return BombGuessOutcome.SafeNarrowed(nextMin, nextMax, nextAttempts)
  }
}
