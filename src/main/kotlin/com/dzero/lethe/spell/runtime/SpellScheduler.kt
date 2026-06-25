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

  private class Pending(
      val fireAtTick: Long,
      // The saved continuation IS the DriveState; resuming = stage (+ commit) it. Stored directly so the
      // core can pull it and STAGE it (takeDueStaged) for the overdraw budget (A3).
      val st: SigilRuntime.DriveState,
      // A core-driven (altar tablet) segment is pulled by its core's tick, not auto-resumed here — so its
      // μ enters the per-tick subsystem budget (R2/A3).
      val coreDriven: Boolean,
  ) {
    val ctx: SpellContext
      get() = st.ctx
  }

  private val pending = mutableListOf<Pending>()

  fun initialize() {
    ServerTickEvents.END_SERVER_TICK.register { server -> tick(server) }
  }

  /** Park the continuation [st] until [delayTicks] (clamped ≥ 0) have elapsed from now. */
  internal fun schedule(st: SigilRuntime.DriveState, delayTicks: Long) {
    val fireAt = st.ctx.level.server.tickCount.toLong() + delayTicks.coerceAtLeast(0L)
    pending += Pending(fireAt, st, st.ctx.source.coreDriven)
  }

  private fun tick(server: MinecraftServer) {
    if (pending.isEmpty()) return
    val now = server.tickCount.toLong()
    // Snapshot the due entries and drop them before resuming: a resume may schedule the next segment,
    // and we must not re-fire or concurrently mutate what we are iterating. Core-driven (altar tablet)
    // segments are skipped here — their governing core pulls them in its own tick (resumeDue) so their
    // μ enters the per-tick subsystem budget (R2); only entity casts auto-resume.
    val due = pending.filter { it.fireAtTick <= now && !it.coreDriven }
    if (due.isEmpty()) return
    pending.removeAll(due.toSet())
    for (p in due) {
      if (casterValid(p.ctx)) SigilRuntime.castInline(p.st)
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

  /**
   * Drop every parked segment owned by [owner] (an altar core) — used when the owner is removed, goes
   * inactive, or halts its subsystem, so its tablets' in-flight casts terminate. A pure in-memory walk of
   * the queue (no world access), so unlike a member scan it is safe to call from a block-entity lifecycle
   * callback (setRemoved / chunk unload).
   */
  fun cancelForOwner(owner: Any) {
    pending.removeAll { it.ctx.source.scheduleOwner === owner }
  }

  /**
   * Pull-API for the altar core (R2/A3): take [ctx]'s due parked segment and STAGE it (plan, no commit) so
   * the core can sum it into the per-tick overdraw budget before anything spends. At most one segment is
   * parked per ctx in this VM; this removes it from the queue and returns a [SigilRuntime.StagedCast] the
   * core then [commit]s or [discard]s. A not-yet-due (or absent) segment yields null. Completion (when a
   * commit leaves nothing parked) is fired by [SigilRuntime.StagedCast.commit] → [signalIfIdle].
   */
  fun takeDueStaged(ctx: SpellContext): SigilRuntime.StagedCast? {
    val now = ctx.level.server.tickCount.toLong()
    val p = pending.firstOrNull { it.ctx === ctx && it.fireAtTick <= now } ?: return null
    pending.remove(p)
    return SigilRuntime.stageResume(p.st)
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
