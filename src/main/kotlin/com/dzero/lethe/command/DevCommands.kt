package com.dzero.lethe.command

import com.dzero.lethe.block.AltarCoreBlockEntity
import com.dzero.lethe.block.CastingTabletBlockEntity
import com.dzero.lethe.block.StructureHeartBlockEntity
import com.dzero.lethe.block.altar.AltarTier
import com.dzero.lethe.spell.attribute.ModAttributes
import com.dzero.lethe.spell.compiler.SigilCompiler
import com.dzero.lethe.spell.parser.SigilParser
import com.dzero.lethe.spell.runtime.EntityCastSource
import com.dzero.lethe.spell.runtime.MagicResist
import com.dzero.lethe.spell.runtime.SigilRuntime
import com.dzero.lethe.spell.runtime.SpellCaster
import com.dzero.lethe.spell.runtime.SpellContext
import kotlin.math.abs
import net.minecraft.commands.CommandSourceStack
import net.minecraft.network.chat.Component
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult
import net.silkmc.silk.commands.LiteralCommandBuilder
import net.silkmc.silk.core.text.literalText

// Runtime proof harnesses that need a live player + world (the pure cores are JUnit tests under
// src/test). Attached under the single `/lethe` root built by LexiconCommands so the command tree
// is registered exactly once.
object DevCommands {
  // Legacy formatting colours, as RGB for literalText.
  private const val RED = 0xFF5555
  private const val GREEN = 0x55FF55
  private const val GOLD = 0xFFAA00
  private const val GRAY = 0xAAAAAA

  fun attach(root: LiteralCommandBuilder<CommandSourceStack>) {
    root.apply {
      literal("gambittest") { runs { gambitTest(source) } }
      literal("staggertest") { runs { staggerTest(source) } }
      literal("foreachtest") { runs { forEachTest(source) } }
      literal("resisttest") { runs { resistTest(source) } }
      literal("altar") { runs { altarInspect(source) } }
      // Cast hardcoded spells through the REAL pipeline (parse → compile → SpellCaster.cast → execute) —
      // exercises the continuation-frame VM / each_pos runtime without the editor.
      literal("cast") {
        literal("aoe") { runs { devCast(source, CAST_AOE) } }
        literal("cube") { runs { devCast(source, CAST_CUBE) } }
        literal("timer") { runs { devCast(source, CAST_TIMER) } }
        literal("periodic") { runs { devCast(source, CAST_PERIODIC) } }
      }
    }
  }

  // entity loop: ignite every mob within 8 blocks (needs mobs nearby to resolve targets).
  private const val CAST_AOE =
      "(spell (for_each (area (number val_8) (get_entity_feet self)) (effect_ignite each (number val_3))))"
  // position loop (each_pos), synchronous: break the 3×1×3 patch at the caster's feet all at once.
  private const val CAST_CUBE =
      "(spell (for_each (cube (get_entity_feet self) " +
          "(plus (get_entity_feet self) (make_vec3 (number val_2) (number val_0) (number val_2)))) " +
          "(effect_break_block each)))"
  // parking: ignite now, wait 20 ticks (timer), then heal — exercises the delay-park continuation.
  private const val CAST_TIMER =
      "(spell (effect_ignite self (number val_2)) (timer (number val_2 val_0)) (effect_heal self (number val_5)))"
  // periodic position loop: break the patch one block every 5 ticks (visible staggering + each_pos park).
  private const val CAST_PERIODIC =
      "(spell (for_each (cube (get_entity_feet self) " +
          "(plus (get_entity_feet self) (make_vec3 (number val_2) (number val_0) (number val_2)))) " +
          "(number val_5) (effect_break_block each)))"

  // Compiles [src] and casts it as the player through the full runtime, streaming the cast report to
  // chat (immediate for synchronous, deferred for parked/periodic). A dev harness — no lexicon gate, no
  // cost guard beyond the runtime's own metering.
  private fun devCast(source: CommandSourceStack, src: String) {
    val player = source.player ?: run { source.sendFailure(Component.literal("run as a player")); return }
    val node =
        when (val p = SigilParser.parse(src)) {
          is SigilParser.Result.Ok -> p.node
          is SigilParser.Result.Err -> {
            source.sendFailure(Component.literal("parse error"))
            return
          }
        }
    val sigil =
        when (val r = SigilCompiler.compile(node)) {
          is SigilCompiler.Result.Ok -> r.sigil
          is SigilCompiler.Result.Err -> {
            source.sendFailure(Component.literal("compile error: ${r.errors.joinToString()}"))
            return
          }
        }
    val ctx =
        SpellContext(
            EntityCastSource(player, source.level),
            feedback = { line -> player.sendSystemMessage(Component.literal("[lethe] $line")) },
        )
    SpellCaster.cast(sigil, ctx)
  }


