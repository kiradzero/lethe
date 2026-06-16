package com.dzero.lethe.spell.runtime

import kotlin.math.abs
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Ported from DevCommands.resistTest — the two MagicResist formulas + their ordering. entity()/block()
 * read live game-state (maxHealth / hardness) and stay in-game; the math behind them is the seam here.
 */
class MagicResistTest {

  private val zombie = MagicResist.fromMaxHealth(20.0)
  private val golem = MagicResist.fromMaxHealth(100.0)

  @Test
  fun mobGradientFromMaxHealth() {
    val rabbit = MagicResist.fromMaxHealth(3.0)
    assertTrue(rabbit < zombie && zombie < golem)
    assertTrue(abs(zombie - 1.0) < 1e-9) // zombie (20 HP) = 1.0 anchor
  }

  @Test
  fun selfIsCheapestRung() {
    assertTrue(MagicResist.SELF_RESIST < zombie)
  }

  @Test
  fun blockHardnessMapping() {
    val free = MagicResist.fromHardness(0.0)
    val dirt = MagicResist.fromHardness(0.5)
    val stone = MagicResist.fromHardness(1.5)
    val obsidian = MagicResist.fromHardness(50.0)
    assertTrue(abs(free - MagicResist.BLOCK_FLOOR) < 1e-9)
    assertTrue(abs(MagicResist.fromHardness(1.0) - 1.0) < 1e-9) // unit anchor
    assertTrue(dirt < stone && stone < obsidian)
    assertTrue(abs(MagicResist.fromHardness(-1.0) - MagicResist.BLOCK_FLOOR) < 1e-9) // unbreakable
    assertTrue(obsidian > MagicResist.SELF_RESIST)
  }

  // The MAGIC_RESIST attribute-default calibration (default == iron golem) reads the vanilla
  // attribute registry, so it can't run without an MC bootstrap — it stays as `/lethe resisttest`.
}
