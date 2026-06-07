package com.dzero.lethe.client.editor

import com.dzero.lethe.client.render.Zappy
import com.dzero.lethe.client.render.ZappyElement
import com.dzero.lethe.client.render.ZappyMesh
import com.dzero.lethe.spell.editor.GambitNode
import com.dzero.lethe.spell.editor.NumberNode
import com.dzero.lethe.spell.glyph.ValueType
import java.util.IdentityHashMap
import kotlin.math.hypot
import kotlin.random.Random
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.navigation.ScreenRectangle
import org.joml.Matrix3x2f

/**
 * Gambit links are shown only on hover, as a **particle flow** source → gambit (the direction value
 * is reused). Hovering a source streams to all its gambits; hovering a gambit streams just its own.
 * Each particle is a small glowing nested hexagon. Particles are drawn *above* everything (no routing,
 * no obstacle-fade) — they only exist while you're inspecting a link. On blur we stop spawning but let
 * the in-flight particles finish their travel, so the flow drains gracefully instead of popping off.
 */
class GambitFlow {
  // Each particle carries its own jitter so the flow reads as a living ribbon, not a metronome: endpoint
  // offsets ([ax,ay]→[bx,by] nudge the source/gambit anchors), plus per-particle [speed]/[size]/[fade].
  private class Particle(
      val gambit: GambitNode, var t: Float,
      val ax: Float, val ay: Float, val bx: Float, val by: Float,
      val speed: Float, val size: Float, val fade: Float,
  )

  private val particles = ArrayList<Particle>()
  private val spawnTimer = IdentityHashMap<GambitNode, Float>() // per active gambit: time until next spawn
  private val rng = Random.Default

  private fun jitter(amount: Float) = (rng.nextFloat() * 2f - 1f) * amount

  /** Advance live particles and spawn new ones for the currently-[active] gambits (those whose source
   *  or self is hovered). Inactive gambits stop spawning; their particles keep travelling until t≥1. */
  fun update(dt: Float, layout: EditorLayout, active: List<GambitNode>) {
    var i = 0
    while (i < particles.size) {
      val p = particles[i]
      p.t += dt * p.speed
      if (p.t >= 1f || p.gambit.source == null) particles.removeAt(i) else i++
    }
    val activeSet = Collections_newIdentitySet(active)
    for (gm in active) {
      if (gm.source == null) continue
      val left = (spawnTimer[gm] ?: 0f) - dt
      if (left <= 0f) {
        particles += Particle(
            gm, 0f,
            jitter(END_JITTER), jitter(END_JITTER), jitter(END_JITTER), jitter(END_JITTER),
            SPEED * (1f + jitter(SPEED_VAR)), 1f + jitter(SIZE_VAR), FADE * (1f + jitter(FADE_VAR)),
        )
        // Interval ∝ 1/length so the world-space spacing between particles (≈ speed·interval·length) stays
        // constant — short and long links read at the same density.
        spawnTimer[gm] = spawnInterval(layout, gm) * (1f + jitter(INTERVAL_VAR))
      } else spawnTimer[gm] = left
    }
    spawnTimer.keys.retainAll(activeSet) // a gambit that left the active set stops spawning
  }

  /** Draw the live particles in world space (called inside the camera pose push, so [GuiGraphicsExtractor.pose]
   *  already carries pan/zoom). No-op when nothing is flowing. */
  fun draw(g: GuiGraphicsExtractor, layout: EditorLayout) {
    if (particles.isEmpty()) return
    val mesh = ZappyMesh()
    for (p in particles) {
      val src = p.gambit.source ?: continue
      val a = layout.pos(src); val b = layout.pos(p.gambit)
      val sx = a.x + p.ax; val sy = a.y + p.ay; val gx = b.x + p.bx; val gy = b.y + p.by // jittered endpoints
      val x = sx + (gx - sx) * p.t; val y = sy + (gy - sy) * p.t
      val type = when (src) { is NumberNode -> ValueType.NUMBER; else -> src.head?.def?.returns ?: ValueType.NONE }
      val rgb = TypePalette.hue(type) and 0x00FFFFFF
      val env = envelope(p.t, p.fade) // fade in from the source, out at the gambit
      glow(mesh, x, y, R_OUTER * p.size, (0x42 * env).toInt(), rgb)
      glow(mesh, x, y, R_MID * p.size, (0x96 * env).toInt(), rgb)
      glow(mesh, x, y, R_INNER * p.size, (0xFF * env).toInt(), rgb)
    }
    g.guiRenderState.addGuiElement(
        ZappyElement(
            mesh.verts(), mesh.colors(), Matrix3x2f(g.pose()),
            ScreenRectangle(0, 0, g.guiWidth(), g.guiHeight()), null,
        )
    )
  }

  /** Seconds until the next particle so spacing ≈ [TARGET_SPACING] world px regardless of link length. */
  private fun spawnInterval(layout: EditorLayout, gm: GambitNode): Float {
    val src = gm.source ?: return MAX_INTERVAL
    val a = layout.pos(src); val b = layout.pos(gm)
    val len = hypot(b.x - a.x, b.y - a.y).coerceAtLeast(1f)
    return (TARGET_SPACING / (len * SPEED)).coerceIn(MIN_INTERVAL, MAX_INTERVAL)
  }

  private fun glow(mesh: ZappyMesh, x: Float, y: Float, r: Float, alpha: Int, rgb: Int) {
    if (alpha > 4) Zappy.drawSpot(mesh, x, y, r, (alpha shl 24) or rgb)
  }

  /** 0 at both ends, 1 across the middle — a particle fades in leaving the source and out reaching the gambit. */
  private fun envelope(t: Float, fade: Float): Float = when {
    fade <= 0f -> 1f
    t < fade -> t / fade
    t > 1f - fade -> (1f - t) / fade
    else -> 1f
  }.coerceIn(0f, 1f)

  private fun Collections_newIdentitySet(items: List<GambitNode>): MutableSet<GambitNode> {
    val s = java.util.Collections.newSetFromMap(IdentityHashMap<GambitNode, Boolean>())
    s.addAll(items)
    return s
  }

  private companion object {
    const val SPEED = 0.55f          // base travel fraction per second (≈1.8 s source→gambit)
    const val TARGET_SPACING = 30f   // desired world-px gap between consecutive particles (density)
    const val MIN_INTERVAL = 0.10f   // clamp so very long/short links don't over/under-spawn
    const val MAX_INTERVAL = 0.85f
    const val FADE = 0.14f           // base appear/disappear envelope width at each end
    const val R_OUTER = 3.1f         // nested-hex radii (glow falloff)
    const val R_MID = 1.9f
    const val R_INNER = 0.9f
    // Per-particle jitter so the stream reads as alive, not a metronome.
    const val END_JITTER = 3.5f      // world-px wobble of each endpoint (spreads the stream into a ribbon)
    const val SPEED_VAR = 0.25f      // ±fraction on travel speed
    const val SIZE_VAR = 0.3f        // ±fraction on particle size
    const val FADE_VAR = 0.4f        // ±fraction on envelope width
    const val INTERVAL_VAR = 0.5f    // ±fraction on the gap until the next spawn
  }
}
