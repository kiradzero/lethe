package com.dzero.lethe.spell.runtime

// Plain-text formatting of a cast outcome, shared by /cast and the focus item. Built when the WHOLE
// cast finishes (SpellCaster.onComplete), so μ/blood/peak-rate cover delayed and staggered tails too.
// Presentation-neutral (returns String); callers wrap it in a Component.
object CastFeedback {

  fun report(r: SpellCaster.Report.Done): String = buildString {
    when (val rt = r.runtime) {
      is SigilRuntime.CastResult.Cast -> appendLine("Cast.")
      is SigilRuntime.CastResult.Suppressed -> appendLine("Suppressed: ${rt.reason}")
    }
    val blood = if (r.blood > 0.0) " · %.1f blood".format(r.blood) else ""
    appendLine("μ %.1f spent%s · %.1f left".format(r.manaSpent, blood, r.manaLeft))
    append(rateLine(r))
  }

  // Whole-cast peak throughput vs the cap. A peak above the cap means the channel was overdrawn — drift
  // and strain (OverdrawDebuff) fired on the over-cap ticks; below it the cast ran clean.
  private fun rateLine(r: SpellCaster.Report.Done): String {
    val pressurePct = r.peakPressure * 100.0
    return if (r.peakRate > r.manaCap)
        "rate peak %.2f/t > %.2f cap (%.0f%%) — strained ×%d, drifted ×%d"
            .format(r.peakRate, r.manaCap, pressurePct, r.strains, r.drifts)
    else "rate peak %.2f/t / %.2f cap (%.0f%%)".format(r.peakRate, r.manaCap, pressurePct)
  }
}
