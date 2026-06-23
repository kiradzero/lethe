package com.dzero.lethe.spell.runtime

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Pure proof of the casting-tablet reserve (the headless slice of subtask 4b): first-touch seeding,
 * lazy refill at the throughput rate, capacity clamp, and the all-or-nothing non-lethal stall. The
 * world-side wiring (TabletCastSource → core BE reserve, redstone-gated auto-cast) is verified in-game.
 */
class SubsystemReserveTest {

  private val max = 100.0
  private val rate = 10.0 // μ/tick

  @Test
  fun firstTouchSeedsFull() {
    val r = SubsystemReserve()
    assertEquals(max, r.current(max, rate, nowTick = 0))
  }

  @Test
  fun refillsAtRateAndClampsToMax() {
    val r = SubsystemReserve()
    r.tryCharge(80.0, max, rate, nowTick = 0) // seeds full (100) then drains to 20
    assertEquals(20.0, r.current(max, rate, nowTick = 0))
    // 5 ticks × 10 μ/tick = +50 → 70
    assertEquals(70.0, r.current(max, rate, nowTick = 5))
    // far future refills only up to capacity
    assertEquals(max, r.current(max, rate, nowTick = 10_000))
  }

  @Test
  fun affordableChargeDrainsAndPaysFull() {
    val r = SubsystemReserve()
    val c = r.tryCharge(30.0, max, rate, nowTick = 0)
    assertFalse(c.lethal)
    assertFalse(c.stalled)
    assertEquals(30.0, c.manaPaid)
    assertEquals(0.0, c.bloodPaid) // a tablet never pays blood
    assertEquals(70.0, r.current(max, rate, nowTick = 0))
  }

  @Test
  fun insufficientStallsWithoutDraining() {
    val r = SubsystemReserve()
    r.tryCharge(95.0, max, rate, nowTick = 0) // full → 5 left
    val c = r.tryCharge(40.0, max, rate, nowTick = 0)
    assertTrue(c.stalled)
    assertFalse(c.lethal)
    assertEquals(0.0, c.manaPaid)
    assertEquals(5.0, r.current(max, rate, nowTick = 0)) // untouched — all-or-nothing
  }

  @Test
  fun nonFiniteOrZeroChargeIsWaived() {
    val r = SubsystemReserve()
    assertFalse(r.tryCharge(0.0, max, rate, nowTick = 0).stalled)
    assertFalse(r.tryCharge(Double.NaN, max, rate, nowTick = 0).stalled)
    assertEquals(max, r.current(max, rate, nowTick = 0)) // nothing drained
  }
}
