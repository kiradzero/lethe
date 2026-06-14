package com.dzero.lethe.item

import com.dzero.lethe.net.LethePackets
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.level.Level

/**
 * The Runic Tablet — the player-facing front end for authoring/managing **user glyphs** (macros).
 * Right-click opens the tablet UI (server-authoritative): the server pushes the player's macro list
 * via [LethePackets.tabletSync]. Macros live in per-player world data ([com.dzero.lethe.spell.macro.MacroStore]),
 * not on the item, so the tablet is just the editor surface. See docs/user-glyphs.md.
 */
class RunicTabletItem(properties: Properties) : Item(properties) {

  override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
    if (level.isClientSide) return InteractionResult.SUCCESS // client just plays the swing
    if (player is ServerPlayer) LethePackets.openTabletFor(player)
    return InteractionResult.SUCCESS
  }
}
