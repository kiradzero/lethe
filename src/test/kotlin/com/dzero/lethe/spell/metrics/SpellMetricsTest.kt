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
  private val staggered =
      metricsOf("(spell (stagger (number val_2 val_0) (effect_break_block (cube $VEC0 $VEC9))))")

  // 3³ and 10³ cubes share node structure → identical ξ_struct: span no longer touches stability.
  @Test
  fun xiIsStructuralOnly() {
    assertTrue(eq(cube1000?.xi, cube27?.xi)) { "cube 10³ ξ != cube 3³ ξ (${cube1000?.xi} vs ${cube27?.xi})" }
  }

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

  @Test
  fun staggerLeavesPerTargetCostUnchanged() {
    assertTrue(eq(staggered?.mana?.perTarget, cube1000?.mana?.perTarget))
  }

  companion object {
    // Literal corners: 0³..9³ spans 10×10×10 = 1000 blocks, 0³..2³ spans 27.
    private const val VEC0 = "(make_vec3 (number val_0) (number val_0) (number val_0))"
    private const val VEC2 = "(make_vec3 (number val_2) (number val_2) (number val_2))"
    private const val VEC9 = "(make_vec3 (number val_9) (number val_9) (number val_9))"
  }
}
