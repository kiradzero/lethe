package com.dzero.lethe.spell.runtime

import net.minecraft.util.RandomSource

// Physical interruption of a multi-tick cast: damage taken while a segment is parked can disrupt the
// resuming spell. The caller (SigilRuntime) maintains a disruption *pressure* that climbs with damage
// taken and decays while undamaged; this object turns a given pressure into an outcome — the pressure
// is both the chance the cast is interrupted this sample and the selector for the severity rung.
//
// Orthogonal to φ-drift (Drift): φ-drift is "the spell is over your head"; interruption is "you keep
// getting hit mid-cast". Pure over (pressure, rng) so the server stays authoritative/deterministic.
object Interruption {

  // DRIFT/DEBUFF carry a magnitude factor (applied via Drift.scaled); TERMINATE drops the remaining
  // steps. NONE = the roll didn't fire (low pressure usually shrugs off).
  enum class Kind {
    NONE,
    DRIFT,
    DEBUFF,
    TERMINATE,
  }

  data class Result(val kind: Kind, val magnitudeFactor: Double)

  // Severity thresholds on the pressure (placeholder, tuned in playtest). A fired interruption below
  // DEBUFF_PRESSURE only wobbles magnitudes; up to TERMINATE_PRESSURE it also debuffs the caster; at/
  // above it the cast breaks.
  private const val DEBUFF_PRESSURE = 0.25
  private const val TERMINATE_PRESSURE = 0.5

  // Magnitude retained by the resuming segment per rung (placeholder). Timing is left untouched —
  // Drift.scaled bends magnitudes only.
  private const val DRIFT_FACTOR = 0.7
  private const val DEBUFF_FACTOR = 0.5

  // [pressure] (0..1) is used directly as the probability the cast is interrupted this sample; its
  // magnitude then selects the rung. Accumulation already makes light damage cheap, so no extra curve.
  fun roll(pressure: Double, rng: RandomSource): Result {
    val p = pressure.coerceIn(0.0, 1.0)
    if (p <= 0.0 || rng.nextDouble() >= p) return Result(Kind.NONE, 1.0)
    return when {
      p >= TERMINATE_PRESSURE -> Result(Kind.TERMINATE, 0.0)
      p >= DEBUFF_PRESSURE -> Result(Kind.DEBUFF, DEBUFF_FACTOR)
      else -> Result(Kind.DRIFT, DRIFT_FACTOR)
    }
  }
}
