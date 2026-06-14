package com.dzero.lethe.command

import com.dzero.lethe.spell.compiler.CompileError
import com.dzero.lethe.spell.compiler.Expr
import com.dzero.lethe.spell.compiler.SigilCompiler
import com.dzero.lethe.spell.compiler.Step
import com.dzero.lethe.spell.attribute.ModAttributes
import com.dzero.lethe.spell.editor.ConditionNode
import com.dzero.lethe.spell.editor.EditorFixtures
import com.dzero.lethe.spell.editor.EditorOrigin
import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.NumberNode
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.SerializeResult
import com.dzero.lethe.spell.editor.Slot
import com.dzero.lethe.spell.editor.SpellLayout
import com.dzero.lethe.spell.editor.UNSET_ID
import com.dzero.lethe.spell.editor.detach
import com.dzero.lethe.spell.editor.stableIds
import com.dzero.lethe.spell.editor.toSigilNode
import com.mojang.serialization.JsonOps
import kotlinx.serialization.json.Json
import com.dzero.lethe.spell.editor.toValidationNodeTraced
import com.dzero.lethe.spell.editor.validate
import com.dzero.lethe.spell.glyph.GlyphForm
import com.dzero.lethe.spell.glyph.GlyphForms
import com.dzero.lethe.spell.ir.SigilNode
import com.dzero.lethe.spell.macro.MacroStore
import com.dzero.lethe.spell.macro.UserGlyph
import com.dzero.lethe.spell.metrics.SpellMetrics
import java.util.UUID
import com.dzero.lethe.spell.parser.SigilParser
import com.dzero.lethe.spell.runtime.Drift
import com.dzero.lethe.spell.runtime.Interruption
import com.dzero.lethe.spell.runtime.MagicResist
import com.dzero.lethe.spell.runtime.OverdrawDebuff
import com.dzero.lethe.spell.runtime.SigilRuntime
import com.dzero.lethe.spell.runtime.SpellContext
import kotlin.math.abs
import net.minecraft.util.RandomSource
import com.dzero.lethe.spell.sound.GlyphTone
import net.minecraft.commands.CommandSourceStack
import net.silkmc.silk.commands.LiteralCommandBuilder
import net.silkmc.silk.core.text.literalText

// Headless proof harnesses for the pure cores (editor model, glyph forms, layout, sound,
// metrics, gambit). Attached under the single `/lethe` root built by LexiconCommands so the
// command tree is registered exactly once.
object DevCommands {
  // Legacy formatting colours, as RGB for literalText.
  private const val YELLOW = 0xFFFF55
  private const val RED = 0xFF5555
  private const val GREEN = 0x55FF55
  private const val GOLD = 0xFFAA00

  fun attach(root: LiteralCommandBuilder<CommandSourceStack>) {
    root.apply {
      literal("editortest") { runs { editorTest(source) } }
      literal("formtest") { runs { formTest(source) } }
      literal("layouttest") { runs { layoutTest(source) } }
      literal("soundtest") { runs { soundTest(source) } }
      literal("metricstest") { runs { metricsTest(source) } }
      literal("gambittest") { runs { gambitTest(source) } }
      literal("staggertest") { runs { staggerTest(source) } }
      literal("interruptiontest") { runs { interruptionTest(source) } }
      literal("manatest") { runs { manaTest(source) } }
      literal("resisttest") { runs { resistTest(source) } }
      literal("macrotest") { runs { macroTest(source) } }
      literal("macroseed") { runs { macroSeed(source) } }
    }
  }

  // Dev helper: seed the caster's macro store with a few user glyphs (real forms so the tablet's
  // GlyphPicture traces render) and open the Runic Tablet — lets subtask 2a's grid be exercised before
  // the macro editor exists. Re-runnable (upsert replaces by id).
  private fun macroSeed(source: CommandSourceStack) {
    val player = source.player ?: return
    val store = com.dzero.lethe.spell.macro.MacroStore.of(player.level().server)
    val forms = GlyphForms.all().toList().take(6)
    forms.forEachIndexed { i, (_, form) ->
      store.upsert(player.uuid, UserGlyph("seed_$i", "macro ${i + 1}", form, SigilNode("lethe:self")))
    }
    com.dzero.lethe.net.LethePackets.openTabletFor(player)
    source.sendSuccess({ literalText("seeded ${forms.size} macros + opened tablet") }, false)
  }

  // Phase-1 subtask-1 proof: the per-player macro store. UserGlyph + MacroStore are pure (codec + map
  // CRUD), so the whole thing runs headless before any Runic Tablet UI exists.
  private fun macroTest(source: CommandSourceStack) {
    val checks = mutableListOf<Pair<String, Boolean>>()
    val pa = UUID.fromString("00000000-0000-0000-0000-0000000000aa")
    val pb = UUID.fromString("00000000-0000-0000-0000-0000000000bb")
    // A realistic body: (get_entity_health self); stable ids set so the round-trip also exercises them.
    val body = SigilNode("lethe:get_entity_health", listOf(SigilNode("lethe:self", id = 2)), id = 1)
    val g1 = UserGlyph("m1", "look-ray block", GlyphForm.parse("38633d"), body)
    val g2 = UserGlyph("m2", "my health", GlyphForm.parse("0123"), SigilNode("lethe:self"))

    // 1. UserGlyph codec round-trips (incl. the GlyphForm hex + the body SigilNode with ids).
    val enc = UserGlyph.CODEC.encodeStart(JsonOps.INSTANCE, g1).result().orElse(null)
    val dec = enc?.let { UserGlyph.CODEC.parse(JsonOps.INSTANCE, it).result().orElse(null) }
    checks += "UserGlyph codec round-trip" to (dec == g1)

    // 2. CRUD: per-player isolation, upsert-replaces-by-id, delete.
    val store = MacroStore()
    store.upsert(pa, g1)
    store.upsert(pa, g2)
    store.upsert(pb, g1)
    checks += "per-player isolation (a=2, b=1)" to (store.list(pa).size == 2 && store.list(pb).size == 1)
    checks += "get by id" to (store.get(pa, "m1") == g1)
    store.upsert(pa, g1.copy(name = "renamed"))
    checks += "upsert replaces by id (still 2, renamed)" to
        (store.list(pa).size == 2 && store.get(pa, "m1")?.name == "renamed")
    checks += "delete removes" to (store.delete(pa, "m2") && store.list(pa).size == 1)
    checks += "delete missing is false" to !store.delete(pa, "m2")

    // 3. MacroStore codec round-trips the whole map.
    val senc = MacroStore.CODEC.encodeStart(JsonOps.INSTANCE, store).result().orElse(null)
    val sdec = senc?.let { MacroStore.CODEC.parse(JsonOps.INSTANCE, it).result().orElse(null) }
    checks += "MacroStore codec round-trip" to
        (sdec != null && sdec.list(pa) == store.list(pa) && sdec.list(pb) == store.list(pb))

    val msg =
        literalText("") {
          text("User-glyph store") { color = GOLD }
          newLine()
          for ((label, ok) in checks) {
            text(if (ok) "  + " else "  x ") { color = if (ok) GREEN else RED }
            text(label)
            newLine()
          }
        }
    source.sendSuccess({ msg }, false)
  }

