package com.dzero.lethe.spell.runtime

import com.dzero.lethe.item.FocusItem
import com.dzero.lethe.item.ModDataComponents
import com.dzero.lethe.spell.compiler.CompileError
import com.dzero.lethe.spell.compiler.CompiledSigil
import com.dzero.lethe.spell.compiler.EmbedInfo
import com.dzero.lethe.spell.compiler.SigilCompiler
import com.dzero.lethe.spell.ir.Sigil
import com.dzero.lethe.spell.ir.SigilNode
import com.dzero.lethe.spell.lexicon.Lexicon
import com.dzero.lethe.spell.metrics.SpellMetrics
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer

/**
 * Structured outcome of submitting an already-parsed [SigilNode] for a player.
 * Presentation-neutral: each entry point (the `/cast` command, the editor commit packet) formats
 * and routes it in its own channel. Mirrors the order `/cast` reported in before the extraction:
 * compile errors first, then the lexicon gate, then embed→inscribe / else cast.
 */
sealed class SubmitResult {
  data class CompileErr(val errors: List<CompileError>) : SubmitResult()

  data class Locked(val glyph: String) : SubmitResult()

  object NoFocus : SubmitResult()

  data class Inscribed(val activation: String, val metrics: SpellMetrics.Metrics) : SubmitResult()

  data class Cast(val report: SpellCaster.Report) : SubmitResult()
}

/**
 * Source-agnostic spell handling shared by `/cast` and the editor commit packet: compile the tree,
 * gate on the per-world lexicon, then either inscribe onto the held focus (embed glyph present) or
 * cast immediately. Parsing stays with the caller — only `/cast` deals in raw text; the editor
 * never does.
 */
object SpellSubmission {
  fun submit(player: ServerPlayer, level: ServerLevel, node: SigilNode): SubmitResult {
    val compiled =
        when (val r = SigilCompiler.compile(node)) {
          is SigilCompiler.Result.Err -> return SubmitResult.CompileErr(r.errors)
          is SigilCompiler.Result.Ok -> r
        }

    Lexicon.of(level.server).firstLocked(node)?.let {
      return SubmitResult.Locked(it)
    }

    val embed = compiled.embed
    if (embed != null) return inscribe(player, compiled.sigil, embed)
    // The cast's own readout is debug feedback, delivered to the player via the sink when the WHOLE cast
    // finishes (immediately for a synchronous cast, later for a delayed/staggered one). The SubmitResult
    // only carries success — so .feedback() returns no message for a Cast.
    val ctx =
        SpellContext(player, level).apply {
          feedback = { msg -> player.sendSystemMessage(Component.literal(msg)) }
        }
    return SubmitResult.Cast(SpellCaster.cast(compiled.sigil, ctx))
  }

  // Write the spell onto the focus in hand (embed glyph present). Overwrites silently.
  private fun inscribe(player: ServerPlayer, sigil: CompiledSigil, embed: EmbedInfo): SubmitResult {
    val stack = player.mainHandItem
    if (stack.item !is FocusItem) return SubmitResult.NoFocus
    stack.set(ModDataComponents.SIGIL, Sigil("unnamed sigil", embed.spellRoot, embed.activation))
    return SubmitResult.Inscribed(embed.activation.id, SpellMetrics.compute(sigil))
  }
}

/** Shared message text + success flag, so `/cast` and the editor commit packet never drift. */
fun SubmitResult.feedback(): Pair<String, Boolean> =
    when (this) {
      is SubmitResult.CompileErr ->
          ("Compile errors:\n" + errors.joinToString("\n") { "  - $it" }) to false
      is SubmitResult.Locked -> "Glyph not unlocked in this world: $glyph" to false
      is SubmitResult.NoFocus -> "Hold a focus in your main hand to inscribe a sigil" to false
      is SubmitResult.Inscribed ->
          ("Inscribed onto focus (fires on %s)\nξ: %.3f   μ: %.1f"
              .format(activation, metrics.xi, metrics.mana.nominal())) to true
      // Cast feedback is delivered asynchronously via the context's sink (it may be a delayed cast), so
      // the synchronous outcome carries no message — only success.
      is SubmitResult.Cast -> "" to true
    }
