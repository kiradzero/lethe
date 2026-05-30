package com.dzero.lethe.spell.runtime

import com.dzero.lethe.spell.compiler.CompiledCondition
import com.dzero.lethe.spell.compiler.CompiledEffect
import com.dzero.lethe.spell.compiler.CompiledSigil
import com.dzero.lethe.spell.compiler.CompiledTarget
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.monster.Monster
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3

object SigilRuntime {
    sealed class CastResult {
        object Cast : CastResult()
        data class Suppressed(val reason: String) : CastResult()
    }

    fun execute(sigil: CompiledSigil, ctx: SpellContext): CastResult {
        if (!checkAll(sigil.target.conditions, ctx.caster, ctx))
            return CastResult.Suppressed("target conditions not met")

        val entities = resolveTargets(sigil.target, ctx)
        if (entities.isEmpty())
            return CastResult.Suppressed("no valid targets in range")

        for (entity in entities)
            for (effect in sigil.target.effects)
                if (checkAll(effect.conditions, entity, ctx))
                    applyEffect(effect, entity, ctx)

        return CastResult.Cast
    }

    // ── Target resolution ────────────────────────────────────────────────────

    private fun resolveTargets(target: CompiledTarget, ctx: SpellContext): List<LivingEntity> =
        when (target.glyph.id) {
            "lethe:self"   -> listOf(ctx.caster)
            "lethe:single" -> listOfNotNull(lookTarget(ctx))
            "lethe:area"   -> {
                val r = target.radius.coerceIn(1.0, 32.0)
                val pos = ctx.caster.position()
                ctx.level.getEntitiesOfClass(
                    LivingEntity::class.java,
                    AABB(pos.x - r, pos.y - r, pos.z - r, pos.x + r, pos.y + r, pos.z + r),
                ) { it !== ctx.caster }
            }
            else -> emptyList()
        }

    // Finds the closest entity within 8 blocks that is ≈within 14° of the caster's look direction.
    private fun lookTarget(ctx: SpellContext): LivingEntity? {
        val eye  = ctx.caster.eyePosition
        val look = ctx.caster.lookAngle
        val pos  = ctx.caster.position()
        val candidates = ctx.level.getEntitiesOfClass(
            LivingEntity::class.java,
            AABB(pos.x - 8, pos.y - 8, pos.z - 8, pos.x + 8, pos.y + 8, pos.z + 8),
        ) { it !== ctx.caster }

        return candidates
            .filter { entity ->
                val center = entity.position().add(0.0, entity.bbHeight / 2.0, 0.0)
                val dir = center.subtract(eye)
                dir.length() <= 8.0 && look.dot(dir.normalize()) > 0.97
            }
            .minByOrNull { it.distanceToSqr(eye) }
    }

    // ── Conditions ───────────────────────────────────────────────────────────

    private fun checkAll(conds: List<CompiledCondition>, entity: LivingEntity, ctx: SpellContext) =
        conds.all { checkCondition(it, entity, ctx) }

    private fun checkCondition(cond: CompiledCondition, entity: LivingEntity, ctx: SpellContext): Boolean =
        when (cond.glyph.id) {
            "lethe:if_night"      -> ctx.level.getOverworldClockTime() % 24000L >= 13000L
            "lethe:if_low_health" -> {
                val threshold = if (cond.threshold > 0) cond.threshold.toFloat() else entity.maxHealth * 0.5f
                entity.health < threshold
            }
            "lethe:if_sneaking"   -> ctx.caster.isCrouching
            "lethe:if_enemy"      -> entity is Monster
            else                  -> true
        }

    // ── Effects ──────────────────────────────────────────────────────────────

    private fun applyEffect(effect: CompiledEffect, entity: LivingEntity, ctx: SpellContext) {
        val mag = effect.magnitude
        when (effect.glyph.id) {
            "lethe:heal"     -> entity.heal(mag.toFloat().coerceAtLeast(0f))
            "lethe:damage"   -> entity.hurt(ctx.level.damageSources().magic(), mag.toFloat().coerceAtLeast(0f))
            "lethe:ignite"   -> entity.igniteForSeconds(mag.toFloat().coerceAtLeast(1f))
            "lethe:teleport" -> teleportToLook(entity, ctx)
            "lethe:slow"     -> entity.addEffect(MobEffectInstance(MobEffects.SLOWNESS, (mag * 20).toInt().coerceAtLeast(20), 1))
            "lethe:speed"    -> entity.addEffect(MobEffectInstance(MobEffects.SPEED, (mag * 20).toInt().coerceAtLeast(20), 1))
        }
    }

    private fun teleportToLook(entity: LivingEntity, ctx: SpellContext) {
        val dest: Vec3 = ctx.caster.eyePosition.add(ctx.caster.lookAngle.scale(10.0))
        entity.teleportTo(dest.x, dest.y, dest.z)
    }
}
