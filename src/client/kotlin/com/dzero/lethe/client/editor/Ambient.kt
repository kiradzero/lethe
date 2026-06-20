package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.metrics.SpellMetrics

/**
 * Metrics-driven ambient mood for the editor (subtask 5). Per-metric channels, derived once per tree
 * edit (animation rides time, not this): μ-vs-reserve → background [brightness], throughput pressure →
 * [warmth] (hue, the channel heating toward the redline) and [motion] (P(drift): wire restlessness +
 * per-node jitter + vignette).
 *
 * All three are 0..1, and [CALM] (all zero) renders exactly like the pre-ambient editor.
 */
data class Ambient(val brightness: Float, val warmth: Float, val motion: Float) {
  companion object {
    val CALM = Ambient(0f, 0f, 0f)

    fun from(m: SpellMetrics.Metrics?, maxRate: Double, maxMana: Double): Ambient {
      if (m == null) return CALM
      // Representative single-target μ: a per-target spell's true draw is a runtime fact, so mood reads
      // its one-target floor rather than a guessed crowd size.
      val nominal = m.mana.nominal()
      val brightness = if (maxMana > 0.0) (nominal / maxMana).coerceIn(0.0, 1.0).toFloat() else 0f
      val pressure = SpellMetrics.pressure(nominal, maxRate)
      // Channel heat: cool with headroom, warming toward the redline (pressure 1 = at the cap).
      val warmth = if (pressure.isInfinite()) 1f else pressure.coerceIn(0.0, 1.0).toFloat()
      val motion = SpellMetrics.driftChance(pressure).toFloat()
      return Ambient(brightness, warmth, motion)
    }
  }
}
