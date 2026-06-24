package com.dzero.lethe.spell.metrics

import com.dzero.lethe.spell.compiler.SigilCompiler
import com.dzero.lethe.spell.parser.SigilParser
import kotlin.math.abs
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Ported from DevCommands.metricsTest loadChecks — stability-system rev 2 invariants. ξ is structural
 * only (cube span never inflates it) and μ carries no cardinality multiply. Phrased relationally so
 * retuning the weights never breaks them — only a structural regression does. The calibration battery
 * (printed table) was eyeball-only dev tooling and is not ported; the in-game MetricsPanel covers it.
 */
class SpellMetricsTest {

  private fun metricsOf(src: String): SpellMetrics.Metrics? {
    val p = SigilParser.parse(src) as? SigilParser.Result.Ok ?: return null
    val c = SigilCompiler.compile(p.node) as? SigilCompiler.Result.Ok ?: return null
    return SpellMetrics.compute(c.sigil)
  }

  private fun eq(a: Double?, b: Double?) = a != null && b != null && abs(a - b) < 1e-6

  private val single = metricsOf("(spell (effect_break_block $VEC0))")
  private val cube27 = metricsOf("(spell (effect_break_block (cube $VEC0 $VEC2)))")
  private val cube1000 = metricsOf("(spell (effect_break_block (cube $VEC0 $VEC9)))")
  private val healSelf = metricsOf("(spell (effect_heal self (number val_5)))")
  private val igniteArea =
      metricsOf("(spell (effect_ignite (area (number val_1) (get_entity_feet self)) (number val_1)))")
  private val iterated =
      metricsOf("(spell (for_each (cube $VEC0 $VEC9) (effect_break_block each)))")

  @Test
  fun manaHasNoCardinalityMultiply() {
    assertTrue(eq(cube1000?.mana?.nominal(), cube27?.mana?.nominal()))
  }

  @Test
  fun selfTargetIsScopeSelf() {
    assertEquals(SpellMetrics.ManaProfile.Scope.SELF, healSelf?.mana?.scope)
  }

  @Test
  fun blockOrAreaTargetIsScopePerTarget() {
    assertEquals(SpellMetrics.ManaProfile.Scope.PER_TARGET, cube1000?.mana?.scope)
    assertEquals(SpellMetrics.ManaProfile.Scope.PER_TARGET, igniteArea?.mana?.scope)
  }

  @Test
  fun effectCostLandsInPerTarget() {
    assertTrue((single?.mana?.perTarget ?: 0.0) > 0.0)
  }

  // Wrapping an effect in a for_each loop prices the body once — its perTarget cost is the same as
  // the bare effect (the iteration count is a runtime unknown, not a per-target multiplier).
  @Test
  fun iterationLeavesPerTargetCostUnchanged() {
    assertTrue(eq(iterated?.mana?.perTarget, cube1000?.mana?.perTarget))
  }

  // Throughput model: control-flow/value glyphs (number/operator) now carry a small functional cost in
  // perCast (idle-drain), so an arithmetic magnitude tree costs more to compute than a bare literal.
  @Test
  fun functionalGlyphsAddPerCastCost() {
    val healPlus = metricsOf("(spell (effect_heal self (plus (number val_2) (number val_3))))")
    assertTrue((healPlus?.mana?.perCast ?: 0.0) > (healSelf?.mana?.perCast ?: 0.0)) {
      "arith magnitude should cost more functional mana than a literal " +
          "(${healPlus?.mana?.perCast} vs ${healSelf?.mana?.perCast})"
    }
  }

  // The per-effect functional helper must sum to the whole-sigil perCast for a single-effect spell —
  // proves the extracted walk and mana()'s perCast stay consistent (no double-count / drift apart).
  @Test
  fun effectFunctionalCostMatchesPerCast() {
    val p = SigilParser.parse("(spell (effect_heal self (plus (number val_2) (number val_3))))")
        as? SigilParser.Result.Ok ?: error("parse")
    val c = SigilCompiler.compile(p.node) as? SigilCompiler.Result.Ok ?: error("compile")
    val sumPerEffect = c.sigil.effects.sumOf { SpellMetrics.effectFunctionalCost(it, c.sigil.bindings) }
    assertTrue(eq(sumPerEffect, c.sigil.let { SpellMetrics.mana(it).perCast }))
  }

  // ── uncertainties (metrics-wave band width) ──
  // Counts effects whose per-target cost (glyph.mana × resist) is cast-time-unknown: non-const magnitude,
  // or a varying resist (break_block hardness / per-entity magic-resist). Target *count* never counts.

  @Test
  fun breakBlockIsUncertainViaHardness() {
    assertEquals(1, single?.uncertainties) // pays the runtime block's hardness
    assertEquals(1, cube1000?.uncertainties) // one effect; the cube's target count adds nothing
  }

  @Test
  fun selfConstEffectIsCertain() {
    assertEquals(0, healSelf?.uncertainties) // literal 5 on self, no resist
    // A fully foldable arith magnitude is still statically known → certain.
    assertEquals(0, metricsOf("(spell (effect_heal self (plus (number val_2) (number val_3))))")?.uncertainties)
  }

  @Test
  fun runtimeMagnitudeIsUncertain() {
    assertEquals(1, metricsOf("(spell (effect_heal self (get_entity_max_health self)))")?.uncertainties)
  }

  @Test
  fun uncertaintiesCountPerEffect() {
    val two = metricsOf(
        "(spell (effect_heal self (get_entity_max_health self)) " +
            "(effect_damage self (get_entity_health self)))")
    assertEquals(2, two?.uncertainties)
  }

  @Test
  fun entityTargetIsUncertainViaResist() {
    // ignite hits entities in an area — each target's magic-resist varies → uncertain (count aside).
    assertEquals(1, igniteArea?.uncertainties)
  }

  @Test
  fun positionCountIsNotAnUncertainty() {
    // A const-magnitude position effect over a whole cube: no resist, count excluded → certain.
    assertEquals(0, metricsOf("(spell (effect_place_water (cube $VEC0 $VEC9)))")?.uncertainties)
  }

  @Test
  fun selfTeleportIsCertain() {
    // teleport moves self (no resist) at a flat cost (no scalar magnitude) → 0, even aimed by a raycast.
    val tp = metricsOf(
        "(spell (effect_teleport self " +
            "(get_ray_block (get_entity_eyes self) (get_entity_view_direction self))))")
    assertEquals(0, tp?.uncertainties)
  }

  companion object {
    // Literal corners: 0³..9³ spans 10×10×10 = 1000 blocks, 0³..2³ spans 27.
    private const val VEC0 = "(make_vec3 (number val_0) (number val_0) (number val_0))"
    private const val VEC2 = "(make_vec3 (number val_2) (number val_2) (number val_2))"
    private const val VEC9 = "(make_vec3 (number val_9) (number val_9) (number val_9))"
  }
}
