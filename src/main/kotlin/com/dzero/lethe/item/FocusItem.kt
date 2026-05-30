package com.dzero.lethe.item

import com.dzero.lethe.Lethe
import com.dzero.lethe.spell.compiler.SigilCompiler
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.glyph.GlyphType
import com.dzero.lethe.spell.ir.Activation
import com.dzero.lethe.spell.lexicon.Lexicon
import com.dzero.lethe.spell.runtime.CastFeedback
import com.dzero.lethe.spell.runtime.SpellCaster
import com.dzero.lethe.spell.runtime.SpellContext
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.world.level.Level
import java.util.function.Consumer

/**
 * A focus stores one [com.dzero.lethe.spell.ir.Sigil] in the [ModDataComponents.SIGIL] component
 * and casts it on activation. Right-click handles the [Activation.USE] activation; casting is
 * server-authoritative and re-gated against the per-world lexicon at use-time.
 */
class FocusItem(properties: Properties) : Item(properties) {

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val stack = player.getItemInHand(hand)
        val sigil = stack.get(ModDataComponents.SIGIL) ?: return InteractionResult.PASS
        if (sigil.activation != Activation.USE) return InteractionResult.PASS
        // Server-authoritative: client just plays the swing.
        if (level !is ServerLevel) return InteractionResult.SUCCESS

        val compiled = when (val r = SigilCompiler.compile(sigil.root)) {
            is SigilCompiler.Result.Err -> {
                player.sendSystemMessage(Component.literal(
                    "Focus spell is invalid: " + r.errors.joinToString { it.toString() }))
                return InteractionResult.FAIL
            }
            is SigilCompiler.Result.Ok -> r.sigil
        }

        // The lexicon may have changed since the focus was inscribed.
        Lexicon.of(level.server).firstLocked(sigil.root)?.let { locked ->
            player.sendSystemMessage(Component.literal("Glyph not unlocked in this world: $locked"))
            return InteractionResult.FAIL
        }

        val msg = when (val report = SpellCaster.cast(compiled, SpellContext(player, level))) {
            is SpellCaster.Report.NotEnoughMana -> CastFeedback.notEnoughMana(report)
            is SpellCaster.Report.Done          -> CastFeedback.report(report)
        }
        player.sendSystemMessage(Component.literal(msg))
        return InteractionResult.SUCCESS
    }

    // Cheap summary straight off the stored IR — no recompile. ξ/μ are shown at inscribe time.
    override fun appendHoverText(
        stack: ItemStack,
        context: Item.TooltipContext,
        display: TooltipDisplay,
        adder: Consumer<Component>,
        flag: TooltipFlag,
    ) {
        val sigil = stack.get(ModDataComponents.SIGIL) ?: return
        val root = sigil.root
        adder.accept(Component.literal("Fires on ${sigil.activation.id}").withStyle(ChatFormatting.GRAY))
        adder.accept(Component.literal("Target: ${shortName(root.glyph)}").withStyle(ChatFormatting.DARK_GRAY))
        val effects = root.args.filter { glyphType(it.glyph) == GlyphType.EFFECT }.map { shortName(it.glyph) }
        if (effects.isNotEmpty())
            adder.accept(Component.literal("Effects: ${effects.joinToString()}").withStyle(ChatFormatting.DARK_GRAY))
    }

    private fun shortName(glyph: String): String = glyph.substringAfter(':')

    private fun glyphType(glyph: String): GlyphType? {
        val full = if (':' in glyph) glyph else "${Lethe.MOD_ID}:$glyph"
        return GlyphRegistry.getById(full)?.type
    }
}
