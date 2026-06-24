package com.dzero.lethe.block

import com.dzero.lethe.block.altar.AltarAggregate
import com.dzero.lethe.block.altar.AltarTier
import com.dzero.lethe.config.LetheTunables
import com.dzero.lethe.spell.runtime.ManaPool
import com.dzero.lethe.spell.runtime.SubsystemReserve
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

  // ── Shared mana reserve (subtask 4b) ────────────────────────────────────────
  // The live pool the subsystem's casting tablets draw from. Capacity (Σ storage) and refill rate
  // (tier throughput) come from the current [subsystem] aggregate each access; the reserve itself
  // (transient, like [ManaPool]) only holds the level + lazily regenerates. Recomputed per access for
  // now — a [subsystem] cache with neighbor-change invalidation lands in subtask 4c.
  private val reserve = SubsystemReserve()

  // Per-tick memo of the subsystem aggregate. reserveMax/reserveRate — and thus every
  // TabletCastSource cap read + charge (charge runs once per target) — need it within one tick;
  // recomputing the O(r³) heart scan on every access was the dominant tablet cost. Keyed on gameTime,
  // so a structural change (a heart added/removed) is reflected next tick (docs/cast-performance.md
  // §L2). Transient; rebuilt on demand after a reload.
  private var aggCache: AltarAggregate.Subsystem? = null
  private var aggTick: Long = Long.MIN_VALUE

  private fun currentSubsystem(): AltarAggregate.Subsystem? {
    val lvl = level ?: return null
    val now = lvl.gameTime
    aggCache?.let { if (aggTick == now) return it }
    return subsystem(lvl).also {
      aggCache = it
      aggTick = now
    }
  }

  private fun reserveMax(): Double =
      currentSubsystem()?.let { it.capacity * LetheTunables.storageCapacityPerBlock } ?: 0.0

  private fun reserveRate(): Double = currentSubsystem()?.throughput ?: 0.0

  /** Charges [amount] μ against the reserve for a tablet (all-or-nothing, never lethal, no blood). */
  fun chargeReserve(amount: Double, nowTick: Int): ManaPool.Charged =
      reserve.tryCharge(amount, reserveMax(), reserveRate(), nowTick)

  /** Current reserve mana at [nowTick]. */
  fun currentReserve(nowTick: Int): Double = reserve.current(reserveMax(), reserveRate(), nowTick)

  /** Caps a tablet's [com.dzero.lethe.spell.runtime.CastSource] reports (μ capacity, μ/tick rate). */
  fun reserveCaps(): Pair<Double, Double> = reserveMax() to reserveRate()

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
