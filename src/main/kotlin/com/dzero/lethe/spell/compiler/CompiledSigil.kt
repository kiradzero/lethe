package com.dzero.lethe.spell.compiler

import com.dzero.lethe.spell.glyph.GlyphDef

/** Stable identifier for a shared sub-expression (Gambit binding) within one [CompiledSigil]. */
@JvmInline value class BindingId(val raw: Int)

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

  /**
   * The `no_effect` anchor: evaluates [value] (forcing its computation — and any Gambit snapshot —
   * at this point in cast order) and applies no behaviour. Its purpose is to put a value on the
   * unconditional main path so a gambit can reuse it.
   */
  data class Hold(val value: Expr) : Step

  /**
   * Spreads one [body] effect's resolved targets over time: its target/condition set is snapshotted
   * at this point in cast order, then one element is applied every [period] ticks (a NUMBER-typed
   * expr). Execution is **blocking** — the steps after the stagger resume only once its last element
   * has fired (the delay-window discount of §2). A non-list body collapses to a single emission.
   */
  data class Stagger(val body: CompiledEffect, val period: Expr) : Step

  /**
   * The `write_runic_tablet` directive: records [value]'s subtree onto a held Runic Tablet. The write
   * itself is performed at submission (where the raw [com.dzero.lethe.spell.ir.SigilNode] is available)
   * and short-circuits the cast, so this step never reaches the runtime; it exists so the spell compiles
   * (counts as a "real" step) and so its subtree's ξ/μ show in the editor HUD.
   */
  data class Record(val value: Expr) : Step
}

/**
 * A compiled spell: an ordered, non-empty list of [steps] (the root inner ring — effects interleaved
 * with delays) plus root-level [conditions] (Type-1 gates) checked once before any effect applies.
 */
data class CompiledSigil(
    val steps: List<Step>,
    val conditions: List<CompiledCondition> = emptyList(),
    /** Shared sub-expressions reused via [Expr.Gambit]; evaluated once per cast (memoized). */
    val bindings: Map<BindingId, Expr> = emptyMap(),
) {
  /** Effects only, in order — a stagger's wrapped body included, so μ/ξ price it like any effect.
   * Metrics/describe read this — delays are uncounted (free, v1). */
  val effects: List<CompiledEffect>
    get() =
        steps.mapNotNull {
          when (it) {
            is Step.Effect -> it.effect
            is Step.Stagger -> it.body
            is Step.Delay,
            is Step.Hold,
            is Step.Record -> null
          }
        }

  fun describe(): String =
      buildString {
            if (conditions.isNotEmpty())
                appendLine("conditions: ${conditions.joinToString { it.glyph.id }}")
            if (bindings.isNotEmpty())
                appendLine("bindings: ${bindings.entries.joinToString { "#${it.key.raw}=${it.value.describe()}" }}")
            for (step in steps) when (step) {
              is Step.Delay -> appendLine("delay: ${step.ticks.describe()} ticks")
              is Step.Hold -> appendLine("hold: ${step.value.describe()}")
              is Step.Record -> appendLine("record: ${step.value.describe()}")
              is Step.Stagger -> {
                val e = step.body
                append("stagger every ${step.period.describe()}: ${e.glyph.id} @ ${e.target.describe()}")
                if (e.args.isNotEmpty()) append(" (${e.args.joinToString { it.describe() }})")
                if (e.conditions.isNotEmpty())
                    append(" | if: ${e.conditions.joinToString { it.glyph.id }}")
                appendLine()
              }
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
