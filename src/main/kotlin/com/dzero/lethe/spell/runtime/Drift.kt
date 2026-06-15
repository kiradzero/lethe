package com.dzero.lethe.spell.runtime

import com.dzero.lethe.spell.compiler.CompiledEffect
import com.dzero.lethe.spell.compiler.CompiledSigil
import com.dzero.lethe.spell.compiler.Expr
import com.dzero.lethe.spell.compiler.Step
import com.dzero.lethe.spell.glyph.ValueType
import net.minecraft.util.RandomSource

// Discrete drift, selected by the φ band once a drift roll has fired (P(drift) decides whether
// it fires; this decides what kind). Pure over the tree + an injected RandomSource so the server
// stays authoritative and deterministic for a given seed.
object Drift {

  enum class Tier {
    NONE,
    MINOR,
    MODERATE,
    SEVERE,
  }

  // sigil: magnitude-shifted spell to actually cast; misfired: drop the cast entirely;
  // casterDebuff: SEVERE tier additionally punishes the caster (applied by SpellCaster).
  data class Result(
      val tier: Tier,
      val sigil: CompiledSigil,
      val misfired: Boolean,
      val casterDebuff: Boolean,
  )

  // Band thresholds keyed to the φ=θ/ξ scale (φ=1 ⇒ complexity equals mastery). Severity tracks how
  // far over your head the spell is: at/above your level a drift is MINOR, well beyond it is SEVERE.
  // NONE is unreachable here (the caller only invokes apply() after a positive P(drift) roll); kept
  // for completeness and the "φ very high" path.
  fun tierFor(phi: Double): Tier =
      when {
        phi.isInfinite() -> Tier.NONE
        phi >= 1.0 -> Tier.MINOR
        phi >= 0.6 -> Tier.MODERATE
        else -> Tier.SEVERE
      }

  fun apply(sigil: CompiledSigil, tier: Tier, rng: RandomSource): Result {
    val (center, half, misfireChance, debuff) = profile(tier)
    if (tier == Tier.NONE) return Result(Tier.NONE, sigil, misfired = false, casterDebuff = false)

    val misfired = misfireChance > 0.0 && rng.nextDouble() < misfireChance
    // Magnitude factor jittered within [center−half, center+half].
    val factor = (center + (rng.nextDouble() * 2.0 - 1.0) * half).coerceIn(0.0, 1.0)
    return Result(tier, scaleMagnitudes(sigil, factor), misfired, debuff)
  }

  private data class Profile(
      val center: Double,
      val half: Double,
      val misfireChance: Double,
      val debuff: Boolean,
  )

  private fun profile(tier: Tier): Profile =
      when (tier) {
        Tier.NONE -> Profile(1.0, 0.0, 0.0, false)
        Tier.MINOR -> Profile(0.7, 0.1, 0.0, false)
        Tier.MODERATE -> Profile(0.5, 0.1, 0.25, false)
        Tier.SEVERE -> Profile(0.3, 0.1, 0.5, true)
      }

  // Magnitude-only rescale, exposed for the interruption ladder: it owns its own consequence policy
  // (drift/debuff/terminate) and so must not pick up apply()'s φ-keyed misfire/debuff roll.
  fun scaled(sigil: CompiledSigil, factor: Double): CompiledSigil = scaleMagnitudes(sigil, factor)

  // Wrap each NUMBER-typed effect arg in `factor · arg`; vec3 args (teleport destination) are
  // left unscaled in v1.
  private fun scaleMagnitudes(sigil: CompiledSigil, factor: Double): CompiledSigil =
      sigil.copy(
          steps =
              sigil.steps.map { step ->
                when (step) {
                  // Delays are left untouched — drift bends magnitudes, not timing (v1).
                  is Step.Delay -> step
                  // A held value is a snapshot source; drift leaves it as-is (v1).
                  is Step.Hold -> step
                  // A record directive never reaches the runtime (submit short-circuits); leave as-is.
                  is Step.Record -> step
                  // A staggered body drifts like any effect; the period is timing, left untouched.
                  is Step.Stagger -> step.copy(body = scaleEffect(step.body, factor))
                  is Step.Effect -> Step.Effect(scaleEffect(step.effect, factor))
                }
              }
      )

  private fun scaleEffect(effect: CompiledEffect, factor: Double): CompiledEffect =
      effect.copy(
          args =
              effect.args.map { arg ->
                if (arg.type == ValueType.NUMBER)
                    Expr.Arith(Expr.Op.MUL, Expr.Num(factor), arg, ValueType.NUMBER)
                else arg
              }
      )
}
