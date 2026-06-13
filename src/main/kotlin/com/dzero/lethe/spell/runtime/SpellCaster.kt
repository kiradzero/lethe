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
    // Charge the real cube size, not the editor's pessimistic cap: dry-run the value layer to resolve
    // runtime-sized generators, then price at that count (null → no such generator, static is exact).
    val resolvedN = SigilRuntime.resolveListCardinality(sigil, ctx)
    val metrics =
        resolvedN?.let { SpellMetrics.computeAt(sigil, it.toDouble()) } ?: SpellMetrics.compute(sigil)
    val theta = ctx.caster.getAttributeValue(ModAttributes.THETA)
    val maxMana = ctx.caster.getAttributeValue(ModAttributes.MANA_MAX)
    val tick = ctx.level.server.tickCount

    val phi = metrics.harmony(theta)
    val pDrift = SpellMetrics.driftProbability(phi)

    if (!ManaPool.spend(ctx.caster, metrics.totalMana, maxMana, tick))
        return Report.NotEnoughMana(ManaPool.current(ctx.caster, maxMana, tick), metrics.totalMana)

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
        manaSpent = metrics.totalMana,
        manaLeft = ManaPool.current(ctx.caster, maxMana, tick),
    )
  }

  private fun applyCasterDebuff(ctx: SpellContext) {
    ctx.caster.addEffect(MobEffectInstance(MobEffects.WEAKNESS, 200, 0))
    ctx.caster.addEffect(MobEffectInstance(MobEffects.NAUSEA, 100, 0))
  }
}
