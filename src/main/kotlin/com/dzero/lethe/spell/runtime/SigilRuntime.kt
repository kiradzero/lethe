package com.dzero.lethe.spell.runtime

import com.dzero.lethe.config.ModConfig
import com.dzero.lethe.spell.compiler.BindingId
import com.dzero.lethe.spell.compiler.CompiledEffect
import com.dzero.lethe.spell.compiler.CompiledSigil
import com.dzero.lethe.spell.compiler.Expr
import com.dzero.lethe.spell.compiler.Step
import com.dzero.lethe.spell.glyph.GlyphDef
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.glyph.ValueType
import com.dzero.lethe.spell.mana.CostClass
import com.dzero.lethe.spell.mana.Faction
import com.dzero.lethe.spell.mana.SourceResolver
import com.dzero.lethe.spell.metrics.SpellMetrics
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.projectile.ProjectileUtil
import net.minecraft.world.entity.projectile.arrow.Arrow
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.BonemealableBlock
import net.minecraft.world.level.block.LevelEvent
import net.minecraft.world.level.block.LiquidBlock
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3
import net.minecraft.world.phys.shapes.CollisionContext
import kotlin.math.abs

// Effect behaviour, one lambda per glyph, split by target shape (entity vs world position). The
// runtime dispatches through [SigilRuntime.entityEffects]/[blockEffects] keyed by the typed GlyphDef
// — no string ids. Adding an effect glyph = its GlyphDef (glyph layer) + one table entry here.
private typealias EffectOnEntity = (CompiledEffect, Entity, SpellContext) -> Unit

private typealias EffectOnPos = (CompiledEffect, Vec3, SpellContext) -> Unit

object SigilRuntime {
  // Max ray length for get_ray_block, in blocks. Generous so a spell can reach across a vista.
  private const val RAY_BLOCK_REACH = 64.0

  // Tolerance for == / != on floating-point operands.
  private const val EPSILON = 1e-9

  sealed class CastResult {
    object Cast : CastResult()

    data class Suppressed(val reason: String) : CastResult()
  }

  // Control-flow signal thrown when evaluation reaches the `continue` sentinel (Expr.Skip): it unwinds
  // through the recursive evaluators up to applyStep, which abandons the effect. Stack trace disabled —
  // it is pure control flow, never logged.
  private object SkipEffect : RuntimeException(null, null, false, false)

  // Thrown when evaluation reaches a `break` sentinel (Expr.Skip with abort = true): it unwinds past
  // the per-effect SkipEffect catch up to the driver's single catch, which drops the continuation and
  // ends the cast.
  private object AbortCast : RuntimeException(null, null, false, false)

  fun execute(sigil: CompiledSigil, ctx: SpellContext): CastResult {
    // [ctx] already carries the spell's Gambit bindings (SpellCaster prepared it) — completion/feedback
    // must key off this same object, so we do NOT re-copy here. Casting runs on the continuation-frame
    // VM (docs/for-each.md §4c) — the sole engine.
    return executeVm(sigil, ctx)
  }

  // One resolved effect for a tick: [functionalCost] (its branch's calc cost, charged once when the tick
  // fires) and one [TargetFire] per resolved target. [cost] is the target's perTarget μ (×resist),
  // evaluated lazily so a deferred element reads its live magnitude at fire time; [apply] fires it with
  // the tick's drift [factor] folded into the effect's direct magnitude. [preferredAspect] selects the
  // §5 EFFECT ladder this perTarget cost resolves down (docs/mana-economy.md) — its source glyph's aspect.
  private class TargetFire(
      val cost: () -> Double,
      val preferredAspect: Faction?,
      val apply: (Double) -> Unit,
  )

  private class TickUnit(val functionalCost: Double, val targets: List<TargetFire>) {
    val hasTargets: Boolean
      get() = targets.isNotEmpty()
  }

  // ── Continuation-frame VM (docs/for-each.md §4c) ─────────────────────────────
  // The sole cast engine: ONE driver over an ArrayDeque<Frame> continuation. The root cast and every
  // for_each body are Frame.Ring (one code path); Frame.Loop is the only iteration-aware frame. Supports
  // mid-body delay (a timer between body steps) and nested for_each — the continuation handles both for
  // free. Time-spreading inside a loop is a body `timer` parking its body Ring. Reuses planEffect/fireTick.
  internal sealed interface Frame {
    // A cursor into a step list — root cast AND every loop body (one code path). [element] (loop bodies
    // in in-place mode) is re-asserted as the current target/pos on each visit, so innermost `each`
    // survives a park or a nested inner loop clobbering the shared ctx; null for the root ring and
    // copy-mode bodies (whose ctx already carries the element).
    // [elementIndex] is the loop cursor of [element] (−1 for the root ring / copy-mode bodies); it is
    // re-asserted as ctx.currentIndex alongside the element on each visit (in-place mode).
    class Ring(
        val steps: List<Step>,
        var index: Int,
        val ctx: SpellContext,
        val element: Any?,
        val elementIndex: Int,
    ) : Frame

    // The one iteration-aware frame: spawns a body Ring per element; restores currentTarget/Pos/Index on
    // pop (the pre-loop values, so an enclosing loop's element survives this loop running on a shared ctx).
    class Loop(
        val elements: List<Any>,
        var cursor: Int,
        val body: List<Step>,
        val ctx: SpellContext,
        val needsPerElementCtx: Boolean,
        val savedTarget: Entity?,
        val savedPos: Vec3?,
        val savedIndex: Int,
    ) : Frame
  }

  // The captured continuation: the deque plus cross-segment flags. ONLY this survives a park — the open
  // tick is local to each drive() call (flushed at every park, so each resume starts with an empty one).
  internal class DriveState(val cont: ArrayDeque<Frame>, val ctx: SpellContext) {
    var anyTarget = false
    var parked = false
  }

  // One staged tick: planned (R1 planTick) but NOT yet charged/applied. [parkTicks] non-null ⇒ after the
  // commit, park that many ticks for the next segment; null ⇒ the cast drained (no more work). The altar
  // core stages every member, sums [TickPlan.throughput], decides the overdraw budget, then commits the
  // survivors or discards them on halt — measure-then-spend, all-or-none (docs/cast-performance.md §A3).
  internal class StagedTick(val plan: TickPlan, val span: Long, val parkTicks: Long?)

  /**
   * A member tablet's staged cast tick handed to the altar core (A3): its [throughput] feeds the per-tick
   * overdraw budget; [commit] charges + applies it (and parks the next segment), [discard] drops it
   * unspent — a halt wiped this tick, so the in-flight "RAM" is lost and the stored spell restarts later.
   */
  class StagedCast internal constructor(private val st: DriveState, private val staged: StagedTick?) {
    /** This tick's planned μ (0 if the cast produced no tick). */
    val throughput: Double
      get() = staged?.plan?.throughput ?: 0.0

