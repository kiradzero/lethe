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
)
