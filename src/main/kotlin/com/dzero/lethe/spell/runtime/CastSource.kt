package com.dzero.lethe.spell.runtime

import com.dzero.lethe.spell.attribute.ModAttributes
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.RandomSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3

/**
 * The thing a spell is cast *from*. Decouples the runtime from `LivingEntity` so a casting tablet (no
 * HP, no attributes, mana from an altar pool) can cast through the same pipeline as a player.
 *
 * [entity] is the backing living entity when there is one (player/mob) — used for the entity-shaped
 * operations (SELF target, projectile/effect owner, attacker for magic resist, interruption,
 * self-health glyphs). It is **null** for a tablet, and every such operation degrades gracefully
 * (no self target, null owner, no interruption). The mana/position/random/alive members never need an
 * entity, so they work for both.
 */
interface CastSource {
  val level: ServerLevel
  val position: Vec3

  /** The source's facing as a unit vector — an entity's look angle, or a tablet's block orientation.
   *  Lets self-anchored position/aim reads (get_entity_feet/eyes/view_direction on SELF) resolve for a
   *  tablet, which has the position + orientation a `self` spell needs even without an entity. */
  val viewDirection: Vec3
  val random: RandomSource

  /** Whether the source may still act; a cast aborts when this goes false (e.g. a lethal blood cost). */
  val alive: Boolean

  /** The living entity behind this source, or null (a tablet has none). */
  val entity: LivingEntity?

  /** Total mana the reserve can hold. */
  val manaMax: Double

  /** Throughput cap in μ per tick. */
  val manaRate: Double

  /** Charges [amount] μ (reserve, then any source-specific shortfall handling). */
  fun charge(amount: Double, nowTick: Int): ManaPool.Charged

  /** Current mana in the reserve at [nowTick]. */
  fun currentMana(nowTick: Int): Double

  /**
   * A *shared* `area` entity scan for the volume [box]: every entity inside it (no source-exclusion —
   * the runtime applies that). Lets co-located casters that fire in the same tick (altar casting tablets
   * on one core) reuse a single `getEntitiesOfClass` instead of each scanning the same box
   * (docs/cast-performance.md §L4). Returns **null** when there is no sharing facility (an entity
   * caster), so the runtime falls back to its own private scan. The returned list is shared/read-only —
   * the runtime must not mutate it.
   */
  fun sharedAreaScan(box: AABB): List<Entity>? = null

  /**
   * When true, this source's parked (time-spread) segments are resumed by an external per-tick driver —
   * the altar core's tick (docs/cast-performance.md R2) — instead of auto-resuming in END_SERVER_TICK,
   * so their this-tick μ can enter the core's per-tick subsystem budget. Entity sources auto-resume as
   * before and return false.
   */
  val coreDriven: Boolean
    get() = false

  /**
   * Identity of the external driver that owns this source's parked segments (the altar core for a tablet),
   * or null. Lets that driver terminate exactly its own in-flight casts ([SpellScheduler.cancelForOwner])
   * by a pure in-memory queue walk — no world scan — so it is safe from a block-entity lifecycle callback
   * (setRemoved / chunk unload), where touching the world deadlocks the server thread.
   */
  val scheduleOwner: Any?
    get() = null
}

/**
 * A [CastSource] backed by a real [LivingEntity] — the player (or mob) path. Behaves exactly as the
 * runtime did before the abstraction: mana caps from the `MANA_MAX`/`MANA_RATE` attributes, mana via
 * the per-entity [ManaPool] (a shortfall is blood-paid from HP).
 */
class EntityCastSource(private val caster: LivingEntity, override val level: ServerLevel) :
    CastSource {
  override val position: Vec3
    get() = caster.position()

  override val viewDirection: Vec3
    get() = caster.lookAngle

  override val random: RandomSource
    get() = caster.random

  override val alive: Boolean
    get() = !caster.isDeadOrDying

  override val entity: LivingEntity
    get() = caster

  override val manaMax: Double
    get() = caster.getAttributeValue(ModAttributes.MANA_MAX)

  override val manaRate: Double
    get() = caster.getAttributeValue(ModAttributes.MANA_RATE)

  override fun charge(amount: Double, nowTick: Int): ManaPool.Charged =
      ManaPool.charge(caster, amount, manaMax, nowTick)

  override fun currentMana(nowTick: Int): Double = ManaPool.current(caster, manaMax, nowTick)
}
