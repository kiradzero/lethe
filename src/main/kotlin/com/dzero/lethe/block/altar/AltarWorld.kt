package com.dzero.lethe.block.altar

import com.dzero.lethe.block.ModBlocks
import net.minecraft.core.BlockPos
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.block.Blocks

/**
 * World-side bridge for the registry-free [StorageScan]: maps a real [net.minecraft.world.level.block
 * .state.BlockState] onto a [BlockMark]. Kept out of [StorageScan] so the scanner stays headless for
 * JUnit.
 */
object AltarWorld {

  /** Classifies the block at [pos] for storage-rod scanning. */
  fun markAt(level: BlockGetter, pos: BlockPos): BlockMark {
    val block = level.getBlockState(pos).block
    return when (block) {
      ModBlocks.CHAOS_VESSEL_T1 -> BlockMark.VESSEL
      Blocks.CRYING_OBSIDIAN -> BlockMark.CAP
      else -> BlockMark.OTHER
    }
  }

  /** Scans the storage component anchored by a heart at [heart], or null if none is well-formed. */
  fun scanStorage(level: BlockGetter, heart: BlockPos): StorageScan.Rod? =
      StorageScan.scan(heart) { markAt(level, it) }
}
