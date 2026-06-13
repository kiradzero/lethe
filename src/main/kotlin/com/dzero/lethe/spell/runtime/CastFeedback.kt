package com.dzero.lethe.spell.runtime

import com.dzero.lethe.spell.metrics.SpellMetrics

// Plain-text formatting of a cast outcome, shared by /cast and the focus item. Built when the WHOLE
// cast finishes (SpellCaster.onComplete), so μ/blood/peak-rate cover delayed and staggered tails too.
// Presentation-neutral (returns String); callers wrap it in a Component.
object CastFeedback {

  fun report(r: SpellCaster.Report.Done): String = buildString {
    when (val rt = r.runtime) {
      is SigilRuntime.CastResult.Cast -> appendLine("Cast.")
      is SigilRuntime.CastResult.Suppressed -> appendLine("Suppressed: ${rt.reason}")
    }
    val phiStr = if (r.phi.isInfinite()) "∞" else "%.2f".format(r.phi)
    val band = SpellMetrics.bandFor(r.phi).name.lowercase()
    appendLine(
        "ξ %.3f   φ %s (%s)   drift %.1f%% → %s"
            .format(r.metrics.xi, phiStr, band, r.driftProbability * 100.0, driftLabel(r))
    )
    val blood = if (r.blood > 0.0) " · %.1f blood".format(r.blood) else ""
    appendLine("μ %.1f spent%s · %.1f left".format(r.manaSpent, blood, r.manaLeft))
    append(rateLine(r))
  }

  // Whole-cast peak μ/tick vs the cap; a peak above the cap means overdraw strains fired (one per
  // over-cap burst). This is the honest peak — an instant effect after a delay is its own 1-tick burst.
  private fun rateLine(r: SpellCaster.Report.Done): String =
      if (r.peakRate > r.manaCap)
          "rate peak %.2f/t > %.2f cap — strained ×%d".format(r.peakRate, r.manaCap, r.strains)
      else "rate peak %.2f/t / %.2f cap".format(r.peakRate, r.manaCap)

  private fun driftLabel(r: SpellCaster.Report.Done): String =
      when (r.driftTier) {
        Drift.Tier.NONE -> "none"
        Drift.Tier.MINOR -> "minor (magnitude shift)"
        Drift.Tier.MODERATE ->
            if (r.misfired) "moderate (misfired)" else "moderate (magnitude shift)"
        Drift.Tier.SEVERE ->
            if (r.misfired) "severe (misfired + backlash)"
            else "severe (magnitude shift + backlash)"
      }
}
