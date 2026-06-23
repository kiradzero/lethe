package com.dzero.lethe.block

import com.dzero.lethe.block.altar.AltarAggregate
import com.dzero.lethe.block.altar.AltarTier
import net.minecraft.core.BlockPos
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput

/**
 * Altar anchor. Provides a subsystem's area and is tuned to one [channel]; aggregates the same-channel
 * [StructureHeartBlockEntity]s within its [tier]'s radius. Holds no capacity itself. [tier] is earned
 * via a surrounding-blocks ritual (a later subtask); for now it is a stored field defaulting to I.
 */
class AltarCoreBlockEntity(pos: BlockPos, state: BlockState) :
    BlockEntity(ModBlocks.ALTAR_CORE_BE, pos, state) {

  /** Frequency channel this core's subsystem runs on; only same-channel hearts join it. */
  var channel: Int = 0
    set(value) {
      field = value
      setChanged()
    }

  /** Earned tier (1-based); scales radius / max structures / base throughput via [AltarTier]. */
  var tier: Int = 1
    set(value) {
      field = value
      setChanged()
    }

  /**
   * Aggregates the current subsystem by scanning the cube within the tier radius for member hearts.
   * On-demand (no cache yet) — a neighbor-change-invalidated cache lands when casting polls this.
   */
  fun subsystem(level: BlockGetter): AltarAggregate.Subsystem {
    val t = AltarTier.of(tier)
    val r = t.radius
    val origin = blockPos
    val hearts = ArrayList<AltarAggregate.HeartInfo>()
    for (dx in -r..r) for (dy in -r..r) for (dz in -r..r) {
      val d2 = dx * dx + dy * dy + dz * dz
      if (d2 > r * r) continue
      val be = level.getBlockEntity(origin.offset(dx, dy, dz)) as? StructureHeartBlockEntity ?: continue
      val rod = be.storageComponent(level) ?: continue // only hearts anchoring a valid component count
      hearts += AltarAggregate.HeartInfo(be.channel, rod.capacity, d2)
    }
    return AltarAggregate.aggregate(channel, hearts, t)
  }

  override fun saveAdditional(output: ValueOutput) {
    super.saveAdditional(output)
    output.putInt("channel", channel)
    output.putInt("tier", tier)
  }

  override fun loadAdditional(input: ValueInput) {
    super.loadAdditional(input)
    channel = input.getIntOr("channel", 0)
    tier = input.getIntOr("tier", 1)
  }
}