    /** Whether the cast resolved at least one target — drives the tablet's idle/STALLED readout. */
    val producedTargets: Boolean
      get() = st.anyTarget

    /** μ accumulated on the cast's meter (read after [commit] for the readout). */
    val spent: Double
      get() = st.ctx.meter.total

    fun commit() {
      staged?.let { commitStaged(st, it) }
      SpellScheduler.signalIfIdle(st.ctx)
    }

    fun discard() {
      // Halt: drop the planned tick unspent and wipe any still-parked continuation of this ctx (RAM lost).
      SpellScheduler.cancel(st.ctx)
    }
  }

  private fun executeVm(sigil: CompiledSigil, ctx: SpellContext): CastResult {
    val st = newDrive(sigil, ctx)
    castInline(st)
    return if (st.parked || st.anyTarget) CastResult.Cast
    else CastResult.Suppressed("no valid targets in range")
  }

  private fun newDrive(sigil: CompiledSigil, ctx: SpellContext): DriveState {
    val st = DriveState(ArrayDeque(), ctx)
    st.cont.addLast(Frame.Ring(sigil.steps, 0, ctx, null, -1))
    return st
  }

  /** Stages one FRESH cast tick for an altar tablet (planned, not committed) — the core sums member
   *  throughputs, decides the overdraw budget, then commits or discards (docs/cast-performance.md §A3). */
  fun stageFresh(sigil: CompiledSigil, ctx: SpellContext): StagedCast {
    val st = newDrive(sigil, ctx)
    return StagedCast(st, stageTick(st))
  }

  /** Stages the next tick of an already-parked continuation (a tablet's time-spread segment, pulled from
   *  the scheduler) — planned, not committed. */
  internal fun stageResume(st: DriveState): StagedCast = StagedCast(st, stageTick(st))

  // Walks the continuation to the next tick boundary (a parking Delay, or the deque draining), building
  // and PLANNING (R1 planTick) that tick — but NOT charging/applying it. Returns the StagedTick to commit,
  // or null when a `break` (AbortCast) aborted (the continuation is cleared + cancelled here). Splitting
  // the old single-pass driver into stage (measure) + commitStaged (spend) is what lets the altar core
  // budget a whole subsystem's tick before any member spends (§A3); the entity path (castInline) calls
  // both back-to-back, unchanged. `continue` stays local; span is always 1 (the period path is gone).
  private fun stageTick(st: DriveState): StagedTick? {
    val cont = st.cont
    val ctx = st.ctx
    st.parked = false
    val tick = ArrayList<TickUnit>()
    try {
      while (cont.isNotEmpty()) {
        when (val f = cont.last()) {
          is Frame.Ring -> {
            if (f.element != null) bindElement(f.ctx, f.element, f.elementIndex)
            if (f.index >= f.steps.size) {
              cont.removeLast()
              continue
            }
            val step = f.steps[f.index]
            f.index++
            when (step) {
              is Step.Effect ->
                  planEffect(step.effect, f.ctx).let {
                    tick += it
                    if (it.hasTargets) st.anyTarget = true
                  }
              is Step.Hold -> {
                tick += TickUnit(step.functionalCost, emptyList())
                forceValue(step.value, f.ctx)
              }
              is Step.ForEach -> pushLoop(step, f.ctx, cont)
              is Step.Delay -> {
                val ticks = evalNumber(step.ticks, f.ctx).toLong().coerceAtLeast(0L)
                // Park on any positive delay — INCLUDING a trailing one (nothing after it): for a
                // repeating caster (an altar tablet) the trailing delay is the inter-cast cooldown, and
                // the parked cast blocks re-fire until it elapses. A 0-tick delay only parks mid-spell
                // (to keep its burst-split there); a trailing 0-tick delay is a true no-op.
                if (ticks > 0L || hasMoreWork(cont)) {
                  st.parked = true
                  return StagedTick(planTick(tick, ctx), 1L, ticks) // boundary: caller commits, then parks
                }
              }
              is Step.Record -> {}
            }
          }
          is Frame.Loop -> stepLoop(f, cont)
        }
      }
      return StagedTick(planTick(tick, ctx), 1L, null) // drained: caller commits, then completes
    } catch (_: AbortCast) {
      cont.clear()
      SpellScheduler.cancel(ctx)
      return null
    }
  }

  // Commits a staged tick: charge + apply (skipped when the tick is empty, matching the old fireTick
  // early-out), then park the next segment if the boundary was a Delay.
  private fun commitStaged(st: DriveState, staged: StagedTick) {
    if (staged.plan.units.isNotEmpty()) commitTick(staged.plan, staged.span, st.ctx)
    staged.parkTicks?.let { park(st, it) }
  }

  // The non-altar path (player/mob cast + the scheduler's auto-resume): stage one tick and commit it
  // immediately, with no budget arbitration — identical to the old single-pass driver.
  internal fun castInline(st: DriveState) {
    val staged = stageTick(st) ?: return // a `break` aborted (continuation already cleared + cancelled)
    commitStaged(st, staged)
  }

  // Whether anything would still run after the current step — gates only the 0-tick delay (a positive
  // delay always parks, even trailing, as the repeating-cast cooldown).
  private fun hasMoreWork(cont: ArrayDeque<Frame>): Boolean =
      cont.any { f ->
        when (f) {
          is Frame.Ring -> f.index < f.steps.size
          is Frame.Loop -> f.cursor < f.elements.size
        }
      }

  // Pushes a Frame.Loop for a for_each: resolves the source list, then the loop spawns one body Ring per
  // element. Time-spreading is a body `timer` (parks the body Ring), not a loop parameter.
  private fun pushLoop(step: Step.ForEach, ctx: SpellContext, cont: ArrayDeque<Frame>) {
    val elements: List<Any> =
        try {
          if (step.source.type == ValueType.LIST_VEC3) evalVec3List(step.source, ctx)
          else evalEntities(step.source, ctx)
        } catch (_: SkipEffect) {
          emptyList()
        }
    cont.addLast(
        Frame.Loop(
            elements,
            0,
            step.body,
            ctx,
            step.needsPerElementCtx,
            ctx.currentTarget,
            ctx.currentPos,
            ctx.currentIndex,
        ))
  }

