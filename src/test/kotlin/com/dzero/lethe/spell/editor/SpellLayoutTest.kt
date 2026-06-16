package com.dzero.lethe.spell.editor

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Ported from DevCommands.layoutTest — SpellLayout is a pure graph -> positions function for the
 * argument subtrees. Asserts the structural invariants: every argument node and empty-slot ghost
 * (depth >= 2) gets a position, depths equal BFS depth from the effect, no two vertices coincide.
 */
class SpellLayoutTest {

  // Effects' fixed ring angles, mirroring EditorLayout.ringTarget (UP + 2π·i/N).
  private fun ringAngles(root: RootNode): List<Float> {
    val n = root.glyphs.size.coerceAtLeast(1)
    return root.glyphs.indices.map { (-Math.PI / 2.0 + 2.0 * Math.PI * it / n).toFloat() }
  }

  private fun verify(root: RootNode) {
    val res = SpellLayout.compute(root, 0f, 0f, ringAngles(root))

    val missing = mutableListOf<String>()
    val depthBad = mutableListOf<String>()
    fun walk(slots: List<Slot>, childDepth: Int) {
      for (s in slots) {
        val c = s.child
        if (c == null) {
          if (res.ghosts[s] == null) missing += "ghost(${s.role})"
        } else {
          val p = res.nodes[c]
          if (p == null) missing += "node(${c.head?.id ?: "num"})"
          else if (p.depth != childDepth) depthBad += "${c.head?.id ?: "num"}=${p.depth}≠$childDepth"
          val sub = if (c is NumberNode) emptyList() else c.head?.inputs ?: emptyList()
          walk(sub, childDepth + 1)
        }
      }
    }
    root.glyphs.forEach { walk(it.inputs, 2) } // an effect's direct arguments are depth 2
    assertTrue(missing.isEmpty()) { "unplaced: ${missing.joinToString()}" }
    assertTrue(depthBad.isEmpty()) { "wrong depths: ${depthBad.joinToString()}" }

    val all = res.nodes.values + res.ghosts.values
    var dup = 0
    for (i in all.indices) for (j in i + 1 until all.size)
        if (Math.hypot((all[i].x - all[j].x).toDouble(), (all[i].y - all[j].y).toDouble()) < 0.5) dup++
    assertEquals(0, dup) { "$dup coincident positions" }
  }

  @Test fun fixtureA() = verify(EditorFixtures.exampleA())

  @Test fun fixtureB() = verify(EditorFixtures.exampleB())

  // Single effect: its depth-2 arguments must centre on the effect's angle (UP = -π/2).
  @Test
  fun singleEffectArgsCentreOnIt() {
    val single = RootNode().apply { addEffect("effect_teleport").input(0).drop("self") }
    val res = SpellLayout.compute(single, 0f, 0f, listOf((-Math.PI / 2.0).toFloat()))
    val d2 = (res.nodes.values + res.ghosts.values).filter { it.depth == 2 }
    val mean = d2.map { it.angle.toDouble() }.average()
    assertTrue(Math.abs(mean - (-Math.PI / 2.0)) < 0.01) { "mean=${"%.3f".format(mean)}" }
  }

  // Adaptive-radius stress test: 12 identical teleport branches — no two circles may overlap.
  @Test
  fun twelveEffectStressNoOverlap() {
    val stress =
        RootNode().apply {
          repeat(12) {
            val tp = addEffect("effect_teleport")
            tp.input(0).drop("self")
            val plus = tp.input(1).drop("plus")
            plus.input(0).drop("get_entity_feet").input(0).drop("self")
            val mul = plus.input(1).drop("mul")
            mul.input(0).dropNumber("val_1", "val_0")
            mul.input(1).drop("get_entity_view_direction").input(0).drop("self")
          }
        }
    val sres = SpellLayout.compute(stress, 0f, 0f, ringAngles(stress))
    val pts = sres.nodes.values + sres.ghosts.values
    var minD = Double.MAX_VALUE
    for (i in pts.indices) for (j in i + 1 until pts.size)
        minD =
            minOf(minD, Math.hypot((pts[i].x - pts[j].x).toDouble(), (pts[i].y - pts[j].y).toDouble()))
    assertTrue(minD >= 44.0) { "min gap=${"%.1f".format(minD)} (${pts.size} circles)" }
  }
}
