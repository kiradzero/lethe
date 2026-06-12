package com.dzero.lethe.spell.metrics

import com.dzero.lethe.spell.compiler.CompiledCondition
import com.dzero.lethe.spell.compiler.CompiledEffect
import com.dzero.lethe.spell.compiler.CompiledSigil
import com.dzero.lethe.spell.compiler.Expr
import com.dzero.lethe.spell.compiler.Step
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.glyph.ValueType
import kotlin.math.exp
import kotlin.math.pow

// Pure metric functions over a compiled sigil. ξ (complexity) drives drift; μ (mana) is the sum of
// every glyph's own mana cost. Tuning holds the ξ + drift constants; per-glyph mana coefficients live
// on the glyphs (GlyphDef.mana). Numbers are placeholders for playtest calibration.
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

  data class Metrics(
      val xi: Double,
      val mana: Double,
  ) {
    // Kept as an alias so existing callers (caster/submission/HUD) read one name.
    val totalMana: Double
      get() = mana

    // φ = θ/ξ. With ξ = 0 (no real structure) harmony is unbounded: nothing can drift.
    fun harmony(theta: Double): Double = if (xi <= 0.0) Double.POSITIVE_INFINITY else theta / xi

    fun driftProbability(theta: Double): Double = SpellMetrics.driftProbability(harmony(theta))
  }

  fun compute(sigil: CompiledSigil): Metrics = Metrics(xi(sigil), mana(sigil))

  // ξ = structural complexity of the whole tree = (b·w + a·Σ depth) / Π_conds (1+sel_c).
  //   w  = node count (effects + their target/arg expr subtrees; conditions are NOT counted),
  //   Σ depth = path-length sum (each node weighted by its depth → deep nesting costs more, smoothly),
  //   Π (1+sel_c) = limiting-condition discount: a gate (if_night, …) narrows the spell's scope, so it
  //                 lowers complexity. (Type-2 control-flow conditions, when added, will instead add
  //                 structural nodes.)
  private fun xi(sigil: CompiledSigil): Double {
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
      total += effect.glyph.mana.eval(effectMagnitude(effect))
      walk(effect.target)
      effect.args.forEach { walk(it) }
    }
    for (step in sigil.steps) if (step is Step.Hold) walk(step.value)
    for (c in sigil.conditions + sigil.effects.flatMap { it.conditions }) {
      total += c.glyph.mana.eval(c.threshold?.let { estimate(it) })
    }
    return total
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
