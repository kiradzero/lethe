package com.dzero.lethe.spell.runtime

import com.dzero.lethe.spell.attribute.ModAttributes
import com.dzero.lethe.spell.compiler.CompiledSigil
import com.dzero.lethe.spell.metrics.SpellMetrics
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects

// Cast orchestration: metrics → mana check/spend → drift roll → runtime execution.
// Keeps SigilRuntime a pure effect executor and SpellCommands a thin frontend.
object SpellCaster {

  sealed class Report {
    data class NotEnoughMana(val have: Double, val need: Double) : Report()

    data class Done(
        val metrics: SpellMetrics.Metrics,
        val phi: Double,
        val driftProbability: Double,
        val driftTier: Drift.Tier,
        val misfired: Boolean,
        val runtime: SigilRuntime.CastResult,
        val manaSpent: Double,
        val manaLeft: Double,
    ) : Report()
  }

  fun cast(sigil: CompiledSigil, ctx: SpellContext): Report {
    val metrics = SpellMetrics.compute(sigil)
    // rev 2: world-impact μ is metered at runtime against the μ/s cap (subtask 3); until that exists the
    // cast charges one iteration, so a multi-target spell is undercharged here by design.
    val manaCost = metrics.mana.nominal()
    val theta = ctx.caster.getAttributeValue(ModAttributes.THETA)
    val maxMana = ctx.caster.getAttributeValue(ModAttributes.MANA_MAX)
    val tick = ctx.level.server.tickCount

    val phi = metrics.harmony(theta)
    val pDrift = SpellMetrics.driftProbability(phi)

    if (!ManaPool.spend(ctx.caster, manaCost, maxMana, tick))
        return Report.NotEnoughMana(ManaPool.current(ctx.caster, maxMana, tick), manaCost)

    val rng = ctx.caster.random
    var tier = Drift.Tier.NONE
    var misfired = false
    var toCast = sigil
    if (rng.nextDouble() < pDrift) {
      tier = Drift.tierFor(phi)
      val drift = Drift.apply(sigil, tier, rng)
      misfired = drift.misfired
      toCast = drift.sigil
      if (drift.casterDebuff) applyCasterDebuff(ctx)
    }

    val runtime =
        if (misfired) SigilRuntime.CastResult.Suppressed("misfire (drift)")
        else SigilRuntime.execute(toCast, ctx)

    return Report.Done(
        metrics = metrics,
        phi = phi,
        driftProbability = pDrift,
        driftTier = tier,
        misfired = misfired,
        runtime = runtime,
        manaSpent = manaCost,
        manaLeft = ManaPool.current(ctx.caster, maxMana, tick),
    )
  }

  private fun applyCasterDebuff(ctx: SpellContext) {
    ctx.caster.addEffect(MobEffectInstance(MobEffects.WEAKNESS, 200, 0))
    ctx.caster.addEffect(MobEffectInstance(MobEffects.NAUSEA, 100, 0))
  }
}