  // Advances a Frame.Loop by one element (spawning its body Ring) or pops it when exhausted (restoring
  // the pre-loop currentTarget/Pos). Elements run sequentially: the loop advances only when a body Ring
  // pops, so a body `timer` parks element i before element i+1 begins.
  private fun stepLoop(f: Frame.Loop, cont: ArrayDeque<Frame>) {
    if (f.cursor >= f.elements.size) {
      f.ctx.currentTarget = f.savedTarget
      f.ctx.currentPos = f.savedPos
      f.ctx.currentIndex = f.savedIndex
      cont.removeLast()
      return
    }
    val idx = f.cursor
    val el = f.elements[idx]
    f.cursor++
    val bodyCtx = if (f.needsPerElementCtx) f.ctx.copyForElement(el, idx) else f.ctx
    val element = if (f.needsPerElementCtx) null else el
    cont.addLast(Frame.Ring(f.body, 0, bodyCtx, element, if (f.needsPerElementCtx) -1 else idx))
  }

  // Parks the continuation for [ticks]: the DriveState (held by the scheduler) IS the saved continuation.
  // Entity casts auto-resume in END_SERVER_TICK; a tablet's are pulled by its core's tick (R2/A3). Skipped
  // if the source died, exactly as the flat tails gate on alive.
  private fun park(st: DriveState, ticks: Long) {
    st.parked = true
    if (st.ctx.source.alive) SpellScheduler.schedule(st, ticks)
  }

  // Resolves one effect's targets ONCE for the current tick (so the shared list budget is spent once),
  // returning a TickUnit of per-target fire closures. The functional (calc) cost is always carried —
  // resolving the target tree already ran its accessors/selectors and any world query, so an empty set
  // or a `continue` that abandoned the targets still pays for that work (charged per-execution, not
  // per-existence). A `break` (AbortCast) propagates to the driver's catch.
  private fun planEffect(effect: CompiledEffect, ctx: SpellContext): TickUnit {
    val fc = effect.functionalCost
    return try {
      // Dispatch by the glyph's domain, not the target expr's type: with `each` (⊤) the target type is
      // ANY, so it can't pick entity vs position — but every effect glyph lives in exactly one of the
      // entity/block tables, which IS its domain. A mistargeted `each` (entity glyph in a position loop
      // or vice-versa) then resolves to an empty/ZERO target and no-ops, as a mistarget always has.
      if (effect.glyph in entityEffects) {
        TickUnit(
            fc,
            evalEntities(effect.target, ctx).map { e ->
              val resist = MagicResist.entity(e, ctx.source.entity)
              // Bind `e` as the current target so the effect's value args can read it via `each`
              // (get_entity_velocity(each) etc.). Set right before each cost/apply, since the closures
              // run later in fireTick and a single shared holder is reused across targets.
              TargetFire(
                  {
                    ctx.currentTarget = e
                    manaPerTarget(effect, ctx) * resist
                  },
                  effect.glyph.preferredAspect) { f ->
                    ctx.currentTarget = e
                    applyEffect(Drift.scaleEffect(effect, f), e, ctx)
                  }
            },
        )
      } else {
        TickUnit(
            fc,
            resolvePositions(effect.target, ctx).map { pos ->
              val resist = blockResist(effect, ctx, pos)
              TargetFire({ manaPerTarget(effect, ctx) * resist }, effect.glyph.preferredAspect) { f ->
                applyBlockEffect(Drift.scaleEffect(effect, f), pos, ctx)
              }
            },
        )
      }
    } catch (_: SkipEffect) {
      TickUnit(fc, emptyList())
    }
  }

  // The resolved, ready-to-commit result of planning one tick (docs/cast-performance.md §L4): the
  // post-ladder drained cost of each hit paired with its apply closure (grouped per unit with that
  // unit's functional drained), plus the tick's total [throughput] μ. Nothing has been charged or
  // applied yet — that is [commitTick]. The altar core sums member [throughput]s to budget a tick before
  // committing any of them; the entity/VM path plans then immediately commits ([fireTick]).
  internal class TickPlan(
      val throughput: Double,
      val units: List<Pair<Double, List<Pair<Double, (Double) -> Unit>>>>,
  )

  // Phase A — resolve every target's pre-commit cost (live magnitude + the §5 fallback ladder) and sum
  // the tick's throughput. World-side-effect-free: it only reads (and rebinds ctx.currentTarget inside
  // each cost closure) — no charge, no apply. A `continue` in a magnitude drops that one target.
  private fun planTick(units: List<TickUnit>, ctx: SpellContext): TickPlan {
    val out = ArrayList<Pair<Double, List<Pair<Double, (Double) -> Unit>>>>(units.size)
    var throughput = 0.0
    for (u in units) {
      val hits = ArrayList<Pair<Double, (Double) -> Unit>>(u.targets.size)
      for (tf in u.targets) {
        val nominal =
            try {
              tf.cost()
            } catch (_: SkipEffect) {
              continue
            }
        // §5 fallback ladder: an effect's perTarget cost (EFFECT class) resolves down its aspect to the
        // Chaos floor. Stage 1 balances are empty (Chaos-only pool), so this is the Chaos-premium drain.
        val drained =
            if (nominal.isFinite() && nominal > 0.0)
                SourceResolver.resolve(CostClass.EFFECT, tf.preferredAspect, nominal).totalDrained
            else nominal
        if (drained.isFinite() && drained > 0.0) throughput += drained
        hits += drained to tf.apply
      }
      // Functional (perCast) cost pays Chaos-first at 1:1 — identity in Stage 1, routed for Stage 3.
      val fcDrained =
          if (u.functionalCost.isFinite() && u.functionalCost > 0.0)
              SourceResolver.resolve(CostClass.FUNCTIONAL, null, u.functionalCost).totalDrained
          else u.functionalCost
      if (fcDrained.isFinite() && fcDrained > 0.0) throughput += fcDrained
      out += fcDrained to hits
    }
    return TickPlan(throughput, out)
  }

  // Phase B — derives pressure (throughput/span ÷ cap) from the planned [throughput], rolls drift ONCE
  // for the whole tick, folds magnitude + status-effect consequences from that single curve, then
  // charges + applies each unit. A `continue` deeper in a magnitude drops just that target; a `break`
  // propagates (AbortCast); a lethal/stalled charge ends the tick.
  private fun commitTick(tickPlan: TickPlan, span: Long, ctx: SpellContext) {
    val plan = tickPlan.units
    val throughput = tickPlan.throughput

    val cap = ctx.source.manaRate
    val perTick = throughput / span.coerceAtLeast(1L)
    val m = ctx.meter
    if (perTick > m.peakRate) m.peakRate = perTick
    val pressure = SpellMetrics.pressure(perTick, cap)
    if (pressure > m.peakPressure) m.peakPressure = pressure

    // One drift roll for the whole tick; the (cost-neutral) factor bends every effect this tick.
    val factor =
        if (ctx.source.random.nextDouble() < SpellMetrics.driftChance(pressure)) {
          m.drifts++
          Drift.factor(SpellMetrics.driftSeverity(pressure), ctx.source.random)
        } else 1.0

    // Escalating status-effect consequences (no instant kill) from the same curve. A tablet has no
    // entity to debuff — its overload penalties are an altar-level concern (a later subtask).
    if (perTick > cap) {
      m.strains++
      ctx.source.entity?.let { OverdrawDebuff.apply(it, perTick - cap) }
    }

    for ((functionalCost, hits) in plan) {
      if (!ctx.source.alive) return
      if (!chargeMetered(functionalCost, ctx)) return
      for ((cost, apply) in hits) {
        if (!ctx.source.alive) return
        if (!chargeMetered(cost, ctx)) return
        try {
          apply(factor)
        } catch (_: SkipEffect) {} // a `continue` deeper in the magnitude abandons just this target
      }
    }
  }

