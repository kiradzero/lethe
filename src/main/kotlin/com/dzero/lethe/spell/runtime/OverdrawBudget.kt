package com.dzero.lethe.spell.runtime

/**
 * The per-tick subsystem overdraw decision (altar 4c / A3). Pure and registry-free so it runs headless
 * under JUnit — the owning [com.dzero.lethe.block.AltarCoreBlockEntity] plans every member's this-tick μ
 * (R1 [planTick]), then hands the draws here to learn whether to commit them.
 *
 * Electronics analogy (the design's mental model): the reserve is a battery — [reserveCurrent] is its
 * stored energy (μ), [reserveRate] is the power supply's rated output (μ/tick). [memberDraws] is each
 * tablet's draw THIS tick. The verdict is **measure-then-react, all-or-none**:
 *  - draw exceeds the stored energy → [State.HALT] (battery can't source this tick).
 *  - else pressure = draw / rated power: over [haltThreshold] → HALT (past the emergency margin);
 *    between 1 and the threshold → [State.PENALIZE] (over rated, within margin — flag the heaviest
 *    tablet); at or under 1 → [State.CLEAN].
 * HALT means the core commits **nothing** this tick and wipes the members' in-flight ("RAM") cast state;
 * the spells themselves (stored on the tablets) survive and restart after the halt window. No subset is
 * ever committed — it is the whole batch or none.
 */
object OverdrawBudget {

  enum class State {
    /** Total draw is within rated power — commit everyone, decay penalties. */
    CLEAN,
    /** Over rated power but within the emergency margin — commit everyone, escalate the heaviest. */
    PENALIZE,
    /** Over the margin or over stored energy — commit nobody, wipe in-flight casts, open a halt window. */
    HALT,
  }

  /**
   * [total] Σ this-tick μ; [pressure] = total / [reserveRate] (∞ when the supply is dead but draw > 0);
   * [heaviestIndex] the member to penalize (max draw; −1 when there is no positive draw); [proximity] the
   * 0..1 closeness to the halt threshold within the penalize band (0 at pressure ≤ 1, 1 at ≥ threshold)
   * — the "level" surfaced on the heaviest tablet.
   */
  data class Decision(
      val state: State,
      val total: Double,
      val pressure: Double,
      val heaviestIndex: Int,
      val proximity: Double,
  )

  fun decide(
      memberDraws: List<Double>,
      reserveCurrent: Double,
      reserveRate: Double,
      haltThreshold: Double,
  ): Decision {
    var total = 0.0
    var heaviestIndex = -1
    var heaviestDraw = 0.0
    for (i in memberDraws.indices) {
      val raw = memberDraws[i]
      val d = if (raw.isFinite() && raw > 0.0) raw else 0.0
      total += d
      if (d > heaviestDraw) {
        heaviestDraw = d
        heaviestIndex = i
      }
    }

    val pressure =
        when {
          total <= 0.0 -> 0.0
          reserveRate <= 0.0 -> Double.POSITIVE_INFINITY
          else -> total / reserveRate
        }

    val state =
        when {
          total > reserveCurrent + 1e-9 -> State.HALT // not enough stored energy to source this tick
          pressure > haltThreshold -> State.HALT // past the emergency margin
          pressure > 1.0 -> State.PENALIZE // over rated power, within margin
          else -> State.CLEAN
        }

    val proximity =
        when {
          pressure <= 1.0 -> 0.0
          haltThreshold <= 1.0 -> 1.0
          else -> ((pressure - 1.0) / (haltThreshold - 1.0)).coerceIn(0.0, 1.0)
        }

    return Decision(state, total, pressure, heaviestIndex, proximity)
  }
}
