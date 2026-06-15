package com.dzero.lethe.spell.metrics

import com.dzero.lethe.spell.compiler.BindingId
import com.dzero.lethe.spell.compiler.CompiledCondition
import com.dzero.lethe.spell.compiler.CompiledEffect
import com.dzero.lethe.spell.compiler.CompiledSigil
import com.dzero.lethe.spell.compiler.Expr
import com.dzero.lethe.spell.compiler.Step
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.glyph.MacroStructure
import com.dzero.lethe.spell.glyph.ValueType
import kotlin.math.exp
import kotlin.math.pow

// Pure metric functions over a compiled sigil (stability-system rev 2). ξ is STRUCTURAL ONLY — the
// weighted node count of the IR graph, always statically decidable, so runtime-sized list generators no
// longer perturb it (the old two-component ξ_load + window analysis is gone). World impact is priced in
// μ, not ξ: an effect's own mana is charged once per resolved target, the structural/computation glyphs
// once per cast. The μ/s rate cap that self-phases a big list is measured at runtime by fact and lands
// separately (subtask 3); here μ is only the static cost descriptor the editor reads. Numbers are
// placeholders for playtest calibration.
object SpellMetrics {

  object Tuning {
    const val XI_WIDTH = 1.0 // b — per-node complexity (tree size)
    const val XI_DEPTH = 0.5 // a — per-node depth weight (path-length sum; deep nesting costs more)
    const val NOMINAL_HEALTH = 14.0 // expected *current* HP (below max, so maxHP−HP ≈ missing HP)
    const val NOMINAL_MAX_HEALTH = 20.0 // expected max HP (a player's full bar)
    const val NOMINAL_RADIUS = 8.0 // assumed AoE radius when the radius is only known at cast time
    const val DRIFT_SCALE = 1.13 // φ at 50% drift is 1.0 (θ=ξ): scale = 1/∛(ln2)
    const val DRIFT_EXP = 3.0 // cubic steepness — a gradient with a still-decisive threshold
  }

  /** Static mana cost (rev 2): structural glyphs (selectors/accessors/numbers/operators/conditions) are
   * charged once in [perCast]; an effect's own mana is charged once per resolved target in [perTarget].
   * [scope] tells the editor how to annotate the unit — a SELF spell hits one known target (a single
   * total), a PER_TARGET one a per-target rate whose count is only known at cast. (A future RANGED
   * variant — min/max per target from a magic-resistance attribute — lands with that attribute.)
   *
   * Cast-time total is `perCast + perTarget·targetCount`. Until runtime μ/s metering exists the caster
   * charges one iteration ([nominal]), so a multi-target spell is undercharged at cast by design here. */
  data class ManaProfile(
      val perCast: Double,
      val perTarget: Double,
      val scope: Scope,
  ) {
    enum class Scope {
      SELF, // every effect targets the caster — one known target, a single total
      PER_TARGET, // hits other entities/blocks/lists — cost scales per resolved target
    }

    /** Representative single-target total: ambient mood, self spells, and the interim cast charge. */
    fun nominal(): Double = perCast + perTarget
  }

  data class Metrics(val xi: Double, val mana: ManaProfile) {
    // φ = θ/ξ. With ξ = 0 (no real structure) harmony is unbounded: nothing can drift.
    fun harmony(theta: Double): Double = if (xi <= 0.0) Double.POSITIVE_INFINITY else theta / xi

    fun driftProbability(theta: Double): Double = SpellMetrics.driftProbability(harmony(theta))
  }

  fun compute(sigil: CompiledSigil): Metrics = Metrics(xiStruct(sigil), mana(sigil))

  // ξ_struct = structural complexity of the whole tree = (b·w + a·Σ depth) / Π_conds (1+sel_c).
  //   w  = node count (effects + their target/arg expr subtrees; conditions are NOT counted),
  //   Σ depth = path-length sum (each node weighted by its depth → deep nesting costs more, smoothly),
  //   Π (1+sel_c) = limiting-condition discount: a gate (if_night, …) narrows the spell's scope, so it
  //                 lowers complexity. (Type-2 control-flow conditions, when added, will instead add
  //                 structural nodes.)
  private class XiAcc {
    var w = 0
    var sumDepth = 0
  }