  // Task-E proof. Headless compiler checks (the stagger node's effect/period partition + its three
  // reject cases) always run; the runtime staggerThunks cardinality proof appends for a player.
  private fun staggerTest(source: CommandSourceStack) {
    fun compile(src: String): SigilCompiler.Result =
        when (val p = SigilParser.parse(src)) {
          is SigilParser.Result.Err -> SigilCompiler.Result.Err(emptyList()) // parse failure → empty
          is SigilParser.Result.Ok -> SigilCompiler.compile(p.node)
        }

    val checks = mutableListOf<Pair<String, Boolean>>()

    // 1. A valid stagger lowers to a Step.Stagger carrying the body effect + the period literal.
    val ok = compile("(spell (stagger (number val_5) (effect_ignite self (number val_2))))")
    checks += "stagger compiles" to (ok is SigilCompiler.Result.Ok)
    if (ok is SigilCompiler.Result.Ok) {
      val st = ok.sigil.steps.filterIsInstance<Step.Stagger>().firstOrNull()
      checks += "single step is a Stagger" to (ok.sigil.steps.size == 1 && st != null)
      checks += "body = effect_ignite @ self" to
          (st?.body?.glyph?.id == "lethe:effect_ignite" &&
              (st.body.target as? Expr.Targets)?.kind == Expr.TargetKind.SELF)
      checks += "period = 5" to ((st?.period as? Expr.Num)?.value == 5.0)
    }

    // 2. A stagger is the spell's only step yet still satisfies the "needs an effect" guard.
    checks += "lone stagger satisfies NoEffect guard" to
        (compile("(spell (stagger (number val_1) (effect_ignite self (number val_2))))")
            is SigilCompiler.Result.Ok)

    // 3-6. Each malformed stagger reports its dedicated error.
    checks += "no body errors (StaggerNeedsEffect)" to
        hasError<CompileError.StaggerNeedsEffect>(compile("(spell (stagger (number val_5)))"))
    checks += "two bodies error (StaggerTooManyEffects)" to
        hasError<CompileError.StaggerTooManyEffects>(
            compile(
                "(spell (stagger (number val_5) (effect_ignite self (number val_1)) (effect_heal self (number val_1))))"))
    checks += "condition child rejected (UnexpectedChildType)" to
        hasError<CompileError.UnexpectedChildType>(
            compile(
                "(spell (stagger (number val_5) (effect_ignite self (number val_1)) (if_night)))"))
    checks += "missing period errors (WrongArity)" to
        hasError<CompileError.WrongArity>(
            compile("(spell (stagger (effect_ignite self (number val_1))))"))

    // 7-11. The nested surface form (G2 lift): stagger(values, period) in an effect's iterable slot.
    val nested = compile("(spell (effect_break_block (stagger (cube $VEC0 $VEC2) (number val_5))))")
    checks += "nested form lifts to Step.Stagger" to
        (nested is SigilCompiler.Result.Ok &&
            (nested.sigil.steps.singleOrNull() as? Step.Stagger)?.let { st ->
              st.body.glyph.id == "lethe:effect_break_block" &&
                  st.body.target is Expr.Cube &&
                  (st.period as? Expr.Num)?.value == 5.0
            } == true)
    checks += "nested entity-list form lifts too" to
        (compile(
            "(spell (effect_ignite (stagger (area (number val_3) (get_entity_feet self)) (number val_5)) (number val_2)))")
            .let { it is SigilCompiler.Result.Ok && it.sigil.steps.singleOrNull() is Step.Stagger })
    checks += "nested in a non-iterable slot rejected (StaggerBadSlot)" to
        hasError<CompileError.StaggerBadSlot>(
            compile("(spell (effect_ignite self (stagger (number val_1) (number val_5))))"))
    checks += "nested deep in a value tree rejected (StaggerBadSlot)" to
        hasError<CompileError.StaggerBadSlot>(
            compile(
                "(spell (effect_ignite self (plus (stagger (number val_1) (number val_2)) (number val_1))))"))
    checks += "nested inside a wrapper body rejected (StaggerBadSlot)" to
        hasError<CompileError.StaggerBadSlot>(
            compile(
                "(spell (stagger (number val_5) (effect_break_block (stagger (cube $VEC0 $VEC2) (number val_5)))))"))
    checks += "nested missing period errors (WrongArity)" to
        hasError<CompileError.WrongArity>(
            compile("(spell (effect_break_block (stagger (cube $VEC0 $VEC2))))"))

    val msg =
        literalText("") {
          text("Stagger compiler") { color = GOLD }
          newLine()
          for ((label, pass) in checks) {
            text(if (pass) "  + " else "  x ") { color = if (pass) GREEN else RED }
            text(label)
            newLine()
          }
          source.player?.let {
            emptyLine()
            text("Stagger runtime") { color = GOLD }
            newLine()
            text("  " + SigilRuntime.staggerProof(SpellContext(it, source.level)).replace("\n", "\n  "))
          }
        }
    source.sendSuccess({ msg }, false)
  }

