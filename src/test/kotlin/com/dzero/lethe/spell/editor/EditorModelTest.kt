package com.dzero.lethe.spell.editor

import com.dzero.lethe.spell.compiler.CompileError
import com.dzero.lethe.spell.compiler.SigilCompiler
import com.dzero.lethe.spell.ir.SigilNode
import com.mojang.serialization.JsonOps
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

/**
 * Ported from DevCommands.editorTest — the editor model's pure seams: spec fixtures lower+compile,
 * partial trees validate leniently, traced lowering pins errors to elements by identity, and stable
 * node ids thread through both wire forms. No UI involved.
 */
class EditorModelTest {

  // Each spec fixture lowers strictly to a SigilNode the compiler accepts.
  @TestFactory
  fun fixturesLowerAndCompile(): List<DynamicTest> {
    val cases =
        mapOf(
            "A — AoE heal (embedded)" to EditorFixtures.exampleA(),
            "B — directional teleport" to EditorFixtures.exampleB(),
            "C — conditional teleport (if_else)" to EditorFixtures.exampleC(),
            "D — conditional heal (continue skip)" to EditorFixtures.exampleD(),
            "E — gambit value reuse" to EditorFixtures.exampleE(),
            "F — no_effect anchor + gambit" to EditorFixtures.exampleF(),
        )
    return cases.map { (label, tree) ->
      DynamicTest.dynamicTest(label) {
        val serialized = tree.toSigilNode()
        assertTrue(serialized is SerializeResult.Ok) {
          "serialize: ${(serialized as? SerializeResult.Err)?.reason}"
        }
        val compiled = SigilCompiler.compile((serialized as SerializeResult.Ok).node)
        assertTrue(compiled is SigilCompiler.Result.Ok) {
          "compile: ${(compiled as? SigilCompiler.Result.Err)?.errors?.joinToString()}"
        }
      }
    }
  }

  // Lenient validation eats partial/ill-typed trees, reporting empty slots + typed errors.
  @Test
  fun partialTreesValidate() {
    val noDest = RootNode().apply { addEffect("effect_teleport").input(0).drop("self") }
    noDest.validate().let {
      assertTrue(!it.ready)
      assertTrue(it.emptySlots.isNotEmpty())
    }

    val vecMag =
        RootNode().apply {
          val heal = addEffect("effect_heal")
          heal.input(0).drop("self")
          heal.input(1).drop("get_entity_feet").input(0).drop("self") // vec3 in a NUMBER slot
        }
    vecMag.validate().let {
      assertTrue(!it.ready)
      assertTrue(it.errors.any { e -> e is CompileError.TypeMismatch })
    }
  }

  // Traced lowering maps each SigilNode back to its editor element by identity, disambiguating
  // duplicate glyph ids and giving every empty hole its own slot.
  @Test
  fun tracePinsDuplicatesAndHolesByIdentity() {
    val twin =
        RootNode().apply {
          addEffect("effect_heal").input(0).drop("self") // magnitude (input 1) left empty
          addEffect("effect_heal").input(0).drop("self") // identical: same glyph id
        }
    val lowered = twin.toValidationNodeTraced()
    val e0 = lowered.root.args.getOrNull(0)
    val e1 = lowered.root.args.getOrNull(1)
    assertNotNull(e0)
    assertNotNull(e1)
    assertTrue(lowered.origin[e0] == EditorOrigin.OfEffect(twin.glyphs[0]))
    assertTrue(lowered.origin[e1] == EditorOrigin.OfEffect(twin.glyphs[1]))
    val hole0 = e0!!.args.getOrNull(1)
    val hole1 = e1!!.args.getOrNull(1)
    assertNotNull(hole0)
    assertNotNull(hole1)
    assertTrue(hole0 !== hole1)
    assertTrue(lowered.origin[hole0] == EditorOrigin.OfSlot(twin.glyphs[0].input(1)))
    assertTrue(lowered.origin[hole1] == EditorOrigin.OfSlot(twin.glyphs[1].input(1)))
  }

