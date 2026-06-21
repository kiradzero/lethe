package com.dzero.lethe.spell.metrics

import com.dzero.lethe.spell.mana.CostClass
import com.dzero.lethe.spell.mana.Faction
import com.dzero.lethe.spell.mana.ManaLattice
import kotlin.math.PI
import kotlin.math.abs

/**
 * Pure mapping from a spell's metrics to the editor's oscilloscope readout (no MC imports → JUnit-tested).
 * The HUD draws sines of equal amplitude differing only in phase:
 *
 * - **cap** (red) — the reference at phase 0, the caster's `MANA_RATE` throughput ceiling.
 * - **demand band** (purple min ↔ black max) — the spell's per-tick demand, the area between two sines at
 *   [minPhase] and [maxPhase] relative to the cap.
 *
 * Phase encodes two things (both saturate at a quarter-turn):
 * - **cap → min** ([minPhase]) — how far the demand diverges from the cap. It *breathes over time* between
 *   the raw spend μ (perTarget paid 1:1 = best case, aspect mana) and the premium spend (perTarget drained
 *   via Chaos = ×8 = what the Stage-1 pool actually pays), so the cost of lacking the right mana is visible
 *   as motion. Reuses the runtime drift curve ([SpellMetrics.driftSeverity]); π/2 = maximum dissonance (all
 *   the negative effects). A swept value under the cap collapses the band onto the cap line.
 * - **min → max** (the [minPhase]…[maxPhase] gap) — cast-time uncertainty
 *   ([SpellMetrics.Metrics.uncertainties]): 0 ⇒ one line (demand fully determined); widens (bounded, the
 *   true worst case can be unbounded) with each per-target glyph whose cost can't be pinned at cast.
 */
object MetricsWave {

  // Both phase axes saturate at a half-turn: cap→min = π is maximum dissonance (full antiphase); min→max
  // = π is maximum uncertainty.
  private const val PHASE_MAX = PI

  data class WaveModel(
      val minPhase: Double, // cap → min divergence, radians (the lower-spend band edge)
      val maxPhase: Double, // cap → max, radians (= minPhase + uncertainty width)
  )

  /**
   * Maps the spell's [perCast] (FUNCTIONAL, Chaos-pinned 1:1) + [perTarget] (EFFECT) demand against the
   * caster's [cap] and its [uncertainties] to the band's two phase edges, at breathing-cycle position
   * [cyclePhase] ∈ [0,1). The divergence sweeps μ ⇄ premium (perTarget ×1 ⇄ ×8) on a cosine ease — 0 at
   * the μ end, 1 at the premium end. Null inputs (incomplete spell) yield null → renderer idles on the cap.
   */
  fun model(
      perCast: Double?,
      perTarget: Double?,
      cap: Double,
      uncertainties: Int,
      cyclePhase: Double,
  ): WaveModel? {
    if (perCast == null || perTarget == null) return null
    val premFactor = 1.0 / ManaLattice.efficiency(CostClass.EFFECT, Faction.CHAOS) // ≈8
    // Triangle μ→premium→μ, then smootherstep (6t⁵−15t⁴+10t³): ease-in-out that dwells at both ends.
    val tri = 1.0 - abs(2.0 * cyclePhase - 1.0)
    val ease = tri * tri * tri * (tri * (tri * 6.0 - 15.0) + 10.0)
    val mult = 1.0 + (premFactor - 1.0) * ease // perTarget multiplier swept μ(×1) ⇄ premium(×8)
    val spend = perCast + perTarget * mult
    val min = PHASE_MAX * SpellMetrics.driftSeverity(SpellMetrics.pressure(spend, cap))
    return WaveModel(min, min + width(uncertainties))
  }

  private fun width(uncertainties: Int): Double {
    val n = uncertainties.coerceAtLeast(0)
    return if (n == 0) 0.0 else PHASE_MAX * (n.toDouble() / (n + 1.0))
  }
}