  // Interruption proof (stability rev 2 step 2). Pure over (pressure, rng): pressure is the fire
  // probability and the damage-keyed drift/debuff/terminate severity selector, plus Drift.scaled (the
  // magnitude-only reuse). The accumulate/decay of pressure is runtime state, verified in-game.
  private fun interruptionTest(source: CommandSourceStack) {
    val checks = mutableListOf<Pair<String, Boolean>>()

    // Which kinds appear across many rolls at a fixed pressure (fresh seed so the run is deterministic).
    fun kindsAt(pressure: Double): Set<Interruption.Kind> {
      val rng = RandomSource.create(42L)
      return (0 until 4000).map { Interruption.roll(pressure, rng).kind }.toSet()
    }
    checks += "pressure 0 -> never fires" to (kindsAt(0.0) == setOf(Interruption.Kind.NONE))
    val k01 = kindsAt(0.1)
    checks += "pressure 0.1 fires DRIFT only" to
        (Interruption.Kind.DRIFT in k01 &&
            Interruption.Kind.DEBUFF !in k01 &&
            Interruption.Kind.TERMINATE !in k01)
    val k035 = kindsAt(0.35)
    checks += "pressure 0.35 fires DEBUFF only" to
        (Interruption.Kind.DEBUFF in k035 &&
            Interruption.Kind.DRIFT !in k035 &&
            Interruption.Kind.TERMINATE !in k035)
    val k08 = kindsAt(0.8)
    checks += "pressure 0.8 fires TERMINATE only" to
        (Interruption.Kind.TERMINATE in k08 &&
            Interruption.Kind.DRIFT !in k08 &&
            Interruption.Kind.DEBUFF !in k08)

    // Fire rate over a large sample tracks the pressure directly (pressure = P, within tolerance).
    val rng = RandomSource.create(7L)
    val n = 20000
    val fired = (0 until n).count { Interruption.roll(0.5, rng).kind != Interruption.Kind.NONE }
    checks += "fire rate at pressure 0.5 ≈ 0.5" to (abs(fired / n.toDouble() - 0.5) < 0.02)

    // Drift.scaled wraps each NUMBER magnitude in `factor · arg` and leaves the step list aligned.
    val healSrc = "(spell (effect_heal self (number val_4)))"
    val sigil =
        (SigilCompiler.compile((SigilParser.parse(healSrc) as SigilParser.Result.Ok).node)
                as SigilCompiler.Result.Ok)
            .sigil
    val scaledArg = (Drift.scaled(sigil, 0.5).steps[0] as Step.Effect).effect.args[0]
    checks += "Drift.scaled wraps magnitude in 0.5·arg" to
        (scaledArg is Expr.Arith &&
            scaledArg.op == Expr.Op.MUL &&
            (scaledArg.lhs as? Expr.Num)?.value == 0.5)

    val msg =
        literalText("") {
          text("Interruption (stability rev 2 §2)") { color = GOLD }
          newLine()
          for ((label, pass) in checks) {
            text(if (pass) "  + " else "  x ") { color = if (pass) GREEN else RED }
            text(label)
            newLine()
          }
          val passed = checks.count { it.second }
          text("$passed/${checks.size} passed") { color = if (passed == checks.size) GREEN else RED }
        }
    source.sendSuccess({ msg }, false)
  }

  // Mana proof (stability rev 2 step 3): the pure parts of the μ/tick metering — rate amortisation
  // (spend ÷ span) and the deterministic OverdrawDebuff ladder. The blood-payment / charge side mutates
  // entity HP, so it's verified in-game (like the interruption accumulator), not here.
  private fun manaTest(source: CommandSourceStack) {
    val checks = mutableListOf<Pair<String, Boolean>>()

    // Amortised rate = spend / span (μ/tick): a staggered element of cost C over period P reads C/P, so a
    // longer period is genuinely gentler. (3 μ break_block: 1-tick = 3.0/t, 10-tick = 0.3/t.)
    fun rate(spend: Double, span: Long) = spend / span.coerceAtLeast(1L)
    checks += "3μ over 1 tick = 3.0 μ/t" to (rate(3.0, 1) == 3.0)
    checks += "3μ over 10 ticks = 0.3 μ/t" to (abs(rate(3.0, 10) - 0.3) < 1e-9)
    checks += "instant 512×3μ in 1 tick = 1536 μ/t" to (rate(512 * 3.0, 1) == 1536.0)

    // Strain ladder: level = -1 below cap (no strain), +1 amplifier per μ/t over cap, capped at 9.
    val cap = 10.0 // MANA_RATE default (μ/tick)
    fun levelAt(perTick: Double) = OverdrawDebuff.levelFor(perTick - cap)
    checks += "1-tick stagger (3/t) under cap → no strain" to (levelAt(rate(3.0, 1)) == -1)
    checks += "10-tick stagger (0.3/t) under cap → no strain" to (levelAt(rate(3.0, 10)) == -1)
    checks += "instant cube (1536/t) → max strain (lvl 9)" to (levelAt(rate(512 * 3.0, 1)) == 9)
    checks += "Δ 0 (at cap) → no strain" to (OverdrawDebuff.levelFor(0.0) == -1)
    checks += "Δ 4.5 over cap → amplifier 4" to (OverdrawDebuff.levelFor(4.5) == 4)
    checks += "Δ 100 over cap → capped amplifier 9" to (OverdrawDebuff.levelFor(100.0) == 9)

    val msg =
        literalText("") {
          text("Mana μ/tick metering (stability rev 2 step 3)") { color = GOLD }
          newLine()
          for ((label, pass) in checks) {
            text(if (pass) "  + " else "  x ") { color = if (pass) GREEN else RED }
            text(label)
            newLine()
          }
          val passed = checks.count { it.second }
          text("$passed/${checks.size} passed") { color = if (passed == checks.size) GREEN else RED }
        }
    source.sendSuccess({ msg }, false)
  }

  // Magic-resistance proof (stability rev 2 step 4). Pure: asserts the two formulas + their ordering.
  // entity()/block() themselves read live game-state (maxHealth / MAGIC_RESIST attribute / block
  // hardness) and are exercised in-game; the math behind them is the testable seam here.
  private fun resistTest(source: CommandSourceStack) {
    val checks = mutableListOf<Pair<String, Boolean>>()

    // Mob gradient = maxHealth / REF (rabbit 3 < zombie 20 < iron golem 100).
    val rabbit = MagicResist.fromMaxHealth(3.0)
    val zombie = MagicResist.fromMaxHealth(20.0)
    val golem = MagicResist.fromMaxHealth(100.0)
    checks += "mob gradient rabbit<zombie<golem" to (rabbit < zombie && zombie < golem)
    checks += "zombie (20 HP) = 1.0" to (abs(zombie - 1.0) < 1e-9)

    // Self is its own (cheap) rung, below any mob.
    checks += "self < zombie" to (MagicResist.SELF_RESIST < zombie)

    // Player ceiling: the MAGIC_RESIST attribute default equals an iron golem (newbie calibration),
    // so a fresh player sits above the common mobs.
    val playerDefault = ModAttributes.MAGIC_RESIST.value().defaultValue
    checks += "player default = golem (100 HP)" to (abs(playerDefault - golem) < 1e-9)
    checks += "player default > zombie" to (playerDefault > zombie)

    // Block hardness mapping: floor on free blocks, monotonic in hardness (dirt<stone<obsidian),
    // unbreakable (-1) clamps to the floor.
    val free = MagicResist.fromHardness(0.0)
    val dirt = MagicResist.fromHardness(0.5)
    val stone = MagicResist.fromHardness(1.5)
    val obsidian = MagicResist.fromHardness(50.0)
    checks += "free block = floor" to (abs(free - MagicResist.BLOCK_FLOOR) < 1e-9)
    checks += "hardness-1 block = 1.0 (unit anchor)" to (abs(MagicResist.fromHardness(1.0) - 1.0) < 1e-9)
    checks += "dirt<stone<obsidian" to (dirt < stone && stone < obsidian)
    checks += "unbreakable (-1) = floor" to (abs(MagicResist.fromHardness(-1.0) - MagicResist.BLOCK_FLOOR) < 1e-9)
    checks += "obsidian > self" to (obsidian > MagicResist.SELF_RESIST)

    val msg =
        literalText("") {
          text("Magic resistance (stability rev 2 step 4)") { color = GOLD }
          newLine()
          for ((label, pass) in checks) {
            text(if (pass) "  + " else "  x ") { color = if (pass) GREEN else RED }
            text(label)
            newLine()
          }
          val passed = checks.count { it.second }
          text("$passed/${checks.size} passed") { color = if (passed == checks.size) GREEN else RED }
        }
    source.sendSuccess({ msg }, false)
  }

