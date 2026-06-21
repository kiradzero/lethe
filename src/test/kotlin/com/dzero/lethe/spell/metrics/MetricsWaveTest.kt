package com.dzero.lethe.spell.metrics

import kotlin.math.PI
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MetricsWaveTest {

  private val cap = 512.0
  private val muEnd = 0.0 // cyclePhase at the raw-spend (μ, ×1) end
  private val premEnd = 0.5 // cyclePhase at the premium (×8) end

  @Test
  fun incompleteSpellHasNoModel() {
    assertNull(MetricsWave.model(null, null, cap, 0, muEnd))
  }

  @Test
  fun breathesFromMuToPremium() {
    // perTarget 154: μ=154 (<cap, fits → collapses onto cap) ⇄ premium≈1232 (>cap → diverges).
    val pt = 154.0
    val atMu = MetricsWave.model(0.0, pt, cap, 0, muEnd)!!.minPhase
    val atPrem = MetricsWave.model(0.0, pt, cap, 0, premEnd)!!.minPhase
    assertEquals(0.0, atMu, 1e-9, "raw spend under the cap sits on the cap")
    assertTrue(atPrem > 0.5, "premium spend over the cap diverges, got $atPrem")
    assertTrue(atPrem < PI, "stays under the π dissonance ceiling")
  }

  @Test
  fun sweepIsSymmetricAndSmooth() {
    val pt = 154.0
    // The cosine ease is symmetric: cyclePhase 0 and 1 are the same μ end.
    assertEquals(
        MetricsWave.model(0.0, pt, cap, 0, 0.0)!!.minPhase,
        MetricsWave.model(0.0, pt, cap, 0, 1.0)!!.minPhase,
        1e-9)
    // Quarter cycle is between the two extremes.
    val mid = MetricsWave.model(0.0, pt, cap, 0, 0.25)!!.minPhase
    val atPrem = MetricsWave.model(0.0, pt, cap, 0, premEnd)!!.minPhase
    assertTrue(mid > 0.0 && mid < atPrem, "quarter cycle lies between μ and premium ($mid)")
  }

  @Test
  fun divergenceSaturatesAtHalfTurn() {
    // No channel at all (cap 0) = infinite pressure = full π dissonance, at the premium end.
    assertEquals(PI, MetricsWave.model(0.0, 5.0, 0.0, 0, premEnd)!!.minPhase, 1e-9)
  }

  @Test
  fun zeroUncertaintyIsASingleLine() {
    val m = MetricsWave.model(0.0, 800.0, cap, 0, premEnd)!!
    assertEquals(m.minPhase, m.maxPhase, 1e-9)
  }

  @Test
  fun uncertaintyWidthRisesMonotonicallyAndIsBounded() {
    val base = MetricsWave.model(0.0, 800.0, cap, 0, premEnd)!!
    var prevW = 0.0
    for (n in 1..50) {
      val m = MetricsWave.model(0.0, 800.0, cap, n, premEnd)!!
      val w = m.maxPhase - m.minPhase
      assertEquals(base.minPhase, m.minPhase, 1e-9) // width grows off the same min edge
      assertTrue(w > prevW, "width grows with uncertainties (n=$n)")
      assertTrue(w < PI, "width stays under π (n=$n)")
      prevW = w
    }
  }
}
