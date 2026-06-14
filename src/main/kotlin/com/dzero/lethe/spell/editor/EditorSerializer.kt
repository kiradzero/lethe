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

  /** Root-level structure: the synthetic `spell`/`embed` wrapper, activation, or a spell condition. */
  object OfRoot : EditorOrigin
}

/** A lenient lowering plus the [SigilNode] -> [EditorOrigin] trace built alongside it. */
class LoweredForValidation(
    val root: SigilNode,
    val origin: IdentityHashMap<SigilNode, EditorOrigin>,
)

private typealias Trace = IdentityHashMap<SigilNode, EditorOrigin>

/**
 * Lowering context threaded through the builders: [lenient] mode, the optional [trace], and the
 * Gambit [labels] — a stable id per source [Node] that some [GambitNode] reuses (Option A,
 * [SigilNode.label]). A source node stamps its id; a gambit leaf reads it.
 */
private class Low(val lenient: Boolean, val trace: Trace?, val labels: IdentityHashMap<Node, Int>)

/** Record [this] node's origin (when tracing) and return it, so builders read fluently. */
private fun SigilNode.from(trace: Trace?, origin: EditorOrigin): SigilNode =
    also { trace?.put(it, origin) }

/** A stable id for the lowered [SigilNode.id]: null when still [UNSET_ID] (synthetic/unassigned). */
private fun Int.idOrNull(): Int? = takeIf { it != UNSET_ID }

/**
 * Assign a stable label to every [Node] that is the [GambitNode.source] of some gambit in the live
 * tree. Order-independent (matches the compiler's forward-resolving pre-pass): a gambit may reference
 * a source that lowers later. A source the gambit points to but that is no longer reachable still gets
 * a label here — it simply never gets stamped during the build, so the compiler reports it dangling.
 */
private fun collectGambitSources(root: RootNode): IdentityHashMap<Node, Int> {
  val labels = IdentityHashMap<Node, Int>()
  fun visit(node: Node) {
    if (node is GambitNode) {
      node.source?.let { if (it !in labels) labels[it] = labels.size }
      return // a gambit is a leaf — its source is recorded, not descended
    }
    for (slot in node.slots()) slot.child?.let(::visit)
    if (node is ConditionNode) node.tokens.forEach(::visit)
  }
  visit(root)
  return labels
}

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
      SerializeResult.Ok(buildRoot(this, Low(lenient = false, trace = null, labels = collectGambitSources(this))))
    } catch (e: Incomplete) {
      SerializeResult.Err(e.message ?: "incomplete spell")
    }

/**
 * **Lenient** (live validation): always succeeds, emitting a [SigilNode.HOLE] sentinel for every
 * empty slot/subject/target/activation. [com.dzero.lethe.spell.compiler.SigilCompiler] reports each
 * hole as a typed "missing value", so structural incompleteness *and* type errors flow through one
 * pass (§5).
 */
fun RootNode.toValidationNode(): SigilNode =
    buildRoot(this, Low(lenient = true, trace = null, labels = collectGambitSources(this)))

/**
 * Like [toValidationNode] but also returns the [SigilNode] -> [EditorOrigin] trace, so the validator
 * can map each compiler error back to its editor element (per-node errors, redesign #4).
 */
fun RootNode.toValidationNodeTraced(): LoweredForValidation {
  val trace = Trace()
  val root = buildRoot(this, Low(lenient = true, trace = trace, labels = collectGambitSources(this)))
  return LoweredForValidation(root, trace)
}

/**
 * **Strict** lowering of a macro body (subtask 2b): the single body child as a standalone value/list
 * [SigilNode], used at commit. [SerializeResult.Err] if the body is empty or has any hole. Gambit
 * sources within the body are labelled as in a spell, so in-body value reuse lowers correctly.
 */
fun MacroRoot.bodyToSigilNode(): SerializeResult =
    try {
      val child = body.child ?: throw Incomplete("the macro has no body")
      SerializeResult.Ok(buildExpr(child, Low(lenient = false, trace = null, labels = collectGambitSources(this))))
    } catch (e: Incomplete) {
      SerializeResult.Err(e.message ?: "incomplete macro")
    }

