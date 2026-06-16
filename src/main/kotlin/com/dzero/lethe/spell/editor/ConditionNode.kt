package com.dzero.lethe.spell.editor

import com.dzero.lethe.spell.glyph.ValueType

/**
 * The condition container of an `if_else`. Topology: the `if_else` node has exactly one child
 * — this [ConditionNode] — and the two branch slots [thenSlot]/[elseSlot] hang off *it* (not off the
 * `if_else` glyph). So a branch fans out from the decision point.
 *
 * Like a [NumberNode] it is **headless**: its [tokens] are a flat ordered ring of comparison glyphs
 * (value token(s), one comparator, digit tokens) edited exactly like number digits — even ring
 * distribution, drag to reorder, per-glyph delete, no outlines. The list folds by position to
 * `(op A B)` (see EditorSerializer): the value token(s) before the comparator are operand A, those
 * after are B; an accessor token sprouts its ENTITY input outside via the normal operand-slot
 * machinery; a number operand is a run of inline digit tokens. A comparator's own declared slots are
 * inert here — operands are sibling tokens.
 */
class ConditionNode : Node(null) {
  /** Ordered condition tokens: value glyphs, one comparator, digit glyphs. Reordered/deleted like digits. */
  val tokens: MutableList<Node> = mutableListOf()

  /** The `then` branch slot. Its type is a placeholder — the compiler infers the branch type. */
  val thenSlot: Slot = Slot(ValueType.NUMBER, "then")

  /** The `otherwise` branch slot. */
  val elseSlot: Slot = Slot(ValueType.NUMBER, "otherwise")

  /** Append a condition token holding [glyph] (a comparator, value accessor, or digit); returns it. */
  fun addToken(glyph: String): Node = nodeFor(glyph).also { tokens += it }

  /** Append a fresh gambit reference as an operand token (a leaf, armed for wiring); returns it. */
  fun addGambitToken(): GambitNode = GambitNode().also { tokens += it }

  /** Remove the token at [index] (per-glyph delete); returns it, or null if out of range. */
  fun removeToken(index: Int): Node? = tokens.getOrNull(index)?.also { tokens.removeAt(index) }

  /** Move the token at [from] to [to] (drag-reorder, like digits); a no-op if either index is invalid. */
  fun moveToken(from: Int, to: Int) {
    if (from !in tokens.indices || to !in tokens.indices || from == to) return
    tokens.add(to, tokens.removeAt(from))
  }

  /** The two branch slots are this node's children (the comparison tokens are container content). */
  override fun slots(): List<Slot> = listOf(thenSlot, elseSlot)

  /**
   * The `(token index → its input slot)` pairs of *compound* operand tokens (e.g. `length`, `plus`):
   * their own value inputs, which sprout outside the ring as ordinary mandala children. Distinct from
   * [slots] (the then/else branches) and **unconditional** (an operand is not a branch). Comparator
   * tokens are excluded — their declared slots are inert here, operands are sibling tokens — and
   * a digit token contributes none (no value inputs); an accessor token contributes its ENTITY input.
   */
  fun operandSlots(): List<Pair<Int, Slot>> =
      tokens.flatMapIndexed { i, tok ->
        if (isComparatorGlyph(tok.head?.id)) emptyList() else tok.slots().map { i to it }
      }
}
