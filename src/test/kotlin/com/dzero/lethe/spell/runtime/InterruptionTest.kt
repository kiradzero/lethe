package com.dzero.lethe.spell.runtime

import com.dzero.lethe.spell.compiler.Expr
import com.dzero.lethe.spell.compiler.SigilCompiler
import com.dzero.lethe.spell.compiler.Step
import com.dzero.lethe.spell.parser.SigilParser
import kotlin.math.abs
import net.minecraft.util.RandomSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Ported from DevCommands.interruptionTest — pure over (pressure, rng): pressure is the fire
 * probability and the damage-keyed severity selector, plus Drift.scaled (the magnitude-only reuse).
 * The accumulate/decay of pressure is runtime state, still verified in-game.
 */
class InterruptionTest {

  // Which kinds appear across many rolls at a fixed pressure (fresh seed → deterministic run).
  private fun kindsAt(pressure: Double): Set<Interruption.Kind> {
    val rng = RandomSource.create(42L)
    return (0 until 4000).map { Interruption.roll(pressure, rng).kind }.toSet()
  }

  @Test
  fun pressureZeroNeverFires() {
    assertEquals(setOf(Interruption.Kind.NONE), kindsAt(0.0))
  }

  @Test
  fun lowPressureFiresDriftOnly() {
    val k = kindsAt(0.1)
    assertTrue(Interruption.Kind.DRIFT in k)
    assertTrue(Interruption.Kind.DEBUFF !in k && Interruption.Kind.TERMINATE !in k)
  }

  @Test
  fun midPressureFiresDebuffOnly() {
    val k = kindsAt(0.35)
    assertTrue(Interruption.Kind.DEBUFF in k)
    assertTrue(Interruption.Kind.DRIFT !in k && Interruption.Kind.TERMINATE !in k)
  }

  @Test
  fun highPressureFiresTerminateOnly() {
    val k = kindsAt(0.8)
    assertTrue(Interruption.Kind.TERMINATE in k)
    assertTrue(Interruption.Kind.DRIFT !in k && Interruption.Kind.DEBUFF !in k)
  }

  // Fire rate over a large sample tracks the pressure directly (pressure = P, within tolerance).
  @Test
  fun fireRateTracksPressure() {
    val rng = RandomSource.create(7L)
    val n = 20000
    val fired = (0 until n).count { Interruption.roll(0.5, rng).kind != Interruption.Kind.NONE }
    assertTrue(abs(fired / n.toDouble() - 0.5) < 0.02) { "fire rate ${fired / n.toDouble()}" }
  }

  // Drift.scaled wraps each NUMBER magnitude in `factor · arg` and leaves the step list aligned.
  @Test
  fun driftScaledWrapsMagnitude() {
    val healSrc = "(spell (effect_heal self (number val_4)))"
    val sigil =
        (SigilCompiler.compile((SigilParser.parse(healSrc) as SigilParser.Result.Ok).node)
                as SigilCompiler.Result.Ok)
            .sigil
    val scaledArg = (Drift.scaled(sigil, 0.5).steps[0] as Step.Effect).effect.args[0]
    assertTrue(scaledArg is Expr.Arith)
    scaledArg as Expr.Arith
    assertEquals(Expr.Op.MUL, scaledArg.op)
    assertEquals(0.5, (scaledArg.lhs as? Expr.Num)?.value)
  }
}