/**
 * **Lenient** lowering of a macro body for live validation: the body child with holes for empties (an
 * empty body itself lowers to a [SigilNode.HOLE] anchored on the body slot), plus the origin trace so
 * the validator can badge each error onto its body node.
 */
fun MacroRoot.bodyToValidationNodeTraced(): LoweredForValidation {
  val trace: Trace = IdentityHashMap()
  val low = Low(lenient = true, trace = trace, labels = collectGambitSources(this))
  val child = body.child
  val root =
      if (child != null) buildExpr(child, low)
      else SigilNode(SigilNode.HOLE).from(trace, EditorOrigin.OfSlot(body))
  return LoweredForValidation(root, trace)
}

private val SPELL_ID = normalizeGlyph("spell")

private fun buildRoot(root: RootNode, low: Low): SigilNode {
  val children = mutableListOf<SigilNode>()

  // Inner ordered effect list; each effect lowers with its own inputs (target slot 0 included).
  if (root.glyphs.isEmpty() && !low.lenient) throw Incomplete("the spell has no effect")
  for (effect in root.glyphs) children +=
      SigilNode(effect.id, effect.inputs.map { buildSlot(it, low) }, id = effect.stableId.idOrNull())
          .from(low.trace, EditorOrigin.OfEffect(effect))

  // Root-only Type-1 spell conditions (arity-0 gates).
  for (condition in root.spellConditions) children +=
      SigilNode(condition).from(low.trace, EditorOrigin.OfRoot)

  val spellNode = SigilNode(SPELL_ID, children, id = root.stableId.idOrNull()).from(low.trace, EditorOrigin.OfRoot)

  val embed = root.embed ?: return spellNode
  val activation = root.activation
  if (activation == null && !low.lenient) throw Incomplete("embed needs an activation glyph")
  val activationNode = SigilNode(activation ?: SigilNode.HOLE).from(low.trace, EditorOrigin.OfRoot)
  return SigilNode(embed.id, listOf(activationNode, spellNode), id = embed.stableId.idOrNull())
      .from(low.trace, EditorOrigin.OfRoot)
}

private val NUMBER_ID = normalizeGlyph("number")

/**
 * Lowers one value [node], stamping its Gambit binding [SigilNode.label] when it is a reused source.
 * A [GambitNode] lowers to a `gambit` reference leaf instead. The label is applied by [copy] after the
 * body builds, re-inheriting the body's [EditorOrigin] so per-node errors still map.
 */
private fun buildExpr(node: Node, low: Low): SigilNode {
  if (node is GambitNode) return gambitLeaf(node, low)
  val out = buildExprBody(node, low)
  val label = low.labels[node] ?: return out
  val labeled = out.copy(label = label)
  low.trace?.let { trace -> trace[out]?.let { origin -> trace[labeled] = origin } } // inherit origin
  return labeled
}

/** A gambit reference leaf: `(gambit)` carrying its bound source's label. Unbound → a HOLE ("bind me"),
 *  rejected by strict lowering. A bound-but-dangling source is caught later by the compiler. */
private fun gambitLeaf(node: GambitNode, low: Low): SigilNode {
  // An unbound gambit (no source) has no label; strict lowering rejects it, lenient emits a label-less
  // `gambit` leaf so the compiler reports the dedicated GambitUnbound error onto this node ("wire me").
  val label = node.source?.let { low.labels[it] }
  if (label == null && !low.lenient) throw Incomplete("an unbound gambit")
  return SigilNode(SigilNode.GAMBIT, emptyList(), label, node.stableId.idOrNull())
      .from(low.trace, EditorOrigin.OfNode(node))
}

