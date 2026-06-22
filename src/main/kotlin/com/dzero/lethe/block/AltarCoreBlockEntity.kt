package com.dzero.lethe.block

import net.minecraft.core.BlockPos
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState

/**
 * Altar anchor. Flood-fill origin and frequency-tuning target for a base altar; holds no capacity
 * itself. Currently stateless — membership cache and frequency land here in later subtasks.
 */
class AltarCoreBlockEntity(pos: BlockPos, state: BlockState) :
    BlockEntity(ModBlocks.ALTAR_CORE_BE, pos, state)
