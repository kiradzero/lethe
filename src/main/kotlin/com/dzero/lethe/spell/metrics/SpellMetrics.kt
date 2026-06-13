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
    const val LOAD_WEIGHT_BLOCK = 0.05 // world edits (per block position): hundreds of ξ at thousands of blocks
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

  fun compute(sigil: CompiledSigil): Metrics = computeAt(sigil, CAP)

  /** Metrics with every runtime-sized generator priced at `n` iterations. The cast-time resolver
   * passes the dry-run's real element count; compute() passes the cap. */
  fun computeAt(sigil: CompiledSigil, n: Double): Metrics =
      Metrics(xiStruct(sigil), effectiveLoad(loadProfileAt(sigil, n)), manaAt(sigil, n))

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
  // Parameterized by the trial iteration count `n` (like loadProfileAt): a runtime-sized effect pays
  // its glyph cost once per element. compute()/[mana] resolve at the cap; the editor reads the
  // per-iteration rate as manaAt(2) − manaAt(1) (μ is linear in n).
  fun manaAt(sigil: CompiledSigil, n: Double): Double {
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
              targetCardinality(effect.target, sigil.bindings).resolve(n)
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

  private fun mana(sigil: CompiledSigil): Double = manaAt(sigil, CAP)

  // ── iteration count (symbolic) ─────────────────────────────────────────────
  // ξ_load and μ scale with how many elements an effect maps over. That count is a known constant for
  // self/single/folded-cube targets, but for a runtime-sized generator (a `cube` whose corners only
  // resolve at cast) it is the *free variable* the headroom solver sweeps. Carrying it symbolically
  // lets the editor plot φ(n) instead of collapsing to one pessimistic point; compute() and μ resolve
  // Variable at the whole-cast cap, reproducing the pre-headroom numbers exactly.
  private val CAP = MAX_LIST_ELEMENTS.toDouble()

  private sealed interface Cardinality {
    data class Fixed(val value: Double) : Cardinality

    object Variable : Cardinality
  }

  private fun Cardinality.resolve(n: Double): Double =
      when (this) {
        is Cardinality.Fixed -> value
        Cardinality.Variable -> n
      }

  // The worse of two `if` branches: Variable can climb to the cap, so it dominates a Fixed count; two
  // known counts take the larger.
  private fun worse(a: Cardinality, b: Cardinality): Cardinality =
      when {
        a is Cardinality.Variable || b is Cardinality.Variable -> Cardinality.Variable
        else ->
            Cardinality.Fixed(max((a as Cardinality.Fixed).value, (b as Cardinality.Fixed).value))
      }

  // ── ξ_load (stability-system F2): per-effect world-impact load ─────────────
  // load = base × targetWeight × cardinality. Base is the effect glyph's own xi (dormant on EFFECT
  // glyphs until now; conditions keep reading theirs as selectivity). Unknowns resolve pessimistically
  // — the analysis runs pre-cast (HUD + drift roll), so an unknowable size must not read as free power.

  /** Static world-impact load of one effect. Windowing spreads the per-element part (F3). */
  fun effectLoad(effect: CompiledEffect, bindings: Map<BindingId, Expr>): Double {
    val (unit, card) = loadParts(effect, bindings)
    return unit * card.resolve(CAP)
  }

  // (load per element, element count) — split so a stagger can place elements in separate windows.
  // The count is symbolic: a runtime-sized generator yields Variable, resolved to a trial n by the
  // headroom sweep or to the cap by compute()/μ.
  private fun loadParts(
      effect: CompiledEffect,
      bindings: Map<BindingId, Expr>,
  ): Pair<Double, Cardinality> =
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

  // Iteration count of a target: how many elements the effect maps over. Singles are 1; `area` is a
  // nominal crowd from its radius (capped); `cube` is exact when its corners fold, else Variable (the
  // free variable the headroom sweep resolves, or the cap under compute()/μ — see the F decisions).
  private fun targetCardinality(e: Expr, bindings: Map<BindingId, Expr>): Cardinality =
      when (e) {
        is Expr.Cube -> cubeCardinality(e, bindings)
        is Expr.Targets ->
            when (e.kind) {
              Expr.TargetKind.SELF -> Cardinality.Fixed(1.0)
              Expr.TargetKind.AREA ->
                  Cardinality.Fixed(
                      min(
                          (e.radius?.let { estimate(it) } ?: Tuning.NOMINAL_RADIUS) *
                              Tuning.AREA_ENTITIES_PER_RADIUS,
                          Tuning.AREA_CARDINALITY_CAP))
            }
        is Expr.If ->
            worse(targetCardinality(e.then, bindings), targetCardinality(e.otherwise, bindings))
        is Expr.Gambit ->
            bindings[e.id]?.let { targetCardinality(it, bindings) } ?: cardinalityOf(e.type)
        is Expr.Skip -> Cardinality.Fixed(0.0) // ⊥ abandons the effect: nothing runs
        else -> Cardinality.Fixed(1.0) // single position / single entity (ray hits etc.)
      }

  // Pessimistic cardinality by type alone (an unresolvable gambit — defensive, compiler binds all).
  private fun cardinalityOf(t: ValueType): Cardinality =
      when (t) {
        // A runtime coord-list (an unresolved cube gambit) is the free variable; an entity list is
        // radius-bounded like `area`; scalars are singletons.
        ValueType.LIST_VEC3 -> Cardinality.Variable
        ValueType.LIST_ENTITY -> Cardinality.Fixed(Tuning.AREA_CARDINALITY_CAP)
        else -> Cardinality.Fixed(1.0)
      }

  // Block count of a cube. Both corners constant → exact (floored per component, matching the runtime's
  // BlockPos.containing + inclusive betweenClosed). Otherwise the size still folds when the corners share
  // a runtime anchor and differ by a constant extent (cube(P, P±d) — a fixed box around an aim point):
  // the anchor cancels, leaving a known Δ. Genuinely span-variable cubes (independent runtime corners)
  // stay Variable for the headroom ladder. Clamped to the cap.
  private fun cubeCardinality(c: Expr.Cube, bindings: Map<BindingId, Expr>): Cardinality {
    val a = constVec3(c.cornerA)
    val b = constVec3(c.cornerB)
    if (a != null && b != null)
        return Cardinality.Fixed(
            min(
                (abs(floor(a[0]) - floor(b[0])) + 1) *
                    (abs(floor(a[1]) - floor(b[1])) + 1) *
                    (abs(floor(a[2]) - floor(b[2])) + 1),
                CAP))
    val ext = cubeExtent(c.cornerA, c.cornerB, bindings) ?: return Cardinality.Variable
    return Cardinality.Fixed(min(axisSpan(ext[0]) * axisSpan(ext[1]) * axisSpan(ext[2]), CAP))
  }

  // Per-axis block span of a runtime-anchored cube from its constant extent Δ. Integral Δ: |Δ|+1 exact
  // (an integer offset shifts both floors equally, so the count is anchor-free). Fractional Δ:
  // floor(|Δ|)+2 — the floor boundary can fall either side of the fraction, so price the worse case
  // (off by at most one per axis; integer offsets — the common case — are exact).
  private fun axisSpan(d: Double): Double {
    val ad = abs(d)
    return if (ad == floor(ad)) ad + 1.0 else floor(ad) + 2.0
  }

  // Constant extent (cornerB − cornerA) when the corners share a runtime anchor that cancels, else null.
  private fun cubeExtent(a: Expr, b: Expr, bindings: Map<BindingId, Expr>): DoubleArray? {
    val (baseA, offA) = affine(a, bindings)
    val (baseB, offB) = affine(b, bindings)
    if (baseA != baseB) return null
    return doubleArrayOf(offB[0] - offA[0], offB[1] - offA[1], offB[2] - offA[2])
  }

  // A vec3 expr as anchor + constant offset (anchor = the lone non-constant summand, null if it folds).
  // +/− chains peel the offset out. A gambit threads through its binding but is identified by the
  // innermost gambit id in its chain (memoization → one value): offsets of *one* shared gambit cancel,
  // while two distinct gambits — even over structurally identical raycasts — keep their own ids and
  // don't, so no capture-time analysis is needed. A chain bottoming at a raw runtime expr keeps that
  // gambit's own id as the anchor.
  private fun affine(e: Expr, bindings: Map<BindingId, Expr>): Pair<Expr?, DoubleArray> {
    constVec3(e)?.let {
      return null to it
    }
    when (e) {
      is Expr.Gambit -> {
        val binding = bindings[e.id] ?: return e to zero3()
        val (innerBase, innerOff) = affine(binding, bindings)
        val base =
            when {
              innerBase == null -> null
              innerBase is Expr.Gambit -> innerBase
              else -> e // bottoms at a raw runtime expr → this gambit's id is the anchor identity
            }
        return base to innerOff
      }
      is Expr.Arith ->
          if (e.op == Expr.Op.PLUS || e.op == Expr.Op.MINUS) {
            val (lb, lo) = affine(e.lhs, bindings)
            val (rb, ro) = affine(e.rhs, bindings)
            val s = if (e.op == Expr.Op.PLUS) 1.0 else -1.0
            when {
              rb == null -> return lb to combine(lo, ro, s) // anchor ± const
              lb == null && e.op == Expr.Op.PLUS -> return rb to combine(lo, ro, 1.0) // const + anchor
              e.op == Expr.Op.MINUS && lb == rb ->
                  return null to combine(lo, ro, -1.0) // (X+a) − (X+b) = a − b: anchor cancels
            }
          }
      else -> {}
    }
    return e to zero3()
  }

  private fun zero3() = doubleArrayOf(0.0, 0.0, 0.0)

  private fun combine(l: DoubleArray, r: DoubleArray, s: Double) =
      doubleArrayOf(l[0] + s * r[0], l[1] + s * r[1], l[2] + s * r[2])

  // Componentwise constant fold of a vec3 expr: a literal make_vec3, or vec arithmetic whose leaves all
  // fold (vec±vec, vec×scalar, vec÷scalar) — so a constant extent like vec_one·9 is recognized. Ray
  // results / accessor reads / branches / gambits stay runtime → null.
  private fun constVec3(e: Expr): DoubleArray? =
      when (e) {
        is Expr.MakeVec3 -> {
          val x = e.x.constValue()
          val y = e.y.constValue()
          val z = e.z.constValue()
          if (x == null || y == null || z == null) null else doubleArrayOf(x, y, z)
        }
        is Expr.Arith ->
            when (e.op) {
              Expr.Op.PLUS -> combineVec(constVec3(e.lhs), constVec3(e.rhs), 1.0)
              Expr.Op.MINUS -> combineVec(constVec3(e.lhs), constVec3(e.rhs), -1.0)
              Expr.Op.MUL -> scaleVec(e.lhs, e.rhs)
              Expr.Op.DIV -> {
                val v = constVec3(e.lhs)
                val s = e.rhs.constValue()
                if (v == null || s == null || s == 0.0) null
                else doubleArrayOf(v[0] / s, v[1] / s, v[2] / s)
              }
            }
        else -> null
      }

  private fun combineVec(l: DoubleArray?, r: DoubleArray?, s: Double): DoubleArray? =
      if (l == null || r == null) null
      else doubleArrayOf(l[0] + s * r[0], l[1] + s * r[1], l[2] + s * r[2])

  // vec × scalar in either operand order; null unless one side folds to a vec3 and the other to a scalar.
  private fun scaleVec(lhs: Expr, rhs: Expr): DoubleArray? {
    constVec3(lhs)?.let { v -> rhs.constValue()?.let { s -> return doubleArrayOf(v[0] * s, v[1] * s, v[2] * s) } }
    constVec3(rhs)?.let { v -> lhs.constValue()?.let { s -> return doubleArrayOf(v[0] * s, v[1] * s, v[2] * s) } }
    return null
  }

  // ── ξ_load (stability-system F3): time-window bucketing ────────────────────
  // Stability is limited by peak power per window, not total energy (§2). A virtual clock walks the
  // straight-line step list (no statement-if exists): a Delay advances it by the static estimate of
  // its ticks (unknown → 0, pessimistic: no discount for a delay we can't size), an Effect lands its
  // whole load on the current window, a Stagger drops one element per period and — blocking, like the
  // runtime — advances the clock past its last element.

  /** Peak (max one-window) and total ξ_load of a sigil. Combination into ξ lands with F4. */
  data class LoadProfile(val peak: Double, val total: Double)

  /** ξ_load from a profile: peak window, floored at k·total (§2) so the delay/stagger discount never
   * erases the load. The single combine compute() and the headroom sweep must agree on. */
  private fun effectiveLoad(load: LoadProfile): Double =
      max(load.peak, Tuning.XI_LOAD_FLOOR_K * load.total)

  fun loadProfile(sigil: CompiledSigil): LoadProfile = loadProfileAt(sigil, CAP)

  /** As [loadProfile], but every runtime-sized (Variable) generator is priced at `n` iterations — the
   * knob the headroom solver sweeps. compute()/μ call the cap-resolved [loadProfile], unchanged. */
  fun loadProfileAt(sigil: CompiledSigil, n: Double): LoadProfile {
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
      is Step.Effect -> {
        val (unit, card) = loadParts(step.effect, sigil.bindings)
        land(clock, unit * card.resolve(n))
      }
      is Step.Stagger -> {
        val (unit, card) = loadParts(step.body, sigil.bindings)
        // An unknown period reads as 0 — every element in the cast window, no unearned discount.
        val period = max(estimate(step.period) ?: 0.0, 0.0)
        val count = card.resolve(n).toLong().coerceAtLeast(1L)
        for (i in 0 until count) land(clock + i * period, unit)
        clock += (count - 1) * period // blocking: later steps resume after the last element
      }
    }
    return LoadProfile(peak = windows.values.maxOrNull() ?: 0.0, total = windows.values.sum())
  }

  // ── headroom (editor): φ bands as iteration ceilings ───────────────────────
  // A runtime-sized spell has no single φ — its load grows with the iteration count n. Rather than
  // collapse n to one pessimistic point we show, per harmony band, the largest n that still keeps
  // drift inside that band. φ at a trial n is the one primitive the sweep (and the future cast-time
  // resolver) share.

  /** φ = θ/ξ with every runtime-sized generator priced at `n` iterations (compute() uses the cap). */
  fun harmonyAt(sigil: CompiledSigil, theta: Double, n: Double): Double {
    val xi = xiStruct(sigil) + effectiveLoad(loadProfileAt(sigil, n))
    return if (xi <= 0.0) Double.POSITIVE_INFINITY else theta / xi
  }

  /** φ harmony bands, named by the §6 musical scale and cut by the P(drift) ceiling of each zone;
   * DISSONANCE is open-topped. Greek display strings live client-side. */
  enum class DriftBand(val maxDrift: Double) {
    UNISON(0.05),
    CONSONANCE(0.25),
    THIRD(0.50),
    TRITONE(0.75),
    DISSONANCE(1.0),
  }

  /** Per-band iteration headroom of a runtime-sized spell: for each non-terminal [DriftBand], the
   * greatest iteration count n ∈ [1, cap] whose drift stays under that band's ceiling (the band's
   * upper edge; 0 when even one iteration overruns it, cap when the band is never left within budget).
   * Null when the spell's load is fixed — no runtime-sized generator, so there is a single φ to show,
   * not a ladder. */
  fun headroom(sigil: CompiledSigil, theta: Double): Map<DriftBand, Int>? {
    // No Variable ⇒ identical load at n=1 and n=cap ⇒ a fixed spell: one band, not a ladder.
    if (loadProfileAt(sigil, 1.0) == loadProfileAt(sigil, CAP)) return null
    val capN = CAP.toInt()
    fun pDriftAt(n: Int): Double = driftProbability(harmonyAt(sigil, theta, n.toDouble()))
    // P(drift) climbs monotonically with n; for each ceiling, binary-search the last n still under it.
    return DriftBand.entries
        .filter { it != DriftBand.DISSONANCE }
        .associateWith { band ->
          if (pDriftAt(1) >= band.maxDrift) return@associateWith 0
          var lo = 1
          var hi = capN
          while (lo < hi) {
            val mid = lo + (hi - lo + 1) / 2
            if (pDriftAt(mid) < band.maxDrift) lo = mid else hi = mid - 1
          }
          lo
        }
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
