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
 * One ordered item in the root inner ring. [Effect] applies behaviour; [Delay] pauses execution for
 * [ticks] (a NUMBER-typed expr) before the following steps run. The list order is the authoritative
 * cast order (= the editor's drag-reorderable inner ring), so a [Delay] sits exactly between the
 * effects it separates.
 */
sealed interface Step {
  data class Effect(val effect: CompiledEffect) : Step

  data class Delay(val ticks: Expr) : Step
}

/**
 * A compiled spell: an ordered, non-empty list of [steps] (the root inner ring — effects interleaved
 * with delays) plus root-level [conditions] (Type-1 gates) checked once before any effect applies.
 */
data class CompiledSigil(
    val steps: List<Step>,
    val conditions: List<CompiledCondition> = emptyList(),
) {
  /** Effects only, in order. Metrics/describe read this — delays are uncounted (free, v1). */
  val effects: List<CompiledEffect>
    get() = steps.mapNotNull { (it as? Step.Effect)?.effect }

  fun describe(): String =
      buildString {
            if (conditions.isNotEmpty())
                appendLine("conditions: ${conditions.joinToString { it.glyph.id }}")
            for (step in steps) when (step) {
              is Step.Delay -> appendLine("delay: ${step.ticks.describe()} ticks")
              is Step.Effect -> {
                val e = step.effect
                append("effect: ${e.glyph.id} @ ${e.target.describe()}")
                if (e.args.isNotEmpty()) append(" (${e.args.joinToString { it.describe() }})")
                if (e.conditions.isNotEmpty())
                    append(" | if: ${e.conditions.joinToString { it.glyph.id }}")
                appendLine()
              }
            }
          }
          .trimEnd()
}
