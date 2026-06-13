package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.metrics.SpellMetrics

/**
 * Metrics-driven ambient mood for the editor (subtask 5). Per-metric channels, derived once per tree
 * edit (animation rides time, not this): μ → background [brightness], φ → [warmth] (hue), P(drift) →
 * [motion] (wire restlessness + per-node jitter + vignette). ξ deliberately has no channel — a complex
 * spell is already a bigger, denser graph, so a ξ ambient would double-count it.
 *
 * All three are 0..1, and [CALM] (all zero) renders exactly like the pre-ambient editor.
 */
data class Ambient(val brightness: Float, val warmth: Float, val motion: Float) {
  companion object {
    val CALM = Ambient(0f, 0f, 0f)

    // φ at/above which the spell reads fully stable (cool). Matches the drift "safe" line (~θ>1.5ξ).
    private const val PHI_CALM = 1.5

    fun from(m: SpellMetrics.Metrics?, theta: Double, maxMana: Double): Ambient {
      if (m == null) return CALM
      // Representative single-target μ: a per-target spell's true draw is a runtime fact, so mood reads
      // its one-target floor rather than a guessed crowd size.
      val brightness =
          if (maxMana > 0.0) (m.mana.nominal() / maxMana).coerceIn(0.0, 1.0).toFloat() else 0f
      val phi = m.harmony(theta)
      val warmth = if (phi.isInfinite()) 0f else (1.0 - (phi / PHI_CALM).coerceIn(0.0, 1.0)).toFloat()
      val motion = m.driftProbability(theta).toFloat()
      return Ambient(brightness, warmth, motion)
    }
  }
}
