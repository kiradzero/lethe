package com.dzero.lethe.spell.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Storage-cap helpers + upsert append/replace semantics (M7 hardening). Pure, headless. */
class SpellbookContentTest {

  @Test
  fun clampNameTruncatesPastLimit() {
    val long = "x".repeat(SpellbookContent.MAX_NAME_LEN + 50)
    assertEquals(SpellbookContent.MAX_NAME_LEN, SpellbookContent.clampName(long).length)
  }

  @Test
  fun clampNameLeavesShortNamesAlone() {
    assertEquals("Fireball", SpellbookContent.clampName("Fireball"))
  }

  @Test
  fun upsertWithNewIdAppends() {
    val (next, id) = SpellbookContent.EMPTY.upsert(null, "a", "p")
    assertEquals(1, next.spells.size)
    assertEquals(id, next.spells[0].id)
  }

  @Test
  fun upsertWithKnownIdReplacesNotAppends() {
    val (one, id) = SpellbookContent.EMPTY.upsert(null, "a", "p")
    val (two, _) = one.upsert(id, "a2", "p2")
    assertEquals(1, two.spells.size) // replaced in place — the count cap only bites on genuinely new ids
    assertEquals("a2", two.spells[0].name)
  }

  // A book at MAX_SPELLS still accepts an edit to an existing spell (isNew == false in the receiver).
  @Test
  fun fullBookStillReplacesExisting() {
    var c = SpellbookContent.EMPTY
    val ids = (0 until SpellbookContent.MAX_SPELLS).map { c.upsert(null, "s$it", "p").also { r -> c = r.first }.second }
    assertEquals(SpellbookContent.MAX_SPELLS, c.spells.size)
    val (after, _) = c.upsert(ids.first(), "edited", "p")
    assertEquals(SpellbookContent.MAX_SPELLS, after.spells.size)
    assertTrue(after.spells.any { it.name == "edited" })
  }
}
