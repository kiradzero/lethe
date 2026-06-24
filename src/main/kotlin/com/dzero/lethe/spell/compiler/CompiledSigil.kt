package com.dzero.lethe.spell.compiler

import com.dzero.lethe.spell.glyph.GlyphDef

/** Stable identifier for a shared sub-expression (Gambit binding) within one [CompiledSigil]. */
@JvmInline value class BindingId(val raw: Int)

/**
 * One effect application. [target] is an [ValueType.ENTITY][com.dzero.lethe.spell.glyph.ValueType]
 * expression (the first input slot) resolving the entities this effect acts on; [args] are the
 * remaining typed inputs (magnitude, destination, …).
 */
data class CompiledEffect(
    val glyph: GlyphDef,
    val target: Expr,
    val args: List<Expr> = emptyList(),
    /**
     * The originating editor node's stable id ([com.dzero.lethe.spell.ir.SigilNode.id]), carried
     * through compilation so the runtime can address this execution point — the VFX-annotation key
     * ("when this effect fires, play that effect"). Null for a synthetic/unannotated effect (e.g. a
     * dev-command-built proof). The whole-spell chain editor `stableId` → `SigilNode.id` →
     * `CompiledEffect.id` now reaches the runtime; the VFX layer (future) keys triggers off it.
     */
    val id: Int? = null,
    /**
     * Precomputed functional (perCast) μ of this effect's target+arg trees
     * ([com.dzero.lethe.spell.metrics.SpellMetrics.effectFunctionalCost]), baked by the compiler so the
     * runtime charges it without re-walking the exprs per effect **per tick** (docs/cast-performance.md
     * §L1). `NaN` on a hand-built effect (dev proofs) that never reaches the per-tick charge path. A
     * drift-rescale preserves it via `copy` — structural cost is magnitude-independent, so a drifted
     * effect keeps the original price (and an interruption resume no longer inflates it).
     */
    val functionalCost: Double = Double.NaN,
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
  data class Hold(val value: Expr, val functionalCost: Double = Double.NaN) : Step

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

  /**
   * Explicit iteration (`for_each`): runs [body] once per element of [source] (a `LIST_ENTITY`),
   * with `each` bound to the current element for that iteration. The sole iteration construct going
   * forward (supersedes implicit per-effect iteration + [Stagger]); see docs/for-each.md.
   *
   * [period] (NUMBER ticks, optional) spreads the iteration over time: when > 0 and the list has > 1
   * element, one element's [body] fires every [period] ticks and later steps block until the loop
   * drains — the body-level generalisation of [Stagger] (phase 2a). Null / ≤ 0 / a single element runs
   * the whole loop synchronously into the current tick. [body] is effects + `no_effect` only; a
   * `delay` *between* body steps (arbitrary mid-body time-spreading) is the phase-2b continuation VM,
   * still rejected by the compiler.
   *
   * [needsPerElementCtx] is a compile-time tag (set by `SigilCompiler`, default conservatively `true`):
   * does this body reference a loop-local binding (one in [CompiledSigil.loopLocal])? Only then does the
   * runtime need a per-element `SpellContext` copy to isolate the `loopCache`; otherwise it sets
   * `currentTarget` in place per element (each effect's fire closure re-binds it anyway), so a plain AoE
   * loop costs zero per-element allocation. See docs/for-each.md §4b.
   */
  data class ForEach(
      val source: Expr,
      val body: List<Step>,
      val period: Expr? = null,
      val needsPerElementCtx: Boolean = true,
  ) : Step
}

/**
 * A compiled spell: an ordered, non-empty list of [steps] (the root inner ring — effects interleaved
 * with delays).
 */
data class CompiledSigil(
    val steps: List<Step>,
    /** Shared sub-expressions reused via [Expr.Gambit]; evaluated once per cast (memoized). */
    val bindings: Map<BindingId, Expr> = emptyMap(),
    /**
     * Bindings that read `each` (directly or transitively) — **loop-local**: memoized per for_each
     * element rather than whole-cast, so a value like `velocity(each)` shared by several body effects
     * is computed once per element. The compiler guarantees these are only referenced inside a
     * for_each body; the runtime resolves them on [com.dzero.lethe.spell.runtime.SpellContext.loopCache]
     * (reset per element) instead of the whole-cast cache. See docs/for-each.md §5.
     */
    val loopLocal: Set<BindingId> = emptySet(),
) {
  /** Effects only, in order — a stagger's wrapped body included, so μ/ξ price it like any effect.
   * Metrics/describe read this — delays are uncounted (free, v1). */
  val effects: List<CompiledEffect>
    get() =
        steps.flatMap {
          when (it) {
            is Step.Effect -> listOf(it.effect)
            is Step.Stagger -> listOf(it.body)
            // A for_each body's effects are priced once each (a per-element estimate, like `area`).
            is Step.ForEach -> it.body.filterIsInstance<Step.Effect>().map { e -> e.effect }
            is Step.Delay,
            is Step.Hold,
            is Step.Record -> emptyList()
          }
        }

  fun describe(): String =
      buildString {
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
                appendLine()
              }
              is Step.Effect -> {
                val e = step.effect
                append("effect: ${e.glyph.id} @ ${e.target.describe()}")
                if (e.args.isNotEmpty()) append(" (${e.args.joinToString { it.describe() }})")
                appendLine()
              }
              is Step.ForEach -> {
                val every = step.period?.let { " every ${it.describe()}" } ?: ""
                appendLine("for_each ${step.source.describe()}$every:")
                for (b in step.body) when (b) {
                  is Step.Effect -> {
                    val e = b.effect
                    append("  effect: ${e.glyph.id} @ ${e.target.describe()}")
                    if (e.args.isNotEmpty()) append(" (${e.args.joinToString { it.describe() }})")
                    appendLine()
                  }
                  else -> appendLine("  $b")
                }
              }
            }
          }
          .trimEnd()
}
