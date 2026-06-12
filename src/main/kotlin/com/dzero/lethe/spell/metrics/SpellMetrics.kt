package com.dzero.lethe.spell.metrics

import com.dzero.lethe.spell.compiler.BindingId
import com.dzero.lethe.spell.compiler.CompiledCondition
import com.dzero.lethe.spell.compiler.CompiledEffect
import com.dzero.lethe.spell.compiler.CompiledSigil
import com.dzero.lethe.spell.compiler.Expr
import com.dzero.lethe.spell.compiler.Step
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.glyph.ValueType
import com.dzero.lethe.spell.runtime.MAX_LIST_ELEMENTS
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

// Pure metric functions over a compiled sigil. ξ (complexity) drives drift; μ (mana) is the sum of
// every glyph's own mana cost. Tuning holds the ξ + drift constants; per-glyph mana coefficients live
// on the glyphs (GlyphDef.mana). Numbers are placeholders for playtest calibration.
object SpellMetrics {

  object Tuning {
    const val XI_WIDTH = 1.0 // b — per-node complexity (tree size)
    const val XI_DEPTH = 0.5 // a — per-node depth weight (path-length sum; deep nesting costs more)
    // ξ_load target-type weights (§2: self low, others high, blocks between). Stubs for playtest.
    const val LOAD_WEIGHT_SELF = 0.2 // buffs/movement/light on yourself
    const val LOAD_WEIGHT_ENTITY = 1.0 // anything aimed at another entity (per entity)
    const val LOAD_WEIGHT_BLOCK = 0.3 // world edits (per block position)
    const val AREA_ENTITIES_PER_RADIUS = 1.0 // nominal crowd density: expected entities per block of radius
    const val AREA_CARDINALITY_CAP = 32.0 // an area can't claim more than this many nominal targets
    const val WINDOW_TICKS = 20.0 // ξ_load time window (§2 "≈ 1 s"): stability limits peak, not total
    const val XI_LOAD_FLOOR_K = 0.3 // ξ_eff ≥ k·ξ_total: slicing an apocalypse still pays 30%
    const val NOMINAL_HEALTH = 14.0 // expected *current* HP (below max, so maxHP−HP ≈ missing HP)
    const val NOMINAL_MAX_HEALTH = 20.0 // expected max HP (a player's full bar)
    const val NOMINAL_RADIUS = 8.0 // assumed AoE radius when the radius is only known at cast time
    const val DRIFT_SCALE = 1.13 // φ at 50% drift is 1.0 (θ=ξ): scale = 1/∛(ln2)
    const val DRIFT_EXP = 3.0 // cubic steepness — a gradient with a still-decisive threshold
  }

  data class Metrics(
      val xiStruct: Double,
      val xiLoad: Double,
      val mana: Double,
  ) {
    /** ξ = description structure + effective (peak-windowed, floored) world load. The single number
     * φ/drift/HUD read. */
    val xi: Double
      get() = xiStruct + xiLoad

    // Kept as an alias so existing callers (caster/submission/HUD) read one name.
    val totalMana: Double
      get() = mana

    // φ = θ/ξ. With ξ = 0 (no real structure) harmony is unbounded: nothing can drift.
    fun harmony(theta: Double): Double = if (xi <= 0.0) Double.POSITIVE_INFINITY else theta / xi

    fun driftProbability(theta: Double): Double = SpellMetrics.driftProbability(harmony(theta))
  }

  fun compute(sigil: CompiledSigil): Metrics {
    val load = loadProfile(sigil)
    return Metrics(
        xiStruct = xiStruct(sigil),
        // Peak window, floored at k·total (§2): the delay/stagger discount never erases the load.
        xiLoad = max(load.peak, Tuning.XI_LOAD_FLOOR_K * load.total),
        mana = mana(sigil))
  }

