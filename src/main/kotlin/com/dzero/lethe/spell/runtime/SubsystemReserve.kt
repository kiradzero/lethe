package com.dzero.lethe.spell.runtime

import kotlin.math.min

/**
 * The live mana store an altar subsystem hands to its casting tablets (altar-structure §4 / decision
 * 12). Pure and registry-free so it runs headless under JUnit — the owning [AltarCoreBlockEntity] holds
 * one and feeds it the current caps each access.
 *
 * Two orthogonal quantities, passed in per call because they come from the live subsystem aggregate
 * (which changes as the player builds): [max] is Σ storage capacity (μ), [ratePerTick] is the tier
 * throughput (μ/tick) at which the reserve refills. The reserve stores only the mutable level + the
 * tick it was last regenerated, mirroring [ManaPool]'s lazy regen — so the core needs no ticker just to
 * keep it filled.
 *
 * A tablet's charge is non-lethal: [tryCharge] pays in full or not at all (a partial drain would strand
 * mana on a spell that never fires). When it can't pay, the effect stalls and retries on the tablet's
 * next interval — this is the soft throughput limit (doc §2.7: "overrun the throughput and something
 * stalls").
 */
class SubsystemReserve(
    private var mana: Double = 0.0,
    private var lastTick: Int = Int.MIN_VALUE,
) {

  /** Refills toward [max] at [ratePerTick] μ/tick for the ticks elapsed since the last access. */
  private fun regen(max: Double, ratePerTick: Double, nowTick: Int) {
    if (lastTick == Int.MIN_VALUE) {
      // First touch: start full so a fresh altar can cast immediately (matches ManaPool seeding to max).
      mana = max
      lastTick = nowTick
      return
    }
    val elapsed = (nowTick - lastTick).coerceAtLeast(0)
    if (elapsed > 0) {
      mana = (mana + ratePerTick * elapsed).coerceAtMost(max)
      lastTick = nowTick
    }
    if (mana > max) mana = max // clamp if capacity shrank since last touch
  }

  /** Current mana after regen — what the tablet reports as its reserve level. */
  fun current(max: Double, ratePerTick: Double, nowTick: Int): Double {
    regen(max, ratePerTick, nowTick)
    return mana
  }

  /**
   * Charges [amount] μ all-or-nothing. Returns the [ManaPool.Charged] outcome: a full payment
   * ([ManaPool.Charged.manaPaid] = amount), or a [ManaPool.Charged.stalled] no-op when the reserve
   * can't cover it. Never lethal, never blood. Non-finite/≤0 charges are waived (paid 0).
   */
  fun tryCharge(amount: Double, max: Double, ratePerTick: Double, nowTick: Int): ManaPool.Charged {
    if (!amount.isFinite() || amount <= 1e-9) return ManaPool.Charged(0.0, 0.0, lethal = false)
    regen(max, ratePerTick, nowTick)
    if (mana + 1e-9 < amount) return ManaPool.Charged(0.0, 0.0, lethal = false, stalled = true)
    mana = (mana - amount).coerceAtLeast(0.0)
    return ManaPool.Charged(min(amount, max), 0.0, lethal = false)
  }
}
