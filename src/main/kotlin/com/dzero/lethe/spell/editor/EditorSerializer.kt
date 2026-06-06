package com.dzero.lethe.spell.editor

import com.dzero.lethe.spell.ir.SigilNode
import java.util.IdentityHashMap

/** Outcome of strict lowering: a complete [SigilNode], or a reason it is still incomplete. */
sealed class SerializeResult {
  data class Ok(val node: SigilNode) : SerializeResult()

  data class Err(val reason: String) : SerializeResult()
}

private class Incomplete(message: String) : RuntimeException(message)

/**
 * The editor element a lowered [SigilNode] came from — the inverse of lowering, used to pin a
 * compiler [com.dzero.lethe.spell.compiler.CompileError] back onto the node/slot/effect that
 * produced it (per-node errors, redesign #4). Element-granular on purpose: roll-up to "which node
 * shows the badge" happens in [validate]. Glyph ids are not unique, so identity is the only reliable
 * key — hence [LoweredForValidation.origin] is an [IdentityHashMap] populated as each [SigilNode] is
 * constructed.
 */
sealed interface EditorOrigin {
  /** A regular or number node's head circle. */
  data class OfNode(val node: Node) : EditorOrigin

  /** A root effect (a [GlyphInstance] in [RootNode.glyphs]; not a [Node]). */
  data class OfEffect(val effect: GlyphInstance) : EditorOrigin

  /** An empty value hole (a sprouted [Slot] with no child). */
  data class OfSlot(val slot: Slot) : EditorOrigin

  /** A subject triangle, filled or missing, belonging to [owner]. */
  data class OfSubject(val owner: Node) : EditorOrigin

  /** Root-level structure: the synthetic `spell`/`embed` wrapper, activation, or a spell condition. */
  object OfRoot : EditorOrigin
}

/** A lenient lowering plus the [SigilNode] -> [EditorOrigin] trace built alongside it. */
class LoweredForValidation(
    val root: SigilNode,
    val origin: IdentityHashMap<SigilNode, EditorOrigin>,
)

private typealias Trace = IdentityHashMap<SigilNode, EditorOrigin>

/** Record [this] node's origin (when tracing) and return it, so builders read fluently. */
private fun SigilNode.from(trace: Trace?, origin: EditorOrigin): SigilNode =
    also { trace?.put(it, origin) }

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
      SerializeResult.Ok(buildRoot(this, lenient = false, trace = null))
    } catch (e: Incomplete) {
      SerializeResult.Err(e.message ?: "incomplete spell")
    }

/**
 * **Lenient** (live validation): always succeeds, emitting a [SigilNode.HOLE] sentinel for every
 * empty slot/subject/target/activation. [com.dzero.lethe.spell.compiler.SigilCompiler] reports each
 * hole as a typed "missing value", so structural incompleteness *and* type errors flow through one
 * pass (§5).
 */
fun RootNode.toValidationNode(): SigilNode = buildRoot(this, lenient = true, trace = null)

/**
 * Like [toValidationNode] but also returns the [SigilNode] -> [EditorOrigin] trace, so the validator
 * can map each compiler error back to its editor element (per-node errors, redesign #4).
 */
fun RootNode.toValidationNodeTraced(): LoweredForValidation {
  val trace = Trace()
  return LoweredForValidation(buildRoot(this, lenient = true, trace = trace), trace)
}

private val SPELL_ID = normalizeGlyph("spell")

private fun buildRoot(root: RootNode, lenient: Boolean, trace: Trace?): SigilNode {
  val children = mutableListOf<SigilNode>()

  // Inner ordered effect list; each effect lowers with its own inputs (target slot 0 included).
  if (root.glyphs.isEmpty() && !lenient) throw Incomplete("the spell has no effect")
  for (effect in root.glyphs) children +=
      SigilNode(effect.id, effect.inputs.map { buildSlot(it, lenient, trace) })
          .from(trace, EditorOrigin.OfEffect(effect))

  // Root-only Type-1 spell conditions (arity-0 gates).
  for (condition in root.spellConditions) children +=
      SigilNode(condition).from(trace, EditorOrigin.OfRoot)

  val spellNode = SigilNode(SPELL_ID, children).from(trace, EditorOrigin.OfRoot)

  val embed = root.embed ?: return spellNode
  val activation = root.activation
  if (activation == null && !lenient) throw Incomplete("embed needs an activation glyph")
  val activationNode = SigilNode(activation ?: SigilNode.HOLE).from(trace, EditorOrigin.OfRoot)
  return SigilNode(embed.id, listOf(activationNode, spellNode)).from(trace, EditorOrigin.OfRoot)
}

private val NUMBER_ID = normalizeGlyph("number")

