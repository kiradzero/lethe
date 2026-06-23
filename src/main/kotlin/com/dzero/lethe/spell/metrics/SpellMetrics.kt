package com.dzero.lethe.spell.metrics

import com.dzero.lethe.spell.compiler.BindingId
import com.dzero.lethe.spell.compiler.CompiledEffect
import com.dzero.lethe.spell.compiler.CompiledSigil
import com.dzero.lethe.spell.compiler.Expr
import com.dzero.lethe.spell.compiler.Step
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.glyph.ValueType
import kotlin.math.exp

// Pure metric functions over a compiled sigil (stability-system rev 2). ξ is STRUCTURAL ONLY — the
// weighted node count of the IR graph, always statically decidable, so runtime-sized list generators no
// longer perturb it (the old two-component ξ_load + window analysis is gone). World impact is priced in
// μ, not ξ: an effect's own mana is charged once per resolved target, the structural/computation glyphs
// once per cast. The μ/s rate cap that self-phases a big list is measured at runtime by fact and lands
// separately (subtask 3); here μ is only the static cost descriptor the editor reads. Numbers are
// placeholders for playtest calibration.
object SpellMetrics {

  object Tuning {
    const val NOMINAL_HEALTH = 14.0 // expected *current* HP (below max, so maxHP−HP ≈ missing HP)
    const val NOMINAL_MAX_HEALTH = 20.0 // expected max HP (a player's full bar)
    const val NOMINAL_RADIUS = 8.0 // assumed AoE radius when the radius is only known at cast time

    // Throughput model: a control-flow / value glyph (number/operator/comparison/if/continue) that the
    // old model priced at 0 now costs a small idle-drain so a looping spell bleeds mana even doing
    // nothing (charged per execution; existence is free). Too small to differentiate archetypes.
    const val FUNCTIONAL_GLYPH_COST = 0.1

    // Throughput-pressure curve (replaces φ): pressure = tickThroughput / MANA_RATE. Below ONSET the
    // channel has headroom and nothing drifts; past it both P(drift) and drift magnitude climb toward 1.
    const val DRIFT_ONSET = 0.6
    const val DRIFT_PROB_RISE = 2.0 // how fast P(drift) saturates past onset
    const val DRIFT_SEVERITY_RISE = 1.0 // how fast magnitude distortion saturates past onset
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

  // [uncertainties]: how many effects have a cast-time-unknown *per-target cost* (= glyph.mana × resist).
  // Drives the metrics wave's band width: each such source widens it; 0 ⇒ every per-target cost is pinned
  // and the band collapses. An effect is uncertain when its cost magnitude is non-const OR its resist
  // varies — break_block (pays the runtime block's hardness) or an entity-targeted effect (each target's
  // magic-resist). Target *count* is deliberately excluded (an AoE's size is a separate, unbounded axis,
  // not a per-target-cost spread): a const-magnitude position effect over a cube stays certain.
  data class Metrics(val mana: ManaProfile, val uncertainties: Int)

  fun compute(sigil: CompiledSigil): Metrics = Metrics(mana(sigil), uncertainties(sigil))

  fun uncertainties(sigil: CompiledSigil): Int =
      sigil.effects.count { e -> costMagnitudeNonConst(e) || resistVaries(e, sigil.bindings) }

  // The effect's cost-driving magnitude (the NUMBER arg feeding glyph.mana, or the velocity vec for
  // add_entity_velocity) isn't a compile-time constant — so its μ/target is only known at cast.
  private fun costMagnitudeNonConst(e: CompiledEffect): Boolean {
    val mag =
        if (e.glyph === GlyphRegistry.ADD_ENTITY_VELOCITY) e.args.firstOrNull { it.type == ValueType.VEC3 }
        else e.args.firstOrNull { it.type == ValueType.NUMBER }
    return mag != null && mag.constValue() == null
  }