  // ── μ metering ──────────────────────────────────────────────────────────────
  // Charges [amount] μ against the caster (reserve, then blood) and folds it into the cast total.
  // Returns false if the charge could not be paid — either lethal (the entity caster is dead) or
  // stalled (a tablet's reserve ran dry; nothing was paid, no harm). In both cases the effect must NOT
  // fire and the cast-tick aborts. The per-tick rate/pressure (drift + overdraw) is handled in
  // [fireTick]; this only moves mana.
  private fun chargeMetered(amount: Double, ctx: SpellContext): Boolean {
    // A non-finite magnitude (e.g. pow producing NaN/∞) must never reach the pool — NaN slips past
    // `<= 0.0` and would poison the mana reserve / HP irrecoverably. Waive it.
    if (!amount.isFinite() || amount <= 0.0) return true
    val r = ctx.source.charge(amount, ctx.level.server.tickCount)
    ctx.meter.blood += r.bloodPaid
    if (r.lethal || r.stalled) return false // stalled paid nothing — don't fold it into the total
    ctx.meter.total += amount
    return true
  }

  // An effect's live mana per target: its glyph's cost evaluated at the first NUMBER arg's runtime
  // value (mirrors SpellMetrics.effectMagnitude but live). A `continue` here propagates out, abandoning
  // the effect (entity/block branches) or just this loop element — same as magnitude eval.
  private fun manaPerTarget(effect: CompiledEffect, ctx: SpellContext): Double {
    // add_entity_velocity has no scalar arg — its magnitude is the *length* of the velocity vector, so
    // a faster launch costs (super)linearly more. Everything else prices off its first NUMBER arg.
    val magnitude =
        if (effect.glyph === GlyphRegistry.ADD_ENTITY_VELOCITY)
            effect.args.firstOrNull { it.type == ValueType.VEC3 }?.let { evalVec3(it, ctx).length() }
        else effect.args.firstOrNull { it.type == ValueType.NUMBER }?.let { evalNumber(it, ctx) }
    return effect.glyph.mana.eval(magnitude)
  }

  // Block magic-resistance (rev 2 step 4) applies only to break_block — the one effect whose target IS
  // the block, so it pays the block's hardness (dirt cheap, obsidian dear). Other position effects (the
  // explosion AoE, place_water, remove_liquid) stay flat: pricing them by an unrelated anchor block's
  // hardness would tax an explosion-on-bedrock a fortune. The editor HUD prices this flat (resist=1) —
  // it can't know the runtime block, so a hard target costs more at cast than the estimate.
  private fun blockResist(effect: CompiledEffect, ctx: SpellContext, pos: Vec3): Double =
      if (effect.glyph === GlyphRegistry.EFFECT_BREAK_BLOCK)
          MagicResist.block(ctx.level, BlockPos.containing(pos))
      else 1.0

  // Resolves a position-effect's target slot to its (non-sentinel) block positions: a single VEC3, or
  // a LIST_VEC3 generator (cube) mapped to each block. ZERO is the ray-miss sentinel and is dropped.
  private fun resolvePositions(target: Expr, ctx: SpellContext): List<Vec3> =
      (if (target.type == ValueType.LIST_VEC3) evalVec3List(target, ctx)
          else listOf(evalVec3(target, ctx)))
          .filter { it != Vec3.ZERO }

  // Binds one for_each element onto [ctx] for the body's evaluation: an entity → currentTarget, a
  // position → currentPos, plus its loop [index] → currentIndex (domain-free). `each` (⊤) reads
  // whichever the consuming slot needs (docs/for-each.md §6).
  private fun bindElement(ctx: SpellContext, el: Any, index: Int) {
    when (el) {
      is Entity -> ctx.currentTarget = el
      is Vec3 -> ctx.currentPos = el
    }
    ctx.currentIndex = index
  }

  // A per-element ctx copy with a FRESH loopCache (isolated loop-local memo) and the element bound —
  // entity → currentTarget, position → currentPos, plus its loop [index] → currentIndex. Other holders
  // (cache/listBudget/meter/…) stay shared.
  private fun SpellContext.copyForElement(el: Any, index: Int): SpellContext =
      when (el) {
        is Entity -> copy(currentTarget = el, currentIndex = index, loopCache = mutableMapOf())
        is Vec3 -> copy(currentPos = el, currentIndex = index, loopCache = mutableMapOf())
        else -> copy(currentIndex = index, loopCache = mutableMapOf())
      }

  // Forces a held value to evaluate (so a Gambit snapshots at this step), discarding the result. A
  // `continue` inside it is swallowed — a no_effect anchor has nothing to abort.
  private fun forceValue(value: Expr, ctx: SpellContext) {
    try {
      when (value.type) {
        ValueType.NUMBER -> evalNumber(value, ctx)
        ValueType.VEC3 -> evalVec3(value, ctx)
        ValueType.LIST_VEC3 -> evalVec3List(value, ctx)
        ValueType.ENTITY,
        ValueType.LIST_ENTITY -> evalEntities(value, ctx)
        ValueType.BOOL -> evalBoolean(value, ctx)
        else -> {} // NONE / ANY / NEVER: nothing meaningful to compute
      }
    } catch (_: SkipEffect) {}
  }

  // ── Target resolution ────────────────────────────────────────────────────
  // Entity exprs are set-valued: self → [caster], get_raycast_entity → 0..1, area → entities in range.

