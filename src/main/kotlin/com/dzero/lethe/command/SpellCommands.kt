package com.dzero.lethe.command

import com.dzero.lethe.item.FocusItem
import com.dzero.lethe.item.ModDataComponents
import com.dzero.lethe.spell.attribute.ModAttributes
import com.dzero.lethe.spell.compiler.CompileError
import com.dzero.lethe.spell.compiler.CompiledSigil
import com.dzero.lethe.spell.compiler.EmbedInfo
import com.dzero.lethe.spell.compiler.SigilCompiler
import com.dzero.lethe.spell.ir.Sigil
import com.dzero.lethe.spell.ir.SigilNode
import com.dzero.lethe.spell.lexicon.Lexicon
import com.dzero.lethe.spell.metrics.SpellMetrics
import com.dzero.lethe.spell.parser.SigilParser
import com.dzero.lethe.spell.runtime.CastFeedback
import com.dzero.lethe.spell.runtime.SpellCaster
import com.dzero.lethe.spell.runtime.SpellContext
import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.StringArgumentType
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.LivingEntity

object SpellCommands {
    fun register(dispatcher: CommandDispatcher<CommandSourceStack>) {
        registerCast(dispatcher)
        registerInspect(dispatcher)
    }

    private fun registerCast(dispatcher: CommandDispatcher<CommandSourceStack>) {
        dispatcher.register(
            Commands.literal("cast")
                .requires { it.isPlayer }
                .then(Commands.argument("sigil", StringArgumentType.greedyString())
                    .executes { ctx ->
                        val source = ctx.source
                        val node = parse(source, StringArgumentType.getString(ctx, "sigil"))
                            ?: return@executes 0
                        val compiled = when (val r = SigilCompiler.compile(node)) {
                            is SigilCompiler.Result.Err -> return@executes reportCompileErrors(source, r.errors)
                            is SigilCompiler.Result.Ok  -> r
                        }

                        Lexicon.of(source.server).firstLocked(node)?.let {
                            return@executes fail(source, "Glyph not unlocked in this world: $it")
                        }

                        val embed = compiled.embed
                        if (embed != null) inscribe(source, compiled.sigil, embed)
                        else castNow(source, compiled.sigil)
                    })
        )
    }

    private fun registerInspect(dispatcher: CommandDispatcher<CommandSourceStack>) {
        dispatcher.register(
            Commands.literal("inspect")
                .then(Commands.argument("sigil", StringArgumentType.greedyString())
                    .executes { ctx ->
                        val source = ctx.source
                        val node = parse(source, StringArgumentType.getString(ctx, "sigil"))
                            ?: return@executes 0
                        val compiled = when (val r = SigilCompiler.compile(node)) {
                            is SigilCompiler.Result.Err -> return@executes reportCompileErrors(source, r.errors)
                            is SigilCompiler.Result.Ok  -> r
                        }

                        val theta = (source.entity as? LivingEntity)?.getAttributeValue(ModAttributes.THETA)
                        val embedNote = compiled.embed?.let { "\n(embeds to focus, fires on ${it.activation.id})" } ?: ""
                        source.sendSuccess({
                            Component.literal("[OK]\n" + compiled.sigil.describe() + "\n"
                                + formatMetrics(compiled.sigil, theta) + embedNote)
                        }, false)
                        1
                    })
        )
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun parse(source: CommandSourceStack, text: String): SigilNode? =
        when (val parsed = SigilParser.parse(text)) {
            is SigilParser.Result.Err -> {
                source.sendFailure(Component.literal("Parse error: ${parsed.message}"))
                null
            }
            is SigilParser.Result.Ok -> parsed.node
        }

    private fun reportCompileErrors(source: CommandSourceStack, errors: List<CompileError>): Int {
        source.sendFailure(Component.literal(
            "Compile errors:\n" + errors.joinToString("\n") { "  - $it" }))
        return 0
    }

    // Cast immediately (no embed glyph): existing M1–M2 flow.
    private fun castNow(source: CommandSourceStack, sigil: CompiledSigil): Int {
        val caster = source.entityOrException as? LivingEntity
            ?: return fail(source, "Caster is not a living entity")
        val level: ServerLevel = source.level
        return when (val report = SpellCaster.cast(sigil, SpellContext(caster, level))) {
            is SpellCaster.Report.NotEnoughMana -> fail(source, CastFeedback.notEnoughMana(report))
            is SpellCaster.Report.Done -> {
                source.sendSuccess({ Component.literal(CastFeedback.report(report)) }, false)
                1
            }
        }
    }

    // Write the spell onto the focus in hand (embed glyph present). Overwrites silently.
    private fun inscribe(source: CommandSourceStack, sigil: CompiledSigil, embed: EmbedInfo): Int {
        val stack = source.playerOrException.mainHandItem
        if (stack.item !is FocusItem)
            return fail(source, "Hold a focus in your main hand to inscribe a sigil")

        stack.set(ModDataComponents.SIGIL, Sigil("unnamed sigil", embed.spellRoot, embed.activation))

        val m = SpellMetrics.compute(sigil)
        source.sendSuccess({ Component.literal(
            "Inscribed onto focus (fires on %s)\nξ: %.3f   μ: %.1f"
                .format(embed.activation.id, m.xi, m.totalMana)) }, false)
        return 1
    }

    private fun formatMetrics(sigil: CompiledSigil, theta: Double?): String {
        val m = SpellMetrics.compute(sigil)
        return buildString {
            appendLine("ξ: %.3f   μ: %.1f (struct %.1f + mag %.1f)"
                .format(m.xi, m.totalMana, m.structuralMana, m.magnitudeMana))
            if (theta == null) {
                append("φ: — (run as a living entity for harmony/drift)")
            } else {
                val phi = m.harmony(theta)
                val pDrift = SpellMetrics.driftProbability(phi)
                val phiStr = if (phi.isInfinite()) "∞" else "%.3f".format(phi)
                append("θ: %.2f   φ: %s   P(drift): %.1f%%".format(theta, phiStr, pDrift * 100.0))
            }
        }
    }

    private fun fail(source: CommandSourceStack, msg: String): Int {
        source.sendFailure(Component.literal(msg))
        return 0
    }
}
