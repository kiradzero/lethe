package com.dzero.lethe.spell.runtime

import com.dzero.lethe.spell.compiler.BindingId
import com.dzero.lethe.spell.compiler.Expr
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.LivingEntity

// Whole-cast ceiling on total generated list elements (cube positions). 25³ — a safety bound on the
// server-trusted IR (it runs the full IR it is given), not a balance lever; mana/budget keep real
// casts well under it.
const val MAX_LIST_ELEMENTS = 25 * 25 * 25

data class SpellContext(
    val caster: LivingEntity,
    val level: ServerLevel,
    // Gambit value-reuse: [bindings] are the cast's shared sub-expressions; [cache] memoizes each
    // binding's value. The cache lives on the context so it survives `timer` delays for free —
    // SpellScheduler captures the context, so a parked segment reuses the pre-delay snapshot.
    val bindings: Map<BindingId, Expr> = emptyMap(),
    val cache: MutableMap<BindingId, Any> = mutableMapOf(),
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
)

// spend = mana charged in the current burst (reset on flush); total = cumulative mana charged across
// the whole cast (never reset) — reported as manaSpent. peakRate = the highest μ/tick rate seen at any
// flush (burst spend amortised over its span: 1 tick instant, the period for a staggered element).
// blood = HP-paid μ across the whole cast (reserve ran dry); strains = number of over-cap bursts (each
// fired an OverdrawDebuff). done guards the one-shot completion signal.
class MeterState(
    var spend: Double = 0.0,
    var total: Double = 0.0,
    var peakRate: Double = 0.0,
    var blood: Double = 0.0,
    var strains: Int = 0,
    var done: Boolean = false,
)

// pressure = accumulated disruption (0..1); lastHealth = caster health at the previous sample (NaN
// until first set). Damage adds to pressure, an undamaged span decays it; healing/absolute HP are
// irrelevant — only damage taken and time-without-damage move it.
class InterruptState(var pressure: Double = 0.0, var lastHealth: Float = Float.NaN)