  // ξ_struct = structural complexity of the whole tree = (b·w + a·Σ depth) / Π_conds (1+sel_c).
  //   w  = node count (effects + their target/arg expr subtrees; conditions are NOT counted),
  //   Σ depth = path-length sum (each node weighted by its depth → deep nesting costs more, smoothly),
  //   Π (1+sel_c) = limiting-condition discount: a gate (if_night, …) narrows the spell's scope, so it
  //                 lowers complexity. (Type-2 control-flow conditions, when added, will instead add
  //                 structural nodes.)
  private fun xiStruct(sigil: CompiledSigil): Double {
    var w = 0
    var sumDepth = 0

    fun visit(e: Expr, depth: Int) {
      // Gambit ξ is per-reference: re-walk the bound subtree as if inlined here, so abstraction never
      // lowers complexity (every reference — home use included — pays the full subtree).
      if (e is Expr.Gambit) {
        sigil.bindings[e.id]?.let { visit(it, depth) }
        return
      }
      w++
      sumDepth += depth
      when (e) {
        is Expr.Arith -> {
          visit(e.lhs, depth + 1)
          visit(e.rhs, depth + 1)
        }
        is Expr.RayBlock -> {
          visit(e.origin, depth + 1)
          visit(e.direction, depth + 1)
        }
        is Expr.RayFacing -> {
          visit(e.origin, depth + 1)
          visit(e.direction, depth + 1)
        }
        is Expr.RayEntity -> {
          visit(e.origin, depth + 1)
          visit(e.direction, depth + 1)
        }
        is Expr.Cube -> {
          visit(e.cornerA, depth + 1)
          visit(e.cornerB, depth + 1)
        }
        is Expr.MakeVec3 -> {
          visit(e.x, depth + 1)
          visit(e.y, depth + 1)
          visit(e.z, depth + 1)
        }
        is Expr.Length -> visit(e.vector, depth + 1)
        is Expr.Targets -> {
          e.radius?.let { visit(it, depth + 1) }
          e.center?.let { visit(it, depth + 1) }
        }
        is Expr.Compare -> {
          visit(e.lhs, depth + 1)
          visit(e.rhs, depth + 1)
        }
        is Expr.If -> {
          visit(e.cond, depth + 1)
          visit(e.then, depth + 1)
          visit(e.otherwise, depth + 1)
        }
        is Expr.Read,
        is Expr.Num,
        is Expr.Skip -> {} // leaf: continue counts as a drawn node (w/Σdepth), like a number
        is Expr.Gambit -> {} // handled by the early return above
      }
    }

    for (effect in sigil.effects) {
      w++ // the effect node itself, at depth 1
      sumDepth += 1
      visit(effect.target, 2)
      effect.args.forEach { visit(it, 2) }
    }
    // The no_effect anchor glyph is free, but its held value is a real computation — count it.
    for (step in sigil.steps) if (step is Step.Hold) visit(step.value, 1)
    // A stagger wrapper is a drawn node (its body already counts via `effects`); its period too.
    for (step in sigil.steps) if (step is Step.Stagger) {
      w++
      sumDepth += 1
      visit(step.period, 2)
    }

    val base = Tuning.XI_WIDTH * w + Tuning.XI_DEPTH * sumDepth
    val allConds = sigil.conditions + sigil.effects.flatMap { it.conditions }
    return base / selectivity(allConds)
  }

  // μ = Σ over every glyph of its own mana function. Effects price by their scalar magnitude; the
  // selector/accessor glyphs embedded in exprs price via their GlyphDef (only `area` is non-zero
  // today); conditions price by their threshold. Additive — AoE is just the `area` glyph's cost.
  private fun mana(sigil: CompiledSigil): Double {
    var total = 0.0

    fun walk(e: Expr) {
      // Per-reference, mirroring ξ: a gambit prices the bound subtree's glyphs at every reference.
      if (e is Expr.Gambit) {
        sigil.bindings[e.id]?.let { walk(it) }
        return
      }
      total += exprGlyphMana(e)
      when (e) {
        is Expr.Arith -> {
          walk(e.lhs)
          walk(e.rhs)
        }
        is Expr.RayBlock -> {
          walk(e.origin)
          walk(e.direction)
        }
        is Expr.RayFacing -> {
          walk(e.origin)
          walk(e.direction)
        }
        is Expr.RayEntity -> {
          walk(e.origin)
          walk(e.direction)
        }
        is Expr.Cube -> {
          walk(e.cornerA)
          walk(e.cornerB)
        }
        is Expr.MakeVec3 -> {
          walk(e.x)
          walk(e.y)
          walk(e.z)
        }
        is Expr.Length -> walk(e.vector)
        is Expr.Targets -> {
          e.radius?.let { walk(it) }
          e.center?.let { walk(it) }
        }
        is Expr.Compare -> {
          walk(e.lhs)
          walk(e.rhs)
        }
        is Expr.If -> {
          walk(e.cond)
          walk(e.then)
          walk(e.otherwise)
        }
        is Expr.Read,
        is Expr.Num,
        is Expr.Skip -> {}
        is Expr.Gambit -> {} // handled by the early return above
      }
    }

    for (effect in sigil.effects) {
      // Energy scales with how much world gets changed: a list-targeted effect pays its own glyph
      // cost once per element (same static cardinality + pessimism as ξ_load). Deliberately NOT
      // window-discounted — stagger/delays spread the peak (ξ), never the energy (μ).
      total +=
          effect.glyph.mana.eval(effectMagnitude(effect)) *
              targetCardinality(effect.target, sigil.bindings)
      walk(effect.target)
      effect.args.forEach { walk(it) }
    }
    for (step in sigil.steps) if (step is Step.Hold) walk(step.value)
    // The stagger wrapper itself is free (default Const(0)); its period expr prices its glyphs.
    for (step in sigil.steps) if (step is Step.Stagger) walk(step.period)
    for (c in sigil.conditions + sigil.effects.flatMap { it.conditions }) {
      total += c.glyph.mana.eval(c.threshold?.let { estimate(it) })
    }
    return total
  }