private fun buildExpr(node: Node, lenient: Boolean, trace: Trace?): SigilNode {
  // A number circle lowers to (number <digit> <digit> …) in entry order; the compiler folds it.
  // Digits aren't separately addressable in the editor, so they share the number node's origin.
  if (node is NumberNode)
      return SigilNode(NUMBER_ID, node.glyphs.map { SigilNode(it.id).from(trace, EditorOrigin.OfNode(node)) })
          .from(trace, EditorOrigin.OfNode(node))

  // An if_else lowers to (if_else <condition> <then> <otherwise>). Topology: the if_else node has one
  // child — a ConditionNode — whose flat token list folds to (op A B) and whose two branch slots give
  // then/otherwise. So this one editor node + its child produce all three IR args.
  if (node.head?.id == IF_ELSE_ID) {
    val condSlot = node.head!!.input(0)
    val condNode = condSlot.child as? ConditionNode
    val cond =
        if (condNode != null) buildCondition(condNode, lenient, trace)
        else if (lenient) hole(trace, EditorOrigin.OfSlot(condSlot))
        else throw Incomplete("an if_else needs a condition")
    val thenArg = condNode?.let { buildSlot(it.thenSlot, lenient, trace) } ?: hole(trace, EditorOrigin.OfNode(node))
    val elseArg = condNode?.let { buildSlot(it.elseSlot, lenient, trace) } ?: hole(trace, EditorOrigin.OfNode(node))
    return SigilNode(IF_ELSE_ID, listOf(cond, thenArg, elseArg)).from(trace, EditorOrigin.OfNode(node))
  }

  val head =
      node.head
          ?: return if (lenient) hole(trace, EditorOrigin.OfNode(node))
          else throw Incomplete("an empty circle")
  val args = mutableListOf<SigilNode>()

  // Accessor: the subject triangle becomes the first argument (selector-as-head encoding).
  if (head.def?.subject == true) {
    val subject = node.triangle
    if (subject == null && !lenient) throw Incomplete("'${head.id}' needs a subject")
    args +=
        if (subject != null) SigilNode(subject.id).from(trace, EditorOrigin.OfSubject(node))
        else hole(trace, EditorOrigin.OfSubject(node))
  }
  // Head's sprouted inputs, in slot order = argument order.
  for (slot in head.inputs) args += buildSlot(slot, lenient, trace)

  return SigilNode(head.id, args).from(trace, EditorOrigin.OfNode(node))
}

private fun buildSlot(slot: Slot, lenient: Boolean, trace: Trace?): SigilNode =
    slot.child?.let { buildExpr(it, lenient, trace) }
        ?: if (lenient) hole(trace, EditorOrigin.OfSlot(slot))
        else throw Incomplete("empty '${slot.role}' slot")

private val IF_ELSE_ID = normalizeGlyph("if_else")

/**
 * Fold a [ConditionNode]'s flat token list into `(op A B)`: exactly one comparator, the value token(s)
 * before it are operand A, after it B. Lenient mode emits a [SigilNode.HOLE] (badged on the condition
 * node) for a missing/duplicate/edge comparator or a malformed operand; strict mode throws.
 */
private fun buildCondition(node: ConditionNode, lenient: Boolean, trace: Trace?): SigilNode {
  val tokens = node.tokens
  val opIdxs = tokens.indices.filter { isComparatorGlyph(tokens[it].head?.id) }
  fun bail(reason: String): SigilNode =
      if (lenient) hole(trace, EditorOrigin.OfNode(node)) else throw Incomplete(reason)

  if (opIdxs.size != 1)
      return bail(if (opIdxs.isEmpty()) "the condition needs a comparator" else "the condition has more than one comparator")
  val opIdx = opIdxs[0]
  val before = tokens.subList(0, opIdx)
  val after = tokens.subList(opIdx + 1, tokens.size)
  if (before.isEmpty() || after.isEmpty()) return bail("the comparator needs an operand on both sides")

  val a = foldOperand(before, node, lenient, trace)
  val b = foldOperand(after, node, lenient, trace)
  return SigilNode(tokens[opIdx].head!!.id, listOf(a, b)).from(trace, EditorOrigin.OfNode(tokens[opIdx]))
}

/**
 * Fold one operand run: an all-digit run → `(number …)`, a single value token → its own lowering (an
 * accessor with its subject, etc.). A mixed run (digits + a value glyph, or several value glyphs) is
 * malformed → hole/throw, badged on [owner].
 */
private fun foldOperand(run: List<Node>, owner: Node, lenient: Boolean, trace: Trace?): SigilNode {
  if (run.all { isDigitGlyph(it.head?.id) })
      return SigilNode(NUMBER_ID, run.map { SigilNode(it.head!!.id).from(trace, EditorOrigin.OfNode(it)) })
          .from(trace, EditorOrigin.OfNode(owner))
  if (run.size == 1) return buildExpr(run[0], lenient, trace)
  return if (lenient) hole(trace, EditorOrigin.OfNode(owner))
  else throw Incomplete("an operand mixes digits with a value glyph")
}

/** A fresh hole sentinel — never the shared singleton, so its [EditorOrigin] stays distinct. */
private fun hole(trace: Trace?, origin: EditorOrigin): SigilNode =
    SigilNode(SigilNode.HOLE).from(trace, origin)
