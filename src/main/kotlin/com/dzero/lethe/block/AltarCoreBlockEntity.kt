package com.dzero.lethe.block

import com.dzero.lethe.block.altar.AltarAggregate
import com.dzero.lethe.block.altar.AltarTier
import com.dzero.lethe.config.LetheTunables
import com.dzero.lethe.spell.runtime.ManaPool
import com.dzero.lethe.spell.runtime.OverdrawBudget
import com.dzero.lethe.spell.runtime.SigilRuntime
import com.dzero.lethe.spell.runtime.SpellScheduler
import com.dzero.lethe.spell.runtime.SubsystemReserve
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.Entity
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.phys.AABB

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
   * One radius cube-walk producing BOTH the heart aggregate (capacity/throughput) and the same-channel
   * casting tablets in range (the subsystem's members) — they share the same scan, so collecting members
   * is free (subtask 4c / docs/cast-performance.md §L4). A member is a same-channel [CastingTabletBlockEntity]
   * within this core's tier radius — the same bound the tablet's own governingCore used.
   */
  private fun scanRadius(level: BlockGetter): Pair<AltarAggregate.Subsystem, List<BlockPos>> {
    val t = AltarTier.of(tier)
    val r = t.radius
    val origin = blockPos
    val hearts = ArrayList<AltarAggregate.HeartInfo>()
    val members = ArrayList<BlockPos>()
    for (dx in -r..r) for (dy in -r..r) for (dz in -r..r) {
      val d2 = dx * dx + dy * dy + dz * dz
      if (d2 > r * r) continue
      val p = origin.offset(dx, dy, dz)
      when (val be = level.getBlockEntity(p)) {
        is StructureHeartBlockEntity ->
            be.storageComponent(level)?.let { // only hearts anchoring a valid component count
              hearts += AltarAggregate.HeartInfo(be.channel, it.capacity, d2)
            }
        is CastingTabletBlockEntity -> if (be.channel == channel) members += p
      }
    }
    return AltarAggregate.aggregate(channel, hearts, t) to members
  }

  /** Aggregates the current subsystem by scanning the cube within the tier radius for member hearts. */
  fun subsystem(level: BlockGetter): AltarAggregate.Subsystem = scanRadius(level).first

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
  private var memberCache: List<BlockPos> = emptyList()
  private var aggTick: Long = Long.MIN_VALUE

  // Runs the radius scan at most once per tick, caching both the aggregate and the member list. Returns
  // false when there is no level yet.
  private fun ensureScan(): Boolean {
    val lvl = level ?: return false
    val now = lvl.gameTime
    if (aggCache != null && aggTick == now) return true
    val (sub, mem) = scanRadius(lvl)
    aggCache = sub
    memberCache = mem
    aggTick = now
    return true
  }

  private fun currentSubsystem(): AltarAggregate.Subsystem? = if (ensureScan()) aggCache else null

  // ── Centralized cast tick (subtask 4c / docs/cast-performance.md §L4) ────────
  // The core drives all its member tablets on one interval, so they fire in the same server tick — the
  // shared scan (L4.1) and a future per-tick overdraw budget (A3) can batch them. Replaces the tablets'
  // own self-tick; the core's chunk being loaded is what keeps the subsystem casting (decision D1).
  fun serverTick(level: ServerLevel, pos: BlockPos) {
    if (level.gameTime % LetheTunables.tabletCastInterval.coerceAtLeast(1).toLong() != 0L) return
    refreshActive(level)
    if (wasActive && !active) cancelMembersParked() // lost the channel → terminate in-flight casts (R2)
    wasActive = active
    if (!active) return // a higher-priority same-channel core in range owns this frequency
    if (level.gameTime < haltUntil) return // overdraw halt window: every member deferred (A3)

    // 1. Stage every member's this-tick cast (fresh, or its due parked segment) — planned, not committed.
    val staged = ArrayList<StagedMember>()
    for (tabletPos in members()) {
      val be = level.getBlockEntity(tabletPos) as? CastingTabletBlockEntity ?: continue
      be.stageFor(this, level, tabletPos)?.let { staged += StagedMember(be, it) }
    }
    if (staged.isEmpty()) return

    // 2. Decide the per-tick overdraw budget from the planned draws + the live reserve (A3).
    val now = level.server.tickCount
    val decision =
        OverdrawBudget.decide(
            staged.map { it.cast.throughput },
            currentReserve(now),
            reserveRate(),
            LetheTunables.overdrawHaltThreshold,
        )

    // 3. Commit all or none.
    when (decision.state) {
      OverdrawBudget.State.HALT -> {
        staged.forEach { it.cast.discard() } // nothing spends this tick
        cancelMembersParked() // wipe every member's in-flight continuation (RAM lost; D1)
        haltUntil = level.gameTime + LetheTunables.overdrawHaltDurationTicks
        staged.forEach { it.tablet.decayOverdraw() }
        decision.heaviestIndex.takeIf { it >= 0 }?.let {
          staged[it].tablet.raiseOverdraw(1.0, LetheTunables.overdrawMaxLevel)
          staged[it].tablet.afterHalt()
        }
      }
      else -> {
        staged.forEach {
          it.cast.commit()
          it.tablet.afterCommit(it.cast.spent, it.cast.producedTargets)
          it.tablet.decayOverdraw()
        }
        if (decision.state == OverdrawBudget.State.PENALIZE) {
          decision.heaviestIndex.takeIf { it >= 0 }?.let {
            staged[it].tablet.raiseOverdraw(decision.proximity, LetheTunables.overdrawMaxLevel)
          }
        }
      }
    }
  }

  // Terminates this core's members' in-flight time-spread casts — used when the core stops driving them
  // (it went inactive, was removed, or a halt wipes the subsystem). Cancels by OWNER identity, a pure
  // in-memory walk of the scheduler queue (no getBlockEntity / world scan), so it is safe to call from
  // setRemoved — which fires on chunk/world UNLOAD (ServerLevel.unload), where touching the world deadlocks
  // the server thread. Core-driven segments don't auto-resume, so a tablet whose core disappears is cut
  // here (else it freezes mid-cast in the scheduler; D1 — the core is the subsystem's keep-alive anchor).
  private fun cancelMembersParked() {
    SpellScheduler.cancelForOwner(this)
  }

  override fun setRemoved() {
    cancelMembersParked()
    super.setRemoved()
  }

  // ── Active / inactive (subtask 4c) ──────────────────────────────────────────
  // Two same-channel cores in range would fight over shared tablets, so only ONE stays active. The
  // tiebreak is deterministic and reload-stable (no placement-order memory needed): the core with the
  // lowest packed position wins; any same-channel core within maxRadius with a lower position deactivates
  // this one. Recomputed per tick (cores are rare) so it self-heals when the conflicting core is removed.
  // Inactive = drives no tablets; surfaced in /lethe altar for now, visual marker later.
  var active: Boolean = true
    private set

  private var activeTick: Long = Long.MIN_VALUE

  // Tracks the active→inactive edge so members' in-flight casts are terminated exactly once on the
  // transition (R2), not re-cancelled every tick while the core stays inactive.
  private var wasActive: Boolean = true

  // While gameTime < haltUntil the subsystem is in an overdraw HALT window (A3): the core drives nothing,
  // so every member is deferred. Self-clears when the window elapses (a manual player re-trigger replaces
  // the auto-clear later, per design). Transient.
  private var haltUntil: Long = Long.MIN_VALUE

  /** Whether the subsystem is currently in an overdraw halt window (for the /lethe altar readout). */
  fun isHalted(level: ServerLevel): Boolean = level.gameTime < haltUntil

  private class StagedMember(
      val tablet: CastingTabletBlockEntity,
      val cast: SigilRuntime.StagedCast,
  )

  private fun refreshActive(level: ServerLevel) {
    val now = level.gameTime
    if (activeTick == now) return
    activeTick = now
    val r = AltarTier.maxRadius
    val me = blockPos.asLong()
    for (dx in -r..r) for (dy in -r..r) for (dz in -r..r) {
      if (dx == 0 && dy == 0 && dz == 0) continue
      val p = blockPos.offset(dx, dy, dz)
      val other = level.getBlockEntity(p) as? AltarCoreBlockEntity ?: continue
      if (other.channel == channel && p.asLong() < me) {
        active = false
        return
      }
    }
    active = true
  }

  /** Whether this core owns its frequency (no lower-position same-channel core in range). Refreshes the
   *  cached decision; for the /lethe altar readout. */
  fun isActive(level: ServerLevel): Boolean {
    refreshActive(level)
    return active
  }

  /** Same-channel casting tablets within this core's radius — the subsystem's members, as of this tick's
   *  cached radius scan. Core-pull membership: a removed / retuned / chunk-unloaded tablet simply isn't
   *  found by the next scan, so the set self-heals with no registration bookkeeping. Drives the
   *  centralized cast tick (subtask 4c, A2 — not yet wired). See docs/cast-performance.md §L4. */
  fun members(): List<BlockPos> = if (ensureScan()) memberCache else emptyList()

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

  // ── Shared per-tick entity scan (subtask 4c / docs/cast-performance.md §L4) ──
  // Casting tablets on this core fire on the same interval — in the same server tick — so an `area`
  // scan over the same volume is repeated N times (the dominant per-tick CPU for many AoE tablets).
  // This memoises one getEntitiesOfClass per (tick, box): the first tablet scans, the rest reuse. Keyed
  // by AABB alone (the cache is per-core, and a core is one channel). Cleared when the tick advances.
  private var scanTick: Long = Long.MIN_VALUE
  private val scanCache = HashMap<AABB, List<Entity>>()

  /** A shared `area` scan over [box] this tick (all entities in the box; the runtime excludes the
   *  caster). Reused by every same-core tablet firing this tick. The returned list is read-only. */
  fun sharedAreaScan(level: ServerLevel, box: AABB): List<Entity> {
    val now = level.gameTime
    if (scanTick != now) {
      scanCache.clear()
      scanTick = now
    }
    return scanCache.getOrPut(box) { level.getEntitiesOfClass(Entity::class.java, box) { true } }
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
