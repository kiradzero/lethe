package com.dzero.lethe.spell.runtime

import com.dzero.lethe.spell.compiler.CompiledCondition
import com.dzero.lethe.spell.compiler.CompiledEffect
import com.dzero.lethe.spell.compiler.CompiledSigil
import com.dzero.lethe.spell.compiler.Expr
import com.dzero.lethe.spell.glyph.ValueType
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
    if (!checkAll(sigil.conditions, ctx.caster, ctx))
        return CastResult.Suppressed("spell conditions not met")

    var anyTarget = false
    for (effect in sigil.effects) {
      val entities = evalEntities(effect.target, ctx)
      if (entities.isEmpty()) continue
      anyTarget = true
      for (entity in entities) if (checkAll(effect.conditions, entity, ctx))
          applyEffect(effect, entity, ctx)
    }
    return if (anyTarget) CastResult.Cast
    else CastResult.Suppressed("no valid targets in range")
  }

  // ── Target resolution ────────────────────────────────────────────────────
  // Entity exprs are set-valued: self → [caster], single → 0..1, area → entities in range.

  private fun evalEntities(expr: Expr, ctx: SpellContext): List<LivingEntity> =
      when (expr) {
        is Expr.Targets ->
            when (expr.kind) {
              Expr.TargetKind.SELF -> listOf(ctx.caster)
              Expr.TargetKind.LOOK -> listOfNotNull(lookTarget(ctx))
              Expr.TargetKind.AREA -> {
                val r = (expr.radius?.let { evalNumber(it, ctx) } ?: 0.0).coerceIn(1.0, 32.0)
                val pos = ctx.caster.position()
                ctx.level.getEntitiesOfClass(
                    LivingEntity::class.java,
                    AABB(pos.x - r, pos.y - r, pos.z - r, pos.x + r, pos.y + r, pos.z + r),
                ) {
                  it !== ctx.caster
                }
              }
            }
        else -> emptyList()
      }

  // Finds the closest entity within 8 blocks that is ≈within 14° of the caster's look direction.
  private fun lookTarget(ctx: SpellContext): LivingEntity? {
    val eye = ctx.caster.eyePosition
    val look = ctx.caster.lookAngle
    val pos = ctx.caster.position()
    val candidates =
        ctx.level.getEntitiesOfClass(
            LivingEntity::class.java,
            AABB(pos.x - 8, pos.y - 8, pos.z - 8, pos.x + 8, pos.y + 8, pos.z + 8),
        ) {
          it !== ctx.caster
        }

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

  private fun checkCondition(
      cond: CompiledCondition,
      entity: LivingEntity,
      ctx: SpellContext,
  ): Boolean =
      when (cond.glyph.id) {
        "lethe:if_night" -> ctx.level.getOverworldClockTime() % 24000L >= 13000L
        "lethe:if_low_health" -> {
          val t = cond.threshold?.let { evalNumber(it, ctx) } ?: 0.0
          val threshold = if (t > 0) t.toFloat() else entity.maxHealth * 0.5f
          entity.health < threshold
        }
        "lethe:if_sneaking" -> ctx.caster.isCrouching
        "lethe:if_enemy" -> entity is Monster
        else -> true
      }

  // ── Effects ──────────────────────────────────────────────────────────────

  private fun applyEffect(effect: CompiledEffect, entity: LivingEntity, ctx: SpellContext) {
    when (effect.glyph.id) {
      "lethe:effect_heal" -> entity.heal(num(effect, ctx).toFloat().coerceAtLeast(0f))
      "lethe:effect_damage" ->
          entity.hurt(
              ctx.level.damageSources().magic(),
              num(effect, ctx).toFloat().coerceAtLeast(0f),
          )
      "lethe:effect_ignite" ->
          entity.igniteForSeconds(num(effect, ctx).toFloat().coerceAtLeast(1f))
      "lethe:effect_teleport" -> {
        val d = evalVec3(effect.args[0], ctx)
        entity.teleportTo(d.x, d.y, d.z)
      }
      "lethe:effect_slow" ->
          entity.addEffect(
              MobEffectInstance(
                  MobEffects.SLOWNESS,
                  (num(effect, ctx) * 20).toInt().coerceAtLeast(20),
                  1,
              )
          )
      "lethe:effect_speed" ->
          entity.addEffect(
              MobEffectInstance(
                  MobEffects.SPEED,
                  (num(effect, ctx) * 20).toInt().coerceAtLeast(20),
                  1,
              )
          )
    }
  }

  private fun num(effect: CompiledEffect, ctx: SpellContext): Double =
      effect.args.firstOrNull()?.let { evalNumber(it, ctx) } ?: 0.0

  // ── Expr evaluator ─────────────────────────────────────────────────────────
  // Accessor subjects resolve against the caster (self) or look target (single), independent of
  // the entity an effect currently acts on. Pure read of live state; no mutation here.

  private fun evalNumber(expr: Expr, ctx: SpellContext): Double =
      when (expr) {
        is Expr.Num -> expr.value
        is Expr.Arith -> {
          val a = evalNumber(expr.lhs, ctx)
          val b = evalNumber(expr.rhs, ctx)
          when (expr.op) {
            Expr.Op.PLUS -> a + b
            Expr.Op.MINUS -> a - b
            Expr.Op.MUL -> a * b
            Expr.Op.DIV -> if (b == 0.0) 0.0 else a / b
          }
        }
        is Expr.Read -> {
          val e = subject(expr.subject, ctx)
          when (expr.property) {
            Expr.Property.HEALTH -> e?.health?.toDouble() ?: 0.0
            Expr.Property.MAX_HEALTH -> e?.maxHealth?.toDouble() ?: 0.0
            Expr.Property.COORDS,
            Expr.Property.VIEW_DIRECTION -> 0.0 // unreachable: compiler types these as VEC3
          }
        }
        is Expr.Targets -> 0.0 // unreachable: compiler types these as ENTITY
      }

  private fun evalVec3(expr: Expr, ctx: SpellContext): Vec3 =
      when (expr) {
        is Expr.Read -> {
          val e = subject(expr.subject, ctx)
          when (expr.property) {
            Expr.Property.COORDS -> e?.position() ?: Vec3.ZERO
            Expr.Property.VIEW_DIRECTION -> e?.lookAngle ?: Vec3.ZERO
            else -> Vec3.ZERO // unreachable: compiler types these as NUMBER
          }
        }
        is Expr.Arith ->
            when (expr.op) {
              Expr.Op.PLUS -> evalVec3(expr.lhs, ctx).add(evalVec3(expr.rhs, ctx))
              Expr.Op.MINUS -> evalVec3(expr.lhs, ctx).subtract(evalVec3(expr.rhs, ctx))
              Expr.Op.MUL ->
                  if (expr.lhs.type == ValueType.NUMBER)
                      evalVec3(expr.rhs, ctx).scale(evalNumber(expr.lhs, ctx))
                  else evalVec3(expr.lhs, ctx).scale(evalNumber(expr.rhs, ctx))
              Expr.Op.DIV -> {
                val d = evalNumber(expr.rhs, ctx)
                if (d == 0.0) Vec3.ZERO else evalVec3(expr.lhs, ctx).scale(1.0 / d)
              }
            }
        is Expr.Num -> Vec3.ZERO // unreachable: a bare number is never typed VEC3
        is Expr.Targets -> Vec3.ZERO // unreachable: compiler types these as ENTITY
      }

  private fun subject(s: Expr.Subject, ctx: SpellContext): LivingEntity? =
      when (s) {
        Expr.Subject.CASTER -> ctx.caster
        Expr.Subject.LOOK -> lookTarget(ctx)
      }
}
