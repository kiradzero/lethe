package com.dzero.lethe.spell.editor

import com.dzero.lethe.spell.ir.SigilNode

/** Outcome of strict lowering: a complete [SigilNode], or a reason it is still incomplete. */
sealed class SerializeResult {
  data class Ok(val node: SigilNode) : SerializeResult()

  data class Err(val reason: String) : SerializeResult()
}

private class Incomplete(message: String) : RuntimeException(message)

private val HOLE = SigilNode(SigilNode.HOLE)

/**
 * Lowers the editor tree to the linear [SigilNode] IR in the exact forms the compiler accepts:
 * accessor → selector-as-head `(max_health self)`, arithmetic → `(minus a b)`, root → `(spell
 * (effect_heal (area (val_10)) …) …)` where each effect's first arg is its target, embed →
 * `(embed (on_use) (spell …))`.
 *
 * **Strict** (commit/cast): returns [SerializeResult.Err] if any required slot, subject, or effect
 * is still empty — holes can never reach a real cast.
 */
fun RootNode.toSigilNode(): SerializeResult =
    try {
      SerializeResult.Ok(buildRoot(this, lenient = false))
    } catch (e: Incomplete) {
      SerializeResult.Err(e.message ?: "incomplete spell")
    }

/**
 * **Lenient** (live validation): always succeeds, emitting a [SigilNode.HOLE] sentinel for every
 * empty slot/subject/target/activation. [com.dzero.lethe.spell.compiler.SigilCompiler] reports each
 * hole as a typed "missing value", so structural incompleteness *and* type errors flow through one
 * pass (§5).
 */
fun RootNode.toValidationNode(): SigilNode = buildRoot(this, lenient = true)

private val SPELL_ID = normalizeGlyph("spell")

private fun buildRoot(root: RootNode, lenient: Boolean): SigilNode {
  val children = mutableListOf<SigilNode>()

  // Inner ordered effect list; each effect lowers with its own inputs (target slot 0 included).
  if (root.glyphs.isEmpty() && !lenient) throw Incomplete("the spell has no effect")
  for (effect in root.glyphs) children +=
      SigilNode(effect.id, effect.inputs.map { buildSlot(it, lenient) })

  // Root-only Type-1 spell conditions (arity-0 gates).
  for (condition in root.spellConditions) children += SigilNode(condition)

  val spellNode = SigilNode(SPELL_ID, children)

  val embed = root.embed ?: return spellNode
  val activation = root.activation
  if (activation == null && !lenient) throw Incomplete("embed needs an activation glyph")
  return SigilNode(embed.id, listOf(SigilNode(activation ?: SigilNode.HOLE), spellNode))
}

private val NUMBER_ID = normalizeGlyph("number")

private fun buildExpr(node: Node, lenient: Boolean): SigilNode {
  // A number circle lowers to (number <digit> <digit> …) in entry order; the compiler folds it.
  if (node is NumberNode) return SigilNode(NUMBER_ID, node.glyphs.map { SigilNode(it.id) })

  val head = node.head ?: return if (lenient) HOLE else throw Incomplete("an empty circle")
  val args = mutableListOf<SigilNode>()

  // Accessor: the subject triangle becomes the first argument (selector-as-head encoding).
  if (head.def?.subject == true) {
    val subject = node.triangle
    if (subject == null && !lenient) throw Incomplete("'${head.id}' needs a subject")
    args += SigilNode(subject?.id ?: SigilNode.HOLE)
  }
  // Head's sprouted inputs, in slot order = argument order.
  for (slot in head.inputs) args += buildSlot(slot, lenient)

  return SigilNode(head.id, args)
}

private fun buildSlot(slot: Slot, lenient: Boolean): SigilNode =
    slot.child?.let { buildExpr(it, lenient) }
        ?: if (lenient) HOLE else throw Incomplete("empty '${slot.role}' slot")
