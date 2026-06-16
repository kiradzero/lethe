package com.dzero.lethe.spell.compiler

import com.dzero.lethe.spell.editor.ConditionNode
import com.dzero.lethe.spell.editor.EditorFixtures
import com.dzero.lethe.spell.editor.EditorOrigin
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.detach
import com.dzero.lethe.spell.editor.validate
import com.dzero.lethe.spell.ir.SigilNode
import com.dzero.lethe.spell.parser.SigilParser
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Ported from the pure compiler `checks` blocks of DevCommands.staggerTest + gambitTest. The runtime
 * staggerProof/gambitProof tails (which need a player + world) stay as `/lethe stagger|gambittest`.
 */
class SigilCompilerTest {

  private fun compile(src: String): SigilCompiler.Result =
      when (val p = SigilParser.parse(src)) {
        is SigilParser.Result.Err -> SigilCompiler.Result.Err(emptyList()) // parse failure → empty
        is SigilParser.Result.Ok -> SigilCompiler.compile(p.node)
      }

  private inline fun <reified E : CompileError> hasError(r: SigilCompiler.Result): Boolean =
      r is SigilCompiler.Result.Err && r.errors.any { it is E }

  @Nested
  inner class Stagger {

    // A valid stagger lowers to a Step.Stagger carrying the body effect + the period literal.
    @Test
    fun compilesToSingleStaggerStep() {
      val ok = compile("(spell (stagger (number val_5) (effect_ignite self (number val_2))))")
      assertTrue(ok is SigilCompiler.Result.Ok)
      ok as SigilCompiler.Result.Ok
      assertEquals(1, ok.sigil.steps.size)
      val st = ok.sigil.steps.filterIsInstance<Step.Stagger>().firstOrNull()
      assertTrue(st != null)
      assertEquals("lethe:effect_ignite", st!!.body.glyph.id)
      assertEquals(Expr.TargetKind.SELF, (st.body.target as? Expr.Targets)?.kind)
      assertEquals(5.0, (st.period as? Expr.Num)?.value)
    }

    // A stagger is the spell's only step yet still satisfies the "needs an effect" guard.
    @Test
    fun loneStaggerSatisfiesEffectGuard() {
      assertTrue(
          compile("(spell (stagger (number val_1) (effect_ignite self (number val_2))))")
              is SigilCompiler.Result.Ok)
    }

    // Each malformed stagger reports its dedicated error.
    @Test
    fun malformedStaggerErrors() {
      assertTrue(
          hasError<CompileError.StaggerNeedsEffect>(compile("(spell (stagger (number val_5)))")))
      assertTrue(
          hasError<CompileError.StaggerTooManyEffects>(
              compile(
                  "(spell (stagger (number val_5) (effect_ignite self (number val_1)) (effect_heal self (number val_1))))")))
      assertTrue(
          hasError<CompileError.WrongArity>(
              compile("(spell (stagger (effect_ignite self (number val_1))))")))
    }

    // The nested surface form (G2 lift): stagger(values, period) in an effect's iterable slot.
    @Test
    fun nestedFormLifts() {
      val nested = compile("(spell (effect_break_block (stagger (cube $VEC0 $VEC2) (number val_5))))")
      assertTrue(
          nested is SigilCompiler.Result.Ok &&
              (nested.sigil.steps.singleOrNull() as? Step.Stagger)?.let { st ->
                st.body.glyph.id == "lethe:effect_break_block" &&
                    st.body.target is Expr.Cube &&
                    (st.period as? Expr.Num)?.value == 5.0
              } == true)
      assertTrue(
          compile(
                  "(spell (effect_ignite (stagger (area (number val_3) (get_entity_feet self)) (number val_5)) (number val_2)))")
              .let { it is SigilCompiler.Result.Ok && it.sigil.steps.singleOrNull() is Step.Stagger })
    }

    @Test
    fun nestedBadSlotRejected() {
      assertTrue(
          hasError<CompileError.StaggerBadSlot>(
              compile("(spell (effect_ignite self (stagger (number val_1) (number val_5))))")))
      assertTrue(
          hasError<CompileError.StaggerBadSlot>(
              compile(
                  "(spell (effect_ignite self (plus (stagger (number val_1) (number val_2)) (number val_1))))")))
      assertTrue(
          hasError<CompileError.StaggerBadSlot>(
              compile(
                  "(spell (stagger (number val_5) (effect_break_block (stagger (cube $VEC0 $VEC2) (number val_5)))))")))
    }

    @Test
    fun nestedMissingPeriodErrors() {
      assertTrue(
          hasError<CompileError.WrongArity>(
              compile("(spell (effect_break_block (stagger (cube $VEC0 $VEC2))))")))
    }
  }