  // Full path: a compiler error on one of two identical effects pins to the right editor element.
  @Test
  fun errorsByOriginPinToOffendingElement() {
    val root = RootNode()
    val h0 = root.addEffect("effect_heal")
    h0.input(0).drop("self")
    val badMag = h0.input(1).drop("get_entity_feet").also { it.input(0).drop("self") } // vec3 in NUMBER
    val h1 = root.addEffect("effect_heal") // identical effect, magnitude left empty
    h1.input(0).drop("self")
    val d = root.validate()
    val tmOrigin =
        d.errorsByOrigin.entries.firstOrNull { (_, es) -> es.any { it is CompileError.TypeMismatch } }?.key
    assertTrue(tmOrigin == EditorOrigin.OfNode(badMag))
    val mvOrigin =
        d.errorsByOrigin.entries.firstOrNull { (_, es) -> es.any { it is CompileError.MissingValue } }?.key
    assertTrue(mvOrigin == EditorOrigin.OfSlot(h1.input(1)))
    assertTrue(d.unanchoredErrors.isEmpty())
  }

  // assignIds is total (no UNSET), unique, stamps condition tokens, and idempotent.
  @Test
  fun stableIdsAreTotalUniqueAndIdempotent() {
    val t = EditorFixtures.exampleC()
    t.assignIds()
    val ids1 = t.stableIds()
    val counter1 = t.nextStableId
    assertTrue(ids1.none { it == UNSET_ID })
    assertTrue(ids1.toSet().size == ids1.size)
    val condTokenIds =
        t.glyphs
            .flatMap { it.inputs }
            .mapNotNull { it.child }
            .filterIsInstance<Node>()
            .flatMap { ie -> ie.slots().mapNotNull { it.child } }
            .filterIsInstance<ConditionNode>()
            .flatMap { it.tokens }
            .map { it.stableId }
    assertTrue(condTokenIds.isNotEmpty() && condTokenIds.none { it == UNSET_ID })
    t.assignIds()
    assertTrue(t.stableIds() == ids1) // idempotent ids
    assertTrue(t.nextStableId == counter1) // idempotent counter
  }

  // A later insert allocates exactly one fresh id, leaving the rest fixed.
  @Test
  fun insertAllocatesExactlyOneFreshId() {
    val t = EditorFixtures.exampleC()
    t.assignIds()
    val before = t.stableIds().toSet()
    val counter1 = t.nextStableId
    val newEffect = t.addEffect("effect_heal") // empty inputs → only the effect is a new unit
    t.assignIds()
    val after = t.stableIds().toSet()
    assertTrue(after - before == setOf(newEffect.stableId) && newEffect.stableId == counter1)
    assertTrue(before.all { it in after })
  }

  // ids thread into the lowered SigilNode and survive both wire forms (DFU codec + kotlinx).
  @Test
  fun idsThreadIntoLoweredNodeAndSurviveSerialization() {
    val srcC = EditorFixtures.exampleC()
    srcC.assignIds()
    val editorIds = srcC.stableIds().filter { it != UNSET_ID }.toSet()
    val loweredC = (srcC.toSigilNode() as? SerializeResult.Ok)?.node
    assertNotNull(loweredC) // exampleC lowers (strict)
    loweredC!!
    val sigIds = mutableListOf<Int>()
    fun collectIds(n: SigilNode) {
      n.id?.let { sigIds += it }
      n.args.forEach(::collectIds)
    }
    collectIds(loweredC)
    assertTrue(sigIds.all { it in editorIds }) // lowered ids ⊆ editor ids
    assertTrue(sigIds.toSet().size == sigIds.size) // distinct
    assertTrue(loweredC.id == srcC.stableId) // spell node id == root id (no embed)
    assertTrue(loweredC.args.getOrNull(0)?.id == srcC.glyphs[0].stableId)
    val dfu = SigilNode.CODEC.encodeStart(JsonOps.INSTANCE, loweredC).result().orElse(null)
    val dfuBack = dfu?.let { SigilNode.CODEC.parse(JsonOps.INSTANCE, it).result().orElse(null) }
    assertTrue(dfuBack == loweredC) // DFU codec round-trip preserves ids
    val kx = Json.encodeToString(SigilNode.serializer(), loweredC)
    assertTrue(Json.decodeFromString(SigilNode.serializer(), kx) == loweredC) // kotlinx round-trip
  }
}
