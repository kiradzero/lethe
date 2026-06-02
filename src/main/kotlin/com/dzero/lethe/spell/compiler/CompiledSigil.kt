package com.dzero.lethe.spell.compiler

import com.dzero.lethe.spell.glyph.GlyphDef

data class CompiledCondition(
    val glyph: GlyphDef,
    val threshold: Expr? = null,
)

/**
 * One effect application. [target] is an [ValueType.ENTITY][com.dzero.lethe.spell.glyph.ValueType]
 * expression (the first input slot) resolving the entities this effect acts on; [args] are the
 * remaining typed inputs (magnitude, destination, …); [conditions] gate it per resolved entity.
 */
data class CompiledEffect(
    val glyph: GlyphDef,
    val target: Expr,
    val args: List<Expr> = emptyList(),
    val conditions: List<CompiledCondition> = emptyList(),
)

/**
 * A compiled spell: an ordered, non-empty list of [effects] (the root inner list) plus root-level
 * [conditions] (Type-1 gates) checked once before any effect applies.
 */
data class CompiledSigil(
    val effects: List<CompiledEffect>,
    val conditions: List<CompiledCondition> = emptyList(),
) {
  fun describe(): String =
      buildString {
            if (conditions.isNotEmpty())
                appendLine("conditions: ${conditions.joinToString { it.glyph.id }}")
            for (e in effects) {
              append("effect: ${e.glyph.id} @ ${e.target.describe()}")
              if (e.args.isNotEmpty()) append(" (${e.args.joinToString { it.describe() }})")
              if (e.conditions.isNotEmpty())
                  append(" | if: ${e.conditions.joinToString { it.glyph.id }}")
              appendLine()
            }
          }
          .trimEnd()
}
