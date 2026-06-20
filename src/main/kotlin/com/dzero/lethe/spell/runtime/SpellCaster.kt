package com.dzero.lethe.spell.runtime

import com.dzero.lethe.spell.attribute.ModAttributes
import com.dzero.lethe.spell.compiler.CompiledSigil
import com.dzero.lethe.spell.metrics.SpellMetrics

// Cast orchestration: metrics → runtime execution. Mana, throughput pressure, drift and overdraw are all
// metered per tick inside the runtime now; this keeps SigilRuntime the executor and SpellCommands a thin
// frontend, and assembles the final report from the live meter when the whole cast finishes.
object SpellCaster {

  sealed class Report {
    data class Done(
        val metrics: SpellMetrics.Metrics,
        val runtime: SigilRuntime.CastResult,
        val manaSpent: Double,
        val manaLeft: Double,
        // Peak per-tick μ/tick throughput reached during the cast and the caster's μ/tick cap;
        // peakPressure = peakRate/cap (the redline ratio). peakRate > manaCap means overdraw fired.
        val peakRate: Double,
        val manaCap: Double,
        val peakPressure: Double,
        // HP-paid μ (reserve ran dry), the number of over-cap ticks (each fired an OverdrawDebuff), and
        // the number of ticks whose magnitude drifted — populated at completion (delayed/staggered tail
        // included).
        val blood: Double,
        val strains: Int,
        val drifts: Int,
    ) : Report()
  }

  fun cast(sigil: CompiledSigil, ctx: SpellContext): Report {
    val metrics = SpellMetrics.compute(sigil)
    val maxMana = ctx.caster.getAttributeValue(ModAttributes.MANA_MAX)
    val tick = ctx.level.server.tickCount

    // Run on a context carrying the spell's gambit bindings — completion/feedback must key off THIS
    // object, since it (not the caller's) is what schedules parked segments. copy() shares the meter and
    // the feedback sink by reference; SigilRuntime.execute no longer re-copies.
    val rc = if (sigil.bindings.isEmpty()) ctx else ctx.copy(bindings = sigil.bindings)

    var outcome: SigilRuntime.CastResult = SigilRuntime.CastResult.Cast

    // Deferred feedback: built from the LIVE meter when the whole cast finishes — immediately for a
    // synchronous cast (signalIfIdle below), or from the scheduler once the last delayed/staggered
    // segment drains. outcome is captured by reference and read at fire time.
    rc.onComplete = { c ->
      c.feedback?.invoke(CastFeedback.report(done(metrics, outcome, c, maxMana, c.level.server.tickCount)))
    }

    // No affordability gate or up-front charge — all μ (functional + per-target) is metered per tick in
    // the runtime, a shortfall is blood-paid, and an unaffordable charge kills the caster (the only
    // refusal). Drift/overdraw are throughput-pressure consequences, also per tick.
    outcome = SigilRuntime.execute(sigil, rc)
    // Fires onComplete now if nothing parked; a delayed/staggered cast defers it to the scheduler.
    SpellScheduler.signalIfIdle(rc)
    return done(metrics, outcome, rc, maxMana, tick)
  }

  private fun done(
      metrics: SpellMetrics.Metrics,
      runtime: SigilRuntime.CastResult,
      ctx: SpellContext,
      maxMana: Double,
      tick: Int,
  ) =
      Report.Done(
          metrics = metrics,
          runtime = runtime,
          manaSpent = ctx.meter.total,
          manaLeft = ManaPool.current(ctx.caster, maxMana, tick),
          peakRate = ctx.meter.peakRate,
          manaCap = ctx.caster.getAttributeValue(ModAttributes.MANA_RATE),
          peakPressure = ctx.meter.peakPressure,
          blood = ctx.meter.blood,
          strains = ctx.meter.strains,
          drifts = ctx.meter.drifts,
      )
}
