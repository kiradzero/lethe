package com.dzero.lethe.spell.runtime

import com.dzero.lethe.spell.runtime.OverdrawBudget.State
import kotlin.math.abs
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * The pure A3 overdraw decision (the headless `vmtest` of docs/cast-performance.md §A3): given each
 * member's this-tick μ + the reserve's stored energy / rated power, assert the state, the heaviest
 * member, and the all-or-none verdict. No ServerLevel.
 */
class OverdrawBudgetTest {

  private val HALT = 1.5 // emergency margin: drawing > 1.5× rated power trips the stop

  private fun decide(draws: List<Double>, current: Double, rate: Double) =
      OverdrawBudget.decide(draws, current, rate, HALT)

  @Test
  fun emptySubsystemIsClean() {
    val d = decide(emptyList(), current = 100.0, rate = 10.0)
    assertEquals(State.CLEAN, d.state)
    assertEquals(-1, d.heaviestIndex)
    assertEquals(0.0, d.total)
    assertEquals(0.0, d.pressure)
  }

  @Test
  fun underRatedPowerIsClean() {
    // Σ = 5 μ vs 10 μ/tick supply, battery full → pressure 0.5.
    val d = decide(listOf(2.0, 3.0), current = 100.0, rate = 10.0)
    assertEquals(State.CLEAN, d.state)
    assertTrue(abs(d.pressure - 0.5) < 1e-9)
    assertEquals(1, d.heaviestIndex) // 3.0 is heaviest
    assertEquals(0.0, d.proximity)
  }

  @Test
  fun overRatedWithinMarginPenalisesHeaviest() {
    // Σ = 12 vs 10 → pressure 1.2, between 1 and 1.5 → penalise the 7.0 member.
    val d = decide(listOf(2.0, 7.0, 3.0), current = 100.0, rate = 10.0)
    assertEquals(State.PENALIZE, d.state)
    assertEquals(1, d.heaviestIndex)
    assertTrue(abs(d.pressure - 1.2) < 1e-9)
    // proximity = (1.2-1)/(1.5-1) = 0.4
    assertTrue(abs(d.proximity - 0.4) < 1e-9)
  }

  @Test
  fun overMarginHalts() {
    // Σ = 20 vs 10 → pressure 2.0 > 1.5 → HALT, but heaviest still identified for the readout.
    val d = decide(listOf(8.0, 12.0), current = 100.0, rate = 10.0)
    assertEquals(State.HALT, d.state)
    assertEquals(1, d.heaviestIndex)
    assertTrue(abs(d.proximity - 1.0) < 1e-9)
  }

  @Test
  fun drainExceedingStoredEnergyHaltsEvenAtLowPressure() {
    // Σ = 8 μ this tick but only 5 μ banked — the battery can't source it, regardless of rated power.
    val d = decide(listOf(5.0, 3.0), current = 5.0, rate = 1000.0)
    assertEquals(State.HALT, d.state)
    assertTrue(d.pressure < 1.0) // pressure is fine; the stored-energy gate is what trips
  }

  @Test
  fun deadSupplyWithDrawHalts() {
    val d = decide(listOf(1.0), current = 100.0, rate = 0.0)
    assertEquals(State.HALT, d.state)
    assertEquals(Double.POSITIVE_INFINITY, d.pressure)
  }

  @Test
  fun nonPositiveDrawsAreIgnored() {
    // NaN / negative members don't poison the total or the heaviest pick.
    val d = decide(listOf(Double.NaN, -4.0, 3.0, 0.0), current = 100.0, rate = 10.0)
    assertTrue(abs(d.total - 3.0) < 1e-9)
    assertEquals(2, d.heaviestIndex)
    assertEquals(State.CLEAN, d.state)
  }

  @Test
  fun proximityIsZeroBelowBandAndOneAtThreshold() {
    val clean = decide(listOf(9.0), current = 100.0, rate = 10.0) // pressure 0.9
    assertEquals(0.0, clean.proximity)
    val atThreshold = decide(listOf(15.0), current = 100.0, rate = 10.0) // pressure 1.5
    assertTrue(abs(atThreshold.proximity - 1.0) < 1e-9)
    assertEquals(State.PENALIZE, atThreshold.state) // 1.5 is ≤ threshold → still penalise, not halt
  }
}
