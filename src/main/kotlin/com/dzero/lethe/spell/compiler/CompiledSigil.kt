package com.dzero.lethe.spell.compiler

import com.dzero.lethe.spell.glyph.GlyphDef

data class CompiledCondition(
    val glyph: GlyphDef,
    val threshold: Expr? = null,
)

data class CompiledEffect(
    val glyph: GlyphDef,
    val args: List<Expr> = emptyList(),
    val conditions: List<CompiledCondition> = emptyList(),
)

data class CompiledTarget(
    val glyph: GlyphDef,
    val radius: Expr? = null,
    val conditions: List<CompiledCondition> = emptyList(),
    val effects: List<CompiledEffect>,
)

data class CompiledSigil(val target: CompiledTarget) {
  fun describe(): String =
      buildString {
            appendLine(
                "target: ${target.glyph.id}" +
                    (target.radius?.let { " (radius=${it.describe()})" } ?: "")
            )
            if (target.conditions.isNotEmpty())
                appendLine("  conditions: ${target.conditions.joinToString { it.glyph.id }}")
            for (e in target.effects) {
              append("  effect: ${e.glyph.id}")
              if (e.args.isNotEmpty()) append(" (${e.args.joinToString { it.describe() }})")
              if (e.conditions.isNotEmpty())
                  append(" | if: ${e.conditions.joinToString { it.glyph.id }}")
              appendLine()
            }
          }
          .trimEnd()
}
