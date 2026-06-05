package com.dzero.lethe.spell.glyph

import kotlin.math.pow

/**
 * A glyph's own mana cost as a function of its magnitude. μ (total mana) is the sum of every glyph's
 * [eval] over the spell — costs are per-glyph and additive, not a single global formula.
 *
 * [eval]'s magnitude is the glyph's scalar parameter (e.g. damage amount, AoE radius), or null when
 * the glyph has none / it's only known at cast time. Magnitude is clamped to ≥ 0 and the result is
 * never negative.
 */
sealed class ManaCost {
  abstract fun eval(magnitude: Double?): Double

  /** Flat cost, independent of magnitude (utility glyphs, parameterless selectors). */
  data class Const(val k: Double) : ManaCost() {
    override fun eval(magnitude: Double?): Double = k.coerceAtLeast(0.0)
  }

  /** c · m^q — superlinear magnitude pricing (damage, AoE area, …). */
  data class Power(val c: Double, val q: Double) : ManaCost() {
    override fun eval(magnitude: Double?): Double {
      val m = (magnitude ?: 0.0).coerceAtLeast(0.0)
      return (c * m.pow(q)).coerceAtLeast(0.0)
    }
  }

  /** c · m + b — linear pricing with an optional base. */
  data class Linear(val c: Double, val b: Double = 0.0) : ManaCost() {
    override fun eval(magnitude: Double?): Double {
      val m = (magnitude ?: 0.0).coerceAtLeast(0.0)
      return (c * m + b).coerceAtLeast(0.0)
    }
  }
}