  // Accumulate (node count, Σdepth) for [e] at [depth]. A gambit re-walks its binding per-reference so
  // abstraction never lowers complexity; a macro call counts as its inlined body (the call node IS the
  // body root) placed at this depth — exactly the pre-expansion count, no expansion needed.
  private fun walkXi(e: Expr, depth: Int, bindings: Map<BindingId, Expr>, acc: XiAcc) {
    if (e is Expr.Gambit) {
      bindings[e.id]?.let { walkXi(it, depth, bindings, acc) }
      return
    }
    if (e is Expr.MacroCall) {
      acc.w += e.width
      acc.sumDepth += e.depthSum + e.width * depth
      return
    }
    acc.w++
    acc.sumDepth += depth
    when (e) {
      is Expr.Arith -> {
        walkXi(e.lhs, depth + 1, bindings, acc)
        walkXi(e.rhs, depth + 1, bindings, acc)
      }
      is Expr.RayBlock -> {
        walkXi(e.origin, depth + 1, bindings, acc)
        walkXi(e.direction, depth + 1, bindings, acc)
      }
      is Expr.RayFacing -> {
        walkXi(e.origin, depth + 1, bindings, acc)
        walkXi(e.direction, depth + 1, bindings, acc)
      }
      is Expr.RayEntity -> {
        walkXi(e.origin, depth + 1, bindings, acc)
        walkXi(e.direction, depth + 1, bindings, acc)
      }
      is Expr.Cube -> {
        walkXi(e.cornerA, depth + 1, bindings, acc)
        walkXi(e.cornerB, depth + 1, bindings, acc)
      }
      is Expr.MakeVec3 -> {
        walkXi(e.x, depth + 1, bindings, acc)
        walkXi(e.y, depth + 1, bindings, acc)
        walkXi(e.z, depth + 1, bindings, acc)
      }
      is Expr.Length -> walkXi(e.vector, depth + 1, bindings, acc)
      is Expr.Targets -> {
        e.radius?.let { walkXi(it, depth + 1, bindings, acc) }
        e.center?.let { walkXi(it, depth + 1, bindings, acc) }
      }
      is Expr.Compare -> {
        walkXi(e.lhs, depth + 1, bindings, acc)
        walkXi(e.rhs, depth + 1, bindings, acc)
      }
      is Expr.If -> {
        walkXi(e.cond, depth + 1, bindings, acc)
        walkXi(e.then, depth + 1, bindings, acc)
        walkXi(e.otherwise, depth + 1, bindings, acc)
      }
      is Expr.Read,
      is Expr.Num,
      is Expr.Skip -> {} // leaf: continue counts as a drawn node (w/Σdepth), like a number
      is Expr.Gambit,
      is Expr.MacroCall -> {} // handled by the early returns above
    }
  }

  /**
   * A macro body's structural footprint (root at depth 0), stored so a call site can count it
   * inline-equivalently without holding the body. No nested macros, so [expr] contains no MacroCall.
   */
  fun bodyStructure(expr: Expr, bindings: Map<BindingId, Expr>): MacroStructure {
    val acc = XiAcc()
    walkXi(expr, 0, bindings, acc)
    return MacroStructure(acc.w, acc.sumDepth)
  }

  private fun xiStruct(sigil: CompiledSigil): Double {
    val acc = XiAcc()
    for (effect in sigil.effects) {
      acc.w++ // the effect node itself, at depth 1
      acc.sumDepth += 1
      walkXi(effect.target, 2, sigil.bindings, acc)
      effect.args.forEach { walkXi(it, 2, sigil.bindings, acc) }
    }
    // The no_effect anchor glyph is free, but its held value is a real computation — count it.
    for (step in sigil.steps) if (step is Step.Hold) walkXi(step.value, 1, sigil.bindings, acc)
    // A stagger wrapper is a drawn node (its body already counts via `effects`); its period too.
    for (step in sigil.steps) if (step is Step.Stagger) {
      acc.w++
      acc.sumDepth += 1
      walkXi(step.period, 2, sigil.bindings, acc)
    }

    val base = Tuning.XI_WIDTH * acc.w + Tuning.XI_DEPTH * acc.sumDepth
    val allConds = sigil.conditions + sigil.effects.flatMap { it.conditions }
    return base / selectivity(allConds)
  }

