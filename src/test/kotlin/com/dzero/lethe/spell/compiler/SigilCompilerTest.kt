package com.dzero.lethe.spell.compiler

import com.dzero.lethe.spell.editor.ConditionNode
import com.dzero.lethe.spell.editor.EditorFixtures
import com.dzero.lethe.spell.editor.EditorOrigin
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.detach
import com.dzero.lethe.spell.editor.validate
import com.dzero.lethe.spell.glyph.ValueType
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

  @Nested
  inner class ArithTyping {

    private fun magnitudeOf(src: String): Expr? =
        (compile(src) as? SigilCompiler.Result.Ok)?.sigil?.effects?.getOrNull(0)?.args?.getOrNull(0)

    // pow(N, N) -> NUMBER, lowering to an Expr.Arith with Op.POW.
    @Test
    fun powLowersToArithPow() {
      val m = magnitudeOf("(spell (effect_heal self (pow (number val_2) (number val_3))))")
      assertTrue(m is Expr.Arith && m.op == Expr.Op.POW && m.type == ValueType.NUMBER)
    }

    // mul(V, V) is the dot product: VEC3 operands, NUMBER result.
    @Test
    fun mulOfTwoVec3sIsDotProduct() {
      val m = magnitudeOf("(spell (effect_heal self (mul $VEC2 $VEC2)))")
      assertTrue(
          m is Expr.Arith &&
              m.op == Expr.Op.MUL &&
              m.type == ValueType.NUMBER &&
              m.lhs.type == ValueType.VEC3)
    }

    // Regression: mul(V, N) still scales a vec3 (result stays VEC3).
    @Test
    fun mulOfVec3AndScalarStaysVector() {
      val dest =
          (compile("(spell (effect_teleport self (mul $VEC2 (number val_2))))")
                  as? SigilCompiler.Result.Ok)
              ?.sigil
              ?.effects
              ?.getOrNull(0)
              ?.args
              ?.getOrNull(0)
      assertTrue(dest is Expr.Arith && dest.type == ValueType.VEC3)
    }

    // pow is scalar-only: a vector operand is a type error, not a silent fold.
    @Test
    fun powRejectsVectorOperand() {
      assertTrue(
          hasError<CompileError.ScalarError>(
              compile("(spell (effect_heal self (pow $VEC2 (number val_2))))")))
    }
  }

  @Nested
  inner class ControlFlowAndAccessors {

    private fun healMagnitude(src: String): Expr? =
        (compile(src) as? SigilCompiler.Result.Ok)?.sigil?.effects?.getOrNull(0)?.args?.getOrNull(0)

    // break lowers to an aborting Skip sentinel; continue to a non-aborting one.
    @Test
    fun breakAndContinueLowerToSkipFlavours() {
      val cond = "(lt (number val_1) (number val_2))"
      val brk = healMagnitude("(spell (effect_heal self (if_else $cond break (number val_0))))")
      val cont = healMagnitude("(spell (effect_heal self (if_else $cond continue (number val_0))))")
      assertTrue(brk is Expr.If && (brk.then as? Expr.Skip)?.abort == true)
      assertTrue(cont is Expr.If && (cont.then as? Expr.Skip)?.abort == false)
    }

    // get_entity_velocity is a VEC3 accessor lowering to Read(VELOCITY).
    @Test
    fun getEntityVelocityLowersToReadVelocity() {
      val dest =
          (compile("(spell (effect_teleport self (get_entity_velocity self)))")
                  as? SigilCompiler.Result.Ok)
              ?.sigil
              ?.effects
              ?.getOrNull(0)
              ?.args
              ?.getOrNull(0)
      assertTrue(
          dest is Expr.Read &&
              dest.property == Expr.Property.VELOCITY &&
              dest.type == ValueType.VEC3)
    }
  }

  @Nested
  inner class SummonAndVelocity {

    private fun effect(src: String): com.dzero.lethe.spell.compiler.CompiledEffect? =
        (compile(src) as? SigilCompiler.Result.Ok)?.sigil?.effects?.getOrNull(0)

    // add_entity_velocity(summon_entity_arrow_nograv(pos), vel): the summoned arrow is the ENTITY
    // target, the vector is the velocity arg — the whole launch composes in one effect.
    @Test
    fun summonFeedsAddVelocity() {
      val eff = effect("(spell (add_entity_velocity (summon_entity_arrow_nograv $VEC0) $VEC2))")
      assertTrue(eff != null)
      assertEquals("lethe:add_entity_velocity", eff!!.glyph.id)
      assertTrue(eff.target is Expr.SummonArrow && eff.target.type == ValueType.ENTITY)
      assertEquals(ValueType.VEC3, eff.args.getOrNull(0)?.type)
    }

    // summon_entity_arrow_nograv yields an ENTITY, so it also satisfies an accessor subject.
    @Test
    fun summonIsAnEntityValue() {
      val eff = effect("(spell (effect_ignite (summon_entity_arrow_nograv $VEC0) (number val_2)))")
      assertTrue(eff?.target is Expr.SummonArrow)
    }
  }

  @Nested
  inner class GambitInCondition {

    // Build: heal(self, #src=get_entity_health(self)); damage(self, if_else( (lt #gambit 6), 1, 0)).
    // The gambit operand reuses the main-path source — the condition must accept it and validate.
    private fun build(bindGambit: Boolean): RootNode {
      val root = RootNode()
      val heal = root.addEffect("effect_heal")
      heal.input(0).drop("self")
      val source = heal.input(1).drop("get_entity_health").also { it.input(0).drop("self") }
      val dmg = root.addEffect("effect_damage")
      dmg.input(0).drop("self")
      val cond = dmg.input(1).drop("if_else").input(0).dropCondition()
      cond.addGambitToken().also { if (bindGambit) it.source = source }
      cond.addToken("lt")
      cond.addToken("val_6")
      cond.thenSlot.dropNumber("val_1")
      cond.elseSlot.dropNumber("val_0")
      return root
    }

    @Test fun boundGambitOperandValidates() = assertTrue(build(bindGambit = true).validate().ready)

    @Test
    fun unboundGambitOperandBadged() {
      val d = build(bindGambit = false).validate()
      assertTrue(!d.ready)
      assertTrue(
          d.errorsByOrigin.values.any { errs -> errs.any { it is CompileError.GambitUnbound } })
    }
  }

  companion object {
    private const val VEC0 = "(make_vec3 (number val_0) (number val_0) (number val_0))"
    private const val VEC2 = "(make_vec3 (number val_2) (number val_2) (number val_2))"
  }
}
