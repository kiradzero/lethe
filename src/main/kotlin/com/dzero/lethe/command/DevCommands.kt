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
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.SerializeResult
import com.dzero.lethe.spell.editor.UNSET_ID
import com.dzero.lethe.spell.editor.stableIds
import com.dzero.lethe.spell.editor.toSigilNode
import com.mojang.serialization.JsonOps
import kotlinx.serialization.json.Json
import com.dzero.lethe.spell.editor.toValidationNodeTraced
import com.dzero.lethe.spell.editor.validate
import com.dzero.lethe.spell.ir.SigilNode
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
      literal("gambittest") { runs { gambitTest(source) } }
      literal("staggertest") { runs { staggerTest(source) } }
      literal("interruptiontest") { runs { interruptionTest(source) } }
      literal("manatest") { runs { manaTest(source) } }
      literal("resisttest") { runs { resistTest(source) } }
    }
  }

  // Task-E proof. The pure stagger compiler checks moved to SigilCompilerTest; only the runtime
  // staggerThunks cardinality proof stays here — it needs a player + world.
  private fun staggerTest(source: CommandSourceStack) {
    val player = source.player
    val msg =
        literalText("") {
          text("Stagger runtime") { color = GOLD }
          newLine()
          if (player == null) text("  (run as a player)") { color = RED }
          else
              text(
                  "  " +
                      SigilRuntime.staggerProof(SpellContext(player, source.level))
                          .replace("\n", "\n  "))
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

  // Gambit proof. The pure compiler + editor-validation checks moved to SigilCompilerTest; only the
  // runtime memoization/snapshot proof stays here — it needs a player + world.
  private fun gambitTest(source: CommandSourceStack) {
    val player = source.player
    val msg =
        literalText("") {
          text("Gambit runtime") { color = GOLD }
          newLine()
          if (player == null) text("  (run as a player)") { color = RED }
          else
              text(
                  "  " +
                      SigilRuntime.gambitProof(SpellContext(player, source.level))
                          .replace("\n", "\n  "))
        }
    source.sendSuccess({ msg }, false)
  }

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

  private fun sexpr(node: SigilNode): String =
      if (node.args.isEmpty()) node.glyph
      else "(${node.glyph}${node.args.joinToString("") { " " + sexpr(it) }})"
}