  // μ (rev 2): structural glyph cost charged once (perCast) + each effect's own mana charged once per
  // resolved target (perTarget). Selectors/accessors/numbers/operators (baked into exprs) and conditions
  // are structural → perCast; an effect's GlyphDef.mana (scaled by its scalar magnitude) → perTarget.
  // Scope is SELF when every effect targets the caster (a single known target), else PER_TARGET. No
  // cardinality multiply here — the actual target count is a runtime fact, metered against the μ/s cap.
  fun mana(sigil: CompiledSigil): ManaProfile {
    var perCast = 0.0
    var perTarget = 0.0

    fun walk(e: Expr) {
      // Per-reference, mirroring ξ: a gambit prices the bound subtree's glyphs at every reference.
      if (e is Expr.Gambit) {
        sigil.bindings[e.id]?.let { walk(it) }
        return
      }
      perCast += exprGlyphMana(e)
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
        // μ preview gap: a placed macro's body μ isn't stored, so it reads 0 here. Not an exploit — cast
        // expansion inlines the real body server-side and charges true μ at cast (no Step effects allowed).
        is Expr.MacroCall -> {}
      }
    }

    for (effect in sigil.effects) {
      perTarget += effect.glyph.mana.eval(effectMagnitude(effect))
      walk(effect.target)
      effect.args.forEach { walk(it) }
    }
    for (step in sigil.steps) if (step is Step.Hold) walk(step.value)
    // The stagger wrapper itself is free (default Const(0)); its period expr prices its glyphs.
    for (step in sigil.steps) if (step is Step.Stagger) walk(step.period)
    for (c in sigil.conditions + sigil.effects.flatMap { it.conditions }) {
      perCast += c.glyph.mana.eval(c.threshold?.let { estimate(it) })
    }

    val scope =
        if (sigil.effects.isNotEmpty() && sigil.effects.all { selfTargeted(it.target, sigil.bindings) })
            ManaProfile.Scope.SELF
        else ManaProfile.Scope.PER_TARGET
    return ManaProfile(perCast, perTarget, scope)
  }

  // True when a target resolves to the caster alone (count 1, no resistance). A gambit threads through
  // its binding; an if is self-targeted only when both branches are (either branch can pick the target).
  private fun selfTargeted(e: Expr, bindings: Map<*, Expr>): Boolean =
      when (e) {
        is Expr.Targets -> e.kind == Expr.TargetKind.SELF
        is Expr.Gambit -> bindings[e.id]?.let { selfTargeted(it, bindings) } ?: false
        is Expr.If -> selfTargeted(e.then, bindings) && selfTargeted(e.otherwise, bindings)
        else -> false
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
        is Expr.Gambit,
        is Expr.MacroCall -> 0.0 // technical / handled by walk's inlining: a gambit itself prices nothing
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
        is Expr.MacroCall -> null // opaque until expansion; a macro-fed magnitude falls back to flat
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

  // ── drift bands (§6 musical readout) ───────────────────────────────────────
  // φ maps to a named consonance band (rev 1, retained): the single φ's band labels the HUD and tints
  // φ/drift blue→red. Cut by the P(drift) ceiling of each zone; DISSONANCE is open-topped. Greek/English
  // display strings live client-side.
  enum class DriftBand(val maxDrift: Double) {
    UNISON(0.05),
    CONSONANCE(0.25),
    THIRD(0.50),
    TRITONE(0.75),
    DISSONANCE(1.0),
  }

  /** The consonance band a given φ falls in: the first band whose P(drift) ceiling it stays under. */
  fun bandFor(phi: Double): DriftBand {
    val p = driftProbability(phi)
    return DriftBand.entries.firstOrNull { p < it.maxDrift } ?: DriftBand.DISSONANCE
  }

  // P(drift) = exp(−(φ/scale)^exp). Infinite φ (ξ=0) → 0.
  fun driftProbability(phi: Double): Double {
    if (phi.isInfinite()) return 0.0
    if (phi <= 0.0) return 1.0
    return exp(-(phi / Tuning.DRIFT_SCALE).pow(Tuning.DRIFT_EXP))
  }
}
