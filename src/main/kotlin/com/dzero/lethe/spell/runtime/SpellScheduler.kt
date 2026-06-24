package com.dzero.lethe.spell.runtime

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import net.minecraft.server.MinecraftServer

// Resumes delayed spell execution. A timer glyph splits a cast into segments; the first runs inline
// and each remaining segment is parked here until its tick arrives, then handed back to the runtime.
//
// In-memory only (transient, like ManaPool): a server restart drops pending delays. Keyed by the
// monotonic server.tickCount the same way SpellCaster reads it. All access is on the server thread
// (casts + END_SERVER_TICK), so no synchronization is needed.
object SpellScheduler {

  private class Pending(val fireAtTick: Long, val ctx: SpellContext, val resume: () -> Unit)

  private val pending = mutableListOf<Pending>()

  fun initialize() {
    ServerTickEvents.END_SERVER_TICK.register { server -> tick(server) }
  }

  /** Park [resume] until [delayTicks] (clamped ≥ 0) have elapsed from now. */
  fun schedule(ctx: SpellContext, delayTicks: Long, resume: () -> Unit) {
    val fireAt = ctx.level.server.tickCount.toLong() + delayTicks.coerceAtLeast(0L)
    pending += Pending(fireAt, ctx, resume)
  }

  private fun tick(server: MinecraftServer) {
    if (pending.isEmpty()) return
    val now = server.tickCount.toLong()
    // Snapshot the due entries and drop them before resuming: a resume may schedule the next segment,
    // and we must not re-fire or concurrently mutate what we are iterating.
    val due = pending.filter { it.fireAtTick <= now }
    if (due.isEmpty()) return
    pending.removeAll(due.toSet())
    for (p in due) {
      if (casterValid(p.ctx)) p.resume()
      // The cast is complete once a resumed segment leaves nothing parked for this context (it didn't
      // schedule a follow-up): fire the deferred feedback. Also fires when the caster was invalidated
      // (resume skipped) — the cast is over either way.
      signalIfIdle(p.ctx)
    }
  }

  /** Drop every parked segment for [ctx] — a `break` terminated the cast, so nothing should resume. */
  fun cancel(ctx: SpellContext) {
    pending.removeAll { it.ctx === ctx }
  }

  /** True while a parked segment for [ctx] is still scheduled. A reused context (a casting tablet's)
   *  must not be reset/recast until this is false — a parked cast owns its context until it drains
   *  (docs/cast-performance.md §L3). */
  fun hasPending(ctx: SpellContext): Boolean = pending.any { it.ctx === ctx }

  /** Fire [SpellContext.onComplete] once, when no parked segment remains for [ctx]. */
  fun signalIfIdle(ctx: SpellContext) {
    if (ctx.meter.done || pending.any { it.ctx === ctx }) return
    ctx.meter.done = true
    ctx.onComplete?.invoke(ctx)
  }

  // Abort-on-interruption: a parked segment is dropped if the caster died, despawned, or left the
  // dimension the spell was cast in (mana was already spent up front).
  private fun casterValid(ctx: SpellContext): Boolean {
    // No entity (a tablet): validity is the source's own liveness — there is nothing to despawn or
    // change dimension. With an entity, keep the original "alive and still in this dimension" check.
    val e = ctx.source.entity ?: return ctx.source.alive
    return e.isAlive && e.level() === ctx.level
  }
}
