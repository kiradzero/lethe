package com.dzero.lethe.spell.runtime

import com.dzero.lethe.spell.attribute.ModAttributes
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.RandomSource
import net.minecraft.world.entity.LivingEntity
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