  // The fire-time `× resist` multiplier is a runtime fact: break_block pays the struck block's hardness,
  // and an effect aimed at other entities pays each target's magic-resist. Self and flat position effects
  // (explosion/place_water/remove_liquid) carry resist 1, so they don't add uncertainty here.
  private fun resistVaries(e: CompiledEffect, bindings: Map<*, Expr>): Boolean =
      e.glyph === GlyphRegistry.EFFECT_BREAK_BLOCK ||
          (!selfTargeted(e.target, bindings) &&
              (e.target.type == ValueType.ENTITY || e.target.type == ValueType.LIST_ENTITY))

  // μ (rev 2): structural glyph cost charged once (perCast) + each effect's own mana charged once per
  // resolved target (perTarget). Selectors/accessors/numbers/operators (baked into exprs) and conditions
  // are structural → perCast; an effect's GlyphDef.mana (scaled by its scalar magnitude) → perTarget.
  // Scope is SELF when every effect targets the caster (a single known target), else PER_TARGET. No
  // cardinality multiply here — the actual target count is a runtime fact, metered against the μ/s cap.
  // Functional (perCast) mana of one expr tree: every node's structural glyph cost summed, with a gambit
  // priced per-reference (its bound subtree re-walked, mirroring ξ — abstraction never lowers cost).
  // Shared by [mana] (whole-sigil perCast) and [effectFunctionalCost] (the per-tick runtime charge).
  fun functionalCost(e: Expr, bindings: Map<BindingId, Expr>): Double {
    if (e is Expr.Gambit) return bindings[e.id]?.let { functionalCost(it, bindings) } ?: 0.0
    var sum = exprGlyphMana(e)
    when (e) {
      is Expr.Arith -> sum += functionalCost(e.lhs, bindings) + functionalCost(e.rhs, bindings)
      is Expr.RayBlock -> sum += functionalCost(e.origin, bindings) + functionalCost(e.direction, bindings)
      is Expr.RayFacing -> sum += functionalCost(e.origin, bindings) + functionalCost(e.direction, bindings)
      is Expr.RayEntity -> sum += functionalCost(e.origin, bindings) + functionalCost(e.direction, bindings)
      is Expr.Cube -> sum += functionalCost(e.cornerA, bindings) + functionalCost(e.cornerB, bindings)
      is Expr.SummonArrow -> sum += functionalCost(e.pos, bindings)
      is Expr.MakeVec3 ->
          sum += functionalCost(e.x, bindings) + functionalCost(e.y, bindings) + functionalCost(e.z, bindings)
      is Expr.Length -> sum += functionalCost(e.vector, bindings)
      is Expr.Targets -> {
        e.radius?.let { sum += functionalCost(it, bindings) }
        e.center?.let { sum += functionalCost(it, bindings) }
      }
      is Expr.Compare -> sum += functionalCost(e.lhs, bindings) + functionalCost(e.rhs, bindings)
      is Expr.If ->
          sum += functionalCost(e.cond, bindings) + functionalCost(e.then, bindings) +
              functionalCost(e.otherwise, bindings)
      is Expr.Read,
      is Expr.Num,
      is Expr.Skip -> {}
      is Expr.Gambit -> {} // handled by the early return above
    }
    return sum
  }

  /** Functional (perCast) mana attributable to one effect's branch — its target + arg trees, the cost
   * charged the tick that branch executes (the effect's own perTarget cost is charged separately). */
  fun effectFunctionalCost(effect: CompiledEffect, bindings: Map<BindingId, Expr>): Double =
      functionalCost(effect.target, bindings) +
          effect.args.sumOf { functionalCost(it, bindings) }

