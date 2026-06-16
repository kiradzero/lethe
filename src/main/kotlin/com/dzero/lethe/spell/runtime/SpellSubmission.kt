package com.dzero.lethe.spell.runtime

import com.dzero.lethe.config.LetheTunables
import com.dzero.lethe.item.FocusItem
import com.dzero.lethe.item.ModDataComponents
import com.dzero.lethe.item.RunicTabletItem
import com.dzero.lethe.spell.attribute.ModAttributes
import com.dzero.lethe.spell.compiler.CompileError
import com.dzero.lethe.spell.compiler.CompiledSigil
import com.dzero.lethe.spell.compiler.EmbedInfo
import com.dzero.lethe.spell.compiler.SigilCompiler
import com.dzero.lethe.spell.compiler.Step
import com.dzero.lethe.spell.ir.Sigil
import com.dzero.lethe.spell.ir.SigilLimits
import com.dzero.lethe.spell.ir.SigilNode
import com.dzero.lethe.spell.lexicon.Lexicon
import com.dzero.lethe.spell.metrics.SpellMetrics
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand

/**
 * Structured outcome of submitting an already-parsed [SigilNode] for a player.
 * Presentation-neutral: each entry point (the `/cast` command, the editor commit packet) formats
 * and routes it in its own channel. Mirrors the order `/cast` reported in before the extraction:
 * compile errors first, then the lexicon gate, then embed→inscribe / else cast.
 */
sealed class SubmitResult {
  /** The submitted tree exceeded a structural cap ([SigilLimits]) — rejected before compile. */
  data class Rejected(val violation: SigilLimits.Violation) : SubmitResult()

  data class CompileErr(val errors: List<CompileError>) : SubmitResult()

  data class Locked(val glyph: String) : SubmitResult()

  object NoFocus : SubmitResult()

  data class Inscribed(val activation: String, val metrics: SpellMetrics.Metrics) : SubmitResult()

  data class Cast(val report: SpellCaster.Report) : SubmitResult()

  // ── write_runic_tablet (record a subtree) ──
  /** The write glyph had no subtree child. */
  object EmptyRecord : SubmitResult()

  /** No Runic Tablet held to record onto. */
  object NoTablet : SubmitResult()

  /** The subtree didn't compile as a standalone value (a hole, or a gambit defined outside it). */
  object BadSubtree : SubmitResult()

  /** Not enough mana for the (severe) recording cost. */
  data class NotEnoughMana(val cost: Double) : SubmitResult()

  /** The φ/drift roll failed — the recording slipped away (mana was still spent). */
  object RecordMiscast : SubmitResult()

  /** The subtree (intrinsic ξ) was recorded onto the held tablet. */
  data class Recorded(val xi: Double) : SubmitResult()
}

/**
 * Source-agnostic spell handling shared by `/cast` and the editor commit packet: compile the tree,
 * gate on the per-world lexicon, then either inscribe onto the held focus (embed glyph present) or
 * cast immediately. Parsing stays with the caller — only `/cast` deals in raw text; the editor
 * never does.
 */
object SpellSubmission {
  fun submit(player: ServerPlayer, level: ServerLevel, node: SigilNode): SubmitResult {
    // Hardening: reject an oversized/over-deep untrusted tree before the recursive compiler touches it.
    SigilLimits.check(node)?.let { return SubmitResult.Rejected(it) }

    val compiled =
        when (val r = SigilCompiler.compile(node)) {
          is SigilCompiler.Result.Err -> return SubmitResult.CompileErr(r.errors)
          is SigilCompiler.Result.Ok -> r
        }

    Lexicon.of(level.server).firstLocked(node)?.let {
      return SubmitResult.Locked(it)
    }

    // Recording op: a write_runic_tablet node captures its value-subtree child onto a held tablet. It
    // short-circuits the normal cast (the compile above only validated the spell + gated its glyphs).
    findWrite(node)?.let { return recordSubtree(player, level, it) }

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

  // Severe recording cost (μ): a flat toll plus a per-ξ surcharge, so bigger subtrees cost more on top
  // of being φ-gated. Tunable via config ([LetheTunables]).
  private val RECORD_BASE get() = LetheTunables.recordBase
  private val RECORD_PER_XI get() = LetheTunables.recordPerXi

  /** The first write_runic_tablet node in the tree (it's a top-level effect, but search anyway). */
  private fun findWrite(node: SigilNode): SigilNode? {
    if (node.glyph.substringAfterLast(':') == "write_runic_tablet") return node
    for (a in node.args) findWrite(a)?.let { return it }
    return null
  }

  // Record [writeNode]'s subtree child onto a held Runic Tablet. The subtree is compiled standalone (so a
  // hole or a gambit defined outside it is rejected — gambit-closure), then gated by severe mana and a
  // φ/drift roll on its own ξ (φ = θ/ξ): overreaching your mastery likely "slips" the recording.
  private fun recordSubtree(player: ServerPlayer, level: ServerLevel, writeNode: SigilNode): SubmitResult {
    val subtree = writeNode.args.firstOrNull() ?: return SubmitResult.EmptyRecord
    val hand =
        listOf(InteractionHand.OFF_HAND, InteractionHand.MAIN_HAND).firstOrNull {
          player.getItemInHand(it).item is RunicTabletItem
        } ?: return SubmitResult.NoTablet
    val res = SigilCompiler.compileValue(subtree)
    if (res !is SigilCompiler.ValueResult.Ok) return SubmitResult.BadSubtree

    val sigil = CompiledSigil(listOf(Step.Hold(res.expr)), bindings = res.bindings)
    val metrics = SpellMetrics.compute(sigil)
    val theta = player.getAttributeValue(ModAttributes.THETA)
    val pDrift = SpellMetrics.driftProbability(metrics.harmony(theta))
    val cost = RECORD_BASE + RECORD_PER_XI * metrics.xi
    val tick = level.server.tickCount
    val maxMana = player.getAttributeValue(ModAttributes.MANA_MAX)
    if (ManaPool.current(player, maxMana, tick) < cost) return SubmitResult.NotEnoughMana(cost)
    ManaPool.charge(player, cost, maxMana, tick)
    if (level.random.nextDouble() < pDrift) return SubmitResult.RecordMiscast // mana already spent
    player.getItemInHand(hand).set(ModDataComponents.RECORDED_SUBTREE, subtree)
    return SubmitResult.Recorded(metrics.xi)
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
      is SubmitResult.Rejected -> "Spell rejected: ${violation.message()}" to false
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
      is SubmitResult.EmptyRecord -> "Nothing to record — give write_runic_tablet a subtree" to false
      is SubmitResult.NoTablet -> "Hold a Runic Tablet to record onto" to false
      is SubmitResult.BadSubtree -> "That subtree is incomplete (a hole, or an outside gambit)" to false
      is SubmitResult.NotEnoughMana -> "Not enough mana to record (needs %.0f)".format(cost) to false
      is SubmitResult.RecordMiscast -> "The recording slips away — too complex for your mastery" to false
      is SubmitResult.Recorded -> "Recorded onto the Runic Tablet (ξ %.3f)".format(xi) to true
    }
