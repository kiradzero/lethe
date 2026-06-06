package com.dzero.lethe.spell.editor

import com.dzero.lethe.Lethe

/**
 * Helpers shared by the two ring-of-glyph containers — the number circle ([NumberNode] digits) and the
 * if_else circle ([ConditionNode] condition tokens). Both distribute a flat ordered glyph sequence on a ring
 * and fold runs of digits into a number, so the glyph-classification predicates live here.
 */

private val DIGIT_IDS: Set<String> =
    ((0..9).map { "${Lethe.MOD_ID}:val_$it" } + "${Lethe.MOD_ID}:val_neg" + "${Lethe.MOD_ID}:val_dot")
        .toSet()

private val COMPARATOR_IDS: Set<String> =
    listOf("lt", "gt", "le", "ge", "eq", "neq").map { "${Lethe.MOD_ID}:$it" }.toSet()

/** True when [glyph] is a number digit/sign/point (only meaningful inside a number circle / condition). */
fun isDigitGlyph(glyph: String?): Boolean = glyph != null && normalizeGlyph(glyph) in DIGIT_IDS

/** True when [glyph] is a comparison operator (`lt`/`gt`/`le`/`ge`/`eq`/`neq`). */
fun isComparatorGlyph(glyph: String?): Boolean = glyph != null && normalizeGlyph(glyph) in COMPARATOR_IDS

/**
 * Structural error in an [ConditionNode]'s flat condition (for the live editor badge), or null when it is
 * well-formed: exactly one comparator with at least one value token on each side. Operand/type errors
 * (e.g. a non-NUMBER operand) still surface through the compiler; this only covers the comparator
 * placement, which otherwise lowers to a filtered `MissingValue` hole and shows nothing.
 */
fun conditionStructureError(node: ConditionNode): String? {
  val tokens = node.tokens
  val ops = tokens.indices.filter { isComparatorGlyph(tokens[it].head?.id) }
  return when {
    tokens.isEmpty() -> "empty condition"
    ops.isEmpty() -> "the condition needs a comparator (e.g. <, ==)"
    ops.size > 1 -> "the condition has more than one comparator"
    ops[0] == 0 || ops[0] == tokens.lastIndex -> "the comparator needs an operand on both sides"
    else -> null
  }
}
