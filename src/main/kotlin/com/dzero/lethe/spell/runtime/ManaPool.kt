package com.dzero.lethe.spell.runtime

import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player

// Server-side current-mana store. Max mana comes from the MANA_MAX attribute; this only
// tracks the current value, regenerated lazily from elapsed server ticks on each access.
// Transient by design for the M2 testbed — persistence across restarts is deferred.
object ManaPool {

  // Fraction of max mana regenerated per tick → full pool in REGEN_TICKS ticks (here ~60 s).
  private const val REGEN_TICKS = 1200.0

  // Blood payment (rev 2 step 3): once the reserve is dry, a charge's shortfall is paid from HP at
  // this rate (1 HP = MANA_PER_HP μ). A charge that would cost more HP than the caster has is lethal
  // and does not complete. Placeholder, tuned in playtest.
  const val MANA_PER_HP = 5.0

  private class Entry(var mana: Double, var lastTick: Int)

  private val pool = ConcurrentHashMap<UUID, Entry>()

  fun current(entity: LivingEntity, max: Double, nowTick: Int): Double {
    val e = pool.getOrPut(entity.uuid) { Entry(max, nowTick) }
    regen(e, max, nowTick)
    return e.mana
  }

  // Outcome of a metered charge. [manaPaid] came from the reserve, [bloodPaid] from HP (at
  // MANA_PER_HP). [lethal] means the charge needed more HP than the caster had: the caster is killed
  // and the charge is NOT applied — the effect that requested it must not fire. [stalled] is the
  // non-lethal equivalent for a source with no blood to fall back on (a casting tablet): the reserve
  // couldn't cover the charge, nothing was paid, and the effect must not fire — but the source lives
  // on and retries later. The entity path here never stalls (it pays blood); only TabletCastSource does.
  data class Charged(
      val manaPaid: Double,
      val bloodPaid: Double,
      val lethal: Boolean,
      val stalled: Boolean = false,
  )

  // Charges [amount] μ: drains the reserve first, then pays any shortfall in HP (blood magic). HP is
  // reduced via setHealth — NOT hurt — so several charges in one tick don't get eaten by invulnerability
  // frames. A shortfall the caster can't survive kills them ([lethal]); the caller aborts the cast.
  fun charge(entity: LivingEntity, amount: Double, max: Double, nowTick: Int): Charged {
    // Reject non-finite charges (NaN/∞ from a degenerate magnitude): `e.mana -= NaN` would brick the
    // pool entry forever, and `setHealth(NaN)` corrupts the caster. Treat as a no-op charge.
    if (!amount.isFinite() || amount <= 1e-9) return Charged(0.0, 0.0, false)
    val e = pool.getOrPut(entity.uuid) { Entry(max, nowTick) }
    regen(e, max, nowTick)

    val fromMana = min(e.mana, amount)
    e.mana -= fromMana
    val shortfall = amount - fromMana
    if (shortfall <= 1e-9) return Charged(fromMana, 0.0, false)

    // Creative players never pay blood — their reserve is effectively bottomless, so a shortfall is
    // waived (no HP cost, never lethal). Otherwise a heavy cast would "kill" an invulnerable player.
    if (entity is Player && entity.isCreative()) return Charged(fromMana, 0.0, false)

    val hpCost = shortfall / MANA_PER_HP
    val hp = entity.health.toDouble()
    if (hpCost >= hp) {
      (entity.level() as? ServerLevel)?.let { entity.kill(it) } ?: entity.setHealth(0f)
      return Charged(fromMana, hp, true)
    }
    entity.health = (hp - hpCost).toFloat()
    return Charged(fromMana, hpCost, false)
  }

  private fun regen(e: Entry, max: Double, nowTick: Int) {
    val elapsed = (nowTick - e.lastTick).coerceAtLeast(0)
    if (elapsed > 0) {
      e.mana = (e.mana + max * (elapsed / REGEN_TICKS)).coerceAtMost(max)
      e.lastTick = nowTick
    }
    // Clamp down if max shrank (e.g. attribute lowered) since last touch.
    if (e.mana > max) e.mana = max
  }
}
