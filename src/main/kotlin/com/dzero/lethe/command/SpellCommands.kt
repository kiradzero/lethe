package com.dzero.lethe.command

import com.dzero.lethe.spell.attribute.ModAttributes
import com.dzero.lethe.spell.compiler.CompileError
import com.dzero.lethe.spell.compiler.CompiledSigil
import com.dzero.lethe.spell.compiler.SigilCompiler
import com.dzero.lethe.spell.ir.SigilNode
import com.dzero.lethe.spell.metrics.SpellMetrics
import com.dzero.lethe.spell.parser.SigilParser
import com.dzero.lethe.spell.runtime.SpellSubmission
import com.dzero.lethe.spell.runtime.SubmitResult
import com.dzero.lethe.spell.runtime.feedback
import com.mojang.brigadier.arguments.StringArgumentType
import net.minecraft.commands.CommandSourceStack
import net.minecraft.world.entity.LivingEntity
import net.silkmc.silk.commands.command
import net.silkmc.silk.core.text.literalText

object SpellCommands {
  fun register() {
    registerCast()
    registerInspect()
  }

  private fun registerCast() {
    command("cast") {
      requires { it.isPlayer }
      argument("sigil", StringArgumentType.greedyString()) { sigil ->
        runs {
          val node = parse(source, sigil(this)) ?: return@runs
          report(source, SpellSubmission.submit(source.playerOrException, source.level, node))
        }
      }
    }
  }

  private fun registerInspect() {
    command("inspect") {
      argument("sigil", StringArgumentType.greedyString()) { sigil ->
        runs {
          val node = parse(source, sigil(this)) ?: return@runs
          val compiled =
              when (val r = SigilCompiler.compile(node)) {
                is SigilCompiler.Result.Err -> {
                  reportCompileErrors(source, r.errors)
                  return@runs
                }
                is SigilCompiler.Result.Ok -> r
              }

          val cap = (source.entity as? LivingEntity)?.getAttributeValue(ModAttributes.MANA_RATE)
          val embedNote =
              compiled.embed?.let { "\n(embeds to focus, fires on ${it.activation.id})" } ?: ""
          source.sendSuccess(
              {
                literalText(
                    "[OK]\n" +
                        compiled.sigil.describe() +
                        "\n" +
                        formatMetrics(compiled.sigil, cap) +
                        embedNote
                )
              },
              false,
          )
        }
      }
    }
  }

  // ── Helpers ───────────────────────────────────────────────────────────────

  private fun parse(source: CommandSourceStack, text: String): SigilNode? =
      when (val parsed = SigilParser.parse(text)) {
        is SigilParser.Result.Err -> {
          source.sendFailure(literalText("Parse error: ${parsed.message}"))
          null
        }
        is SigilParser.Result.Ok -> parsed.node
      }

  private fun reportCompileErrors(source: CommandSourceStack, errors: List<CompileError>) {
    source.sendFailure(literalText("Compile errors:\n" + errors.joinToString("\n") { "  - $it" }))
  }

  // Route a shared submit outcome into the command channel (success vs failure).
  private fun report(source: CommandSourceStack, result: SubmitResult) {
    val (msg, ok) = result.feedback()
    // A successful cast carries no synchronous message — its readout arrives via the player chat sink
    // when the whole cast finishes (it may be delayed). Don't print a blank success line.
    if (msg.isEmpty()) return
    if (ok) source.sendSuccess({ literalText(msg) }, false)
    else source.sendFailure(literalText(msg))
  }

  private fun formatMetrics(sigil: CompiledSigil, cap: Double?): String {
    val m = SpellMetrics.compute(sigil)
    val nominal = m.mana.nominal()
    return buildString {
      appendLine("μ: %.1f (single-target)".format(nominal))
      if (cap == null) {
        append("rate: — (run as a living entity for throughput)")
      } else {
        val pressure = SpellMetrics.pressure(nominal, cap)
        val pDrift = SpellMetrics.driftChance(pressure)
        append(
            "cap: %.1f/t   pressure: %.0f%%   P(drift): %.1f%%"
                .format(cap, pressure * 100.0, pDrift * 100.0))
      }
    }
  }
}
