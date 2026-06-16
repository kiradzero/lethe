package com.dzero.lethe.spell.glyph

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

/** Ported from DevCommands.formTest — figure match/reverse, collisions, strictness, Euler-drawability. */
class GlyphFormTest {

  // Every authored form must self-match and (recognition is direction-agnostic) reverse-match.
  @TestFactory
  fun everyFormSelfAndReverseMatches(): List<DynamicTest> =
      GlyphForms.all().flatMap { (id, f) ->
        listOf(
            DynamicTest.dynamicTest("$id (${f.code}) self-match") {
              assertEquals(id, GlyphForms.match(f))
            },
            DynamicTest.dynamicTest("$id reverse-match (rev=${f.reversed().code})") {
              assertEquals(id, GlyphForms.match(f.reversed()))
            },
        )
      }

  // No two forms may collide (identical figure or reverse) — mirrors the GlyphForms init guard.
  @Test
  fun noFormCollisions() {
    val entries = GlyphForms.all().entries.toList()
    val collisions =
        entries.indices.flatMap { i ->
          (i + 1 until entries.size).mapNotNull { j ->
            if (entries[i].value.matches(entries[j].value)) "${entries[i].key}~${entries[j].key}"
            else null
          }
        }
    assertTrue(collisions.isEmpty()) { "colliding forms: ${collisions.joinToString()}" }
  }

  // Every authored figure must be a single stroke with no retrace, or it can never be drawn.
  @TestFactory
  fun everyFormIsDrawable(): List<DynamicTest> =
      GlyphForms.all().map { (id, f) ->
        DynamicTest.dynamicTest("$id (${f.code}) is Euler-drawable") { assertTrue(f.isDrawable) }
      }

  // Strictness: an unknown stroke and a superset of a known stroke both fail to match.
  @Test
  fun unmatchedStrokesReturnNull() {
    assertNull(GlyphForms.match(GlyphForm.parse("11")))
    assertNull(GlyphForms.match(GlyphForm.parse("2745")))
  }
}