  // Gambit proof. Headless compiler checks (subtask 2: label resolution + the four guard errors)
  // always run; the runtime memoization/snapshot proof (subtask 1) appends when a player runs it.
  private fun gambitTest(source: CommandSourceStack) {
    fun nd(g: String, vararg a: SigilNode, label: Int? = null) = SigilNode(g, a.toList(), label)
    val self = nd("self")
    fun digit(d: Int) = nd("number", nd("val_$d"))
    fun health(label: Int? = null) = nd("get_entity_health", self, label = label)
    fun gref(l: Int) = SigilNode(SigilNode.GAMBIT, label = l)
    fun heal(mag: SigilNode) = nd("effect_heal", self, mag)
    fun damage(mag: SigilNode) = nd("effect_damage", self, mag)
    fun compile(root: SigilNode) = SigilCompiler.compile(root)

    val checks = mutableListOf<Pair<String, Boolean>>()

    // 1. Resolution: a labeled source (home use) and a `gambit` leaf lower to the SAME binding.
    val resolved = compile(nd("spell", heal(health(1)), damage(gref(1))))
    checks += "resolution compiles" to (resolved is SigilCompiler.Result.Ok)
    if (resolved is SigilCompiler.Result.Ok) {
      val s = resolved.sigil
      val a = s.effects.getOrNull(0)?.args?.getOrNull(0) as? Expr.Gambit
      val b = s.effects.getOrNull(1)?.args?.getOrNull(0) as? Expr.Gambit
      checks += "home + reference share one binding" to
          (s.bindings.size == 1 && a != null && b != null && a.id == b.id)
    }

    // 2-5. Each guard rejects its case.
    checks += "dangling reference errors" to
        hasError<CompileError.GambitDangling>(compile(nd("spell", heal(gref(99)))))
    val branchSrc = nd("if_else", nd("lt", digit(1), digit(2)), health(2), digit(0))
    checks += "source-in-branch errors" to
        hasError<CompileError.GambitSourceInBranch>(
            compile(nd("spell", heal(branchSrc), damage(gref(2)))))
    checks += "cyclic binding errors" to
        hasError<CompileError.GambitCycle>(
            compile(nd("spell", heal(nd("plus", gref(3), digit(1), label = 3)))))
    checks += "duplicate label errors" to
        hasError<CompileError.GambitDuplicate>(
            compile(nd("spell", heal(health(4)), damage(health(4)))))
    // Reference in an earlier effect than its source → forward reference (would compute early). The
    // reverse order (source first) is check #1, which compiles — so this proves the order, not the wiring.
    checks += "forward reference errors" to
        hasError<CompileError.GambitForwardReference>(
            compile(nd("spell", damage(gref(7)), heal(health(7)))))

    // 6. length(vec3) -> NUMBER lowers to Expr.Length.
    val lenRes = compile(nd("spell", heal(nd("length", nd("get_entity_view_direction", self)))))
    checks += "length lowers to Expr.Length" to
        (lenRes is SigilCompiler.Result.Ok && lenRes.sigil.effects[0].args[0] is Expr.Length)

    // 7. no_effect anchor on the main path holds a labeled source; a gambit reuses it.
    val anchorRes = compile(nd("spell", nd("no_effect", health(5)), heal(gref(5))))
    checks += "no_effect anchor + gambit reuse" to
        (anchorRes is SigilCompiler.Result.Ok &&
            run {
              val s = anchorRes.sigil
              val hold = s.steps.filterIsInstance<Step.Hold>().firstOrNull()?.value as? Expr.Gambit
              val healArg = s.effects.getOrNull(0)?.args?.getOrNull(0) as? Expr.Gambit
              s.bindings.size == 1 && hold != null && healArg != null && hold.id == healArg.id
            })

    // 8-11. Editor-model validation (subtask 4): each gambit fault badges the right element + blocks ready.
    run { // unbound gambit → GambitUnbound on the gambit, not ready
      val root = RootNode()
      val heal = root.addEffect("effect_heal"); heal.input(0).drop("self")
      val gb = heal.input(1).dropGambit()
      val d = root.validate()
      checks += "unbound gambit badged + blocks" to
          (!d.ready && d.errorsByOrigin[EditorOrigin.OfNode(gb)]?.any { it is CompileError.GambitUnbound } == true)
    }
    run { // bound source then deleted → GambitDangling on the gambit
      val root = RootNode()
      val heal = root.addEffect("effect_heal"); heal.input(0).drop("self")
      val source = heal.input(1).drop("get_entity_health").also { it.input(0).drop("self") }
      val dmg = root.addEffect("effect_damage"); dmg.input(0).drop("self")
      val gb = dmg.input(1).dropGambit(source)
      root.detach(source) // source removed; gb.source now dangles
      checks += "dangling gambit badged" to
          (root.validate().errorsByOrigin[EditorOrigin.OfNode(gb)]?.any { it is CompileError.GambitDangling } == true)
    }
    run { // source inside an if_else branch → GambitSourceInBranch on the source
      val root = RootNode()
      val heal = root.addEffect("effect_heal"); heal.input(0).drop("self")
      val cond = heal.input(1).drop("if_else").input(0).dropCondition()
      cond.addToken("get_entity_health").input(0).drop("self"); cond.addToken("lt"); cond.addToken("val_6")
      val source = cond.thenSlot.drop("get_entity_health").also { it.input(0).drop("self") }
      cond.elseSlot.dropNumber("val_0")
      val dmg = root.addEffect("effect_damage"); dmg.input(0).drop("self")
      dmg.input(1).dropGambit(source)
      checks += "source-in-branch badged on source" to
          (root.validate().errorsByOrigin[EditorOrigin.OfNode(source)]?.any { it is CompileError.GambitSourceInBranch } == true)
    }
    checks += "valid gambit reuse ready" to EditorFixtures.exampleE().validate().ready

    val msg =
        literalText("") {
          text("Gambit compiler") { color = GOLD }
          newLine()
          for ((label, ok) in checks) {
            text(if (ok) "  + " else "  x ") { color = if (ok) GREEN else RED }
            text(label)
            newLine()
          }
          source.player?.let {
            emptyLine()
            text("Gambit runtime") { color = GOLD }
            newLine()
            text("  " + SigilRuntime.gambitProof(SpellContext(it, source.level)).replace("\n", "\n  "))
          }
        }
    source.sendSuccess({ msg }, false)
  }

