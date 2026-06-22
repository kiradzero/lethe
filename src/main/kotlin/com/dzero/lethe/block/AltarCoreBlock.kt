package com.dzero.lethe.block

import net.minecraft.core.BlockPos
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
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
}
