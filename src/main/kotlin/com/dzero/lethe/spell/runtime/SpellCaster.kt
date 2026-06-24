package com.dzero.lethe.spell.runtime

import com.dzero.lethe.spell.compiler.CompiledSigil

// Cast orchestration: runtime execution + final report. Mana, throughput pressure, drift and overdraw
// are all metered per tick inside the runtime now; this keeps SigilRuntime the executor and
// SpellCommands a thin frontend, and assembles the final report from the live meter when the whole cast
// finishes. (Static metrics — the editor/submission throughput estimate — are NOT computed here: the
// cast reads only the live meter, so a per-tick tablet pays no SpellMetrics.compute walk per fire.)
object SpellCaster {

  sealed class Report {
    data class Done(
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
    val maxMana = ctx.source.manaMax
    val tick = ctx.level.server.tickCount

    // Run on a context carrying the spell's gambit bindings — completion/feedback must key off THIS
    // object, since it (not the caller's) is what schedules parked segments. copy() shares the meter and
    // the feedback sink by reference; SigilRuntime.execute no longer re-copies.
    val rc =
        if (sigil.bindings.isEmpty()) ctx
        else ctx.copy(bindings = sigil.bindings, loopLocal = sigil.loopLocal)

    var outcome: SigilRuntime.CastResult = SigilRuntime.CastResult.Cast

    // Deferred feedback: built from the LIVE meter when the whole cast finishes — immediately for a
    // synchronous cast (signalIfIdle below), or from the scheduler once the last delayed/staggered
    // segment drains. outcome is captured by reference and read at fire time.
    rc.onComplete = { c ->
      c.feedback?.invoke(CastFeedback.report(done(outcome, c, maxMana, c.level.server.tickCount)))
    }

    // No affordability gate or up-front charge — all μ (functional + per-target) is metered per tick in
    // the runtime, a shortfall is blood-paid, and an unaffordable charge kills the caster (the only
    // refusal). Drift/overdraw are throughput-pressure consequences, also per tick.
    outcome = SigilRuntime.execute(sigil, rc)
    // Fires onComplete now if nothing parked; a delayed/staggered cast defers it to the scheduler.
    SpellScheduler.signalIfIdle(rc)
    return done(outcome, rc, maxMana, tick)
  }

  /**
   * Lightweight cast for a reused context (docs/cast-performance.md §L3): [ctx] already carries the
   * spell's bindings/loopLocal and is reset+reused across fires by the caller (a casting tablet), so
   * there is **no** per-fire context copy, no `onComplete` lambda, and no [Report] — it returns the μ
   * spent straight from the live meter. The caller must ensure no parked segment still references [ctx]
   * ([SpellScheduler.hasPending]) before reusing it. Drift/overdraw/blood are still metered per tick
   * inside the runtime exactly as in [cast]; only the report scaffolding is skipped.
   */
  fun castReused(sigil: CompiledSigil, ctx: SpellContext): Double {
    SigilRuntime.execute(sigil, ctx)
    // Marks the cast done when nothing parked (a synchronous tablet cast); a time-spread one defers to
    // the scheduler. onComplete is null on a tablet ctx, so this only flips the done flag.
    SpellScheduler.signalIfIdle(ctx)
    return ctx.meter.total
  }

  private fun done(
      runtime: SigilRuntime.CastResult,
      ctx: SpellContext,
      maxMana: Double,
      tick: Int,
  ) =
      Report.Done(
          runtime = runtime,
          manaSpent = ctx.meter.total,
          manaLeft = ctx.source.currentMana(tick),
          peakRate = ctx.meter.peakRate,
          manaCap = ctx.source.manaRate,
          peakPressure = ctx.meter.peakPressure,
          blood = ctx.meter.blood,
          strains = ctx.meter.strains,
          drifts = ctx.meter.drifts,
      )
}