private fun buildExprBody(node: Node, low: Low): SigilNode {
  // A number circle lowers to (number <digit> <digit> …) in entry order; the compiler folds it.
  // Digits aren't separately addressable in the editor, so they share the number node's origin.
  if (node is NumberNode)
      return SigilNode(
              NUMBER_ID,
              node.glyphs.map { SigilNode(it.id).from(low.trace, EditorOrigin.OfNode(node)) },
              id = node.stableId.idOrNull(),
          )
          .from(low.trace, EditorOrigin.OfNode(node))

  // An if_else lowers to (if_else <condition> <then> <otherwise>). Topology: the if_else node has one
  // child — a ConditionNode — whose flat token list folds to (op A B) and whose two branch slots give
  // then/otherwise. So this one editor node + its child produce all three IR args.
  if (node.head?.id == IF_ELSE_ID) {
    val condSlot = node.head!!.input(0)
    val condNode = condSlot.child as? ConditionNode
    val cond =
        if (condNode != null) buildCondition(condNode, low)
        else if (low.lenient) hole(low, EditorOrigin.OfSlot(condSlot))
        else throw Incomplete("an if_else needs a condition")
    val thenArg = condNode?.let { buildSlot(it.thenSlot, low) } ?: hole(low, EditorOrigin.OfNode(node))
    val elseArg = condNode?.let { buildSlot(it.elseSlot, low) } ?: hole(low, EditorOrigin.OfNode(node))
    return SigilNode(IF_ELSE_ID, listOf(cond, thenArg, elseArg), id = node.stableId.idOrNull())
        .from(low.trace, EditorOrigin.OfNode(node))
  }

  val head =
      node.head
          ?: return if (low.lenient) hole(low, EditorOrigin.OfNode(node))
          else throw Incomplete("an empty circle")
  val args = mutableListOf<SigilNode>()

  // Head's sprouted inputs, in slot order = argument order (an accessor's ENTITY input among them).
  for (slot in head.inputs) args += buildSlot(slot, low)

  return SigilNode(head.id, args, id = node.stableId.idOrNull()).from(low.trace, EditorOrigin.OfNode(node))
}

private fun buildSlot(slot: Slot, low: Low): SigilNode =
    slot.child?.let { buildExpr(it, low) }
        ?: if (low.lenient) hole(low, EditorOrigin.OfSlot(slot))
        else throw Incomplete("empty '${slot.role}' slot")

private val IF_ELSE_ID = normalizeGlyph("if_else")

/**
 * Fold a [ConditionNode]'s flat token list into `(op A B)`: exactly one comparator, the value token(s)
 * before it are operand A, after it B. Lenient mode emits a [SigilNode.HOLE] (badged on the condition
 * node) for a missing/duplicate/edge comparator or a malformed operand; strict mode throws.
 */
private fun buildCondition(node: ConditionNode, low: Low): SigilNode {
  val tokens = node.tokens
  val opIdxs = tokens.indices.filter { isComparatorGlyph(tokens[it].head?.id) }
  fun bail(reason: String): SigilNode =
      if (low.lenient) hole(low, EditorOrigin.OfNode(node)) else throw Incomplete(reason)

  if (opIdxs.size != 1)
      return bail(if (opIdxs.isEmpty()) "the condition needs a comparator" else "the condition has more than one comparator")
  val opIdx = opIdxs[0]
  val before = tokens.subList(0, opIdx)
  val after = tokens.subList(opIdx + 1, tokens.size)
  if (before.isEmpty() || after.isEmpty()) return bail("the comparator needs an operand on both sides")

  val a = foldOperand(before, node, low)
  val b = foldOperand(after, node, low)
  return SigilNode(tokens[opIdx].head!!.id, listOf(a, b), id = tokens[opIdx].stableId.idOrNull())
      .from(low.trace, EditorOrigin.OfNode(tokens[opIdx]))
}

/**
 * Fold one operand run: an all-digit run → `(number …)`, a single value token → its own lowering (an
 * accessor with its subject, etc.). A mixed run (digits + a value glyph, or several value glyphs) is
 * malformed → hole/throw, badged on [owner].
 */
private fun foldOperand(run: List<Node>, owner: Node, low: Low): SigilNode {
  if (run.all { isDigitGlyph(it.head?.id) })
      return SigilNode(NUMBER_ID, run.map { SigilNode(it.head!!.id).from(low.trace, EditorOrigin.OfNode(it)) })
          .from(low.trace, EditorOrigin.OfNode(owner))
  if (run.size == 1) return buildExpr(run[0], low)
  return if (low.lenient) hole(low, EditorOrigin.OfNode(owner))
  else throw Incomplete("an operand mixes digits with a value glyph")
}

/** A fresh hole sentinel — never the shared singleton, so its [EditorOrigin] stays distinct. */
private fun hole(low: Low, origin: EditorOrigin): SigilNode =
    SigilNode(SigilNode.HOLE).from(low.trace, origin)
