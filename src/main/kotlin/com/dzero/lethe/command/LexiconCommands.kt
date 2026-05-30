package com.dzero.lethe.command

import com.dzero.lethe.Lethe
import com.dzero.lethe.spell.compiler.SigilCompiler
import com.dzero.lethe.spell.editor.EditorFixtures
import com.dzero.lethe.spell.editor.SerializeResult
import com.dzero.lethe.spell.editor.toSigilNode
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.ir.SigilNode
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
                .then(Commands.literal("editortest").executes { editorTest(it.source) })
        )
    }

    // M5.3.1 proof: reproduce the spec's worked examples by simulated glyph drops (exercising
    // sprouting), lower each editor tree to SigilNode, then compile — confirming toSigilNode()
    // emits forms the compiler accepts. No UI involved.
    private fun editorTest(source: CommandSourceStack): Int {
        val cases = listOf(
            "Example A — AoE heal (embedded)" to EditorFixtures.exampleA(),
            "Example B — directional teleport" to EditorFixtures.exampleB(),
        )
        val out = StringBuilder()
        for ((label, tree) in cases) {
            out.append("§e").append(label).append("§r\n")
            when (val serialized = tree.toSigilNode()) {
                is SerializeResult.Err -> out.append("  §cserialize: ${serialized.reason}§r\n")
                is SerializeResult.Ok -> {
                    out.append("  ").append(sexpr(serialized.node)).append('\n')
                    when (val compiled = SigilCompiler.compile(serialized.node)) {
                        is SigilCompiler.Result.Err ->
                            out.append("  §ccompile: ${compiled.errors.joinToString()}§r\n")
                        is SigilCompiler.Result.Ok ->
                            out.append("  §a[OK]§r ").append(compiled.sigil.describe().replace("\n", "\n  ")).append('\n')
                    }
                }
            }
        }
        source.sendSuccess({ Component.literal(out.toString().trimEnd()) }, false)
        return 1
    }

    private fun sexpr(node: SigilNode): String =
        if (node.args.isEmpty()) node.glyph
        else "(${node.glyph}${node.args.joinToString("") { " " + sexpr(it) }})"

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
