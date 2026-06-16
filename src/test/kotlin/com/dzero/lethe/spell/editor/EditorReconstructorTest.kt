package com.dzero.lethe.spell.editor

import com.dzero.lethe.spell.ir.SigilNode
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory

/**
 * Ported from DevCommands.reconstructTest — SigilNode → Node reconstruction round-trip. Lower a built
 * subtree, reconstruct it, lower again — both lowerings share code (same id/label scheme), so a
 * faithful inverse round-trips to an identical SigilNode. Covers leaf, accessor inputs, number, arith,
 * if_else+condition, and a gambit reuse (the two-pass label→source bind).
 */
class EditorReconstructorTest {

  // Lower a bare value node by wrapping it as write_runic_tablet's subtree under a spell root, then
  // pulling the subtree back out of the strict lowering.
  private fun lower(node: Node): SigilNode? {
    val root = RootNode()
    root.addEffect("lethe:write_runic_tablet")
    root.glyphs[0].input(0).child = node
    return (root.toSigilNode() as? SerializeResult.Ok)?.node?.args?.getOrNull(0)?.args?.getOrNull(0)
  }

  @TestFactory
  fun roundTrips(): List<DynamicTest> {
    val cases: List<Pair<String, () -> Node>> =
        listOf(
            "leaf selector" to { nodeFor("lethe:self") },
            "accessor + entity input" to
                {
                  nodeFor("lethe:get_entity_feet").also {
                    it.input(0).child = nodeFor("lethe:self")
                  }
                },
            "number circle" to
                { NumberNode().also { it.addDigit("lethe:val_1"); it.addDigit("lethe:val_2") } },
            "arith (plus)" to
                {
                  nodeFor("lethe:plus").also { n ->
                    n.input(0).child = NumberNode().also { it.addDigit("lethe:val_1") }
                    n.input(1).child = NumberNode().also { it.addDigit("lethe:val_2") }
                  }
                },
            "if_else + condition" to
                {
                  nodeFor("lethe:if_else").also { ifn ->
                    val cond = ConditionNode()
                    ifn.input(0).child = cond
                    cond.addToken("lethe:get_entity_feet").input(0).child = nodeFor("lethe:self")
                    cond.addToken("lethe:lt")
                    cond.addToken("lethe:val_5")
                    cond.thenSlot.child = nodeFor("lethe:self")
                    cond.elseSlot.child = nodeFor("lethe:self")
                  }
                },
            "gambit reuse" to
                {
                  val src = NumberNode().also { it.addDigit("lethe:val_3") }
                  nodeFor("lethe:plus").also { n ->
                    n.input(0).child = src
                    n.input(1).child = GambitNode().also { it.source = src }
                  }
                },
            "gambit operand in condition" to
                {
                  val src = NumberNode().also { it.addDigit("lethe:val_3") }
                  nodeFor("lethe:plus").also { n ->
                    n.input(0).child = src
                    n.input(1).child =
                        nodeFor("lethe:if_else").also { ifn ->
                          val cond = ConditionNode()
                          ifn.input(0).child = cond
                          cond.addGambitToken().also { it.source = src } // operand A reuses #src
                          cond.addToken("lethe:lt")
                          cond.addToken("lethe:val_5")
                          cond.thenSlot.child = NumberNode().also { it.addDigit("lethe:val_1") }
                          cond.elseSlot.child = NumberNode().also { it.addDigit("lethe:val_0") }
                        }
                  }
                },
        )
    return cases.map { (name, build) ->
      DynamicTest.dynamicTest(name) {
        val s1 = lower(build())
        assertNotNull(s1) { "$name: first lowering failed" }
        val s2 = lower(EditorReconstructor.reconstruct(s1!!))
        assertNotNull(s2) { "$name: re-lowering failed" }
        assertTrue(s1 == s2) { "$name: round-trip mismatch" }
      }
    }
  }
}
