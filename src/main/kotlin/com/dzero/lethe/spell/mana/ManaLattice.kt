package com.dzero.lethe.spell.mana

import com.dzero.lethe.config.LetheTunables
import kotlin.math.pow

/**
 * Pure mana-economy math over the [Faction] lattice (docs/mana-economy.md §4–5). No MC imports — read
 * directly by the headless JUnit proofs. All coefficients come from [LetheTunables].
 *
 * Two ideas live here:
 * - **Spend efficiency** ([drain]): how far a given ichor goes paying a [CostClass] cost. EFFECT cost
 *   rewards purity (aspect 1:1, Chaos the premium floor); FUNCTIONAL cost pins Chaos at 1:1 so overhead
 *   always bites, with purer ichor merely cheaper (but the resolver conserves it — see SourceResolver).
 * - **Conversion** ([convert]): synthesis up the lattice (toward Chaos) is lossless; decomposition down
 *   loses L per step. The "round-trip ≤ 1" anti-exploit invariant (§4) falls out of that.
 */
object ManaLattice {

  /** Spend efficiency of paying a [costClass] cost with [payWith] ichor: `drained = nominal / efficiency`. */
  fun efficiency(costClass: CostClass, payWith: Faction): Double =
      when (costClass) {
        CostClass.EFFECT ->
            when (payWith.tier) {
              Tier.CHAOS -> LetheTunables.effEffChaos
              Tier.SCHOOL -> LetheTunables.effEffSchool
              Tier.ASPECT -> LetheTunables.effEffAspect
            }
        CostClass.FUNCTIONAL ->
            when (payWith.tier) {
              Tier.CHAOS -> LetheTunables.funcEffChaos
              Tier.SCHOOL -> LetheTunables.funcEffSchool
              Tier.ASPECT -> LetheTunables.funcEffAspect
            }
      }

  /** μ of [payWith] ichor drained to satisfy a [nominal] cost of class [costClass]. */
  fun drain(costClass: CostClass, payWith: Faction, nominal: Double): Double =
      nominal / efficiency(costClass, payWith)

  /**
   * Amount of [to] ichor produced by converting [amount] of [from] along the unique lattice path (up to
   * the lowest common ancestor, then down). Synthesis up is lossless; each down-step loses
   * [LetheTunables.manaDecompLoss]. Same faction is identity.
   */
  fun convert(amount: Double, from: Faction, to: Faction): Double {
    if (from == to) return amount
    val keep = (1.0 - LetheTunables.manaDecompLoss).pow(downSteps(from, to))
    return amount * keep
  }

  /** Decomposition (down) steps on the path [from] → [to]: distance from the LCA down to [to]. */
  private fun downSteps(from: Faction, to: Faction): Int {
    val fromLine = from.lineage() // from … CHAOS
    val toLine = to.lineage() // to … CHAOS
    val lca = fromLine.first { it in toLine } // lowest common ancestor toward the Chaos hub
    return toLine.indexOf(lca) // steps from `to` up to the LCA == down-steps coming back down
  }
}
