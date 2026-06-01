package com.dzero.lethe.spell.runtime

// Plain-text formatting of a cast outcome, shared by /cast and the focus item.
// Presentation-neutral (returns String); callers wrap it in a Component and route
// success vs failure as they see fit.
object CastFeedback {

  fun notEnoughMana(r: SpellCaster.Report.NotEnoughMana): String =
      "Not enough mana: have %.1f, need %.1f".format(r.have, r.need)

  fun report(r: SpellCaster.Report.Done): String = buildString {
    val phiStr = if (r.phi.isInfinite()) "∞" else "%.3f".format(r.phi)
    when (val rt = r.runtime) {
      is SigilRuntime.CastResult.Cast -> appendLine("Cast.")
      is SigilRuntime.CastResult.Suppressed -> appendLine("Suppressed: ${rt.reason}")
    }
    appendLine(
        "μ: %.1f spent, %.1f left   ξ: %.3f   φ: %s"
            .format(r.manaSpent, r.manaLeft, r.metrics.xi, phiStr)
    )
    append("drift: %.1f%% → %s".format(r.driftProbability * 100.0, driftLabel(r)))
  }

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
