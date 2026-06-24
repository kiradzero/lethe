package com.dzero.lethe.spell.lexicon

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// docs/cast-performance.md §L2: the lexicon epoch lets a casting tablet's gate cache detect a change
// with one int compare. Guard that it bumps exactly on a real mutation, never on a no-op.
class LexiconEpochTest {

  @Test
  fun epochBumpsOnlyOnRealMutation() {
    val lex = Lexicon()
    val e0 = lex.epoch

    assertEquals(true, lex.unlock("lethe:effect_ignite"))
    val e1 = lex.epoch
    assertEquals(e0 + 1, e1, "a new unlock bumps the epoch")

    // Re-unlocking the same glyph is a no-op — the epoch must not move (a gate cache would re-walk for
    // nothing otherwise).
    assertEquals(false, lex.unlock("lethe:effect_ignite"))
    assertEquals(e1, lex.epoch, "a redundant unlock leaves the epoch unchanged")

    lex.reset()
    assertEquals(e1 + 1, lex.epoch, "reset bumps the epoch")

    // reset on an already-empty lexicon is a no-op.
    lex.reset()
    assertEquals(e1 + 1, lex.epoch, "an empty reset leaves the epoch unchanged")
  }
}
