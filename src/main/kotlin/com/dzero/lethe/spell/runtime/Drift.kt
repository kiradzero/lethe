package com.dzero.lethe.spell.runtime

import com.dzero.lethe.spell.compiler.CompiledEffect
import com.dzero.lethe.spell.compiler.Expr
import com.dzero.lethe.spell.glyph.ValueType
import net.minecraft.util.RandomSource

// Magnitude drift (throughput model). When a tick is pushed past the channel's headroom its effects'
// direct magnitude children are jittered by a random factor around 1.0 — the harder the overdraw
// (severity, from SpellMetrics.driftSeverity), the wider the swing. The factor can rise ABOVE 1 (a free
// amplification) as well as fall below it: the gamble at borderline μ/tick. Drift is COST-NEUTRAL — the
// caster pays for the pre-drift magnitude, so a 5→9 shift costs nothing extra. Pure over an injected
// RandomSource so the server stays authoritative and deterministic for a given seed.
object Drift {

  // Jitter half-width at full severity: factor ∈ [1−SPREAD, 1+SPREAD], clamped ≥0. Placeholder.
  private const val MAX_SPREAD = 1.5

  // Random magnitude factor for a drift [severity] in [0,1): 1.0 at zero severity, widening symmetrically
  // around 1 as severity rises. Never negative — a magnitude can't invert.
  fun factor(severity: Double, rng: RandomSource): Double {
    if (severity <= 0.0) return 1.0
    val spread = severity * MAX_SPREAD
    return (1.0 + (rng.nextDouble() * 2.0 - 1.0) * spread).coerceAtLeast(0.0)
  }

  // Wrap each of the effect's DIRECT NUMBER children in `factor · arg` — no recursion into the tree, so
  // only the effect's own magnitude drifts, not nested computation. Vec3 args are left unscaled (v1).
  // factor == 1.0 (no drift) returns the effect untouched.
  fun scaleEffect(effect: CompiledEffect, factor: Double): CompiledEffect =
      if (factor == 1.0) effect
      else
          effect.copy(
              args =
                  effect.args.map { arg ->
                    if (arg.type == ValueType.NUMBER)
                        Expr.Arith(Expr.Op.MUL, Expr.Num(factor), arg, ValueType.NUMBER)
                    else arg
                  }
          )
}
