package com.dzero.lethe.client.editor

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import org.lwjgl.glfw.GLFW

/**
 * Continuous WASD camera pan + Q/E zoom (screen-space, like MMB drag): the viewport moves toward
 * the held key, diagonal-normalized. The velocity *eases* toward the input (slight acceleration on
 * press, friction glide on release). Since the exponential glide is asymptotic, the idle tail is
 * truncated toward zero with floor/ceil so the camera halts cleanly instead of trembling sub-pixel
 * forever. [suppressed] (a comment being typed) mutes the input without dropping held-key state.
 */
class KeyPan(
    private val camera: Camera,
    private val width: () -> Int,
    private val height: () -> Int,
    private val suppressed: () -> Boolean,
) {
  private val keys = mutableSetOf<Int>()
  private var velX = 0f
  private var velY = 0f

  /** Consume a key-down if it is one of the pan/zoom keys. */
  fun keyPressed(key: Int): Boolean {
    if (key !in PAN_KEYS) return false
    keys += key
    return true
  }

  /** Consume the matching key-up. */
  fun keyReleased(key: Int): Boolean = keys.remove(key)

  /** Per-frame: ease the pan velocity toward the held keys and apply it to the camera. */
  fun tick(dt: Float) {
    var dx = 0f
    var dy = 0f
    if (!suppressed()) {
      if (GLFW.GLFW_KEY_A in keys) dx += 1f
      if (GLFW.GLFW_KEY_D in keys) dx -= 1f
      if (GLFW.GLFW_KEY_W in keys) dy += 1f
      if (GLFW.GLFW_KEY_S in keys) dy -= 1f
    }
    val len = hypot(dx, dy)
    val held = len > 0f
    val tvx = if (held) dx / len * PAN_SPEED else 0f // target velocity: full speed held, 0 when released
    val tvy = if (held) dy / len * PAN_SPEED else 0f
    val rate = if (held) PAN_ACCEL_RATE else PAN_FRICTION_RATE
    velX = approach(velX, tvx, dt, rate)
    velY = approach(velY, tvy, dt, rate)
    if (!held) { // truncate toward zero → sub-1-px/s tail snaps to a dead stop (no tremor)
      velX = if (velX >= 0f) floor(velX) else ceil(velX)
      velY = if (velY >= 0f) floor(velY) else ceil(velY)
    }
    if (velX != 0f || velY != 0f) camera.pan(velX * dt, velY * dt)

    // Q/E zoom about the screen centre (continuous while held), alongside WASD pan.
    if (!suppressed()) {
      var zf = 0f
      if (GLFW.GLFW_KEY_E in keys) zf += 1f
      if (GLFW.GLFW_KEY_Q in keys) zf -= 1f
      if (zf != 0f)
          camera.zoomAt(
              width() / 2f, height() / 2f, Math.exp((zf * ZOOM_KEY_RATE * dt).toDouble()).toFloat())
    }
  }

  private companion object {
    const val PAN_SPEED = 900f // max keyboard pan speed, screen-space px/s
    const val PAN_ACCEL_RATE = 12f // velocity ease rate while held (ramp-up)
    const val PAN_FRICTION_RATE = 9f // velocity ease rate toward 0 once released (glide)
    const val ZOOM_KEY_RATE = 2.2f // keyboard zoom rate (E in / Q out): e^(rate·dt) per frame
    val PAN_KEYS =
        setOf(
            GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_D,
            GLFW.GLFW_KEY_Q, GLFW.GLFW_KEY_E, // Q/E zoom about the screen centre, alongside WASD pan
        )
  }
}
