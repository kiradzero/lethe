package com.dzero.lethe.command

import com.dzero.lethe.Lethe
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.lexicon.Lexicon
import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.StringArgumentType
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.commands.SharedSuggestionProvider
import net.minecraft.network.chat.Component

// Per-world lexicon management: unlock one glyph, unlock everything, reset, list.
// Gamemaster-gated; the unlock mechanism here is the one all future unlock
// sources (deciphering, drops, advancements) will funnel into.
object LexiconCommands {
    fun register(dispatcher: CommandDispatcher<CommandSourceStack>) {
        dispatcher.register(
            Commands.literal("lethe")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("unlock")
                    .then(Commands.literal("all").executes { unlockAll(it.source) })
                    .then(Commands.argument("glyph", StringArgumentType.string())
                        .suggests { _, b ->
                            SharedSuggestionProvider.suggest(GlyphRegistry.all().map { it.id }, b)
                        }
                        .executes { unlock(it.source, StringArgumentType.getString(it, "glyph")) }))
                .then(Commands.literal("reset").executes { reset(it.source) })
                .then(Commands.literal("lexicon").executes { list(it.source) })
        )
    }

    private fun unlock(source: CommandSourceStack, raw: String): Int {
        val id = if (':' in raw) raw else "${Lethe.MOD_ID}:$raw"
        if (GlyphRegistry.getById(id) == null) {
            source.sendFailure(Component.literal("Unknown glyph: $raw"))
            return 0
        }
        val lexicon = Lexicon.of(source.server)
        return if (lexicon.unlock(id)) {
            source.sendSuccess({ Component.literal("Unlocked $id") }, true)
            1
        } else {
            source.sendSuccess({ Component.literal("$id is already unlocked") }, false)
            1
        }
    }

    private fun unlockAll(source: CommandSourceStack): Int {
        val added = Lexicon.of(source.server).unlockAll()
        source.sendSuccess({ Component.literal("Unlocked all glyphs ($added newly added)") }, true)
        return 1
    }

    private fun reset(source: CommandSourceStack): Int {
        Lexicon.of(source.server).reset()
        source.sendSuccess({ Component.literal("Lexicon reset; all glyphs locked") }, true)
        return 1
    }

    private fun list(source: CommandSourceStack): Int {
        val unlocked = Lexicon.of(source.server).snapshot()
        val total = GlyphRegistry.all().size
        source.sendSuccess({
            if (unlocked.isEmpty()) Component.literal("Lexicon empty (0/$total unlocked)")
            else Component.literal("Unlocked ${unlocked.size}/$total:\n" + unlocked.joinToString("\n") { "  $it" })
        }, false)
        return 1
    }
}
