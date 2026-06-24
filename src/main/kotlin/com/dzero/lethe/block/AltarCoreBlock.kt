package com.dzero.lethe.block

import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState

/**
 * Plain model-rendered block carrying an [AltarCoreBlockEntity]. Implements [EntityBlock] directly
 * rather than extending BaseEntityBlock: the latter forces a `codec()` override and renders
 * INVISIBLE (for BER-only blocks), neither of which we want for a normally-modelled block.
 */
class AltarCoreBlock(properties: BlockBehaviour.Properties) : Block(properties), EntityBlock {
  override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity =
      AltarCoreBlockEntity(pos, state)

  // The core drives the centralized cast tick (subtask 4c): it ticks once and fires its member tablets.
  @Suppress("UNCHECKED_CAST")
  override fun <T : BlockEntity> getTicker(
      level: Level,
      state: BlockState,
      type: BlockEntityType<T>,
  ): BlockEntityTicker<T>? {
    if (level.isClientSide) return null // server-authoritative casting only
    if (type != ModBlocks.ALTAR_CORE_BE) return null
    return BlockEntityTicker<AltarCoreBlockEntity> { l, p, _, be ->
      if (l is ServerLevel) be.serverTick(l, p)
    } as BlockEntityTicker<T>
  }
}
