package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.metrics.SpellMetrics
import com.dzero.lethe.spell.runtime.Drift
import java.util.Locale
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.network.chat.Component

/**
 * Live spell-metrics readout (editor subtask 2): a compact bottom-right list of ξ / φ / drift / mana,
 * each value tinted by what it means (φ and drift by the drift-severity band, mana by affordability,
 * ξ by a soft complexity grade).
 *
 * Pure draw over a metrics snapshot the screen owns and recomputes on each tree edit
 * ([SpellEditorScreen.revalidate]). [metrics] is null while the spell is incomplete/invalid → dashes.
 * [manaDynamic] flags that some magnitude is only known at cast time (SpellMetrics prices it from a
 * nominal estimate), so the mana is approximate, rendered "~N / max". φ and P(drift) are derived here
 * so the display formulas live in one place.
 */
object MetricsPanel {

  private const val ROW = 11
  private const val PAD = 5
  private const val LABEL_X = 6 // label inset from the panel's left
  private const val W = 116
  private const val H = PAD * 2 + ROW * 4

  private val BG = EditorTheme.OVERLAY_BG
  private val BORDER = EditorTheme.METRIC_BORDER
  private val LABEL = EditorTheme.METRIC_LABEL // muted ink for the static labels
  private val DASH = EditorTheme.METRIC_DASH // dimmer still for the "—" placeholder
  private val PENDING = EditorTheme.METRIC_PENDING // grey — last valid values, awaiting a clean compile

  fun draw(
      g: GuiGraphicsExtractor,
      screenW: Int,
      screenH: Int,
      metrics: SpellMetrics.Metrics?,
      theta: Double,
      maxMana: Double,
      manaDynamic: Boolean,
      pending: Boolean,
  ) {
    val x = screenW - W - PAD
    val y = screenH - H - PAD

    g.fill(x, y, x + W, y + H, BG)
    g.outline(x, y, W, H, BORDER) // outline is (x,y,width,height), fill is (x1,y1,x2,y2)

    val phi = metrics?.harmony(theta)
    val pDrift = phi?.let { SpellMetrics.driftProbability(it) }
    val tier = phi?.let { Drift.tierFor(it) }
    val mana = metrics?.totalMana

    var row = y + PAD
    line(g, x, row, "ξ", fmt(metrics?.xi), xiColor(metrics?.xi), pending); row += ROW
    line(g, x, row, "φ", fmtPhi(phi), tierColor(tier), pending); row += ROW
    line(g, x, row, "drift", if (pDrift == null) "—" else "${(pDrift * 100.0).toInt()}%", tierColor(tier), pending); row += ROW
    line(g, x, row, "mana", manaText(mana, maxMana, manaDynamic), manaColor(mana, maxMana), pending)
  }

  // Label flush-left, value flush-right within the panel. While [pending] the value keeps its number
  // but greys out, signalling it's the last valid reading awaiting a clean compile.
  private fun line(
      g: GuiGraphicsExtractor,
      x: Int,
      y: Int,
      label: String,
      value: String,
      col: Int,
      pending: Boolean,
  ) {
    g.textRenderer().accept(TextAlignment.LEFT, x + LABEL_X, y, Component.literal(label).withColor(LABEL))
    val vcol = if (pending) PENDING else if (value == "—") DASH else col
    g.textRenderer()
        .accept(TextAlignment.RIGHT, x + W - LABEL_X, y, Component.literal(value).withColor(vcol))
  }

  private fun manaText(mana: Double?, maxMana: Double, dynamic: Boolean): String {
    if (mana == null) return "—"
    val prefix = if (dynamic) "~" else "" // "~": some magnitude is a cast-time estimate, not exact
    return "$prefix${fmt0(mana)} / ${fmt0(maxMana)}"
  }

  // ROOT locale so decimals use a dot regardless of the client's system locale.
  private fun fmt(v: Double?): String = if (v == null) "—" else String.format(Locale.ROOT, "%.2f", v)

  private fun fmt0(v: Double): String = String.format(Locale.ROOT, "%.0f", v)

  // φ = θ/ξ is +∞ when ξ = 0 (no real structure → nothing can drift).
  private fun fmtPhi(v: Double?): String =
      when {
        v == null -> "—"
        v.isInfinite() -> "∞"
        else -> String.format(Locale.ROOT, "%.2f", v)
      }

  // φ / drift share the drift-severity axis: high φ → stable, low φ → severe drift.
  private fun tierColor(tier: Drift.Tier?): Int =
      when (tier) {
        null -> DASH
        Drift.Tier.NONE -> EditorTheme.METRIC_CALM // calm blue — no drift (ξ = 0)
        Drift.Tier.MINOR -> EditorTheme.METRIC_GOOD // jade
        Drift.Tier.MODERATE -> EditorTheme.METRIC_CAUTION // amber
        Drift.Tier.SEVERE -> EditorTheme.METRIC_BAD // red
      }

  // Affordable (lower bound within the pool) reads green; exceeding it reads red.
  private fun manaColor(mana: Double?, maxMana: Double): Int =
      when {
        mana == null -> DASH
        mana > maxMana -> EditorTheme.METRIC_BAD // red — over the pool
        else -> EditorTheme.METRIC_GOOD // jade — affordable
      }

  // Soft complexity grade — cool when trivial, warming as structure piles up. Thresholds are
  // placeholder (pre-rebalance), just enough that the value reads as "growing".
  private fun xiColor(xi: Double?): Int =
      when {
        xi == null -> DASH
        xi < 6.0 -> EditorTheme.METRIC_CALM // blue — trivial
        xi < 15.0 -> EditorTheme.METRIC_VALUE // bright ink
        xi < 30.0 -> EditorTheme.METRIC_CAUTION // amber
        else -> EditorTheme.METRIC_BAD // red — heavy
      }
}
