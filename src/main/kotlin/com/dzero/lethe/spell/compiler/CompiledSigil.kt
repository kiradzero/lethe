package com.dzero.lethe.spell.compiler

import com.dzero.lethe.spell.glyph.GlyphDef

data class CompiledCondition(
    val glyph: GlyphDef,
    val threshold: Double = 0.0,
)

data class CompiledEffect(
    val glyph: GlyphDef,
    val magnitude: Double = 0.0,
    val conditions: List<CompiledCondition> = emptyList(),
)

data class CompiledTarget(
    val glyph: GlyphDef,
    val radius: Double = 0.0,
    val conditions: List<CompiledCondition> = emptyList(),
    val effects: List<CompiledEffect>,
)

data class CompiledSigil(val target: CompiledTarget) {
    fun describe(): String = buildString {
        appendLine("target: ${target.glyph.id}" + if (target.radius > 0) " (radius=${target.radius})" else "")
        if (target.conditions.isNotEmpty())
            appendLine("  conditions: ${target.conditions.joinToString { it.glyph.id }}")
        for (e in target.effects) {
            append("  effect: ${e.glyph.id}")
            if (e.magnitude != 0.0) append(" (mag=${e.magnitude})")
            if (e.conditions.isNotEmpty()) append(" | if: ${e.conditions.joinToString { it.glyph.id }}")
            appendLine()
        }
    }.trimEnd()
}
