package com.dzero.lethe.spell.ir

import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Structural caps on an untrusted submitted tree (M7). Each case sits just under/over one limit. */
class SigilLimitsTest {

  private fun leaf(glyph: String = "g") = SigilNode(glyph)

  /** A linear chain of [depth] nodes (root counts as depth 1). */
  private fun chain(depth: Int): SigilNode {
    var n = leaf()
    repeat(depth - 1) { n = SigilNode("g", listOf(n)) }
    return n
  }

  @Test
  fun emptyTreeOk() = assertNull(SigilLimits.check(leaf()))

  @Test
  fun depthAtLimitOk() = assertNull(SigilLimits.check(chain(SigilLimits.MAX_DEPTH)))

  @Test
  fun depthOverLimitRejected() =
      assertInstanceOf(
          SigilLimits.Violation.TooDeep::class.java, SigilLimits.check(chain(SigilLimits.MAX_DEPTH + 1)))

  @Test
  fun argsAtLimitOk() =
      assertNull(SigilLimits.check(SigilNode("g", List(SigilLimits.MAX_ARGS) { leaf() })))

  @Test
  fun argsOverLimitRejected() =
      assertInstanceOf(
          SigilLimits.Violation.TooWide::class.java,
          SigilLimits.check(SigilNode("g", List(SigilLimits.MAX_ARGS + 1) { leaf() })))

  @Test
  fun nodeCountOverLimitRejected() {
    // A chain within the depth cap, but each level also carries (MAX_ARGS-1) leaves, so the total node
    // count clears MAX_NODES (48 * 31 + chain ≫ 512) while depth and per-node breadth stay legal.
    var n = leaf()
    repeat(SigilLimits.MAX_DEPTH - 1) { n = SigilNode("g", List(SigilLimits.MAX_ARGS - 1) { leaf() } + n) }
    assertInstanceOf(SigilLimits.Violation.TooManyNodes::class.java, SigilLimits.check(n))
  }

  @Test
  fun glyphTooLongRejected() =
      assertInstanceOf(
          SigilLimits.Violation.GlyphTooLong::class.java,
          SigilLimits.check(leaf("x".repeat(SigilLimits.MAX_GLYPH_LEN + 1))))

  @Test
  fun glyphAtLimitOk() = assertNull(SigilLimits.check(leaf("x".repeat(SigilLimits.MAX_GLYPH_LEN))))
}
