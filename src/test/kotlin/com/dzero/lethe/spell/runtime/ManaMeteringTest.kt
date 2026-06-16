package com.dzero.lethe.spell.runtime

import kotlin.math.abs
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Ported from DevCommands.manaTest — the pure parts of the μ/tick metering: rate amortisation
 * (spend ÷ span) and the deterministic OverdrawDebuff ladder. The blood-payment / charge side
 * mutates entity HP and is still verified in-game.
 */
class ManaMeteringTest {

  // Amortised rate = spend / span (μ/tick): a longer period is genuinely gentler.
  private fun rate(spend: Double, span: Long) = spend / span.coerceAtLeast(1L)

  @Test
  fun amortisedRate() {
    assertEquals(3.0, rate(3.0, 1))
    assertTrue(abs(rate(3.0, 10) - 0.3) < 1e-9)
    assertEquals(1536.0, rate(512 * 3.0, 1))
  }

  // Strain ladder: level = -1 below cap (no strain), +1 amplifier per μ/t over cap, capped at 9.
  @Test
  fun strainLadderFromAmortisedRate() {
    val cap = 10.0 // MANA_RATE default (μ/tick)
    fun levelAt(perTick: Double) = OverdrawDebuff.levelFor(perTick - cap)
    assertEquals(-1, levelAt(rate(3.0, 1))) // 1-tick stagger (3/t) under cap
    assertEquals(-1, levelAt(rate(3.0, 10))) // 10-tick stagger (0.3/t) under cap
    assertEquals(9, levelAt(rate(512 * 3.0, 1))) // instant cube (1536/t) → max strain
  }

  @Test
  fun strainLadderEdges() {
    assertEquals(-1, OverdrawDebuff.levelFor(0.0)) // at cap → no strain
    assertEquals(4, OverdrawDebuff.levelFor(4.5)) // Δ 4.5 over cap → amplifier 4
    assertEquals(9, OverdrawDebuff.levelFor(100.0)) // Δ 100 over cap → capped amplifier 9
  }
}
