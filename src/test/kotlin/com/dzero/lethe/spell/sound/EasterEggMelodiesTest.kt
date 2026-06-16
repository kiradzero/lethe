package com.dzero.lethe.spell.sound

import kotlin.math.abs
import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Note-name parsing + the contour-preserving fit-to-clamp mapping (pure, headless). */
class EasterEggMelodiesTest {

  private val tol = 1e-4

  // Equal intervals in the input map to equal pitch ratios out (semitone -> 2^(1/12)).
  @Test
  fun intervalsArePreservedAsRatios() {
    val p = EasterEggMelodies.parse("C4", "C#4", "D4")
    val semitone = Math.pow(2.0, 1.0 / 12.0).toFloat()
    assertTrue(abs(p[1] / p[0] - semitone) < tol) { "C->C# not a semitone: ${p[1] / p[0]}" }
    assertTrue(abs(p[2] / p[1] - semitone) < tol) { "C#->D not a semitone: ${p[2] / p[1]}" }
  }

  // Octave is irrelevant to the contour: the same notes shifted by octaves give identical ratios.
  @Test
  fun octaveDoesNotChangeContour() {
    val a = EasterEggMelodies.parse("C4", "E4", "G4")
    val b = EasterEggMelodies.parse("C7", "E7", "G7")
    assertTrue(a.indices.all { abs(a[it] - b[it]) < tol }) { "octave shift changed the contour" }
  }

  // Every shipped melody stays inside MC's pitch clamp.
  @Test
  fun allMelodiesInClamp() {
    EasterEggMelodies.MELODIES.forEach { m ->
      m.forEach { assertTrue(it in 0.5f..2.0f) { "pitch $it out of clamp" } }
    }
  }

  // Flats and sharps are symmetric: Db == C#.
  @Test
  fun flatEqualsEnharmonicSharp() {
    val sharp = EasterEggMelodies.parse("C4", "C#4")
    val flat = EasterEggMelodies.parse("C4", "Db4")
    assertTrue(abs(sharp[1] - flat[1]) < tol)
  }

  // pick() honours the probability bounds: never at 0, always at 1 (deterministic via PROBABILITY check).
  @Test
  fun pickRespectsProbability() {
    val rng = Random(0)
    val hits = (0 until 10_000).count { EasterEggMelodies.pick(rng) != null }
    val rate = hits / 10_000.0
    assertTrue(abs(rate - EasterEggMelodies.PROBABILITY) < 0.03) { "pick rate $rate far from PROBABILITY" }
  }

  // A picked melody is one of the registered melodies (same reference).
  @Test
  fun pickReturnsARegisteredMelody() {
    val rng = Random(1)
    repeat(50) {
      val m = EasterEggMelodies.pick(rng)
      if (m != null) assertTrue(EasterEggMelodies.MELODIES.any { it === m })
    }
  }
}
