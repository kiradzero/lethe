package com.dzero.lethe.spell.runtime

import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.LivingEntity

// Rev 2 step 3 (D1): the μ/tick cap is a strain threshold, not a throttle — the effect always fires in
// full. When a burst's amortised rate exceeds the cap, the caster takes negative status effects scaled
// by the overage Δ = (rate − cap) μ/tick. Deterministic (no RNG): bigger overage ⇒ stronger, longer
// strain. Spreading a wide effect over ticks (a for_each whose body ends in a `timer`) fires one element
// per tick, so each tick's rate stays low — genuinely gentler. All weights are placeholders, tuned in playtest.
object OverdrawDebuff {

  // μ/tick of overage per amplifier level. Δ of 5 μ/tick over cap ⇒ amplifier 5.
  private const val PER_LEVEL = 1.0
  private const val MAX_LEVEL = 9
  private const val BASE_DURATION = 100 // 5 s; +1 s per level

  // Amplifier level at which wither joins the stack. Poison floors at 1 HP; wither does NOT, so heavy
  // sustained overdraw can actually kill — death comes from stacked wither, never an instant kill.
  private const val WITHER_LEVEL = 5

  // Amplifier level for an overage Δ (μ/tick over cap); -1 when there is no overage (no strain). Pure
  // so the deterministic ladder is testable headlessly (/lethe manatest).
  fun levelFor(overflowPerTick: Double): Int =
      if (overflowPerTick <= 0.0) -1 else (overflowPerTick / PER_LEVEL).toInt().coerceIn(0, MAX_LEVEL)

  fun apply(caster: LivingEntity, overflowPerTick: Double) {
    val level = levelFor(overflowPerTick)
    if (level < 0) return
    val duration = BASE_DURATION + level * 20
    caster.addEffect(MobEffectInstance(MobEffects.WEAKNESS, duration, level))
    caster.addEffect(MobEffectInstance(MobEffects.SLOWNESS, duration, level))
    caster.addEffect(MobEffectInstance(MobEffects.POISON, duration, level / 2))
    if (level >= WITHER_LEVEL)
        caster.addEffect(MobEffectInstance(MobEffects.WITHER, duration, level - WITHER_LEVEL))
  }
}