  private inline fun <reified E : CompileError> hasError(r: SigilCompiler.Result): Boolean =
      r is SigilCompiler.Result.Err && r.errors.any { it is E }

  // M5.3.1 proof: reproduce the spec's worked examples by simulated glyph drops (exercising
  // sprouting), lower each editor tree to SigilNode, then compile — confirming toSigilNode()
  // emits forms the compiler accepts. No UI involved.
  private fun editorTest(source: CommandSourceStack) {
    val cases =
        listOf(
            "Example A — AoE heal (embedded)" to EditorFixtures.exampleA(),
            "Example B — directional teleport" to EditorFixtures.exampleB(),
            "Example C — conditional teleport (if_else)" to EditorFixtures.exampleC(),
            "Example D — conditional heal (continue skip)" to EditorFixtures.exampleD(),
            "Example E — gambit value reuse" to EditorFixtures.exampleE(),
            "Example F — no_effect anchor + gambit" to EditorFixtures.exampleF(),
        )
    val msg =
        literalText("") {
          for ((label, tree) in cases) {
            text(label) { color = YELLOW }
            newLine()
            when (val serialized = tree.toSigilNode()) {
              is SerializeResult.Err -> {
                text("  serialize: ${serialized.reason}") { color = RED }
                newLine()
              }
              is SerializeResult.Ok -> {
                text("  " + sexpr(serialized.node))
                newLine()
                when (val compiled = SigilCompiler.compile(serialized.node)) {
                  is SigilCompiler.Result.Err -> {
                    text("  compile: ${compiled.errors.joinToString()}") { color = RED }
                    newLine()
                  }
                  is SigilCompiler.Result.Ok -> {
                    text("  [OK] ") { color = GREEN }
                    text(compiled.sigil.describe().replace("\n", "\n  "))
                    newLine()
                  }
                }
              }
            }
          }
          // M5.3.5 proof: live validation eats partial/ill-typed trees via lenient lowering +
          // reused
          // compiler, reporting empty-slot counts and typed errors (expected-vs-empty, type
          // mismatch).
          emptyLine()
          text("Validation (partial trees)") { color = GOLD }
          newLine()
          val diagCases =
              listOf(
                  "teleport, no destination" to
                      RootNode().apply { addEffect("effect_teleport").input(0).drop("self") },
                  "heal magnitude = coords (vec3)" to
                      RootNode().apply {
                        val heal = addEffect("effect_heal")
                        heal.input(0).drop("self")
                        heal.input(1).drop("get_entity_feet").input(0).drop("self")
                      },
              )
          for ((label, tree) in diagCases) {
            val d = tree.validate()
            text(label) { color = YELLOW }
            newLine()
            text(
                "  ready=${d.ready} empties=${d.emptySlots.size}"
            )
            newLine()
            if (d.errors.isNotEmpty()) {
              text("  errors: ${d.errors.joinToString("; ")}") { color = RED }
              newLine()
            }
          }

          // Subtask 1a proof: traced lowering maps each SigilNode back to its editor element by
          // identity, disambiguating duplicate glyph ids (two identical effects) and giving every
          // empty hole its own slot (no shared-singleton collision).
          emptyLine()
          text("Trace (SigilNode -> EditorOrigin)") { color = GOLD }
          newLine()
          val traceChecks = mutableListOf<Pair<String, Boolean>>()
          val twin =
              RootNode().apply {
                addEffect("effect_heal").input(0).drop("self") // magnitude (input 1) left empty
                addEffect("effect_heal").input(0).drop("self") // identical: same glyph id
              }
          val lowered = twin.toValidationNodeTraced()
          val e0 = lowered.root.args.getOrNull(0)
          val e1 = lowered.root.args.getOrNull(1)
          traceChecks +=
              "two identical effects -> distinct OfEffect origins" to
                  (e0 != null &&
                      e1 != null &&
                      lowered.origin[e0] == EditorOrigin.OfEffect(twin.glyphs[0]) &&
                      lowered.origin[e1] == EditorOrigin.OfEffect(twin.glyphs[1]))
          val hole0 = e0?.args?.getOrNull(1)
          val hole1 = e1?.args?.getOrNull(1)
          traceChecks +=
              "each empty magnitude hole -> its own slot" to
                  (hole0 != null &&
                      hole1 != null &&
                      hole0 !== hole1 &&
                      lowered.origin[hole0] == EditorOrigin.OfSlot(twin.glyphs[0].input(1)) &&
                      lowered.origin[hole1] == EditorOrigin.OfSlot(twin.glyphs[1].input(1)))

          // Full path (1b+1c): a compiler error on one of two identical effects pins to the right
          // editor element via validate().errorsByOrigin.
          val mismRoot = RootNode()
          val h0 = mismRoot.addEffect("effect_heal")
          h0.input(0).drop("self")
          val badMag = h0.input(1).drop("get_entity_feet").also { it.input(0).drop("self") } // vec3 in NUMBER slot
          val h1 = mismRoot.addEffect("effect_heal") // identical effect, magnitude left empty
          h1.input(0).drop("self")
          val dd = mismRoot.validate()
          val tmOrigin =
              dd.errorsByOrigin.entries
                  .firstOrNull { (_, es) -> es.any { it is CompileError.TypeMismatch } }
                  ?.key
          traceChecks +=
              "type mismatch -> the offending accessor node" to
                  (tmOrigin == EditorOrigin.OfNode(badMag))
          val mvOrigin =
              dd.errorsByOrigin.entries
                  .firstOrNull { (_, es) -> es.any { it is CompileError.MissingValue } }
                  ?.key
          traceChecks +=
              "empty magnitude -> its slot (not the twin's)" to
                  (mvOrigin == EditorOrigin.OfSlot(h1.input(1)))
          traceChecks += "every compiler error is anchored" to dd.unanchoredErrors.isEmpty()

          for ((label, ok) in traceChecks) {
            text(if (ok) "  + " else "  x ") { color = if (ok) GREEN else RED }
            text(label)
            newLine()
          }

          // Step 5 / subtask 1 proof: stable per-spell node ids. assignIds is total (no UNSET),
          // unique, idempotent (re-run reshuffles nothing, consumes no counter), stamps condition
          // tokens, and a later insert allocates exactly one fresh id leaving the rest fixed.
          emptyLine()
          text("Stable node ids (assignIds)") { color = GOLD }
          newLine()
          val idChecks = mutableListOf<Pair<String, Boolean>>()
          val t = EditorFixtures.exampleC()
          t.assignIds()
          val ids1 = t.stableIds()
          val counter1 = t.nextStableId
          idChecks += "all units assigned (no UNSET)" to ids1.none { it == UNSET_ID }
          idChecks += "all ids distinct" to (ids1.toSet().size == ids1.size)
          // condition tokens are Nodes -> they get ids too (gambit-in-condition forward-compat)
          val condTokenIds =
              t.glyphs
                  .flatMap { it.inputs }
                  .mapNotNull { it.child }
                  .filterIsInstance<Node>()
                  .flatMap { ie -> ie.slots().mapNotNull { it.child } }
                  .filterIsInstance<ConditionNode>()
                  .flatMap { it.tokens }
                  .map { it.stableId }
          idChecks +=
              "condition tokens stamped" to
                  (condTokenIds.isNotEmpty() && condTokenIds.none { it == UNSET_ID })
          t.assignIds()
          idChecks += "idempotent (ids unchanged)" to (t.stableIds() == ids1)
          idChecks += "idempotent (counter unchanged)" to (t.nextStableId == counter1)
          val before = ids1.toSet()
          val newEffect = t.addEffect("effect_heal") // empty inputs -> only the effect is a new unit
          t.assignIds()
          val after = t.stableIds().toSet()
          idChecks +=
              "insert -> exactly one fresh id" to
                  (after - before == setOf(newEffect.stableId) && newEffect.stableId == counter1)
          idChecks += "insert leaves existing ids fixed" to before.all { it in after }

          // Subtask 3: ids thread into the lowered SigilNode and survive both wire forms (DFU codec
          // + kotlinx). exampleC has no embed, so its lowered root IS the spell node (id = root id).
          val srcC = EditorFixtures.exampleC()
          srcC.assignIds()
          val editorIds = srcC.stableIds().filter { it != UNSET_ID }.toSet()
          val loweredC = (srcC.toSigilNode() as? SerializeResult.Ok)?.node
          idChecks += "exampleC lowers (strict)" to (loweredC != null)
          if (loweredC != null) {
            val sigIds = mutableListOf<Int>()
            fun collectIds(n: SigilNode) {
              n.id?.let { sigIds += it }
              n.args.forEach(::collectIds)
            }
            collectIds(loweredC)
            idChecks += "lowered ids ⊆ editor ids" to sigIds.all { it in editorIds }
            idChecks += "lowered ids distinct" to (sigIds.toSet().size == sigIds.size)
            idChecks += "spell node id == root id" to (loweredC.id == srcC.stableId)
            idChecks += "effect id == effect's stableId" to (loweredC.args.getOrNull(0)?.id == srcC.glyphs[0].stableId)
            val dfu = SigilNode.CODEC.encodeStart(JsonOps.INSTANCE, loweredC).result().orElse(null)
            val dfuBack = dfu?.let { SigilNode.CODEC.parse(JsonOps.INSTANCE, it).result().orElse(null) }
            idChecks += "DFU codec round-trip preserves ids" to (dfuBack == loweredC)
            val kx = Json.encodeToString(SigilNode.serializer(), loweredC)
            idChecks += "kotlinx round-trip preserves ids" to
                (Json.decodeFromString(SigilNode.serializer(), kx) == loweredC)
          }
          for ((label, ok) in idChecks) {
            text(if (ok) "  + " else "  x ") { color = if (ok) GREEN else RED }
            text(label)
            newLine()
          }
        }
    source.sendSuccess({ msg }, false)
  }

