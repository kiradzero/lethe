package com.dzero.lethe.spell.runtime

import com.dzero.lethe.spell.compiler.BindingId
import com.dzero.lethe.spell.compiler.Expr
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.Entity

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
    // Interruption pressure for a multi-tick cast (rev 2 §2): accumulates with damage taken, decays
    // while undamaged. Shared across copy()/delays like [cache]/[listBudget] so the whole cast uses one
    // accumulator (a mutable holder, since copy() keeps the same reference).
    val interrupt: InterruptState = InterruptState(),
    // μ/s metering (rev 2 step 3): accumulates the mana charged within the current server tick's
    // synchronous burst; flushed (compared to the μ/s cap, may trigger OverdrawDebuff) at the end of
    // each burst. Shared across copy()/delays like [interrupt] so a staggered cast meters each tick's
    // element separately under one holder.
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
) {
  /** The server level the cast runs in — always the source's level. */
  val level: ServerLevel
    get() = source.level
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
)

// pressure = accumulated disruption (0..1); lastHealth = caster health at the previous sample (NaN
// until first set). Damage adds to pressure, an undamaged span decays it; healing/absolute HP are
// irrelevant — only damage taken and time-without-damage move it.
class InterruptState(var pressure: Double = 0.0, var lastHealth: Float = Float.NaN)
