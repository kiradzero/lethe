package com.dzero.lethe.block.altar

import com.dzero.lethe.block.AltarCoreBlockEntity
import com.dzero.lethe.spell.runtime.CastSource
import com.dzero.lethe.spell.runtime.ManaPool
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.RandomSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3

/**
 * A [CastSource] for a casting tablet (subtask 4b): no living entity, no HP, mana from the governing
 * altar [core]'s shared subsystem reserve. Lives in the block layer (block → runtime) so the runtime
 * stays free of any block dependency — the 4a [CastSource] seam exists precisely to allow this.
 *
 * Every entity-shaped operation degrades gracefully off the null [entity] (no SELF target, null
 * projectile/effect owner, no interruption, no overdraw debuff — all handled in [SigilRuntime] since
 * 4a). [alive] is always true: a tablet is never killed; an unaffordable charge *stalls* (the reserve's
 * non-lethal outcome) instead of the entity path's lethal abort.
 */
class TabletCastSource(
    override val level: ServerLevel,
    override val position: Vec3,
    facing: Direction,
    private val core: AltarCoreBlockEntity,
) : CastSource {

  // The tablet's block orientation, so get_entity_view_direction(self) gives an aim vector for ray /
  // projectile tablet spells.
  override val viewDirection: Vec3 = facing.unitVec3

  override val random: RandomSource
    get() = level.random

  override val alive: Boolean = true

  override val entity: LivingEntity? = null

  override val manaMax: Double
    get() = core.reserveCaps().first

  override val manaRate: Double
    get() = core.reserveCaps().second

  override fun charge(amount: Double, nowTick: Int): ManaPool.Charged =
      core.chargeReserve(amount, nowTick)

  override fun currentMana(nowTick: Int): Double = core.currentReserve(nowTick)

  // Share the area scan across all same-core tablets firing this tick (docs/cast-performance.md §L4).
  override fun sharedAreaScan(box: AABB): List<Entity> = core.sharedAreaScan(level, box)

  // Parked segments are pulled by the governing core's tick (R2), not auto-resumed by the scheduler, so
  // their μ is budgeted with the rest of the core's batch.
  override val coreDriven: Boolean = true

  // The governing core owns this tablet's parked segments — it terminates them when removed / on a halt.
  override val scheduleOwner: Any = core
}