  private fun evalEntities(expr: Expr, ctx: SpellContext): List<Entity> =
      when (expr) {
        is Expr.SummonArrow -> listOfNotNull(spawnArrow(expr, ctx))
        is Expr.Targets ->
            when (expr.kind) {
              // SELF needs an entity; a tablet has none → no self target.
              Expr.TargetKind.SELF -> ctx.source.entity?.let { listOf(it) } ?: emptyList()
              // EACH = the entity this effect is currently acting on (bound per-target in planEffect);
              // nothing outside an effect's per-target evaluation.
              Expr.TargetKind.EACH -> ctx.currentTarget?.let { listOf(it) } ?: emptyList()
              Expr.TargetKind.AREA -> {
                val r = (expr.radius?.let { evalNumber(it, ctx) } ?: 0.0).coerceIn(1.0, 32.0)
                val pos = expr.center?.let { evalVec3(it, ctx) } ?: ctx.source.position
                val box = AABB(pos.x - r, pos.y - r, pos.z - r, pos.x + r, pos.y + r, pos.z + r)
                val src = ctx.source
                // All entities in range (not just living): a velocity barrier must catch arrows and
                // other projectiles too. Living-only effects (slow/heal/…) already null-degrade on a
                // non-living target — they just pay its per-target cost for no result. A shared scan (an
                // altar tablet's core) returns the full box; exclude the caster after — a no-op for a
                // tablet (null entity), so its shared list is returned untouched (read-only).
                when (val shared = src.sharedAreaScan(box)) {
                  null -> src.level.getEntitiesOfClass(Entity::class.java, box) { it !== src.entity }
                  else -> if (src.entity == null) shared else shared.filter { it !== src.entity }
                }
              }
            }
        is Expr.RayEntity -> listOfNotNull(rayEntity(expr.origin, expr.direction, ctx))
        is Expr.If ->
            if (evalBoolean(expr.cond, ctx)) evalEntities(expr.then, ctx)
            else evalEntities(expr.otherwise, ctx)
        is Expr.Gambit -> gambit(expr, ctx) { evalEntities(it, ctx) }
        is Expr.Skip -> throw if (expr.abort) AbortCast else SkipEffect
        else -> emptyList()
      }

  // Ray-casts from origin along direction and returns the first living entity hit. The ray is clipped
  // at the first solid block (rayHit), so you can't target an entity through a wall.
  private fun rayEntity(origin: Expr, direction: Expr, ctx: SpellContext): LivingEntity? {
    // getEntityHitResult needs a shooter entity (exclusion + canHitEntity). A tablet has none;
    // entity-less ray-entity targeting is deferred to tablet support (4b).
    val shooter = ctx.source.entity ?: return null
    val from = evalVec3(origin, ctx)
    val end = rayHit(origin, direction, ctx).location // block hit, or the ray end on a miss
    val box = AABB(from, end).inflate(1.0)
    val hit =
        ProjectileUtil.getEntityHitResult(ctx.level, shooter, from, end, box, {
          it !== shooter && it is LivingEntity
        }, 0.0f)
    return hit?.entity as? LivingEntity
  }

  // Spawns one arrow at the resolved position, owned by the caster (so the kill feed attributes it),
  // and returns it as the value of a `summon_entity_arrow_nograv` expr. NoGravity makes the launch a
  // straight line, matching a constant-velocity intercept solve. The arrow carries no velocity yet —
  // an add_entity_velocity effect (or any VEC3-targeting use) sets it. Evaluated once per cast (it is
  // an effect's target), so it spawns exactly one arrow; a gambit reuses the same handle.
  private fun spawnArrow(expr: Expr.SummonArrow, ctx: SpellContext): Entity {
    val pos = evalVec3(expr.pos, ctx)
    // The position constructor validates firedFromWeapon (EMPTY throws "Invalid weapon"); the
    // EntityType constructor takes no weapon, so build it bare and place it.
    val arrow = Arrow(EntityType.ARROW, ctx.level)
    arrow.setPos(pos.x, pos.y, pos.z)
    arrow.setNoGravity(expr.noGravity)
    arrow.setOwner(ctx.source.entity)
    ctx.level.addFreshEntity(arrow)
    return arrow
  }

  // Vec3-list exprs are the position generators: cube → every block centre in its box. Mirrors
  // evalEntities (If/Gambit/Skip threaded through), so it composes inside branches and gambits.
  private fun evalVec3List(expr: Expr, ctx: SpellContext): List<Vec3> =
      when (expr) {
        is Expr.Cube -> cubePositions(expr.cornerA, expr.cornerB, ctx)
        is Expr.If ->
            if (evalBoolean(expr.cond, ctx)) evalVec3List(expr.then, ctx)
            else evalVec3List(expr.otherwise, ctx)
        is Expr.Gambit -> gambit(expr, ctx) { evalVec3List(it, ctx) }
        is Expr.Skip -> throw if (expr.abort) AbortCast else SkipEffect
        else -> emptyList()
      }

  // Every block-centre position in the inclusive box spanned by the two corner vec3s, drawn from the
  // cast's shared list budget (so several cubes in one spell can't exceed the whole-IR ceiling). Each
  // cube takes at most what remains and decrements it; once spent, later generators yield nothing.
  private fun cubePositions(cornerA: Expr, cornerB: Expr, ctx: SpellContext): List<Vec3> {
    val remaining = ctx.listBudget[0]
    if (remaining <= 0) return emptyList()
    val a = BlockPos.containing(evalVec3(cornerA, ctx))
    val b = BlockPos.containing(evalVec3(cornerB, ctx))
    // betweenClosed reuses a mutable cursor; take(remaining) bounds it before .center materializes Vec3s.
    val out = BlockPos.betweenClosed(a, b).asSequence().take(remaining).map { it.center }.toList()
    ctx.listBudget[0] = remaining - out.size
    return out
  }

  // ── Effects ──────────────────────────────────────────────────────────────

  // [entity] is any Entity (the ENTITY domain widened so summoned projectiles flow through). Effects
  // that only make sense on something living (heal, status effects) no-op on a non-living target — the
  // mana was already charged in applyStep, so a mistargeted heal is the caster's wasted cast.
  private fun applyEffect(effect: CompiledEffect, entity: Entity, ctx: SpellContext) {
    entityEffects[effect.glyph]?.invoke(effect, entity, ctx)
  }

  // Position-targeted effects: act on a world position rather than an entity.
  private fun applyBlockEffect(effect: CompiledEffect, pos: Vec3, ctx: SpellContext) {
    blockEffects[effect.glyph]?.invoke(effect, pos, ctx)
  }

