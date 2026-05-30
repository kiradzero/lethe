package com.dzero.lethe.spell.editor

import com.dzero.lethe.spell.ir.SigilNode

/** Outcome of lowering an editor tree: a complete [SigilNode], or a reason it is still incomplete. */
sealed class SerializeResult {
    data class Ok(val node: SigilNode) : SerializeResult()
    data class Err(val reason: String) : SerializeResult()
}

private class Incomplete(message: String) : RuntimeException(message)

/**
 * Lowers the editor tree to the linear [SigilNode] IR in the exact forms M5.1's compiler accepts:
 * accessor → selector-as-head `(max_health self)` (modifiers like `get` dropped), arithmetic →
 * `(minus a b)`, root → `(area (val_10) (heal …) (ignite …))`, embed → `(embed (on_use) (<target> …))`.
 * Returns [SerializeResult.Err] if any required slot, subject, or effect is still empty.
 */
fun RootNode.toSigilNode(): SerializeResult =
    try { SerializeResult.Ok(buildRoot(this)) }
    catch (e: Incomplete) { SerializeResult.Err(e.message ?: "incomplete spell") }

private fun buildRoot(root: RootNode): SigilNode {
    val target = root.triangle ?: throw Incomplete("the root triangle has no target")
    val children = mutableListOf<SigilNode>()

    // Target's own value inputs (e.g. area's radius) — these connect to the triangle.
    for (slot in target.inputs) children += buildExpr(childOf(slot))

    // Inner ordered effect list.
    if (root.glyphs.isEmpty()) throw Incomplete("the spell has no effect")
    for (effect in root.glyphs) {
        val args = effect.inputs.map { buildExpr(childOf(it)) }
        children += SigilNode(effect.id, args)
    }

    // Root-only Type-1 spell conditions (arity-0 gates).
    for (condition in root.spellConditions) children += SigilNode(condition)

    val targetNode = SigilNode(target.id, children)

    val embed = root.embed ?: return targetNode
    val activation = root.activation ?: throw Incomplete("embed needs an activation glyph")
    return SigilNode(embed.id, listOf(SigilNode(activation), targetNode))
}

private fun buildExpr(node: Node): SigilNode {
    val head = node.head ?: throw Incomplete("an empty circle")
    val args = mutableListOf<SigilNode>()

    // Accessor: the subject triangle becomes the first argument (selector-as-head encoding).
    if (head.def?.subject == true) {
        val subject = node.triangle ?: throw Incomplete("'${head.id}' needs a subject")
        args += SigilNode(subject.id)
    }
    // Head's sprouted inputs, in slot order = argument order.
    for (slot in head.inputs) args += buildExpr(childOf(slot))

    return SigilNode(head.id, args)
}

private fun childOf(slot: Slot): Node =
    slot.child ?: throw Incomplete("empty '${slot.role}' slot")
