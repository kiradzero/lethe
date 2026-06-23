package com.dzero.lethe.block

import com.dzero.lethe.block.altar.AltarWorld
import com.dzero.lethe.block.altar.StorageScan
import net.minecraft.core.BlockPos
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput

/**
 * Component anchor BE: holds the subsystem [channel] (frequency tuning, decision 14) and infers its
 * component role from the adjacent structure on demand (decision 10). Aggregation across same-channel
 * hearts within the core radius is a later subtask; this only owns the per-heart state + scan.
 */
class StructureHeartBlockEntity(pos: BlockPos, state: BlockState) :
    BlockEntity(ModBlocks.STRUCTURE_HEART_BE, pos, state) {

  /** Frequency channel this anchor is tuned to; same-channel anchors in range form one subsystem. */
  var channel: Int = 0
    set(value) {
      field = value
      setChanged()
    }

  /** The storage component this heart anchors, or null if the adjacent structure is not a valid rod. */
  fun storageComponent(level: BlockGetter): StorageScan.Rod? = AltarWorld.scanStorage(level, blockPos)

  override fun saveAdditional(output: ValueOutput) {
    super.saveAdditional(output)
    output.putInt("channel", channel)
  }

  override fun loadAdditional(input: ValueInput) {
    super.loadAdditional(input)
    channel = input.getIntOr("channel", 0)
  }
}
