package com.dzero.lethe.client.editor

/**
 * Pan + zoom view transform for the editor canvas (T3.2a). [EditorLayout] positions are *world*
 * coords; this maps world↔screen. Scroll zooms about the cursor; middle-drag pans. Default (scale
 * 1, pan 0) is the identity, so the editor opens exactly as before.
 */
class Camera {
  var scale = 1f
    private set

  var panX = 0f
    private set

  var panY = 0f
    private set

  // Auto-recenter / smooth-zoom targets (S2/S4): pan & scale ease toward these each [update]; equal to
  // current when idle (no-op).
  private var targetPanX = 0f
  private var targetPanY = 0f
  private var targetScale = 1f

  // Zoom anchor (S4): the world point + screen point to keep fixed while scale eases to targetScale.
  private var zWx = 0f
  private var zWy = 0f
  private var zSx = 0f
  private var zSy = 0f

  fun toWorldX(sx: Float): Float = (sx - panX) / scale

  fun toWorldY(sy: Float): Float = (sy - panY) / scale

  fun toScreenX(wx: Float): Float = wx * scale + panX

  fun toScreenY(wy: Float): Float = wy * scale + panY

  /** Zoom by [factor] keeping the world point under (sx,sy) fixed on screen. */
  /** Smooth zoom (S4): set the target scale and remember the cursor's world point as the zoom anchor;
   *  [update] eases scale and derives pan from the anchor each frame so the point stays fixed. */
  fun zoomAt(sx: Float, sy: Float, factor: Float) {
    zWx = toWorldX(sx)
    zWy = toWorldY(sy)
    zSx = sx
    zSy = sy
    targetScale = (targetScale * factor).coerceIn(MIN, MAX)
  }

  fun pan(dx: Float, dy: Float) {
    panX += dx
    panY += dy
    syncTarget()   // manual pan cancels any in-flight auto-recenter
  }

  /**
   * Ease scale & pan toward their targets (S2/S4). While scale is mid-ease, pan is *derived* from the
   * zoom anchor at the current scale (not eased on its own rate) so the anchored world point stays fixed —
   * easing the two independently would scale about the origin until pan caught up. Otherwise pan eases
   * toward the auto-recenter target.
   */
  fun update(dt: Float) {
    if (kotlin.math.abs(scale - targetScale) > 1e-4f) {
      scale = approach(scale, targetScale, dt, ZOOM_RATE)
      panX = zSx - zWx * scale
      panY = zSy - zWy * scale
      targetPanX = panX   // keep the recenter target synced so pan doesn't jump when the zoom ends
      targetPanY = panY
    } else {
      scale = targetScale
      panX = approach(panX, targetPanX, dt, PAN_RATE)
      panY = approach(panY, targetPanY, dt, PAN_RATE)
    }
  }

  /** Set the auto-recenter target so world ([wx],[wy]) eases to screen ([sx],[sy]) at the current zoom. */
  fun centerOn(wx: Float, wy: Float, sx: Float, sy: Float) {
    targetPanX = sx - wx * scale
    targetPanY = sy - wy * scale
  }

  private fun syncTarget() {
    targetPanX = panX
    targetPanY = panY
    targetScale = scale
  }

  /**
   * Wobble strength for this zoom (S1): linear in [scale], clamped to [0,1]. 0 below [WOBBLE_LO] (the
   * editor draws clean bare polylines — no [com.dzero.lethe.client.render.Zappy.makeZappy] subdivision,
   * the resource win), ramping to full wobble by [WOBBLE_HI]. Wobble is unnoticeable when zoomed out.
   */
  fun wobble(): Float = ((scale - WOBBLE_LO) / (WOBBLE_HI - WOBBLE_LO)).coerceIn(0f, 1f)

  /** Restore a saved view (draft persistence, item 5). */
  fun restore(panX: Float, panY: Float, scale: Float) {
    this.panX = panX
    this.panY = panY
    this.scale = scale.coerceIn(MIN, MAX)
    syncTarget()
  }

  companion object {
    private const val MIN = 0.3f
    private const val MAX = 8f
    private const val PAN_RATE = 10f   // auto-recenter ease rate (~0.25 s settle)
    private const val ZOOM_RATE = 14f  // smooth-zoom ease rate (~0.2 s)
    private const val WOBBLE_LO = 1f   // still at/below the default view
    private const val WOBBLE_HI = 3f   // full wobble by the time the drawing grid appears (= GridRenderer.ZOOM_MIN)
  }
}