  // ── ξ_load (stability-system F2): per-effect world-impact load ─────────────
  // load = base × targetWeight × cardinality. Base is the effect glyph's own xi (dormant on EFFECT
  // glyphs until now; conditions keep reading theirs as selectivity). Unknowns resolve pessimistically
  // — the analysis runs pre-cast (HUD + drift roll), so an unknowable size must not read as free power.

  /** Static world-impact load of one effect. Windowing spreads the per-element part (F3). */
  fun effectLoad(effect: CompiledEffect, bindings: Map<BindingId, Expr>): Double {
    val (unit, n) = loadParts(effect, bindings)
    return unit * n
  }

  // (load per element, element count) — split so a stagger can place elements in separate windows.
  private fun loadParts(
      effect: CompiledEffect,
      bindings: Map<BindingId, Expr>,
  ): Pair<Double, Double> =
      effect.glyph.xi * targetWeight(effect.target, bindings) to
          targetCardinality(effect.target, bindings)

  // Weight by what the target *is* (§2: no combat tags — target type only). SELF is the one cheap
  // case; any other entity costs full; block positions sit between. If branches take the worse side.
  private fun targetWeight(e: Expr, bindings: Map<BindingId, Expr>): Double =
      when (e) {
        is Expr.Targets ->
            if (e.kind == Expr.TargetKind.SELF) Tuning.LOAD_WEIGHT_SELF
            else Tuning.LOAD_WEIGHT_ENTITY
        is Expr.If -> max(targetWeight(e.then, bindings), targetWeight(e.otherwise, bindings))
        is Expr.Gambit -> bindings[e.id]?.let { targetWeight(it, bindings) } ?: weightOf(e.type)
        else -> weightOf(e.type)
      }

  private fun weightOf(t: ValueType): Double =
      when (t) {
        ValueType.VEC3,
        ValueType.LIST_VEC3 -> Tuning.LOAD_WEIGHT_BLOCK
        else -> Tuning.LOAD_WEIGHT_ENTITY // entities — and anything odd reads pessimistically
      }

  // Static cardinality of a target: how many elements the effect maps over. Singles are 1; `area` is
  // a nominal crowd from its radius (capped); `cube` is exact when its corners fold, else the
  // whole-cast cap (a runtime-sized cube must read as maximally dangerous — see the F decisions).
  private fun targetCardinality(e: Expr, bindings: Map<BindingId, Expr>): Double =
      when (e) {
        is Expr.Cube -> cubeCardinality(e)
        is Expr.Targets ->
            when (e.kind) {
              Expr.TargetKind.SELF -> 1.0
              Expr.TargetKind.AREA ->
                  min(
                      (e.radius?.let { estimate(it) } ?: Tuning.NOMINAL_RADIUS) *
                          Tuning.AREA_ENTITIES_PER_RADIUS,
                      Tuning.AREA_CARDINALITY_CAP)
            }
        is Expr.If ->
            max(targetCardinality(e.then, bindings), targetCardinality(e.otherwise, bindings))
        is Expr.Gambit ->
            bindings[e.id]?.let { targetCardinality(it, bindings) } ?: cardinalityOf(e.type)
        is Expr.Skip -> 0.0 // ⊥ abandons the effect: nothing runs
        else -> 1.0 // single position / single entity (ray hits etc.)
      }

