package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.mana.CostClass
import com.dzero.lethe.spell.mana.Faction
import com.dzero.lethe.spell.mana.ManaLattice
import com.dzero.lethe.spell.metrics.MetricsWave
import com.dzero.lethe.spell.metrics.SpellMetrics
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.network.chat.Component

/**
 * The metrics oscilloscope (throughput model): a bottom-right panel drawing the spell's per-tick mana
 * demand as a band of two sines against the caster's throughput cap (a third, red, reference sine). Phase
 * encodes everything (see [com.dzero.lethe.spell.metrics.MetricsWave]):
 * - **cap** (red) — the `MANA_RATE` ceiling, the reference at phase 0.
 * - **demand band** (purple min ↔ black max) — its spread ([WaveModel.phaseWidth]) is cast-time
 *   uncertainty (collapses to one line when demand is fully known); its divergence from the cap
 *   ([WaveModel.phaseCenter]) grows toward a quarter-turn (cosine) as demand overruns the cap = drift.
 *
 * The pink fill between the band edges is the literal "how far over" area. The waves scroll with [t]. A
 * null [model] (incomplete/invalid spell) draws only the calm cap sine; [pending] dims everything (last
 * valid reading awaiting a clean compile). Pure draw over a snapshot the screen owns.
 */
object MetricsPanel {

  private const val W = 150
  private const val H = 50
  private const val PAD = 5
  private const val INSET = 4 // plot margin inside the box
  private const val CYCLES = 2.5 // periods shown across the panel width
  private const val SCROLL = 1.4 // phase scrolled per second
  private const val BREATHE = 4f // seconds for one μ → premium → μ divergence sweep
  private const val SAMPLES = 72

  private val BG = EditorTheme.OVERLAY_BG
  private val BORDER = EditorTheme.METRIC_BORDER

  fun draw(
      g: GuiGraphicsExtractor,
      screenW: Int,
      screenH: Int,
      metrics: SpellMetrics.Metrics?,
      cap: Double,
      t: Float,
      pending: Boolean,
  ) {
    val u = metrics?.uncertainties ?: 0
    val cyclePhase = ((t / BREATHE) % 1f).toDouble()
    val model = MetricsWave.model(metrics?.mana?.perCast, metrics?.mana?.perTarget, cap, u, cyclePhase)

    val x = screenW - W - PAD
    val y = screenH - H - PAD
    g.fill(x, y, x + W, y + H, BG)
    g.outline(x, y, W, H, BORDER) // outline is (x,y,w,h), fill is (x1,y1,x2,y2)

    drawDebug(g, x, y, metrics, cap, u) // TEMP: numeric cross-check vs the cast-time chat debug

    val px0 = (x + INSET).toFloat()
    val px1 = (x + W - INSET).toFloat()
    val midY = y + H / 2f
    val amp = H / 2f - INSET - 1f
    val span = CYCLES * 2.0 * PI
    val scroll = t * SCROLL

    val dim = if (pending) 0.5f else 1f
    val capCol = argbMul(EditorTheme.WAVE_CAP, dim)
    val capPts = curve(px0, px1, midY, amp, span, scroll, 0.0)

    // No valid metrics: just the calm cap line (no demand to show).
    if (model == null) {
      EditorRenderer.overlayPolyline(g, capPts, capCol)
      return
    }

    val minPts = curve(px0, px1, midY, amp, span, scroll, model.minPhase) // purple, lower-spend edge
    val maxPts = curve(px0, px1, midY, amp, span, scroll, model.maxPhase) // black, upper-spend edge

    // Pink fills the band interior (min↔max) as a smooth ribbon — its width is cast-time uncertainty
    // (per-target cost that can't be pinned), zero for a fully-determined spell. The whole band breathes
    // together in phase as the spend sweeps μ→premium (how far the demand diverges from the cap).
    EditorRenderer.overlayRibbon(g, minPts, maxPts, argbMul(EditorTheme.WAVE_FILL, dim))
    EditorRenderer.overlayPolyline(g, maxPts, argbMul(EditorTheme.WAVE_MAX, dim))
    EditorRenderer.overlayPolyline(g, minPts, argbMul(EditorTheme.WAVE_MIN, dim))
    // Cap drawn last so the reference stays readable through the band.
    EditorRenderer.overlayPolyline(g, capPts, capCol)
  }

  // Polyline (x0,y0,x1,y1,…) of one sine sampled across [px0,px1]; [phaseOff] shifts it relative to cap.
  private fun curve(
      px0: Float,
      px1: Float,
      midY: Float,
      amp: Float,
      span: Double,
      scroll: Double,
      phaseOff: Double,
  ): FloatArray {
    val pts = FloatArray(SAMPLES * 2)
    for (i in 0 until SAMPLES) {
      val f = i / (SAMPLES - 1f)
      val phase = f * span + scroll + phaseOff
      pts[i * 2] = px0 + (px1 - px0) * f
      pts[i * 2 + 1] = midY - amp * sin(phase).toFloat()
    }
    return pts
  }

  // TEMP diagnostic: raw editor μ, the same with the Stage-1 EFFECT premium folded into perTarget (what
  // the runtime actually charges), cap, premium pressure, and the uncertainty count. Two lines above the
  // box, for cross-checking against the cast-time chat debug. Remove once the wave is confirmed.
  private fun drawDebug(
      g: GuiGraphicsExtractor,
      x: Int,
      y: Int,
      metrics: SpellMetrics.Metrics?,
      cap: Double,
      u: Int,
  ) {
    val m = metrics?.mana
    val effChaos = ManaLattice.efficiency(CostClass.EFFECT, Faction.CHAOS) // ≈0.125 → ×8 premium
    val raw = m?.nominal()
    val prem = m?.let { it.perCast + it.perTarget / effChaos }
    val pPress = prem?.let { if (cap > 0.0) it / cap else Double.POSITIVE_INFINITY }
    val l1 = "μ ${fmt(raw)}  prem ${fmt(prem)}"
    val l2 = "cap ${fmt(cap)}  p ${fmt(pPress)}  u $u"
    val col = EditorTheme.METRIC_LABEL
    g.textRenderer().accept(TextAlignment.LEFT, x, y - 20, Component.literal(l1).withColor(col))
    g.textRenderer().accept(TextAlignment.LEFT, x, y - 10, Component.literal(l2).withColor(col))
  }

  private fun fmt(v: Double?): String =
      if (v == null) "—" else if (v.isInfinite()) "∞" else String.format(Locale.ROOT, "%.1f", v)

  private fun argbMul(color: Int, m: Float): Int {
    if (m >= 0.999f) return color
    val a = (((color ushr 24) and 0xFF) * m).toInt().coerceIn(0, 255)
    return (a shl 24) or (color and 0x00FFFFFF)
  }
}
