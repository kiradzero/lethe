package com.dzero.lethe.spell.metrics

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * The throughput-pressure curve that replaces φ (docs/lethe-throughput-model.md). Pure, relational:
 * retuning the onset/rise constants must not break these — only a shape regression should.
 */
class ThroughputPressureTest {

  private val onset = SpellMetrics.Tuning.DRIFT_ONSET

  @Test
  fun pressureIsThroughputOverCap() {
    assertEquals(0.5, SpellMetrics.pressure(5.0, 10.0), 1e-9)
    assertEquals(2.0, SpellMetrics.pressure(20.0, 10.0), 1e-9)
  }

  @Test
  fun noCapIsInfinitePressure() {
    assertTrue(SpellMetrics.pressure(1.0, 0.0).isInfinite())
  }

  @Test
  fun noDriftWithHeadroom() {
    assertEquals(0.0, SpellMetrics.driftChance(onset - 0.1), 1e-9)
    assertEquals(0.0, SpellMetrics.driftChance(0.0), 1e-9)
    assertEquals(0.0, SpellMetrics.driftSeverity(onset), 1e-9)
  }

  @Test
  fun driftChanceRisesMonotonicallyPastOnset() {
    var prev = 0.0
    var p = onset
    while (p <= 5.0) {
      val c = SpellMetrics.driftChance(p)
      assertTrue(c >= prev, "driftChance dipped at pressure $p ($c < $prev)")
      assertTrue(c in 0.0..1.0, "driftChance out of range at $p: $c")
      prev = c
      p += 0.25
    }
  }

  @Test
  fun driftSaturatesTowardOneUnderHugeOverdraw() {
    assertTrue(SpellMetrics.driftChance(100.0) > 0.99)
    assertTrue(SpellMetrics.driftSeverity(100.0) > 0.99)
    assertEquals(1.0, SpellMetrics.driftChance(Double.POSITIVE_INFINITY), 1e-9)
    assertEquals(1.0, SpellMetrics.driftSeverity(Double.POSITIVE_INFINITY), 1e-9)
  }

  @Test
  fun severityGrowsWithPressure() {
    assertTrue(SpellMetrics.driftSeverity(2.0) > SpellMetrics.driftSeverity(1.0))
  }
}
