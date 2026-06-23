package com.dzero.lethe.spell.runtime

import java.util.WeakHashMap
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.phys.Vec3

/**
 * Real per-tick player velocity, recovered from position deltas.
 *
 * A player's server-side `deltaMovement` is ~0 — player movement is client-authoritative, so the
 * server only sees it as position change, not velocity. Reading `deltaMovement` for a player therefore
 * yields almost nothing but the leftover gravity term, which is why a velocity-reflection spell
 * (`mul(-k, get_entity_velocity(each))`) flung walkers *up* instead of pushing them back. We instead
 * record each player's position every server tick and report the last tick's displacement as their
 * velocity — the same approach Hex Casting uses. Mobs/projectiles keep using `deltaMovement` (their
 * motion really is their velocity).
 *
 * Transient/in-memory like [ManaPool]/[SpellScheduler]; a [WeakHashMap] so logged-out players are GC'd.
 * All access is on the server thread (END_SERVER_TICK + casts), so no synchronization is needed.
 */
object PlayerMotion {
  private val last = WeakHashMap<ServerPlayer, Vec3>()
  private val prev = WeakHashMap<ServerPlayer, Vec3>()

  fun initialize() {
    ServerTickEvents.END_SERVER_TICK.register { server -> update(server) }
  }

  private fun update(server: MinecraftServer) {
    for (player in server.playerList.players) {
      last[player]?.let { prev[player] = it }
      last[player] = player.position()
    }
  }

  /** The player's last-tick displacement (their true velocity), or ZERO before two samples exist. */
  fun velocity(player: ServerPlayer): Vec3 {
    val l = last[player] ?: return Vec3.ZERO
    val p = prev[player] ?: return player.position().subtract(l)
    return l.subtract(p)
  }
}