  // Pessimistic cardinality by type alone (an unresolvable gambit — defensive, compiler binds all).
  private fun cardinalityOf(t: ValueType): Double =
      when (t) {
        ValueType.LIST_VEC3 -> MAX_LIST_ELEMENTS.toDouble()
        ValueType.LIST_ENTITY -> Tuning.AREA_CARDINALITY_CAP
        else -> 1.0
      }

  // Exact block count when both corners fold to constants (floored per component, matching the
  // runtime's BlockPos.containing + inclusive betweenClosed); otherwise the pessimistic cap. Clamped
  // to the cap either way — the runtime budget never lets a cast generate more.
  private fun cubeCardinality(c: Expr.Cube): Double {
    val a = constVec3(c.cornerA) ?: return MAX_LIST_ELEMENTS.toDouble()
    val b = constVec3(c.cornerB) ?: return MAX_LIST_ELEMENTS.toDouble()
    val n =
        (abs(floor(a[0]) - floor(b[0])) + 1) *
            (abs(floor(a[1]) - floor(b[1])) + 1) *
            (abs(floor(a[2]) - floor(b[2])) + 1)
    return min(n, MAX_LIST_ELEMENTS.toDouble())
  }

  // Componentwise constant fold of a vec3 expr: only a literal-built make_vec3 folds (ray results,
  // accessor reads, branches are cast-time values → null).
  private fun constVec3(e: Expr): DoubleArray? {
    if (e !is Expr.MakeVec3) return null
    val x = e.x.constValue() ?: return null
    val y = e.y.constValue() ?: return null
    val z = e.z.constValue() ?: return null
    return doubleArrayOf(x, y, z)
  }

  // ── ξ_load (stability-system F3): time-window bucketing ────────────────────
  // Stability is limited by peak power per window, not total energy (§2). A virtual clock walks the
  // straight-line step list (no statement-if exists): a Delay advances it by the static estimate of
  // its ticks (unknown → 0, pessimistic: no discount for a delay we can't size), an Effect lands its
  // whole load on the current window, a Stagger drops one element per period and — blocking, like the
  // runtime — advances the clock past its last element.

  /** Peak (max one-window) and total ξ_load of a sigil. Combination into ξ lands with F4. */
  data class LoadProfile(val peak: Double, val total: Double)

  fun loadProfile(sigil: CompiledSigil): LoadProfile {
    val windows = mutableMapOf<Long, Double>()
    var clock = 0.0
    fun land(at: Double, load: Double) {
      if (load <= 0.0) return
      val w = floor(at / Tuning.WINDOW_TICKS).toLong()
      windows[w] = (windows[w] ?: 0.0) + load
    }

    for (step in sigil.steps) when (step) {
      is Step.Hold -> {} // a value computation has no world impact
      is Step.Delay -> clock += max(estimate(step.ticks) ?: 0.0, 0.0)
      is Step.Effect -> land(clock, effectLoad(step.effect, sigil.bindings))
      is Step.Stagger -> {
        val (unit, n) = loadParts(step.body, sigil.bindings)
        // An unknown period reads as 0 — every element in the cast window, no unearned discount.
        val period = max(estimate(step.period) ?: 0.0, 0.0)
        val count = n.toLong().coerceAtLeast(1L)
        for (i in 0 until count) land(clock + i * period, unit)
        clock += (count - 1) * period // blocking: later steps resume after the last element
      }
    }
    return LoadProfile(peak = windows.values.maxOrNull() ?: 0.0, total = windows.values.sum())
  }

  // An effect's magnitude is its first scalar (NUMBER) argument; vec3 destinations (teleport) have no
  // scalar magnitude and rely on the glyph's own (currently flat) cost.
  private fun effectMagnitude(e: CompiledEffect): Double? =
      e.args.firstOrNull { it.type == ValueType.NUMBER }?.let { estimate(it) }

