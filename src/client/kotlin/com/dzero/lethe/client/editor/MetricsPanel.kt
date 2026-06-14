package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.metrics.SpellMetrics
import com.dzero.lethe.spell.metrics.SpellMetrics.DriftBand
import com.dzero.lethe.spell.metrics.SpellMetrics.ManaProfile
import com.dzero.lethe.spell.runtime.Drift
import java.util.Locale
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.network.chat.Component

/**
 * Live spell-metrics readout (editor subtask 2): a compact bottom-right list of ξ / φ / drift / mana,
 * each value tinted by what it means (φ and drift by the consonance band, mana by affordability, ξ by a
 * soft complexity grade). The drift row carries the §6 musical band name (unison…dissonance).
 *
 * Pure draw over a metrics snapshot the screen owns and recomputes on each tree edit
 * ([SpellEditorScreen.revalidate]). [metrics] is null while the spell is incomplete/invalid → dashes.
 * [manaDynamic] flags that some magnitude is only known at cast time (SpellMetrics prices it from a
 * nominal estimate), so the mana is approximate, rendered "~N". A PER_TARGET spell shows its per-target
 * μ rate ("8 +4/t") since the real target count is only known at cast (rev 2: metered at runtime).
 */
object MetricsPanel {

  private const val ROW = 11
  private const val PAD = 5
  private const val LABEL_X = 6 // label inset from the panel's left
  private const val W = 116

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
      maxRate: Double,
      manaDynamic: Boolean,
      pending: Boolean,
      xiOnly: Boolean = false,
  ) {
    // A macro is a value function, not a cast: only ξ (structural complexity) is meaningful — φ/drift/
    // mana are spell-cast concepts, so they're dropped and the panel shrinks to the single ξ row.
    val rows = if (xiOnly) 1 else 4
    val panelH = PAD * 2 + ROW * rows
    val x = screenW - W - PAD
    val y = screenH - panelH - PAD

    g.fill(x, y, x + W, y + panelH, BG)
    g.outline(x, y, W, panelH, BORDER) // outline is (x,y,width,height), fill is (x1,y1,x2,y2)

    var row = y + PAD
    line(g, x, row, "ξ", fmt(metrics?.xi), xiColor(metrics?.xi), pending); row += ROW
    if (xiOnly) return

    val phi = metrics?.harmony(theta)
    val band = phi?.let { SpellMetrics.bandFor(it) }
    val pDrift = phi?.let { SpellMetrics.driftProbability(it) }
    val tier = phi?.let { Drift.tierFor(it) }

    line(g, x, row, "φ", fmtPhi(phi), tierColor(tier), pending); row += ROW
    line(g, x, row, "drift", driftText(pDrift, band), tierColor(tier), pending); row += ROW
    val (mt, mc) = manaText(metrics?.mana, maxMana, maxRate, manaDynamic)
    line(g, x, row, "mana", mt, mc, pending)
  }

  // Drift probability with the musical band name appended (the §6 consonance readout): "12% consonance".
  private fun driftText(pDrift: Double?, band: DriftBand?): String =
      if (pDrift == null || band == null) "—" else "${(pDrift * 100.0).toInt()}% ${bandName(band)}"

  private fun bandName(band: DriftBand): String =
      when (band) {
        DriftBand.UNISON -> "unison"
        DriftBand.CONSONANCE -> "consonance"
        DriftBand.THIRD -> "tension"
        DriftBand.TRITONE -> "tritone"
        DriftBand.DISSONANCE -> "dissonance"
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

  // SELF spell → a single total against the pool ("12 / 100", affordability-tinted). PER_TARGET → the
  // per-cast base plus a per-target rate ("8 +4/t"). Tinted BAD on a statically-certain overdraw: a
  // single-tick (instant) burst — SELF total, or one PER_TARGET charge — already exceeds the μ/tick cap.
  // A stagger amortises over its period (gentler) and multi-target totals are a cast-time fact, so only
  // the certain instant case warns here.
  private fun manaText(
      cost: ManaProfile?,
      maxMana: Double,
      maxRate: Double,
      dynamic: Boolean,
  ): Pair<String, Int> {
    if (cost == null) return "—" to DASH
    val prefix = if (dynamic) "~" else "" // "~": some magnitude is a cast-time estimate, not exact
    return when (cost.scope) {
      ManaProfile.Scope.SELF -> {
        val total = cost.nominal()
        val strained = total > maxMana || total > maxRate
        "$prefix${fmt0(total)} / ${fmt0(maxMana)}" to
            if (strained) EditorTheme.METRIC_BAD else EditorTheme.METRIC_GOOD
      }
      ManaProfile.Scope.PER_TARGET -> {
        val base = if (cost.perCast > 0.0) "$prefix${fmt0(cost.perCast)} " else ""
        val strained = (cost.perCast + cost.perTarget) > maxRate
        "$base+${fmtRate(cost.perTarget)}/t" to
            if (strained) EditorTheme.METRIC_BAD else EditorTheme.METRIC_VALUE
      }
    }
  }

  // μ rate with trailing zeros trimmed: 3 not 3.00, 1.5 not 1.50.
  private fun fmtRate(v: Double): String =
      String.format(Locale.ROOT, "%.2f", v).trimEnd('0').trimEnd('.')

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
