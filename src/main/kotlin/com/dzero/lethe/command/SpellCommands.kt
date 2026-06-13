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

          val theta = (source.entity as? LivingEntity)?.getAttributeValue(ModAttributes.THETA)
          val embedNote =
              compiled.embed?.let { "\n(embeds to focus, fires on ${it.activation.id})" } ?: ""
          source.sendSuccess(
              {
                literalText(
                    "[OK]\n" +
                        compiled.sigil.describe() +
                        "\n" +
                        formatMetrics(compiled.sigil, theta) +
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

  private fun formatMetrics(sigil: CompiledSigil, theta: Double?): String {
    val m = SpellMetrics.compute(sigil)
    return buildString {
      appendLine("ξ: %.3f   μ: %.1f".format(m.xi, m.mana.nominal()))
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
}