  // T3.1 proof: glyph-form encoding + matcher. Self-match, reverse-match, exact strictness, and the
  // revisits-origin case all run headless before any drawing UI exists.
  private fun formTest(source: CommandSourceStack) {
    data class Check(val label: String, val ok: Boolean, val detail: String = "")
    val checks = mutableListOf<Check>()
    // Every authored form must self-match and (since recognition is direction-agnostic)
    // reverse-match.
    for ((id, f) in GlyphForms.all()) {
      checks += Check("$id (${f.code}) self-match", GlyphForms.match(f) == id)
      checks +=
          Check(
              "$id reverse-match",
              GlyphForms.match(f.reversed()) == id,
              "rev=${f.reversed().code}",
          )
    }
    // No two forms may collide (identical or reverse) — the GlyphForms init guard enforces this;
    // report it.
    val entries = GlyphForms.all().entries.toList()
    val collisions =
        entries.indices.flatMap { i ->
          (i + 1 until entries.size).mapNotNull { j ->
            if (entries[i].value.matches(entries[j].value)) "${entries[i].key}~${entries[j].key}"
            else null
          }
        }
    checks += Check("no form collisions", collisions.isEmpty(), collisions.joinToString())
    // Strictness: an unknown stroke and a superset of a known stroke both fail to match.
    checks += Check("unknown stroke → null", GlyphForms.match(GlyphForm.parse("11")) == null)
    checks += Check("exact: self+extra → null", GlyphForms.match(GlyphForm.parse("2745")) == null)

    val msg =
        literalText("") {
          text("Glyph form tests") { color = GOLD }
          newLine()
          checks.forEach { c ->
            text(if (c.ok) "  + " else "  x ") { color = if (c.ok) GREEN else RED }
            text(c.label + if (c.detail.isNotEmpty()) "  (${c.detail})" else "")
            newLine()
          }
          val passed = checks.count { it.ok }
          text("$passed/${checks.size} passed") {
            color = if (passed == checks.size) GREEN else RED
          }
        }
    source.sendSuccess({ msg }, false)
  }

