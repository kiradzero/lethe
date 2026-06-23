package com.dzero.lethe.spell.runtime

import com.dzero.lethe.spell.attribute.ModAttributes
import net.minecraft.core.BlockPos
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level

// Magic resistance (rev 2 step 4): a per-target multiplier on the μ cost of *direct magical* effects.
// Gradient self < blocks < mobs < players. Resistance is live game-state — mobs read max health,
// players read the MAGIC_RESIST attribute — so a future "lower the target's resistance" support spell
// works for free (it just modifies max-HP / the attribute). Indirect damage (drop a block on a mob)
// never routes through here, so it legally bypasses resistance (rev 2 Change 7).
object MagicResist {

  // Self-effects are their own (cheapest) rung — a buff on yourself shouldn't pay your player ceiling.
  const val SELF_RESIST = 0.2

  // Mob resistance = maxHealth / REF_HP. REF 20 anchors a 20-HP mob (zombie) at 1.0; an iron golem
  // (100 HP) lands at 5.0 — the same value a fresh player carries as their MAGIC_RESIST default.
  const val REF_HP = 20.0

  // Block resistance from vanilla hardness (destroySpeed): cheap dirt, dear obsidian. K = 1.0 is the
  // unit anchor — a hardness-1 block costs 1.0, the same nominal as a 20-HP mob ("1 talant = break one
  // hardness-1 block"). A small floor keeps zero-hardness blocks (grass, etc.) from being free;
  // unbreakable blocks (hardness −1) clamp to the floor (break_block can't affect them anyway).
  const val BLOCK_K = 1.0
  const val BLOCK_FLOOR = 0.05

  // Pure formulas (the testable seam — entity/block below are thin game-state adapters over them).
  fun fromMaxHealth(maxHp: Double): Double = maxHp / REF_HP

  fun fromHardness(hardness: Double): Double = maxOf(BLOCK_FLOOR, hardness * BLOCK_K)

  // [caster] is nullable: a tablet has no entity, so nothing is its "self" (the self rung never applies).
  fun entity(target: Entity, caster: LivingEntity?): Double =
      when {
        caster != null && target === caster -> SELF_RESIST
        target is Player -> target.getAttributeValue(ModAttributes.MAGIC_RESIST)
        target is LivingEntity -> fromMaxHealth(target.maxHealth.toDouble())
        else -> 1.0 // a non-living entity (e.g. a summoned projectile) has no magic resistance
      }

  fun block(level: Level, pos: BlockPos): Double =
      fromHardness(level.getBlockState(pos).getDestroySpeed(level, pos).toDouble())
}
