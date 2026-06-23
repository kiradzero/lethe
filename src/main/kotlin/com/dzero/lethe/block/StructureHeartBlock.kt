package com.dzero.lethe.block

import net.minecraft.core.BlockPos
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState

/**
 * Generic component anchor. Carries a [StructureHeartBlockEntity] holding the channel id and inferring
 * its component role from the adjacent structure (altar-structure decision 10). [EntityBlock] on a
 * plain [Block] — see [AltarCoreBlock] for why not BaseEntityBlock.
 */
class StructureHeartBlock(properties: BlockBehaviour.Properties) : Block(properties), EntityBlock {
  override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity =
      StructureHeartBlockEntity(pos, state)
}
