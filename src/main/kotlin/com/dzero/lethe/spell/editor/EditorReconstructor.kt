package com.dzero.lethe.spell.editor

import com.dzero.lethe.spell.ir.SigilNode

/**
 * Rebuild editor [Node]s from a lowered [SigilNode] subtree — the inverse of [EditorSerializer]'s
 * `buildExpr`. Used to bake a Runic Tablet's recorded subtree back into the spell editor (read), and
 * the same capability a future paste-from-S-expr would use. Pure / server-safe (no MC types), so it is
 * headless-provable (`/lethe reconstructtest`).
 *
 * Inverts each lowering case: a regular node = head glyph + its args filled into the head's sprouted
 * input slots; `(number d…)` = a [NumberNode] of digits; `(if_else cond then else)` = an `if_else`
 * node whose one condition slot holds a [ConditionNode] (token ring folded back from `(op A B)`, plus
 * the two branch slots); a `(gambit)` leaf = a [GambitNode] bound — in a second pass — to the node
 * that carried the same [SigilNode.label]. The subtree is gambit-closed (write-time guarantee), so
 * every referenced label has a source within it. Stable ids are NOT restored — the caller renumbers
 * via [RootNode.assignIds] (a paste renumbers under the destination), mirroring `clearIds`.
 */
object EditorReconstructor {

  private val NUMBER_ID = normalizeGlyph("number")
  private val IF_ELSE_ID = normalizeGlyph("if_else")

  fun reconstruct(subtree: SigilNode): Node {
    val sources = HashMap<Int, Node>() // label → the node that produces that reused value
    val refs = mutableListOf<Pair<GambitNode, Int>>() // gambit leaf → the label it reuses
    val root = build(subtree, sources, refs)
    for ((gambit, label) in refs) gambit.source = sources[label]
    return root
  }

  private fun build(n: SigilNode, sources: HashMap<Int, Node>, refs: MutableList<Pair<GambitNode, Int>>): Node {
    // A gambit leaf is a *reference*, not a source — record it for the second pass, don't register it.
    if (n.glyph == SigilNode.GAMBIT) {
      val g = GambitNode()
      n.label?.let { refs += g to it }
      return g
    }
    val node = buildBody(n, sources, refs)
    n.label?.let { sources[it] = node } // a node carrying a label is a reused gambit source
    return node
  }

  private fun buildBody(n: SigilNode, sources: HashMap<Int, Node>, refs: MutableList<Pair<GambitNode, Int>>): Node =
      when (normalizeGlyph(n.glyph)) {
        NUMBER_ID -> NumberNode().also { num -> n.args.forEach { num.addDigit(it.glyph) } }
        IF_ELSE_ID -> buildIfElse(n, sources, refs)
        else -> nodeFor(n.glyph).also { fillInputs(it, n.args, sources, refs) }
      }

  /** Fill [node]'s head input slots from [args] in order (a HOLE leaves the slot empty). */
  private fun fillInputs(
      node: Node,
      args: List<SigilNode>,
      sources: HashMap<Int, Node>,
      refs: MutableList<Pair<GambitNode, Int>>,
  ) {
    val inputs = node.head?.inputs ?: return
    args.forEachIndexed { i, arg ->
      if (i < inputs.size && arg.glyph != SigilNode.HOLE) inputs[i].child = build(arg, sources, refs)
    }
  }

  // (if_else cond then else): the if_else node has one child — a ConditionNode in its condition slot —
  // whose token ring folds from cond=(op A B) and whose two branch slots take then/otherwise.
  private fun buildIfElse(n: SigilNode, sources: HashMap<Int, Node>, refs: MutableList<Pair<GambitNode, Int>>): Node {
    val node = nodeFor(IF_ELSE_ID)
    val cond = ConditionNode()
    node.head?.inputs?.firstOrNull()?.child = cond
    val condSig = n.args.getOrNull(0)
    // cond is (op A B): A's tokens, the comparator token, then B's tokens.
    if (condSig != null && condSig.glyph != SigilNode.HOLE && condSig.args.size == 2) {
      addOperandTokens(cond, condSig.args[0], sources, refs)
      cond.addToken(condSig.glyph)
      addOperandTokens(cond, condSig.args[1], sources, refs)
    }
    n.args.getOrNull(1)?.takeIf { it.glyph != SigilNode.HOLE }?.let { cond.thenSlot.child = build(it, sources, refs) }
    n.args.getOrNull(2)?.takeIf { it.glyph != SigilNode.HOLE }?.let { cond.elseSlot.child = build(it, sources, refs) }
    return node
  }

  // One operand of a comparator: a number folds back to a run of digit tokens; any other value is a
  // single token whose own inputs (an accessor's ENTITY, a length/plus operand) are filled in place.
  private fun addOperandTokens(
      cond: ConditionNode,
      operand: SigilNode,
      sources: HashMap<Int, Node>,
      refs: MutableList<Pair<GambitNode, Int>>,
  ) {
    if (operand.glyph == SigilNode.GAMBIT) {
      // A gambit operand is a reference token — rebuild as a GambitNode and record it for the
      // second-pass source binding (mirrors `build`), else its wire is lost on reconstruct.
      val g = cond.addGambitToken()
      operand.label?.let { refs += g to it }
    } else if (normalizeGlyph(operand.glyph) == NUMBER_ID) {
      operand.args.forEach { cond.addToken(it.glyph) }
    } else {
      val token = cond.addToken(operand.glyph)
      fillInputs(token, operand.args, sources, refs)
    }
  }
}
