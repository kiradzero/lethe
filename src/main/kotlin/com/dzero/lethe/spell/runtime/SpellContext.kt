package com.dzero.lethe.spell.runtime

import com.dzero.lethe.spell.compiler.BindingId
import com.dzero.lethe.spell.compiler.Expr
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.Entity
import net.minecraft.world.phys.Vec3

// Whole-cast ceiling on total generated list elements (cube positions). 25³ — a safety bound on the
// server-trusted IR (it runs the full IR it is given), not a balance lever; mana/budget keep real
// casts well under it.
const val MAX_LIST_ELEMENTS = 25 * 25 * 25

data class SpellContext(
    val source: CastSource,
    // Gambit value-reuse: [bindings] are the cast's shared sub-expressions; [cache] memoizes each
    // binding's value. The cache lives on the context so it survives `timer` delays for free —
    // SpellScheduler captures the context, so a parked segment reuses the pre-delay snapshot.
    val bindings: Map<BindingId, Expr> = emptyMap(),
    val cache: MutableMap<BindingId, Any> = mutableMapOf(),
    // Loop-local gambit reuse (for_each): [loopLocal] are the bindings that read `each` (from
    // CompiledSigil.loopLocal); [loopCache] memoizes them per iteration. SigilRuntime hands each
    // for_each element its own copy() with a FRESH loopCache (currentTarget bound to that element), so
    // an `each`-dependent value is computed once per element, not once per cast like [cache]. Empty for
    // a cast with no for_each. See docs/for-each.md §5.
    val loopLocal: Set<BindingId> = emptySet(),
    val loopCache: MutableMap<BindingId, Any> = mutableMapOf(),
    // Remaining list elements this cast may still generate, shared across every effect and delayed
    // segment (a 1-element array so copy() keeps the same holder, like [cache]).
    val listBudget: IntArray = intArrayOf(MAX_LIST_ELEMENTS),
    // μ/s metering (rev 2 step 3): accumulates the mana charged within the current server tick's
    // synchronous burst; flushed (compared to the μ/s cap, may trigger OverdrawDebuff) at the end of
    // each burst. Shared across copy()/delays so a staggered cast meters each tick's element separately
    // under one holder.
    val meter: MeterState = MeterState(),
    // Debug feedback delivery. [feedback] is the caller's sink (e.g. send a chat line); [onComplete] is
    // set by SpellCaster to build+push the final readout. Both fire once, when the WHOLE cast finishes
    // (synchronous casts fire immediately; a delayed/staggered cast fires from the scheduler when no
    // parked segment remains for this context). Constructor `var`s so copy() carries them onto the
    // bindings-context the cast actually runs on.
    var feedback: ((String) -> Unit)? = null,
    var onComplete: ((SpellContext) -> Unit)? = null,
    // The entity an effect is currently acting on, bound per-target by SigilRuntime.planEffect right
    // before each target's cost/apply runs, and read by the `each` selector (Expr.TargetKind.EACH). It
    // lets a per-target value arg reference the iterated entity (e.g. get_entity_velocity(each)). Null
    // outside an effect's per-target evaluation.
    var currentTarget: Entity? = null,
    // The current position a `for_each` over a LIST_VEC3 source is acting on, bound per element by the
    // runtime and read by the `each` selector when it is consumed in a VEC3 slot (Targets.EACH is ⊤, so
    // the same glyph reads currentTarget in an entity slot and currentPos in a vec3 slot). Null outside
    // a position loop. See docs/for-each.md §6.
    var currentPos: Vec3? = null,
    // The 0-based index of the element the current for_each iteration is acting on (domain-free — it is
    // the loop cursor, independent of whether the element is an entity or a position). Bound per element
    // by the runtime alongside currentTarget/currentPos and restored when the loop pops. -1 outside any
    // loop. No glyph reads it yet — forward plumbing for a future `each_index` (a NUMBER `each`-leaf that
    // lets the body branch on position, e.g. an if_else on `index % n` for in-language batching).
    var currentIndex: Int = -1,
) {
  /** The server level the cast runs in — always the source's level. */
  val level: ServerLevel
    get() = source.level

  /**
   * Resets the per-cast runtime state so this context can be **reused** for the next fire
   * (docs/cast-performance.md §L3) — a casting tablet recasts the same sigil from the same source every
   * interval, so resetting beats allocating a fresh context + its maps each time. Keeps the immutable
   * [source]/[bindings]/[loopLocal]; clears the memo caches, restores the list budget, resets the meter,
   * and drops the per-element holders. **Only safe when no parked segment still references this context**
   * (gate on [com.dzero.lethe.spell.runtime.SpellScheduler.hasPending]); a parked cast owns its context
   * until it drains.
   */
  fun resetForReuse() {
    cache.clear()
    loopCache.clear()
    listBudget[0] = MAX_LIST_ELEMENTS
    meter.reset()
    currentTarget = null
    currentPos = null
    currentIndex = -1
  }
}

// total = cumulative mana charged across the whole cast (never reset) — reported as manaSpent.
// peakRate = the highest per-tick μ/tick throughput seen across the cast; peakPressure = that rate over
// the cap (the redline ratio). blood = HP-paid μ (reserve ran dry); strains = number of over-cap ticks
// (each fired an OverdrawDebuff); drifts = number of ticks whose magnitude drifted. done guards the
// one-shot completion signal.
class MeterState(
    var total: Double = 0.0,
    var peakRate: Double = 0.0,
    var peakPressure: Double = 0.0,
    var blood: Double = 0.0,
    var strains: Int = 0,
    var drifts: Int = 0,
    var done: Boolean = false,
) {
  /** Zeroes every field so the owning context can be reused for the next cast (see [SpellContext.resetForReuse]). */
  fun reset() {
    total = 0.0
    peakRate = 0.0
    peakPressure = 0.0
    blood = 0.0
    strains = 0
    drifts = 0
    done = false
  }
}