  @Nested
  inner class Gambit {

    private fun nd(g: String, vararg a: SigilNode, label: Int? = null) =
        SigilNode(g, a.toList(), label)
    private val self = nd("self")
    private fun digit(d: Int) = nd("number", nd("val_$d"))
    private fun health(label: Int? = null) = nd("get_entity_health", self, label = label)
    private fun gref(l: Int) = SigilNode(SigilNode.GAMBIT, label = l)
    private fun heal(mag: SigilNode) = nd("effect_heal", self, mag)
    private fun damage(mag: SigilNode) = nd("effect_damage", self, mag)
    private fun compileNode(root: SigilNode) = SigilCompiler.compile(root)

    // A labeled source (home use) and a `gambit` leaf lower to the SAME binding.
    @Test
    fun homeAndReferenceShareOneBinding() {
      val resolved = compileNode(nd("spell", heal(health(1)), damage(gref(1))))
      assertTrue(resolved is SigilCompiler.Result.Ok)
      val s = (resolved as SigilCompiler.Result.Ok).sigil
      val a = s.effects.getOrNull(0)?.args?.getOrNull(0) as? Expr.Gambit
      val b = s.effects.getOrNull(1)?.args?.getOrNull(0) as? Expr.Gambit
      assertEquals(1, s.bindings.size)
      assertTrue(a != null && b != null && a.id == b.id)
    }

    @Test
    fun guardErrors() {
      assertTrue(hasError<CompileError.GambitDangling>(compileNode(nd("spell", heal(gref(99))))))
      val branchSrc = nd("if_else", nd("lt", digit(1), digit(2)), health(2), digit(0))
      assertTrue(
          hasError<CompileError.GambitSourceInBranch>(
              compileNode(nd("spell", heal(branchSrc), damage(gref(2))))))
      assertTrue(
          hasError<CompileError.GambitCycle>(
              compileNode(nd("spell", heal(nd("plus", gref(3), digit(1), label = 3))))))
      assertTrue(
          hasError<CompileError.GambitDuplicate>(
              compileNode(nd("spell", heal(health(4)), damage(health(4))))))
      // Reference in an earlier effect than its source → forward reference (would compute early).
      assertTrue(
          hasError<CompileError.GambitForwardReference>(
              compileNode(nd("spell", damage(gref(7)), heal(health(7))))))
    }

    // length(vec3) -> NUMBER lowers to Expr.Length.
    @Test
    fun lengthLowersToExprLength() {
      val lenRes = compileNode(nd("spell", heal(nd("length", nd("get_entity_view_direction", self)))))
      assertTrue(lenRes is SigilCompiler.Result.Ok && lenRes.sigil.effects[0].args[0] is Expr.Length)
    }

    // no_effect anchor on the main path holds a labeled source; a gambit reuses it.
    @Test
    fun noEffectAnchorGambitReuse() {
      val anchorRes = compileNode(nd("spell", nd("no_effect", health(5)), heal(gref(5))))
      assertTrue(anchorRes is SigilCompiler.Result.Ok)
      val s = (anchorRes as SigilCompiler.Result.Ok).sigil
      val hold = s.steps.filterIsInstance<Step.Hold>().firstOrNull()?.value as? Expr.Gambit
      val healArg = s.effects.getOrNull(0)?.args?.getOrNull(0) as? Expr.Gambit
      assertEquals(1, s.bindings.size)
      assertTrue(hold != null && healArg != null && hold.id == healArg.id)
    }

    // Editor-model validation: each gambit fault badges the right element + blocks ready.
    @Test
    fun unboundGambitBadgedAndBlocks() {
      val root = RootNode()
      val heal = root.addEffect("effect_heal")
      heal.input(0).drop("self")
      val gb = heal.input(1).dropGambit()
      val d = root.validate()
      assertTrue(!d.ready)
      assertTrue(
          d.errorsByOrigin[EditorOrigin.OfNode(gb)]?.any { it is CompileError.GambitUnbound } == true)
    }

    @Test
    fun danglingGambitBadged() {
      val root = RootNode()
      val heal = root.addEffect("effect_heal")
      heal.input(0).drop("self")
      val source = heal.input(1).drop("get_entity_health").also { it.input(0).drop("self") }
      val dmg = root.addEffect("effect_damage")
      dmg.input(0).drop("self")
      val gb = dmg.input(1).dropGambit(source)
      root.detach(source) // source removed; gb.source now dangles
      assertTrue(
          root.validate().errorsByOrigin[EditorOrigin.OfNode(gb)]?.any {
            it is CompileError.GambitDangling
          } == true)
    }

    @Test
    fun sourceInBranchBadgedOnSource() {
      val root = RootNode()
      val heal = root.addEffect("effect_heal")
      heal.input(0).drop("self")
      val cond = heal.input(1).drop("if_else").input(0).dropCondition()
      cond.addToken("get_entity_health").input(0).drop("self")
      cond.addToken("lt")
      cond.addToken("val_6")
      val source = cond.thenSlot.drop("get_entity_health").also { it.input(0).drop("self") }
      cond.elseSlot.dropNumber("val_0")
      val dmg = root.addEffect("effect_damage")
      dmg.input(0).drop("self")
      dmg.input(1).dropGambit(source)
      assertTrue(
          root.validate().errorsByOrigin[EditorOrigin.OfNode(source)]?.any {
            it is CompileError.GambitSourceInBranch
          } == true)
    }

    @Test fun validGambitReuseReady() = assertTrue(EditorFixtures.exampleE().validate().ready)
  }

  companion object {
    private const val VEC0 = "(make_vec3 (number val_0) (number val_0) (number val_0))"
    private const val VEC2 = "(make_vec3 (number val_2) (number val_2) (number val_2))"
  }
}
