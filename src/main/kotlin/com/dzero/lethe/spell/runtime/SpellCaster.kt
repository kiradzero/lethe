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
        // HP-paid μ (reserve ran dry) and the number of over-cap bursts (each fired an OverdrawDebuff)
        // across the WHOLE cast — populated at completion, so a delayed/staggered tail is included.
        val blood: Double,
        val strains: Int,
    ) : Report()
  }

  fun cast(sigil: CompiledSigil, ctx: SpellContext): Report {
    val metrics = SpellMetrics.compute(sigil)
    val theta = ctx.caster.getAttributeValue(ModAttributes.THETA)
    val maxMana = ctx.caster.getAttributeValue(ModAttributes.MANA_MAX)
    val tick = ctx.level.server.tickCount

    val phi = metrics.harmony(theta)
    val pDrift = SpellMetrics.driftProbability(phi)

    // Run on a context carrying the spell's gambit bindings — completion/feedback must key off THIS
    // object, since it (not the caller's) is what schedules parked segments. copy() shares the meter and
    // the feedback sink by reference; SigilRuntime.execute no longer re-copies.
    val rc = if (sigil.bindings.isEmpty()) ctx else ctx.copy(bindings = sigil.bindings)

    var tier = Drift.Tier.NONE
    var misfired = false
    var outcome: SigilRuntime.CastResult = SigilRuntime.CastResult.Cast

    // Deferred debug feedback: built from the LIVE meter when the whole cast finishes — immediately for a
    // synchronous cast (signalIfIdle below), or from the scheduler once the last delayed/staggered
    // segment drains. tier/misfired/outcome are captured by reference and read at fire time.
    rc.onComplete = { c ->
      c.feedback?.invoke(
          CastFeedback.report(
              done(metrics, phi, pDrift, tier, misfired, outcome, c, maxMana, c.level.server.tickCount)
          )
      )
    }

    // rev 2 step 3: structural μ (perCast) is charged once up front; world-impact μ is metered at fire
    // time inside the runtime. No affordability gate — a shortfall is blood-paid, and an unaffordable
    // charge kills the caster (the only refusal).
    val perCast = ManaPool.charge(rc.caster, metrics.mana.perCast, maxMana, tick)
    rc.meter.blood += perCast.bloodPaid
    if (perCast.lethal) {
      outcome = SigilRuntime.CastResult.Suppressed("blood cost exceeded life")
      SpellScheduler.signalIfIdle(rc)
      return done(metrics, phi, pDrift, tier, misfired, outcome, rc, maxMana, tick)
    }
    rc.meter.spend += metrics.mana.perCast
    rc.meter.total += metrics.mana.perCast

    val rng = rc.caster.random
    var toCast = sigil
    if (rng.nextDouble() < pDrift) {
      tier = Drift.tierFor(phi)
      val drift = Drift.apply(sigil, tier, rng)
      misfired = drift.misfired
      toCast = drift.sigil
      if (drift.casterDebuff) applyCasterDebuff(rc)
    }

    outcome =
        if (misfired) SigilRuntime.CastResult.Suppressed("misfire (drift)")
        else SigilRuntime.execute(toCast, rc)
    // Fires onComplete now if nothing parked; a delayed/staggered cast defers it to the scheduler.
    SpellScheduler.signalIfIdle(rc)
    return done(metrics, phi, pDrift, tier, misfired, outcome, rc, maxMana, tick)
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
          manaSpent = ctx.meter.total,
          manaLeft = ManaPool.current(ctx.caster, maxMana, tick),
          peakRate = ctx.meter.peakRate,
          manaCap = ctx.caster.getAttributeValue(ModAttributes.MANA_RATE),
          blood = ctx.meter.blood,
          strains = ctx.meter.strains,
      )

  private fun applyCasterDebuff(ctx: SpellContext) {
    ctx.caster.addEffect(MobEffectInstance(MobEffects.WEAKNESS, 200, 0))
    ctx.caster.addEffect(MobEffectInstance(MobEffects.NAUSEA, 100, 0))
  }
}
