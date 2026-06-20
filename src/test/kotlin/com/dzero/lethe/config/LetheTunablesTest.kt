package com.dzero.lethe.config

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Guards the [LetheTunables] defaults against accidental drift — these mirror the original `const val`s,
 * so a fresh install / a no-config test behaves exactly as before the config layer existed. Headless:
 * reads the pure object, never touches MidnightLib.
 */
class LetheTunablesTest {

  @Test
  fun defaultsMatchHistoricalConstants() {
    assertEquals(48, LetheTunables.maxDepth)
    assertEquals(512, LetheTunables.maxNodes)
    assertEquals(32, LetheTunables.maxArgs)
    assertEquals(64, LetheTunables.maxGlyphLen)
    assertEquals(64, LetheTunables.maxNameLen)
    assertEquals(16384, LetheTunables.maxPayloadLen)
    assertEquals(64, LetheTunables.maxSpells)
    assertEquals(40.0, LetheTunables.recordBase)
    assertEquals(8.0, LetheTunables.recordPerMana)
    assertEquals(true, LetheTunables.easterEggEnabled)
    assertEquals(0.025, LetheTunables.easterEggProbability)
    assertEquals(1.0f, LetheTunables.editorSoundVolume)
  }
}
