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
    data class Done(
        val metrics: SpellMetrics.Metrics,
        val phi: Double,
        val driftProbability: Double,
        val driftTier: Drift.Tier,
        val misfired: Boolean,
        val runtime: SigilRuntime.CastResult,
        val manaSpent: Double,
        val manaLeft: Double,
        // Peak μ/tick rate reached during the cast (amortised over each burst's span) and the caster's
        // μ/tick cap; peakRate > manaCap means an overdraw strain (OverdrawDebuff) fired.
        val peakRate: Double,
        val manaCap: Double,
    ) : Report()
  }

  fun cast(sigil: CompiledSigil, ctx: SpellContext): Report {
    val metrics = SpellMetrics.compute(sigil)
    val theta = ctx.caster.getAttributeValue(ModAttributes.THETA)
    val maxMana = ctx.caster.getAttributeValue(ModAttributes.MANA_MAX)
    val tick = ctx.level.server.tickCount

    val phi = metrics.harmony(theta)
    val pDrift = SpellMetrics.driftProbability(phi)

    // rev 2 step 3: structural μ (perCast) is charged once up front; world-impact μ (perTarget) is
    // metered at fire time inside the runtime. No up-front affordability gate — a shortfall is blood-
    // paid, and an unaffordable charge kills the caster (the only refusal). Fold perCast into the same
    // tick meter so it counts toward this tick's μ/s strain alongside the runtime charges.
    val perCast = ManaPool.charge(ctx.caster, metrics.mana.perCast, maxMana, tick)
    if (perCast.lethal)
        return done(metrics, phi, pDrift, Drift.Tier.NONE, false,
            SigilRuntime.CastResult.Suppressed("blood cost exceeded life"), ctx, maxMana, tick)
    ctx.meter.spend += metrics.mana.perCast
    ctx.meter.total += metrics.mana.perCast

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

    return done(metrics, phi, pDrift, tier, misfired, runtime, ctx, maxMana, tick)
  }

  private fun done(
      metrics: SpellMetrics.Metrics,
      phi: Double,
      pDrift: Double,
      tier: Drift.Tier,
      misfired: Boolean,
      runtime: SigilRuntime.CastResult,
      ctx: SpellContext,
      maxMana: Double,
      tick: Int,
  ) =
      Report.Done(
          metrics = metrics,
          phi = phi,
          driftProbability = pDrift,
          driftTier = tier,
          misfired = misfired,
          runtime = runtime,
          // Total μ charged in the synchronous portion (a staggered tail meters further charges on
          // later ticks, after this snapshot). manaLeft is the reserve now; blood paid is not shown.
          manaSpent = ctx.meter.total,
          manaLeft = ManaPool.current(ctx.caster, maxMana, tick),
          peakRate = ctx.meter.peakRate,
          manaCap = ctx.caster.getAttributeValue(ModAttributes.MANA_RATE),
      )

  private fun applyCasterDebuff(ctx: SpellContext) {
    ctx.caster.addEffect(MobEffectInstance(MobEffects.WEAKNESS, 200, 0))
    ctx.caster.addEffect(MobEffectInstance(MobEffects.NAUSEA, 100, 0))
  }
}