  // Sound-core proof: GlyphTone is a pure (dir, radius) -> Note mapping. Assert every snap lands a
  // pitch inside MC's [0.5, 2.0] clamp, on the just-intonation pentatonic grid, with degree rising
  // monotonically in direction and deterministic output; then print the pitch table to eyeball the
  // melody before any audio is wired.
  private fun soundTest(source: CommandSourceStack) {
    data class Check(val label: String, val ok: Boolean, val detail: String = "")
    val checks = mutableListOf<Check>()
    val tol = 1e-4

    val radii = listOf(0.0, 1.0, 3.0, 4.0, 7.0, 12.0, 40.0)

    // Allowed pitches: each register (a fifth apart, capped) over the pentatonic scale, plus the
    // start tonic (lowest register's root in some key — already a subset of register 0).
    val grid =
        (0 until GlyphTone.REGISTERS).flatMap { reg ->
          GlyphTone.PENTATONIC.map { GlyphTone.BASE * Math.pow(GlyphTone.REGISTER_STEP, reg.toDouble()) * it }
        }
    fun onGrid(p: Float) = grid.any { kotlin.math.abs(it - p) < tol }

    var clampOk = true
    var gridOk = true
    var detOk = true
    // Every direction, radius, and key must stay in-scale and in-clamp, and be deterministic.
    for (shift in 0 until GlyphTone.PENTATONIC.size) for (dir in 0..15) for (r in radii) {
      val n = GlyphTone.note(dir, r, shift)
      if (n.pitch < 0.5f - tol || n.pitch > 2.0f + tol) clampOk = false
      if (!onGrid(n.pitch)) gridOk = false
      if (n != GlyphTone.note(dir, r, shift)) detOk = false
    }
    checks += Check("all pitches in [0.5, 2.0]", clampOk)
    checks += Check("all pitches on the JI register grid", gridOk)
    checks += Check("deterministic", detOk)

    // Degree rises monotonically as direction sweeps CCW (contained register, base key).
    val degrees = (0..15).map { GlyphTone.note(it, 0.0, 0).pitch }
    checks += Check("degree monotonic in direction", degrees.zipWithNext().all { (a, b) -> b >= a - tol })

    // The climb caps: a far stroke is exactly one fifth above the contained note, and a very long
    // stroke is no higher than that (register saturates at REGISTERS-1).
    var capOk = true
    for (dir in 0..15) {
      val near = GlyphTone.note(dir, 0.0).pitch
      val far = GlyphTone.note(dir, GlyphTone.RING).pitch
      val veryFar = GlyphTone.note(dir, 1000.0).pitch
      if (kotlin.math.abs(far - GlyphTone.REGISTER_STEP.toFloat() * near) > tol) capOk = false
      if (veryFar > far + tol) capOk = false
    }
    checks += Check("climb steps a fifth and caps", capOk)

    val msg =
        literalText("") {
          text("Glyph tone tests") { color = GOLD }
          newLine()
          checks.forEach { c ->
            text(if (c.ok) "  + " else "  x ") { color = if (c.ok) GREEN else RED }
            text(c.label + if (c.detail.isNotEmpty()) "  (${c.detail})" else "")
            newLine()
          }
          val passed = checks.count { it.ok }
          text("$passed/${checks.size} passed") { color = if (passed == checks.size) GREEN else RED }
          newLine()
          // Pitch table (base key): one row per register, the 16 directions across.
          text("pitch table (dir 0..15 across, register down, key 0):") { color = GOLD }
          newLine()
          for (reg in 0 until GlyphTone.REGISTERS) {
            val r = reg * GlyphTone.RING
            text("  r=%.0f  ".format(r))
            text((0..15).joinToString(" ") { "%.2f".format(GlyphTone.note(it, r, 0).pitch) })
            newLine()
          }
        }
    source.sendSuccess({ msg }, false)
  }

