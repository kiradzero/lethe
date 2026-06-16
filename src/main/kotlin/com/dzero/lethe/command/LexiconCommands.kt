package com.dzero.lethe.command

import com.dzero.lethe.Lethe
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.lexicon.Lexicon
import com.mojang.brigadier.arguments.StringArgumentType
import net.minecraft.commands.CommandSourceStack
import net.silkmc.silk.commands.command
import net.silkmc.silk.core.text.literalText

// Per-world lexicon management: unlock one glyph, unlock everything, reset, list.
// Gamemaster-gated; the unlock mechanism here is the one all future unlock
// sources (deciphering, drops, advancements) will funnel into.
object LexiconCommands {
  fun register() {
    command("lethe") {
      requiresPermissionLevel(2) // gamemasters
      literal("unlock") {
        literal("all") { runs { unlockAll(source) } }
        argument("glyph", StringArgumentType.string()) { glyph ->
          // Short form: ':' can't appear in an unquoted brigadier word, and unlock() re-adds
          // the namespace. Suggest "heal", not "lethe:heal".
          suggestList { GlyphRegistry.all().map { it.id.substringAfter(':') } }
          runs { unlock(source, glyph(this)) }
        }
      }
      literal("reset") { runs { reset(source) } }
      literal("lexicon") { runs { list(source) } }
      ConfigCommands.attach(this)
      DevCommands.attach(this)
    }
  }

  private fun unlock(source: CommandSourceStack, raw: String) {
    val id = if (':' in raw) raw else "${Lethe.MOD_ID}:$raw"
    if (GlyphRegistry.getById(id) == null) {
      source.sendFailure(literalText("Unknown glyph: $raw"))
      return
    }
    val lexicon = Lexicon.of(source.server)
    if (lexicon.unlock(id)) source.sendSuccess({ literalText("Unlocked $id") }, true)
    else source.sendSuccess({ literalText("$id is already unlocked") }, false)
  }

  private fun unlockAll(source: CommandSourceStack) {
    val added = Lexicon.of(source.server).unlockAll()
    source.sendSuccess({ literalText("Unlocked all glyphs ($added newly added)") }, true)
  }

  private fun reset(source: CommandSourceStack) {
    Lexicon.of(source.server).reset()
    source.sendSuccess({ literalText("Lexicon reset; all glyphs locked") }, true)
  }

  private fun list(source: CommandSourceStack) {
    val unlocked = Lexicon.of(source.server).snapshot()
    val total = GlyphRegistry.all().size
    source.sendSuccess(
        {
          if (unlocked.isEmpty()) literalText("Lexicon empty (0/$total unlocked)")
          else
              literalText(
                  "Unlocked ${unlocked.size}/$total:\n" + unlocked.joinToString("\n") { "  $it" }
              )
        },
        false,
    )
  }
}
