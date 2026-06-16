package com.dzero.lethe.spell.ir

import com.dzero.lethe.config.LetheTunables

/**
 * Structural caps on a client-submitted [SigilNode] tree (M7 network hardening). The editor commit
 * packet decodes an untrusted tree and hands it to the recursive [com.dzero.lethe.spell.compiler.SigilCompiler];
 * an unbounded tree could blow the server thread's stack (depth) or burn CPU/memory (breadth/count).
 * [check] runs *before* compile and rejects anything past these limits.
 *
 * Pure and headless (covered by `SigilLimitsTest`). The traversal is **iterative** so the validator
 * itself can't overflow on a hostile tree. All caps live here so they can be tuned in one place.
 */
object SigilLimits {
  /** Max nesting depth (root = 1). Bounds compiler recursion. */
  val MAX_DEPTH get() = LetheTunables.maxDepth

  /** Max total node count across the whole tree. Bounds memory + compile CPU. */
  val MAX_NODES get() = LetheTunables.maxNodes

  /** Max argument circles on a single node. */
  val MAX_ARGS get() = LetheTunables.maxArgs

  /** Max length of a glyph id string. */
  val MAX_GLYPH_LEN get() = LetheTunables.maxGlyphLen

  /** A specific limit a tree violated; carries the offending measurement for the feedback message. */
  sealed class Violation {
    abstract fun message(): String

    data class TooDeep(val depth: Int) : Violation() {
      override fun message() = "spell nests too deep ($depth > ${SigilLimits.MAX_DEPTH})"
    }

    data class TooManyNodes(val count: Int) : Violation() {
      override fun message() = "spell has too many glyphs (> ${SigilLimits.MAX_NODES})"
    }

    data class TooWide(val args: Int) : Violation() {
      override fun message() = "a glyph has too many arguments ($args > ${SigilLimits.MAX_ARGS})"
    }

    data class GlyphTooLong(val len: Int) : Violation() {
      override fun message() = "a glyph name is too long ($len > ${SigilLimits.MAX_GLYPH_LEN})"
    }
  }

  /** First limit [root] violates, or null if the tree is within all caps. Iterative DFS. */
  fun check(root: SigilNode): Violation? {
    var count = 0
    val stack = ArrayDeque<Pair<SigilNode, Int>>()
    stack.addLast(root to 1)
    while (stack.isNotEmpty()) {
      val (node, depth) = stack.removeLast()
      if (depth > MAX_DEPTH) return Violation.TooDeep(depth)
      if (++count > MAX_NODES) return Violation.TooManyNodes(count)
      if (node.glyph.length > MAX_GLYPH_LEN) return Violation.GlyphTooLong(node.glyph.length)
      if (node.args.size > MAX_ARGS) return Violation.TooWide(node.args.size)
      node.args.forEach { stack.addLast(it to depth + 1) }
    }
    return null
  }
}