  // Mana of a glyph that the compiler baked into an expr (selectors, accessors, numbers, operators),
  // looked up from its GlyphDef. A cast-time AoE radius falls back to a nominal so cost stays finite.
  private fun exprGlyphMana(e: Expr): Double =
      when (e) {
        is Expr.Targets ->
            when (e.kind) {
              Expr.TargetKind.SELF -> GlyphRegistry.SELF.mana.eval(null)
              Expr.TargetKind.AREA ->
                  GlyphRegistry.AREA.mana.eval(e.radius?.let { estimate(it) } ?: Tuning.NOMINAL_RADIUS)
            }
        is Expr.Read -> accessorGlyph(e.property).mana.eval(null)
        is Expr.RayBlock -> GlyphRegistry.GET_RAY_BLOCK.mana.eval(null)
        is Expr.RayFacing -> GlyphRegistry.GET_RAY_FACING.mana.eval(null)
        is Expr.RayEntity -> GlyphRegistry.GET_RAYCAST_ENTITY.mana.eval(null)
        is Expr.Cube -> GlyphRegistry.CUBE.mana.eval(null)
        is Expr.MakeVec3 -> GlyphRegistry.MAKE_VEC3.mana.eval(null)
        is Expr.Length -> GlyphRegistry.LENGTH.mana.eval(null)
        is Expr.Num,
        is Expr.Arith,
        is Expr.Compare,
        is Expr.If,
        is Expr.Skip,
        is Expr.Gambit -> 0.0 // technical / handled by walk's inlining: a gambit itself prices nothing
      }

  private fun accessorGlyph(p: Expr.Property) =
      when (p) {
        Expr.Property.COORDS -> GlyphRegistry.GET_ENTITY_FEET
        Expr.Property.EYES -> GlyphRegistry.GET_ENTITY_EYES
        Expr.Property.VIEW_DIRECTION -> GlyphRegistry.GET_ENTITY_VIEW_DIRECTION
        Expr.Property.HEALTH -> GlyphRegistry.GET_ENTITY_HEALTH
        Expr.Property.MAX_HEALTH -> GlyphRegistry.GET_ENTITY_MAX_HEALTH
      }

  // Expected scalar value of a magnitude expr: literals fold exactly, scalar accessor reads use a
  // nominal expectation, arithmetic folds through. Returns null for non-scalar (vec3 destinations,
  // entity selectors).
  private fun estimate(e: Expr): Double? =
      when (e) {
        is Expr.Num -> e.value
        is Expr.Read ->
            when (e.property) {
              Expr.Property.HEALTH -> Tuning.NOMINAL_HEALTH
              Expr.Property.MAX_HEALTH -> Tuning.NOMINAL_MAX_HEALTH
              else -> null // COORDS / VIEW_DIRECTION are vec3, not a scalar magnitude
            }
        is Expr.RayBlock -> null // a vec3 position, not a scalar magnitude
        is Expr.RayFacing -> null // a vec3 normal, not a scalar magnitude
        is Expr.RayEntity -> null // an entity, not a scalar magnitude
        is Expr.Cube -> null // a vec3 list, not a scalar magnitude
        is Expr.MakeVec3 -> null // a vec3, not a scalar magnitude
        is Expr.Length -> null // derived from a runtime vec3; no static nominal
        is Expr.Targets -> null
        is Expr.Skip -> null // ⊥: no value to estimate
        is Expr.Gambit -> null // no bindings access here; a gambit-fed magnitude falls back to flat
        is Expr.Compare -> null // BOOL, not a scalar magnitude
        is Expr.If -> // nominal: both branches estimated and averaged (we can't know which runs)
            if (e.type != ValueType.NUMBER) null
            else {
              val a = estimate(e.then) ?: return null
              val b = estimate(e.otherwise) ?: return null
              (a + b) / 2.0
            }
        is Expr.Arith -> {
          if (e.type != ValueType.NUMBER) null
          else {
            val a = estimate(e.lhs) ?: return null
            val b = estimate(e.rhs) ?: return null
            when (e.op) {
              Expr.Op.PLUS -> a + b
              Expr.Op.MINUS -> a - b
              Expr.Op.MUL -> a * b
              Expr.Op.DIV -> if (b == 0.0) return null else a / b
            }
          }
        }
      }

  // Π_c (1 + sel_c): each condition's selectivity (stored in GlyphDef.xi) discounts ξ.
  private fun selectivity(conditions: List<CompiledCondition>): Double =
      conditions.fold(1.0) { acc, c -> acc * (1.0 + c.glyph.xi) }

  // P(drift) = exp(−(φ/scale)^exp). Infinite φ (ξ=0) → 0.
  fun driftProbability(phi: Double): Double {
    if (phi.isInfinite()) return 0.0
    if (phi <= 0.0) return 1.0
    return exp(-(phi / Tuning.DRIFT_SCALE).pow(Tuning.DRIFT_EXP))
  }
}
