package com.dzero.lethe.command

import com.dzero.lethe.spell.attribute.ModAttributes
import com.dzero.lethe.spell.runtime.MagicResist
import com.dzero.lethe.spell.runtime.SigilRuntime
import com.dzero.lethe.spell.runtime.SpellContext
import kotlin.math.abs
import net.minecraft.commands.CommandSourceStack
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

  fun attach(root: LiteralCommandBuilder<CommandSourceStack>) {
    root.apply {
      literal("gambittest") { runs { gambitTest(source) } }
      literal("staggertest") { runs { staggerTest(source) } }
      literal("resisttest") { runs { resistTest(source) } }
    }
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
                      SigilRuntime.staggerProof(SpellContext(player, source.level))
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
                      SigilRuntime.gambitProof(SpellContext(player, source.level))
                          .replace("\n", "\n  "))
        }
    source.sendSuccess({ msg }, false)
  }
}