  private val entityEffects: Map<GlyphDef, EffectOnEntity> =
      mapOf(
          // heal/damage carry vanilla instant_health/instant_damage semantics — undead invert (heal
          // harms, harm heals) — but keep the spell's continuous magnitude as the HP amount (not
          // vanilla 4<<amp).
          GlyphRegistry.EFFECT_HEAL to
              { effect, entity, ctx ->
                (entity as? LivingEntity)?.let { le ->
                  val amt = num(effect, ctx).toFloat().coerceAtLeast(0f)
                  if (le.isInvertedHealAndHarm) le.hurt(ctx.level.damageSources().magic(), amt)
                  else le.heal(amt)
                }
              },
          GlyphRegistry.EFFECT_DAMAGE to
              { effect, entity, ctx ->
                val amt = num(effect, ctx).toFloat().coerceAtLeast(0f)
                val le = entity as? LivingEntity
                if (le != null && le.isInvertedHealAndHarm) le.heal(amt)
                else entity.hurt(ctx.level.damageSources().magic(), amt)
              },
          GlyphRegistry.EFFECT_IGNITE to
              { effect, entity, ctx ->
                entity.igniteForSeconds(num(effect, ctx).toFloat().coerceAtLeast(1f))
              },
          GlyphRegistry.EFFECT_TELEPORT to
              { effect, entity, ctx ->
                val d = evalVec3(effect.args[0], ctx)
                entity.teleportTo(d.x, d.y, d.z)
              },
          GlyphRegistry.EFFECT_SLOW to
              { effect, entity, ctx ->
                (entity as? LivingEntity)?.addEffect(
                    MobEffectInstance(
                        MobEffects.SLOWNESS, (num(effect, ctx) * 20).toInt().coerceAtLeast(20), 1))
              },
          GlyphRegistry.EFFECT_SPEED to
              { effect, entity, ctx ->
                (entity as? LivingEntity)?.addEffect(
                    MobEffectInstance(
                        MobEffects.SPEED, (num(effect, ctx) * 20).toInt().coerceAtLeast(20), 1))
              },
          GlyphRegistry.ADD_ENTITY_VELOCITY to
              { effect, entity, ctx ->
                val v = evalVec3(effect.args[0], ctx)
                entity.push(v.x, v.y, v.z) // Entity.push adds to deltaMovement (Hex's OpAddMotion path)
                entity.hurtMarked = true // forces the server to sync the new velocity to clients
              },
      )

