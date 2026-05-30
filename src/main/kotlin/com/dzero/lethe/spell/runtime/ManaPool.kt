package com.dzero.lethe.spell.runtime

import net.minecraft.world.entity.LivingEntity
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

// Server-side current-mana store. Max mana comes from the MANA_MAX attribute; this only
// tracks the current value, regenerated lazily from elapsed server ticks on each access.
// Transient by design for the M2 testbed — persistence across restarts is deferred.
object ManaPool {

    // Fraction of max mana regenerated per tick → full pool in REGEN_TICKS ticks (here ~60 s).
    private const val REGEN_TICKS = 1200.0

    private class Entry(var mana: Double, var lastTick: Int)

    private val pool = ConcurrentHashMap<UUID, Entry>()

    fun current(entity: LivingEntity, max: Double, nowTick: Int): Double {
        val e = pool.getOrPut(entity.uuid) { Entry(max, nowTick) }
        regen(e, max, nowTick)
        return e.mana
    }

    // Spends [amount] if available; returns true on success. Assumes the caller already
    // confirmed sufficiency via current(), but re-checks under the same entry.
    fun spend(entity: LivingEntity, amount: Double, max: Double, nowTick: Int): Boolean {
        val e = pool.getOrPut(entity.uuid) { Entry(max, nowTick) }
        regen(e, max, nowTick)
        if (e.mana + 1e-9 < amount) return false
        e.mana = (e.mana - amount).coerceAtLeast(0.0)
        return true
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