  // Subtask 1 proof: SpellLayout is a pure graph -> positions function for the argument subtrees.
  // Lay out the fixtures and assert the structural invariants headlessly: every argument node and
  // empty-slot ghost (depth >= 2) gets a position, depths equal BFS depth from the effect, no two
  // vertices coincide, and a lone effect's arguments centre on the effect's angle. The root and
  // effects are positioned by EditorLayout, not here. No UI / camera involved.
  private fun layoutTest(source: CommandSourceStack) {
    data class Check(val label: String, val ok: Boolean, val detail: String = "")
    val checks = mutableListOf<Check>()

    // Effects' fixed ring angles, mirroring EditorLayout.ringTarget (UP + 2π·i/N, clockwise from top).
    fun ringAngles(root: RootNode): List<Float> {
      val n = root.glyphs.size.coerceAtLeast(1)
      return root.glyphs.indices.map { (-Math.PI / 2.0 + 2.0 * Math.PI * it / n).toFloat() }
    }

    fun verify(label: String, root: RootNode) {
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
      root.glyphs.forEach { walk(it.inputs, 2) }   // an effect's direct arguments are depth 2
      checks += Check("$label: all nodes & ghosts placed", missing.isEmpty(), missing.joinToString())
      checks += Check("$label: depths = BFS", depthBad.isEmpty(), depthBad.joinToString())

      val all = res.nodes.values + res.ghosts.values
      var dup = 0
      for (i in all.indices) for (j in i + 1 until all.size)
        if (Math.hypot((all[i].x - all[j].x).toDouble(), (all[i].y - all[j].y).toDouble()) < 0.5) dup++
      checks += Check("$label: ${all.size} positions distinct", dup == 0, "$dup coincident")
    }

    verify("A", EditorFixtures.exampleA())
    verify("B", EditorFixtures.exampleB())

    // Single effect: its depth-2 arguments must centre on the effect's angle (UP = -π/2), per decision 3.
    val single = RootNode().apply { addEffect("effect_teleport").input(0).drop("self") }
    val res = SpellLayout.compute(single, 0f, 0f, listOf((-Math.PI / 2.0).toFloat()))
    val d2 = (res.nodes.values + res.ghosts.values).filter { it.depth == 2 }
    val mean = d2.map { it.angle.toDouble() }.average()
    checks += Check("single effect args centre on it", Math.abs(mean - (-Math.PI / 2.0)) < 0.01,
        "mean=${"%.3f".format(mean)}")

    // Adaptive-radius (option C) stress test: 12 identical teleport branches. No two circles may
    // overlap — assert the minimum centre-to-centre distance clears a circle's diameter.
    val stress = RootNode().apply {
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
      minD = minOf(minD, Math.hypot((pts[i].x - pts[j].x).toDouble(), (pts[i].y - pts[j].y).toDouble()))
    checks += Check("12-effect stress: no overlap (${pts.size} circles)", minD >= 44.0,
        "min gap=${"%.1f".format(minD)}")

    val msg = literalText("") {
      text("Spell layout tests") { color = GOLD }
      newLine()
      checks.forEach { c ->
        text(if (c.ok) "  + " else "  x ") { color = if (c.ok) GREEN else RED }
        text(c.label + if (c.detail.isNotEmpty()) "  (${c.detail})" else "")
        newLine()
      }
      val passed = checks.count { it.ok }
      text("$passed/${checks.size} passed") { color = if (passed == checks.size) GREEN else RED }
    }
    source.sendSuccess({ msg }, false)
  }

  // Subtask 4 harness: compute ξ/μ/φ/P(drift) for a battery of representative spells so the metric
  // constants (SpellMetrics.Tuning, GlyphDef.mana, Drift bands) can be calibrated against real numbers.
  // Pure: parse → compile → SpellMetrics; no world state. Drift% is swept across a few θ values.
  private fun metricsTest(source: CommandSourceStack) {
    val thetas = listOf(1.0, 2.0, 5.0, 10.0, 20.0)
    val battery =
        listOf(
            "heal self 5" to "(spell (effect_heal self (number val_5)))",
            "damage look 10" to "(spell (effect_damage (get_raycast_entity (get_entity_eyes self) (get_entity_view_direction self)) (number val_1 val_0)))",
            "AoE damage r5 m8" to
                "(spell (effect_damage (area (number val_5) (get_entity_feet self)) (number val_8)))",
            "AoE damage r15 m8" to
                "(spell (effect_damage (area (number val_1 val_5) (get_entity_feet self)) (number val_8)))",
            "heal self (maxHP-HP)" to
                "(spell (effect_heal self (minus (get_entity_max_health self) (get_entity_health self))))",
            "teleport ahead 10" to
                "(spell (effect_teleport self (plus (get_entity_feet self) (mul (number val_1 val_0) (get_entity_view_direction self)))))",
            "damage look 10 @night" to
                "(spell (effect_damage (get_raycast_entity (get_entity_eyes self) (get_entity_view_direction self)) (number val_1 val_0)) (if_night))",
            "heal5 + damage10" to
                "(spell (effect_heal self (number val_5)) (effect_damage (get_raycast_entity (get_entity_eyes self) (get_entity_view_direction self)) (number val_1 val_0)))",
            "break 1 block" to "(spell (effect_break_block $VEC0))",
            "cube 10³ instant" to "(spell (effect_break_block (cube $VEC0 $VEC9)))",
            "cube 10³ stagger p20" to
                "(spell (stagger (number val_2 val_0) (effect_break_block (cube $VEC0 $VEC9))))",
        )
    val checks = loadChecks()

    val msg =
        literalText("") {
          text("Spell metrics — calibration battery") { color = GOLD }
          newLine()
          text("  %-22s %6s %6s   drift%% @ θ=%s".format("spell", "ξ", "μ", thetas.joinToString("/") { "%.0f".format(it) })) {
            color = YELLOW
          }
          newLine()
          for ((label, src) in battery) {
            when (val p = SigilParser.parse(src)) {
              is SigilParser.Result.Err -> {
                text("  %-22s parse: %s".format(label, p.message)) { color = RED }
                newLine()
              }
              is SigilParser.Result.Ok ->
                  when (val c = SigilCompiler.compile(p.node)) {
                    is SigilCompiler.Result.Err -> {
                      text("  %-22s compile: %s".format(label, c.errors.joinToString())) { color = RED }
                      newLine()
                    }
                    is SigilCompiler.Result.Ok -> {
                      val m = SpellMetrics.compute(c.sigil)
                      val drifts =
                          thetas.joinToString(" ") { "%3.0f".format(m.driftProbability(it) * 100.0) }
                      text("  %-22s %6.1f %6.1f   %s".format(label, m.xi, m.mana.nominal(), drifts))
                      newLine()
                    }
                  }
            }
          }
          emptyLine()
          text("ξ (structural) / μ proofs (stability-system rev 2)") { color = GOLD }
          newLine()
          for ((label, pass) in checks) {
            text(if (pass) "  + " else "  x ") { color = if (pass) GREEN else RED }
            text(label)
            newLine()
          }
        }
    source.sendSuccess({ msg }, false)
  }

  // Literal corners for cube proofs: 0³..9³ spans 10×10×10 = 1000 blocks, 0³..2³ spans 27.
  private const val VEC0 = "(make_vec3 (number val_0) (number val_0) (number val_0))"
  private const val VEC2 = "(make_vec3 (number val_2) (number val_2) (number val_2))"
  private const val VEC9 = "(make_vec3 (number val_9) (number val_9) (number val_9))"

  // rev-2 proofs: ξ is structural only (cube span never inflates it) and μ carries no cardinality
  // multiply (world impact is a runtime fact, not a static cap). Phrased relationally so retuning the
  // weights never breaks them — only a structural regression does.
  private fun loadChecks(): List<Pair<String, Boolean>> {
    fun metricsOf(src: String): SpellMetrics.Metrics? {
      val p = SigilParser.parse(src) as? SigilParser.Result.Ok ?: return null
      val c = SigilCompiler.compile(p.node) as? SigilCompiler.Result.Ok ?: return null
      return SpellMetrics.compute(c.sigil)
    }
    fun eq(a: Double?, b: Double?) = a != null && b != null && abs(a - b) < 1e-6

    val single = metricsOf("(spell (effect_break_block $VEC0))")
    val cube27 = metricsOf("(spell (effect_break_block (cube $VEC0 $VEC2)))")
    val cube1000 = metricsOf("(spell (effect_break_block (cube $VEC0 $VEC9)))")
    val healSelf = metricsOf("(spell (effect_heal self (number val_5)))")
    val igniteArea =
        metricsOf("(spell (effect_ignite (area (number val_1) (get_entity_feet self)) (number val_1)))")
    val staggered =
        metricsOf("(spell (stagger (number val_2 val_0) (effect_break_block (cube $VEC0 $VEC9))))")

    return listOf(
        // 3³ and 10³ cubes share node structure → identical ξ_struct: span no longer touches stability.
        "ξ is structural only (cube 10³ ξ = cube 3³ ξ, not 1000×)" to eq(cube1000?.xi, cube27?.xi),
        "μ has no cardinality multiply (cube 10³ μ = cube 3³ μ)" to
            eq(cube1000?.mana?.nominal(), cube27?.mana?.nominal()),
        "self target → scope SELF" to
            (healSelf?.mana?.scope == SpellMetrics.ManaProfile.Scope.SELF),
        "block/area target → scope PER_TARGET" to
            (cube1000?.mana?.scope == SpellMetrics.ManaProfile.Scope.PER_TARGET &&
                igniteArea?.mana?.scope == SpellMetrics.ManaProfile.Scope.PER_TARGET),
        "effect cost lands in perTarget" to ((single?.mana?.perTarget ?: 0.0) > 0.0),
        "stagger leaves the per-target cost unchanged" to
            eq(staggered?.mana?.perTarget, cube1000?.mana?.perTarget),
    )
  }

  private fun sexpr(node: SigilNode): String =
      if (node.args.isEmpty()) node.glyph
      else "(${node.glyph}${node.args.joinToString("") { " " + sexpr(it) }})"
}
