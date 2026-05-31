package com.dzero.lethe.net

import com.dzero.lethe.spell.ir.SigilNode
import com.dzero.lethe.spell.runtime.SpellSubmission
import com.dzero.lethe.spell.runtime.feedback
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.silkmc.silk.network.packet.c2sPacket

/**
 * Central registry for Lethe's packets (SilkMC, kotlinx-serialization / CBOR). Each definition is a
 * top-level `val`; constructing it self-registers, so referencing this object on either side wires the
 * encode/decode pair. [initialize] (called from common init) attaches the server-side receivers.
 */
object LethePackets {

    /** C2S editor commit (M5.3.6): the client sends its strictly-lowered, locally-validated tree. */
    val submitSpell = c2sPacket<SigilNode>(Identifier.fromNamespaceAndPath("lethe", "submit_spell"))

    fun initialize() {
        submitSpell.receiveOnServer { node, ctx ->
            val player = ctx.player
            // The receiver runs in a coroutine; hop to the server thread before touching world state.
            ctx.server.execute {
                val (msg, ok) = SpellSubmission.submit(player, player.level(), node).feedback()
                player.sendSystemMessage(
                    Component.literal(msg).withStyle(if (ok) ChatFormatting.GREEN else ChatFormatting.RED))
            }
        }
    }
}