  fun mana(sigil: CompiledSigil): ManaProfile {
    var perCast = 0.0
    var perTarget = 0.0
    val b = sigil.bindings

    for (effect in sigil.effects) {
      perTarget += effect.glyph.mana.eval(effectMagnitude(effect))
      perCast += effectFunctionalCost(effect, b)
    }
    for (step in sigil.steps) if (step is Step.Hold) perCast += functionalCost(step.value, b)
    for (step in sigil.steps) if (step is Step.Record) perCast += functionalCost(step.value, b)
    // The stagger wrapper itself is free (default Const(0)); its period expr prices its glyphs.
    for (step in sigil.steps) if (step is Step.Stagger) perCast += functionalCost(step.period, b)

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
              Expr.TargetKind.EACH -> GlyphRegistry.EACH.mana.eval(null)
              Expr.TargetKind.AREA ->
                  GlyphRegistry.AREA.mana.eval(e.radius?.let { estimate(it) } ?: Tuning.NOMINAL_RADIUS)
            }
        is Expr.Read -> accessorGlyph(e.property).mana.eval(null)
        is Expr.RayBlock -> GlyphRegistry.GET_RAY_BLOCK.mana.eval(null)
        is Expr.RayFacing -> GlyphRegistry.GET_RAY_FACING.mana.eval(null)
        is Expr.RayEntity -> GlyphRegistry.GET_RAYCAST_ENTITY.mana.eval(null)
        is Expr.Cube -> GlyphRegistry.CUBE.mana.eval(null)
        is Expr.SummonArrow -> GlyphRegistry.SUMMON_ENTITY_ARROW_NOGRAV.mana.eval(null)
        is Expr.MakeVec3 -> GlyphRegistry.MAKE_VEC3.mana.eval(null)
        is Expr.Length -> GlyphRegistry.LENGTH.mana.eval(null)
        is Expr.Num,
        is Expr.Arith,
        is Expr.Compare,
        is Expr.If,
        is Expr.Skip -> Tuning.FUNCTIONAL_GLYPH_COST // control-flow/value glyphs: small idle-drain
        is Expr.Gambit -> 0.0 // handled by walk's inlining: a gambit itself prices nothing
      }

  private fun accessorGlyph(p: Expr.Property) =
      when (p) {
        Expr.Property.COORDS -> GlyphRegistry.GET_ENTITY_FEET
        Expr.Property.EYES -> GlyphRegistry.GET_ENTITY_EYES
        Expr.Property.VIEW_DIRECTION -> GlyphRegistry.GET_ENTITY_VIEW_DIRECTION
        Expr.Property.VELOCITY -> GlyphRegistry.GET_ENTITY_VELOCITY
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
        is Expr.SummonArrow -> null // an entity, not a scalar magnitude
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
              Expr.Op.POW -> Math.pow(a, b).let { if (it.isFinite()) it else return null }
            }
          }
        }
      }

  // ── throughput pressure (replaces φ) ───────────────────────────────────────
  // pressure = mana drawn this tick / the μ/tick cap (MANA_RATE). 1.0 = at the redline; above 1 the
  // channel is overdrawn. A non-positive cap is infinite pressure (no channel at all).
  fun pressure(tickThroughput: Double, cap: Double): Double =
      if (cap <= 0.0) Double.POSITIVE_INFINITY else tickThroughput / cap

  // P(drift) for a given [pressure]: zero while there is headroom (below ONSET), then saturates toward 1
  // the harder you push past it. Replaces the φ-keyed driftProbability.
  fun driftChance(pressure: Double): Double {
    if (pressure.isInfinite()) return 1.0
    val over = pressure - Tuning.DRIFT_ONSET
    return if (over <= 0.0) 0.0 else 1.0 - exp(-Tuning.DRIFT_PROB_RISE * over)
  }

  // Drift magnitude severity in [0,1) for a given [pressure]: 0 at onset, saturating toward 1 — the
  // further past the cap, the wilder the magnitude distortion. The runtime maps this to a scale factor.
  fun driftSeverity(pressure: Double): Double {
    if (pressure.isInfinite()) return 1.0
    val over = pressure - Tuning.DRIFT_ONSET
    return if (over <= 0.0) 0.0 else 1.0 - exp(-Tuning.DRIFT_SEVERITY_RISE * over)
  }
}