  // The pure MagicResist math moved to MagicResistTest; only the player-attribute calibration stays
  // here — ModAttributes.MAGIC_RESIST reads the vanilla attribute registry (no JUnit bootstrap).
  private fun resistTest(source: CommandSourceStack) {
    val golem = MagicResist.fromMaxHealth(100.0)
    val zombie = MagicResist.fromMaxHealth(20.0)
    val playerDefault = ModAttributes.MAGIC_RESIST.value().defaultValue
    val checks =
        listOf(
            "player default = golem (100 HP)" to (abs(playerDefault - golem) < 1e-9),
            "player default > zombie" to (playerDefault > zombie),
        )
    val msg =
        literalText("") {
          text("Magic resistance — attribute calibration") { color = GOLD }
          newLine()
          for ((label, pass) in checks) {
            text(if (pass) "  + " else "  x ") { color = if (pass) GREEN else RED }
            text(label)
            newLine()
          }
        }
    source.sendSuccess({ msg }, false)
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
                      SigilRuntime.staggerProof(SpellContext(EntityCastSource(player, source.level)))
                          .replace("\n", "\n  "))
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
                      SigilRuntime.gambitProof(SpellContext(EntityCastSource(player, source.level)))
                          .replace("\n", "\n  "))
        }
    source.sendSuccess({ msg }, false)
  }

  // for_each proof. The compiler classification checks moved to SigilCompilerTest; the runtime
  // per-element loop-local memoization proof stays here — it needs a player + world.
  private fun forEachTest(source: CommandSourceStack) {
    val player = source.player
    val msg =
        literalText("") {
          text("for_each runtime") { color = GOLD }
          newLine()
          if (player == null) text("  (run as a player)") { color = RED }
          else
              text(
                  "  " +
                      SigilRuntime.forEachProof(SpellContext(EntityCastSource(player, source.level)))
                          .replace("\n", "\n  "))
        }
    source.sendSuccess({ msg }, false)
  }

  // Altar readout: looking at a core prints its aggregated subsystem; looking at a heart prints its
  // tuned channel + the storage component it anchors. Proves role inference + aggregation in-world
  // (no caching / tuning item yet).
  private fun altarInspect(source: CommandSourceStack) {
    val player = source.player
    val hit = player?.pick(8.0, 1.0f, false) as? BlockHitResult
    val be =
        if (hit?.type == HitResult.Type.BLOCK) source.level.getBlockEntity(hit.blockPos) else null
    val msg =
        literalText("") {
          when {
            player == null -> {
              text("Altar") { color = GOLD }
              newLine()
              text("  (run as a player)") { color = RED }
            }
            be is AltarCoreBlockEntity -> {
              val t = AltarTier.of(be.tier)
              val sub = be.subsystem(source.level)
              text("Altar core") { color = GOLD }
              newLine()
              text("  channel ${be.channel}, tier ${be.tier} (radius ${t.radius}, max ${t.maxStructures})")
              newLine()
              text("  subsystem: capacity ${sub.capacity}, ${sub.memberCount} structures, throughput ${sub.throughput}/t") {
                color = GREEN
              }
            }
            be is StructureHeartBlockEntity -> {
              text("Altar heart") { color = GOLD }
              newLine()
              text("  channel = ${be.channel}")
              newLine()
              val rod = be.storageComponent(source.level)
              if (rod == null) text("  storage: none (no valid rod)") { color = RED }
              else text("  storage: ${rod.axis} rod, capacity ${rod.capacity}") { color = GREEN }
            }
            be is CastingTabletBlockEntity -> {
              val d = be.diagnostics(source.level)
              text("Casting tablet") { color = GOLD }
              newLine()
              text("  channel ${d.channel}, facing ${d.facing}")
              newLine()
              text("  spell: ${if (d.hasSpell) "loaded" else "none/invalid"}") {
                color = if (d.hasSpell) GREEN else RED
              }
              newLine()
              text("  redstone: ${if (d.powered) "on" else "off"}") {
                color = if (d.powered) GREEN else RED
              }
              newLine()
              text("  core: ${if (d.coreFound) "found" else "none in range/channel"}") {
                color = if (d.coreFound) GREEN else RED
              }
              newLine()
              text(
                  "  reserve: %.1f / %.1f μ (+%.1f/t)".format(d.reserveCurrent, d.reserveMax, d.reserveRate)
              ) {
                color = if (d.reserveMax > 0.0) GREEN else RED
              }
              newLine()
              text("  last cast: ${d.lastOutcome}")
            }
            else -> {
              text("Altar") { color = GOLD }
              newLine()
              text("  (look at an altar_core, structure_heart, or casting_tablet)") { color = RED }
            }
          }
        }
    source.sendSuccess({ msg }, false)
  }
}
