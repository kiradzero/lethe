package com.dzero.lethe.spell.sound

import kotlin.math.abs
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Ported from DevCommands.soundTest — GlyphTone is a pure (dir, radius, key) -> Note mapping. */
class GlyphToneTest {

  private val tol = 1e-4
  private val radii = listOf(0.0, 1.0, 3.0, 4.0, 7.0, 12.0, 40.0)

  // Allowed pitches: each register (a fifth apart, capped) over the pentatonic scale.
  private val grid =
      (0 until GlyphTone.REGISTERS).flatMap { reg ->
        GlyphTone.PENTATONIC.map {
          GlyphTone.BASE * Math.pow(GlyphTone.REGISTER_STEP, reg.toDouble()) * it
        }
      }

  private fun onGrid(p: Float) = grid.any { abs(it - p) < tol }

  // Every direction, radius, and key stays in-scale, in-clamp, and is deterministic.
  @Test
  fun allPitchesInClampOnGridAndDeterministic() {
    for (shift in 0 until GlyphTone.PENTATONIC.size) for (dir in 0..15) for (r in radii) {
      val n = GlyphTone.note(dir, r, shift)
      assertTrue(n.pitch >= 0.5f - tol && n.pitch <= 2.0f + tol) {
        "pitch ${n.pitch} out of clamp (dir=$dir r=$r key=$shift)"
      }
      assertTrue(onGrid(n.pitch)) { "pitch ${n.pitch} off grid (dir=$dir r=$r key=$shift)" }
      assertTrue(n == GlyphTone.note(dir, r, shift)) { "non-deterministic (dir=$dir r=$r key=$shift)" }
    }
  }

  // Degree rises monotonically as direction sweeps CCW (contained register, base key).
  @Test
  fun degreeMonotonicInDirection() {
    val degrees = (0..15).map { GlyphTone.note(it, 0.0, 0).pitch }
    assertTrue(degrees.zipWithNext().all { (a, b) -> b >= a - tol }) { "degrees not monotonic: $degrees" }
  }

  // A far stroke is exactly one fifth above the contained note; a very long stroke is no higher
  // (register saturates at REGISTERS-1).
  @Test
  fun climbStepsAFifthAndCaps() {
    for (dir in 0..15) {
      val near = GlyphTone.note(dir, 0.0).pitch
      val far = GlyphTone.note(dir, GlyphTone.RING).pitch
      val veryFar = GlyphTone.note(dir, 1000.0).pitch
      assertTrue(abs(far - GlyphTone.REGISTER_STEP.toFloat() * near) <= tol) {
        "far pitch $far not a fifth above $near (dir=$dir)"
      }
      assertTrue(veryFar <= far + tol) { "register did not saturate (dir=$dir)" }
    }
  }
}
