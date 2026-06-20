package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.metrics.SpellMetrics
import com.dzero.lethe.spell.metrics.SpellMetrics.ManaProfile
import java.util.Locale
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.network.chat.Component

/**
 * Live spell-metrics readout (throughput model): a compact bottom-right list of rate / drift / mana,
 * each value tinted by what it means (rate + drift by throughput pressure, mana by affordability). The
 * "rate" row is the single-target throughput against the μ/tick cap (the channel headroom); pushing it
 * over the cap warms the rate/drift rows toward red — the editor's tachometer estimate. Real pressure is
 * a runtime fact (target count, live magnitudes), so this is a single-target nominal.
 *
 * Pure draw over a metrics snapshot the screen owns and recomputes on each tree edit
 * ([SpellEditorScreen.revalidate]). [metrics] is null while the spell is incomplete/invalid → dashes.
 * [manaDynamic] flags that some magnitude is only known at cast time (priced from a nominal estimate),
 * so the mana is approximate, rendered "~N". A PER_TARGET spell shows its per-target μ rate ("8 +4/t").
 * A macro ([calcOnly]) is a value function, not a cast → only its calc (functional) μ is meaningful.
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
      maxMana: Double,
      maxRate: Double,
      manaDynamic: Boolean,
      pending: Boolean,
      calcOnly: Boolean = false,
  ) {
    val rows = if (calcOnly) 1 else 3
    val panelH = PAD * 2 + ROW * rows
    val x = screenW - W - PAD
    val y = screenH - panelH - PAD

    g.fill(x, y, x + W, y + panelH, BG)
    g.outline(x, y, W, panelH, BORDER) // outline is (x,y,width,height), fill is (x1,y1,x2,y2)

    var row = y + PAD

    // A macro: only its calc (functional/perCast) μ is meaningful — rate/drift/cast-mana are spell-cast
    // concepts, so the panel shrinks to the single calc row.
    if (calcOnly) {
      line(g, x, row, "calc", manaFmt(metrics?.mana?.perCast), EditorTheme.METRIC_VALUE, pending)
      return
    }

    val nominal = metrics?.mana?.nominal()
    val pressure = nominal?.let { SpellMetrics.pressure(it, maxRate) }
    val pCol = pressureColor(pressure)

    line(g, x, row, "rate", rateText(nominal, maxRate), pCol, pending); row += ROW
    line(g, x, row, "drift", driftText(pressure), pCol, pending); row += ROW
    val (mt, mc) = manaText(metrics?.mana, maxMana, maxRate, manaDynamic)
    line(g, x, row, "mana", mt, mc, pending)
  }

  // Single-target throughput vs the μ/tick cap: "12 / 10/t". The real per-cast draw scales with target
  // count (a runtime fact), so this is the one-target floor.
  private fun rateText(nominal: Double?, maxRate: Double): String =
      if (nominal == null) "—" else "${fmtRate(nominal)} / ${fmt0(maxRate)}/t"

  // Estimated P(drift) at the single-target pressure: "0%" with headroom, climbing as it nears/passes cap.
  private fun driftText(pressure: Double?): String =
      if (pressure == null) "—" else "${(SpellMetrics.driftChance(pressure) * 100.0).toInt()}%"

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

  private fun manaFmt(v: Double?): String = if (v == null) "—" else fmtRate(v)

  private fun fmt0(v: Double): String = String.format(Locale.ROOT, "%.0f", v)

  // Throughput pressure (single-target estimate) → headroom grade: calm with room, warming to red as it
  // crosses the cap. Mirrors the runtime drift/overdraw curve so the editor previews the redline.
  private fun pressureColor(pressure: Double?): Int =
      when {
        pressure == null -> DASH
        pressure.isInfinite() -> EditorTheme.METRIC_BAD
        pressure < SpellMetrics.Tuning.DRIFT_ONSET -> EditorTheme.METRIC_CALM // headroom — no drift
        pressure < 1.0 -> EditorTheme.METRIC_CAUTION // amber — drifting, under the cap
        else -> EditorTheme.METRIC_BAD // red — over the redline
      }
}