  private val blockEffects: Map<GlyphDef, EffectOnPos> =
      mapOf(
          // 512 = vanilla's destroyBlock recursion limit.
          GlyphRegistry.EFFECT_BREAK_BLOCK to
              { _, pos, ctx ->
                ctx.level.destroyBlock(BlockPos.containing(pos), true, ctx.source.entity, 512)
              },
          GlyphRegistry.EFFECT_PLACE_WATER to
              { _, pos, ctx ->
                ctx.level.setBlockAndUpdate(
                    BlockPos.containing(pos), Blocks.WATER.defaultBlockState())
              },
          GlyphRegistry.EFFECT_REMOVE_LIQUID to
              { _, pos, ctx ->
                // Only clear full liquid blocks (water/lava) — leaves waterlogged solids intact so
                // the spell removes the liquid, not whatever it is sitting in. removeBlock() preserves
                // the fluid (water→water), a no-op on a pure liquid; set air to actually delete it.
                val bp = BlockPos.containing(pos)
                if (ctx.level.getBlockState(bp).block is LiquidBlock)
                    ctx.level.setBlockAndUpdate(bp, Blocks.AIR.defaultBlockState())
              },
          GlyphRegistry.EFFECT_EXPLOSION to
              { effect, pos, ctx ->
                val power = num(effect, ctx).toFloat().coerceIn(0f, 64f)
                val interaction =
                    if (ModConfig.explosionGriefing) Level.ExplosionInteraction.TNT
                    else Level.ExplosionInteraction.NONE
                ctx.level.explode(ctx.source.entity, pos.x, pos.y, pos.z, power, false, interaction)
              },
          // Bone meal: same path the vanilla item takes — only bonemealable blocks respond, and the
          // growth still rolls its per-block success chance (no forced 100% grow).
          GlyphRegistry.EFFECT_BONEMEAL to
              { _, pos, ctx ->
                val bp = BlockPos.containing(pos)
                val state = ctx.level.getBlockState(bp)
                val block = state.block
                if (block is BonemealableBlock && block.isValidBonemealTarget(ctx.level, bp, state)) {
                  if (block.isBonemealSuccess(ctx.level, ctx.level.random, bp, state))
                      block.performBonemeal(ctx.level, ctx.level.random, bp, state)
                  // Green particles + sound on any valid target (like the item), regardless of the
                  // success roll — broadcast to nearby clients. data = particle count (vanilla uses
                  // 15); 0 spawns none, which is why it looked silent before.
                  ctx.level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, bp, 15)
                }
              },
      )

  private fun num(effect: CompiledEffect, ctx: SpellContext): Double =
      effect.args.firstOrNull()?.let { evalNumber(it, ctx) } ?: 0.0

  // ── Expr evaluator ─────────────────────────────────────────────────────────
  // Accessor subjects resolve against the caster (self) or look target (single), independent of
  // the entity an effect currently acts on. Pure read of live state; no mutation here.

  // Gambit memoization: a binding is evaluated once per cast and cached on the context (surviving
  // timer delays). The binding flows through the evaluator matching the gambit's type, so each id is
  // stored/read by exactly one evaluator — the Any cache never type-confuses.
  @Suppress("UNCHECKED_CAST")
  private fun <T> gambit(g: Expr.Gambit, ctx: SpellContext, eval: (Expr) -> T): T {
    // A loop-local binding (reads `each`) memoizes on the per-element loopCache — reset for each
    // for_each element (a fresh copy() per iteration), so it is computed once per element. Everything
    // else memoizes whole-cast on [cache] (survives timer delays). The compiler guarantees a loop-local
    // binding is only referenced inside a for_each body, so its loopCache is always element-fresh here.
    val store = if (g.id in ctx.loopLocal) ctx.loopCache else ctx.cache
    store[g.id]?.let {
      return it as T
    }
    val binding = ctx.bindings[g.id] ?: throw IllegalStateException("unbound gambit ${g.id.raw}")
    val v = eval(binding) as Any
    store[g.id] = v
    return v as T
  }

  private fun evalNumber(expr: Expr, ctx: SpellContext): Double =
      when (expr) {
        is Expr.Num -> expr.value
        is Expr.Gambit -> gambit(expr, ctx) { evalNumber(it, ctx) }
        is Expr.Length -> evalVec3(expr.vector, ctx).length()
        is Expr.Arith ->
            // A NUMBER-typed MUL with vec3 operands is a dot product (the only Arith whose operands
            // aren't themselves scalars); everything else folds two scalar operands.
            if (expr.op == Expr.Op.MUL && expr.lhs.type == ValueType.VEC3) {
              evalVec3(expr.lhs, ctx).dot(evalVec3(expr.rhs, ctx))
            } else {
              val a = evalNumber(expr.lhs, ctx)
              val b = evalNumber(expr.rhs, ctx)
              when (expr.op) {
                Expr.Op.PLUS -> a + b
                Expr.Op.MINUS -> a - b
                Expr.Op.MUL -> a * b
                Expr.Op.DIV -> if (b == 0.0) 0.0 else a / b
                Expr.Op.POW -> Math.pow(a, b)
              }
            }
        is Expr.Read -> {
          val e = subject(expr.subject, ctx)
          when (expr.property) {
            Expr.Property.HEALTH -> (e as? LivingEntity)?.health?.toDouble() ?: 0.0
            Expr.Property.MAX_HEALTH -> (e as? LivingEntity)?.maxHealth?.toDouble() ?: 0.0
            Expr.Property.COORDS,
            Expr.Property.EYES,
            Expr.Property.VIEW_DIRECTION,
            Expr.Property.VELOCITY -> 0.0 // unreachable: compiler types these as VEC3
          }
        }
        is Expr.RayBlock -> 0.0 // unreachable: compiler types these as VEC3
        is Expr.RayFacing -> 0.0 // unreachable: compiler types these as VEC3
        is Expr.MakeVec3 -> 0.0 // unreachable: compiler types these as VEC3
        is Expr.Targets,
        is Expr.RayEntity -> 0.0 // unreachable: compiler types these as ENTITY
        is Expr.Cube -> 0.0 // unreachable: compiler types this as LIST_VEC3
        is Expr.SummonArrow -> 0.0 // unreachable: compiler types this as ENTITY
        is Expr.Compare -> 0.0 // unreachable: compiler types these as BOOL
        is Expr.If ->
            if (evalBoolean(expr.cond, ctx)) evalNumber(expr.then, ctx)
            else evalNumber(expr.otherwise, ctx)
        is Expr.Skip -> throw if (expr.abort) AbortCast else SkipEffect
      }

  // Evaluates a BOOL expr. Compare reads both operands as numbers (NUMBER-only for v1); == / != use
  // an epsilon since operands are floats (health, distance). Only the taken If branch is evaluated.
  private fun evalBoolean(expr: Expr, ctx: SpellContext): Boolean =
      when (expr) {
        is Expr.Compare -> {
          val a = evalNumber(expr.lhs, ctx)
          val b = evalNumber(expr.rhs, ctx)
          when (expr.op) {
            Expr.CmpOp.LT -> a < b
            Expr.CmpOp.GT -> a > b
            Expr.CmpOp.LE -> a <= b
            Expr.CmpOp.GE -> a >= b
            Expr.CmpOp.EQ -> abs(a - b) < EPSILON
            Expr.CmpOp.NEQ -> abs(a - b) >= EPSILON
          }
        }
        is Expr.If ->
            if (evalBoolean(expr.cond, ctx)) evalBoolean(expr.then, ctx)
            else evalBoolean(expr.otherwise, ctx)
        is Expr.Gambit -> gambit(expr, ctx) { evalBoolean(it, ctx) }
        is Expr.Skip -> throw if (expr.abort) AbortCast else SkipEffect
        is Expr.Num,
        is Expr.Arith,
        is Expr.Read,
        is Expr.RayBlock,
        is Expr.RayFacing,
        is Expr.RayEntity,
        is Expr.MakeVec3,
        is Expr.Length,
        is Expr.Targets,
        is Expr.Cube -> false // unreachable: compiler types these as non-BOOL
        is Expr.SummonArrow -> false // unreachable: compiler types this as ENTITY
      }

  private fun evalVec3(expr: Expr, ctx: SpellContext): Vec3 =
      when (expr) {
        is Expr.Read -> {
          val e = subject(expr.subject, ctx)
          // No entity (a tablet) but the subject is SELF: the source still has a position + orientation
          // (the tablet block). Fall back to those so a self-anchored area/ray spell casts from the
          // tablet (doc §2.8). For a non-SELF subject (raycast/area hit), null stays ZERO — the miss
          // sentinel. feet == eyes for a tablet (no eye height).
          val self = expr.subject.let { it is Expr.Targets && it.kind == Expr.TargetKind.SELF }
          when (expr.property) {
            Expr.Property.COORDS -> e?.position() ?: if (self) ctx.source.position else Vec3.ZERO
            Expr.Property.EYES -> e?.eyePosition ?: if (self) ctx.source.position else Vec3.ZERO
            Expr.Property.VIEW_DIRECTION ->
                e?.lookAngle ?: if (self) ctx.source.viewDirection else Vec3.ZERO
            // A player's true velocity is its position delta, not its (~0) server deltaMovement; mobs
            // /projectiles use deltaMovement. A tablet (no entity) is static → ZERO.
            Expr.Property.VELOCITY ->
                (e as? ServerPlayer)?.let { PlayerMotion.velocity(it) } ?: e?.deltaMovement ?: Vec3.ZERO
            else -> Vec3.ZERO // unreachable: compiler types these as NUMBER
          }
        }
        is Expr.Arith ->
            when (expr.op) {
              Expr.Op.PLUS -> evalVec3(expr.lhs, ctx).add(evalVec3(expr.rhs, ctx))
              Expr.Op.MINUS -> evalVec3(expr.lhs, ctx).subtract(evalVec3(expr.rhs, ctx))
              Expr.Op.MUL ->
                  if (expr.lhs.type == ValueType.NUMBER)
                      evalVec3(expr.rhs, ctx).scale(evalNumber(expr.lhs, ctx))
                  else evalVec3(expr.lhs, ctx).scale(evalNumber(expr.rhs, ctx))
              Expr.Op.DIV -> {
                val d = evalNumber(expr.rhs, ctx)
                if (d == 0.0) Vec3.ZERO else evalVec3(expr.lhs, ctx).scale(1.0 / d)
              }
              Expr.Op.POW -> Vec3.ZERO // unreachable: pow is typed NUMBER
            }
        is Expr.RayBlock -> {
          val hit = rayHit(expr.origin, expr.direction, ctx)
          if (hit.type == HitResult.Type.BLOCK) hit.blockPos.center else Vec3.ZERO
        }
        is Expr.RayFacing -> {
          val hit = rayHit(expr.origin, expr.direction, ctx)
          if (hit.type == HitResult.Type.BLOCK) hit.direction.unitVec3 else Vec3.ZERO
        }
        is Expr.MakeVec3 ->
            Vec3(evalNumber(expr.x, ctx), evalNumber(expr.y, ctx), evalNumber(expr.z, ctx))
        is Expr.Num -> Vec3.ZERO // unreachable: a bare number is never typed VEC3
        is Expr.Length -> Vec3.ZERO // unreachable: compiler types this as NUMBER
        // `each` (⊤) consumed in a VEC3 slot = the current position-loop element; ZERO (the miss
        // sentinel) outside a position loop or for a non-EACH selector (self/area aren't VEC3).
        is Expr.Targets -> if (expr.kind == Expr.TargetKind.EACH) ctx.currentPos ?: Vec3.ZERO else Vec3.ZERO
        is Expr.RayEntity -> Vec3.ZERO // unreachable: compiler types these as ENTITY
        is Expr.Cube -> Vec3.ZERO // unreachable: compiler types this as LIST_VEC3
        is Expr.SummonArrow -> Vec3.ZERO // unreachable: compiler types this as ENTITY
        is Expr.Compare -> Vec3.ZERO // unreachable: compiler types these as BOOL
        is Expr.If ->
            if (evalBoolean(expr.cond, ctx)) evalVec3(expr.then, ctx)
            else evalVec3(expr.otherwise, ctx)
        is Expr.Gambit -> gambit(expr, ctx) { evalVec3(it, ctx) }
        is Expr.Skip -> throw if (expr.abort) AbortCast else SkipEffect
      }

  // Shared clip for the raycast accessors: from the evaluated origin along the normalized direction,
  // out to RAY_BLOCK_REACH. Callers read .blockPos / .direction off the result.
  private fun rayHit(origin: Expr, direction: Expr, ctx: SpellContext): BlockHitResult {
    val from = evalVec3(origin, ctx)
    val to = from.add(evalVec3(direction, ctx).normalize().scale(RAY_BLOCK_REACH))
    // The Entity-taking ClipContext ctor just wraps CollisionContext.of(entity); pass that directly so
    // a tablet (no entity) falls back to an empty collision context.
    val collision = ctx.source.entity?.let { CollisionContext.of(it) } ?: CollisionContext.empty()
    return ctx.level.clip(
        ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, collision))
  }

  // An accessor's subject is any ENTITY expr; we read the first entity it yields (null if empty).
  private fun subject(s: Expr, ctx: SpellContext): Entity? = evalEntities(s, ctx).firstOrNull()


  // Subtask-1 proof (/lethe gambittest): demonstrates Gambit memoization + snapshot-at-source-time.
  // Binds health(self) and references it through two gambits: read #1, mutate the caster's health by
  // -2, read #2. If memoized, both reads equal the pre-mutation snapshot and exactly one binding is
  // cached; a direct (non-gambit) Read after the mutation sees the new value. Health is restored.
  fun gambitProof(ctx: SpellContext): String {
    val id = BindingId(0)
    val healthBinding =
        Expr.Read(
            Expr.Property.HEALTH, Expr.Targets(Expr.TargetKind.SELF), ValueType.NUMBER)
    val g = Expr.Gambit(id, ValueType.NUMBER)
    val c = ctx.copy(bindings = mapOf(id to healthBinding))

    val caster = c.source.entity ?: return "[gambit] needs an entity caster (run as a player)"
    val before = caster.health
    val mutated = (before - 2f).coerceAtLeast(1f)

    val read1 = evalNumber(g, c)
    caster.health = mutated
    val read2 = evalNumber(g, c) // cached snapshot — must still equal `before`, not `mutated`
    val directNow = evalNumber(healthBinding, c) // no gambit — re-reads live state -> `mutated`
    caster.health = before // restore

    val memoOk = read1 == read2
    val snapshotOk = read1.toFloat() == before && directNow.toFloat() == mutated
    val cacheOk = c.cache.size == 1
    fun mark(ok: Boolean) = if (ok) "OK" else "FAIL"
    return buildString {
      appendLine("[gambit] memo:     read1=$read1 read2=$read2 -> ${mark(memoOk)} (cached, equal)")
      appendLine(
          "[gambit] snapshot: gambit kept $read1 while direct re-read=$directNow (=$mutated) -> ${mark(snapshotOk)}"
      )
      append("[gambit] cache:    size=${c.cache.size} -> ${mark(cacheOk)} (one binding)")
    }
  }

  // Phase 1b proof (/lethe foreachtest): a loop-local binding (reads `each`) is memoized PER ELEMENT,
  // not whole-cast. Binds health(each) loop-local and reads it through two simulated elements (a fresh
  // loopCache each, like the for_each runtime), mutating the caster's health between them: element 2
  // recomputes (sees the new health) while element 1's snapshot survives (per-element isolation). The
  // contrast run binds the SAME expr NON-loop-local and shows it memoizes whole-cast instead. Health is
  // restored. Uses the caster as both "elements" (mutating its health) so it needs no spawned mobs.
  fun forEachProof(ctx: SpellContext): String {
    val caster = ctx.source.entity ?: return "[for_each] needs an entity caster (run as a player)"
    val id = BindingId(0)
    val healthEach =
        Expr.Read(Expr.Property.HEALTH, Expr.Targets(Expr.TargetKind.EACH), ValueType.NUMBER)
    val g = Expr.Gambit(id, ValueType.NUMBER)
    val before = caster.health
    val lowered = (before - 5f).coerceAtLeast(1f)

    // Loop-local: gambit() resolves it on the per-element loopCache.
    val loop = ctx.copy(bindings = mapOf(id to healthEach), loopLocal = setOf(id))
    val e1 = loop.copy(currentTarget = caster, loopCache = mutableMapOf())
    val read1 = evalNumber(g, e1) // snapshots `before` into e1's loopCache
    caster.health = lowered
    val e2 = loop.copy(currentTarget = caster, loopCache = mutableMapOf())
    val read2 = evalNumber(g, e2) // fresh loopCache → recomputes against `lowered`
    val reread1 = evalNumber(g, e1) // e1's snapshot survives the change
    caster.health = before

    // Contrast: the same binding NOT marked loop-local memoizes whole-cast (the old, wrong behaviour).
    val whole = ctx.copy(bindings = mapOf(id to healthEach)) // loopLocal empty → uses `cache`
    val w1 = evalNumber(g, whole)
    caster.health = lowered
    val w2 = evalNumber(g, whole) // memoized → still w1 despite the change
    caster.health = before

    val perElement = read1.toFloat() == before && read2.toFloat() == lowered
    val isolated = reread1 == read1
    val freshCaches = e1.loopCache.size == 1 && e2.loopCache.size == 1
    val wholeMemo = w1 == w2
    fun mark(ok: Boolean) = if (ok) "OK" else "FAIL"
    return buildString {
      appendLine(
          "[for_each] per-element: read1=$read1 read2=$read2 (= $before, $lowered) -> ${mark(perElement)}")
      appendLine(
          "[for_each] isolation:  element-1 reread=$reread1 == $read1 -> ${mark(isolated)} (own loopCache)")
      appendLine(
          "[for_each] caches:     e1=${e1.loopCache.size} e2=${e2.loopCache.size} -> ${mark(freshCaches)} (one binding each)")
      append(
          "[for_each] contrast:   non-loop-local w1=$w1 w2=$w2 -> ${mark(wholeMemo)} (memoized whole-cast)")
    }
  }
}
