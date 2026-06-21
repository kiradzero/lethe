package com.dzero.lethe.spell.mana

/**
 * Walks the §5 fallback ladder (docs/mana-economy.md): given a [CostClass] cost and the ichor
 * [balances] on hand, decides which factions pay and how much of each is drained. Pure math — no MC
 * imports, read directly by the headless JUnit proofs. Efficiencies come from [ManaLattice].
 *
 * The ladder per cost-class:
 * - **EFFECT** spends purest-first to reward aspect mana: `aspect → school → CHAOS`
 *   (the preferred aspect's [Faction.lineage]).
 * - **FUNCTIONAL** spends Chaos-first to *conserve* aspect mana for effects: `CHAOS → school → aspect`
 *   (that lineage reversed). Functional glyphs are untagged, so this collapses to `[CHAOS]`.
 *
 * CHAOS is the bottomless final rung: it always absorbs whatever the finite rungs above couldn't
 * cover, so [Resolution] never "fails" — the shortfall surfaces downstream as blood payment in
 * `ManaPool.charge`. "Never a wall, only an efficiency gradient."
 *
 * Stage 1 note: the personal pool is Chaos-only, so [balances] is empty in practice and every resolve
 * returns a single Chaos [Draw]. The cascade exists so Stage 3 portable storage drops in unchanged.
 */
object SourceResolver {

  /** [drained] μ of [faction] ichor spent on this cost (`nominal / efficiency`). */
  data class Draw(val faction: Faction, val drained: Double)

  /** The full set of draws satisfying one cost, purest-/Chaos-first per cost-class. */
  data class Resolution(val draws: List<Draw>) {
    val totalDrained: Double
      get() = draws.sumOf { it.drained }
  }

  /**
   * Resolve a [nominal] cost of class [costClass] (effect glyphs carry [preferredAspect]) against the
   * ichor [balances] on hand. Returns the per-faction draws down the ladder; CHAOS absorbs any remainder.
   */
  fun resolve(
      costClass: CostClass,
      preferredAspect: Faction?,
      nominal: Double,
      balances: Map<Faction, Double> = emptyMap(),
  ): Resolution {
    if (!nominal.isFinite() || nominal <= 0.0) return Resolution(emptyList())

    val ladder =
        when (costClass) {
          CostClass.EFFECT -> (preferredAspect ?: Faction.CHAOS).lineage()
          // Chaos-first: spend the dilute hub before touching purer reserves.
          CostClass.FUNCTIONAL -> (preferredAspect ?: Faction.CHAOS).lineage().reversed()
        }

    val draws = ArrayList<Draw>(ladder.size)
    var remaining = nominal // nominal cost still to cover
    for ((i, faction) in ladder.withIndex()) {
      if (remaining <= 1e-9) break
      val eff = ManaLattice.efficiency(costClass, faction)
      val isLast = i == ladder.lastIndex
      if (faction == Faction.CHAOS || isLast) {
        // Bottomless rung: cover the whole remainder regardless of balance.
        draws.add(Draw(faction, remaining / eff))
        remaining = 0.0
        break
      }
      val avail = balances[faction] ?: 0.0
      if (avail <= 1e-9) continue
      val covers = avail * eff // nominal this rung's balance can satisfy
      if (covers >= remaining) {
        draws.add(Draw(faction, remaining / eff))
        remaining = 0.0
        break
      }
      draws.add(Draw(faction, avail))
      remaining -= covers
    }
    return Resolution(draws)
  }
}
