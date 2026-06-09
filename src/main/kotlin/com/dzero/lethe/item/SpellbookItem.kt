package com.dzero.lethe.item

import com.dzero.lethe.net.LethePackets
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.level.Level

/**
 * The Lethe book — a magical tablet that stores the holder's spells (in [ModDataComponents.SPELLBOOK])
 * and is the player-facing front end for authoring/managing them. Right-click opens it: server-
 * authoritative, owner-bound (binds to the first opener; others are refused). See [LethePackets].
 */
class SpellbookItem(properties: Properties) : Item(properties) {

  override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
    if (level.isClientSide) return InteractionResult.SUCCESS // client just plays the swing
    if (player is ServerPlayer) LethePackets.openBookFor(player)
    return InteractionResult.SUCCESS
  }
}
