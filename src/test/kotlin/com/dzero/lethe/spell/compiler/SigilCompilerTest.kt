package com.dzero.lethe.spell.compiler

import com.dzero.lethe.spell.editor.ConditionNode
import com.dzero.lethe.spell.editor.EditorFixtures
import com.dzero.lethe.spell.editor.EditorOrigin
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.detach
import com.dzero.lethe.spell.editor.validate
import com.dzero.lethe.spell.glyph.ValueType
import com.dzero.lethe.spell.ir.SigilNode
import com.dzero.lethe.spell.metrics.SpellMetrics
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
  inner class EachSelector {

    // `each` lowers to Targets(EACH) typed ⊤ (ANY) and still works as a get_entity_* subject — an
    // ANY value coerces into the ENTITY subject slot, so an effect's per-target value arg can read the
    // very entity it acts on (the velocity-reflect barrier).
    @Test
    fun eachLowersAsAnySubject() {
      val ok = compile("(spell (add_entity_velocity self (get_entity_velocity each)))")
      assertTrue(ok is SigilCompiler.Result.Ok)
      ok as SigilCompiler.Result.Ok
      val eff = ok.sigil.steps.filterIsInstance<Step.Effect>().first().effect
      val subject = (eff.args.first() as Expr.Read).subject
      assertEquals(Expr.TargetKind.EACH, (subject as? Expr.Targets)?.kind)
      assertEquals(ValueType.ANY, subject.type)
    }

    // A position loop: `for_each` over a LIST_VEC3 source (a cube) with `each` consumed in a VEC3 target
    // slot (break_block). The ⊤ `each` type-checks into the position slot — one glyph, both loop kinds.
    @Test
    fun eachInPositionLoopTypeChecks() {
      val ok = compile("(spell (for_each (cube $VEC0 $VEC2) (effect_break_block each)))")
      assertTrue(ok is SigilCompiler.Result.Ok)
      ok as SigilCompiler.Result.Ok
      val fe = ok.sigil.steps.single() as Step.ForEach
      assertEquals(ValueType.LIST_VEC3, fe.source.type)
      val target = fe.body.filterIsInstance<Step.Effect>().single().effect.target
      assertEquals(Expr.TargetKind.EACH, (target as? Expr.Targets)?.kind)
    }
  }

  @Nested
  inner class NodeId {

    // The editor node's stable id (SigilNode.id, the VFX-annotation key) survives compilation onto the
    // runtime CompiledEffect, so the VFX layer can later address "this effect fired".
    @Test
    fun effectCarriesNodeId() {
      val ignite =
          SigilNode(
              "effect_ignite",
              listOf(SigilNode("self"), SigilNode("number", listOf(SigilNode("val_2")))),
              id = 42)
      val r = SigilCompiler.compile(SigilNode("spell", listOf(ignite)))
      assertTrue(r is SigilCompiler.Result.Ok)
      assertEquals(42, (r as SigilCompiler.Result.Ok).sigil.effects.single().id)
    }

    // A for_each body effect keeps its own node id (1:1 even through the loop remap).
    @Test
    fun loopBodyEffectCarriesNodeId() {
      val area =
          SigilNode("area", listOf(SigilNode("number", listOf(SigilNode("val_3"))), SigilNode("get_entity_feet", listOf(SigilNode("self")))))
      val ignite =
          SigilNode("effect_ignite", listOf(SigilNode("each"), SigilNode("number", listOf(SigilNode("val_2")))), id = 7)
      val r = SigilCompiler.compile(SigilNode("spell", listOf(SigilNode("for_each", listOf(area, ignite)))))
      assertTrue(r is SigilCompiler.Result.Ok)
      assertEquals(7, (r as SigilCompiler.Result.Ok).sigil.effects.single().id)
    }
  }

  @Nested
  inner class ForEach {

    private val area = "(area (number val_3) (get_entity_feet self))"

    // SigilNode builders for the loop-local gambit cases (text has no label/gambit syntax).
    private fun nd(g: String, vararg a: SigilNode, label: Int? = null) = SigilNode(g, a.toList(), label)
    private fun gref(l: Int) = SigilNode(SigilNode.GAMBIT, label = l)
    private fun areaNode() = nd("area", nd("number", nd("val_3")), nd("get_entity_feet", nd("self")))

    // A valid for_each lowers to one Step.ForEach: source is the iterated list, body is its effects
    // (each acting on `each`).
    @Test
    fun compilesToForEachStep() {
      val ok = compile("(spell (for_each $area (effect_ignite each (number val_2))))")
      assertTrue(ok is SigilCompiler.Result.Ok)
      ok as SigilCompiler.Result.Ok
      val fe = ok.sigil.steps.singleOrNull() as? Step.ForEach
      assertTrue(fe != null)
      assertEquals(Expr.TargetKind.AREA, (fe!!.source as? Expr.Targets)?.kind)
      val body = fe.body.filterIsInstance<Step.Effect>()
      assertEquals(1, body.size)
      assertEquals("lethe:effect_ignite", body.first().effect.glyph.id)
      assertEquals(Expr.TargetKind.EACH, (body.first().effect.target as? Expr.Targets)?.kind)
    }

    // Several effects share one iteration — the multi-effect-per-element case implicit iteration
    // can't express.
    @Test
    fun multipleBodyEffects() {
      val ok =
          compile(
              "(spell (for_each $area (effect_ignite each (number val_2)) (effect_heal each (number val_1))))")
      assertTrue(ok is SigilCompiler.Result.Ok)
      ok as SigilCompiler.Result.Ok
      assertEquals(2, (ok.sigil.steps.single() as Step.ForEach).body.size)
    }

    // A for_each is the spell's only step yet satisfies the "needs an effect" guard (its body counts).
    @Test
    fun loneForEachSatisfiesEffectGuard() {
      assertTrue(
          compile("(spell (for_each $area (effect_ignite each (number val_2))))")
              is SigilCompiler.Result.Ok)
    }

    @Test
    fun emptyBodyErrors() {
      assertTrue(hasError<CompileError.ForEachNeedsEffect>(compile("(spell (for_each $area))")))
    }

    // Phase 2a: an extra NUMBER value child is the stagger period (a body-level stagger). Classified
    // by type, so list/period order is free.
    @Test
    fun periodLifts() {
      val ok =
          compile(
              "(spell (for_each $area (number val_5) (effect_ignite each (number val_2))))")
      assertTrue(ok is SigilCompiler.Result.Ok)
      ok as SigilCompiler.Result.Ok
      val fe = ok.sigil.steps.single() as Step.ForEach
      assertEquals(5.0, (fe.period as? Expr.Num)?.value)
      assertEquals(Expr.TargetKind.AREA, (fe.source as? Expr.Targets)?.kind)
    }

    // A no-period for_each leaves the period null (synchronous expansion).
    @Test
    fun noPeriodIsNull() {
      val ok = compile("(spell (for_each $area (effect_ignite each (number val_2))))")
      assertTrue(ok is SigilCompiler.Result.Ok)
      assertTrue(((ok as SigilCompiler.Result.Ok).sigil.steps.single() as Step.ForEach).period == null)
    }

    // Two periods (two NUMBER value children) is ambiguous.
    @Test
    fun twoPeriodsErrors() {
      assertTrue(
          hasError<CompileError.WrongArity>(
              compile(
                  "(spell (for_each $area (number val_5) (number val_3) (effect_ignite each (number val_2))))")))
    }

    @Test
    fun missingOrDuplicateListErrors() {
      // No list child at all.
      assertTrue(
          hasError<CompileError.ForEachNeedsList>(
              compile("(spell (for_each (effect_ignite each (number val_2))))")))
      // Two lists — ambiguous.
      assertTrue(
          hasError<CompileError.ForEachNeedsList>(
              compile("(spell (for_each $area $area (effect_ignite each (number val_2))))")))
    }

    // Phase 1a: time-spreading / nested control inside the body is not yet supported (the
    // continuation-VM work). timer, stagger, and a nested for_each all badge.
    @Test
    fun timeSpreadInBodyRejected() {
      assertTrue(
          hasError<CompileError.ForEachBodyTimeSpread>(
              compile("(spell (for_each $area (timer (number val_5))))")))
      assertTrue(
          hasError<CompileError.ForEachBodyTimeSpread>(
              compile(
                  "(spell (for_each $area (stagger (number val_5) (effect_ignite each (number val_2)))))")))
      assertTrue(
          hasError<CompileError.ForEachBodyTimeSpread>(
              compile(
                  "(spell (for_each $area (for_each $area (effect_ignite each (number val_2)))))")))
    }

    // A gambit reading `each` referenced OUTSIDE a for_each is still the latent memoize bug —
    // forbidden (the per-element value would be computed once and reused for the whole cast).
    @Test
    fun eachInGambitOutsideLoopRejected() {
      val healthOfEach = nd("get_entity_health", nd("each"), label = 1)
      val root =
          nd(
              "spell",
              nd("effect_heal", nd("self"), healthOfEach),
              nd("effect_damage", nd("self"), gref(1)))
      assertTrue(hasError<CompileError.GambitReferencesEach>(SigilCompiler.compile(root)))
    }

    // 1b: an `each`-reading value defined and reused INSIDE a for_each body is allowed — it is
    // classified loop-local (memoized per element), the whole point of the feature.
    @Test
    fun loopLocalReuseInsideBodyAllowed() {
      val maxHpOfEach = nd("get_entity_max_health", nd("each"), label = 1)
      val root =
          nd(
              "spell",
              nd(
                  "for_each",
                  areaNode(),
                  nd("effect_heal", nd("each"), maxHpOfEach),
                  nd("effect_damage", nd("each"), gref(1))))
      val r = SigilCompiler.compile(root)
      assertTrue(r is SigilCompiler.Result.Ok)
      r as SigilCompiler.Result.Ok
      assertEquals(1, r.sigil.bindings.size)
      // The shared binding is loop-local (memoized per element), not whole-cast.
      assertEquals(r.sigil.bindings.keys, r.sigil.loopLocal)
    }

    // The needsPerElementCtx tag (perf: §4b) is true only when the body actually reuses a loop-local
    // binding — a plain AoE loop iterates in place (no per-element ctx copy).
    @Test
    fun plainLoopNeedsNoPerElementCtx() {
      val ok = compile("(spell (for_each $area (effect_ignite each (number val_2))))")
      assertTrue(ok is SigilCompiler.Result.Ok)
      assertTrue(!((ok as SigilCompiler.Result.Ok).sigil.steps.single() as Step.ForEach).needsPerElementCtx)
    }

    @Test
    fun loopLocalBodyNeedsPerElementCtx() {
      val maxHpOfEach = nd("get_entity_max_health", nd("each"), label = 1)
      val root =
          nd(
              "spell",
              nd(
                  "for_each",
                  areaNode(),
                  nd("effect_heal", nd("each"), maxHpOfEach),
                  nd("effect_damage", nd("each"), gref(1))))
      val r = SigilCompiler.compile(root)
      assertTrue(r is SigilCompiler.Result.Ok)
      assertTrue(((r as SigilCompiler.Result.Ok).sigil.steps.single() as Step.ForEach).needsPerElementCtx)
    }

    // Loop-local-ness is transitive: a binding that reuses another `each`-reading binding is itself
    // loop-local. Both must classify as loop-local.
    @Test
    fun loopLocalIsTransitive() {
      val maxHpOfEach = nd("get_entity_max_health", nd("each"), label = 1)
      val derived = nd("plus", gref(1), nd("number", nd("val_1")), label = 2)
      val root =
          nd(
              "spell",
              nd(
                  "for_each",
                  areaNode(),
                  nd("effect_heal", nd("each"), maxHpOfEach),
                  nd("effect_damage", nd("each"), derived),
                  nd("effect_ignite", nd("each"), gref(2))))
      val r = SigilCompiler.compile(root)
      assertTrue(r is SigilCompiler.Result.Ok)
      r as SigilCompiler.Result.Ok
      assertEquals(2, r.sigil.bindings.size)
      assertEquals(r.sigil.bindings.keys, r.sigil.loopLocal) // both loop-local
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

  // docs/cast-performance.md §L1: the compiler bakes each effect/hold step's functional (perCast) μ so
  // the runtime never re-walks the expr trees per tick. Assert the baked value equals the live compute.
  @Nested
  inner class FunctionalCostPrecompute {

    private fun ok(src: String) = (compile(src) as SigilCompiler.Result.Ok).sigil

    @Test
    fun effectStepIsPricedToLiveCost() {
      val s = ok("(spell (effect_explosion (get_ray_block (get_entity_eyes self) " +
          "(get_entity_view_direction self)) (number val_4)))")
      val e = s.steps.filterIsInstance<Step.Effect>().single().effect
      assertEquals(SpellMetrics.effectFunctionalCost(e, s.bindings), e.functionalCost)
      assertTrue(e.functionalCost.isFinite())
    }

    @Test
    fun forEachBodyEffectsArePriced() {
      val s = ok("(spell (for_each (area (number val_3) (get_entity_feet self)) " +
          "(effect_ignite each (number val_2))))")
      val body = (s.steps.single() as Step.ForEach).body.filterIsInstance<Step.Effect>().single().effect
      assertEquals(SpellMetrics.effectFunctionalCost(body, s.bindings), body.functionalCost)
    }

    @Test
    fun staggerBodyIsPriced() {
      val st = ok("(spell (stagger (number val_5) (effect_ignite self (number val_2))))")
          .steps.filterIsInstance<Step.Stagger>().single()
      assertEquals(SpellMetrics.effectFunctionalCost(st.body, emptyMap()), st.body.functionalCost)
    }
  }

  companion object {
    private const val VEC0 = "(make_vec3 (number val_0) (number val_0) (number val_0))"
    private const val VEC2 = "(make_vec3 (number val_2) (number val_2) (number val_2))"
  }
}
