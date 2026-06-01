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

  fun toWorldX(sx: Float): Float = (sx - panX) / scale

  fun toWorldY(sy: Float): Float = (sy - panY) / scale

  fun toScreenX(wx: Float): Float = wx * scale + panX

  fun toScreenY(wy: Float): Float = wy * scale + panY

  /** Zoom by [factor] keeping the world point under (sx,sy) fixed on screen. */
  fun zoomAt(sx: Float, sy: Float, factor: Float) {
    val wx = toWorldX(sx)
    val wy = toWorldY(sy)
    scale = (scale * factor).coerceIn(MIN, MAX)
    panX = sx - wx * scale
    panY = sy - wy * scale
  }

  fun pan(dx: Float, dy: Float) {
    panX += dx
    panY += dy
  }

  /** Restore a saved view (draft persistence, item 5). */
  fun restore(panX: Float, panY: Float, scale: Float) {
    this.panX = panX
    this.panY = panY
    this.scale = scale.coerceIn(MIN, MAX)
  }

  companion object {
    private const val MIN = 0.3f
    private const val MAX = 8f
  }
}
