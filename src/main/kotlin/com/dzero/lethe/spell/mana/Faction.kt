package com.dzero.lethe.spell.mana

/** Purity tier of a [Faction]: Chaos (dilute) → school → aspect (pure). Efficiency curves key off this. */
enum class Tier { CHAOS, SCHOOL, ASPECT }

/**
 * A glyph's mana cost-class — selects which efficiency curve (and, in the resolver, which spend order)
 * applies. Maps onto the existing [SpellMetrics.ManaProfile] split: structural/value glyphs (perCast)
 * are [FUNCTIONAL]; world-effect glyphs (perTarget) are [EFFECT].
 */
enum class CostClass { EFFECT, FUNCTIONAL }

/**
 * The Ichor lattice (docs/mana-economy.md §1): one substance arranged as a tree — Chaos (the hub) →
 * 2 schools → 6 aspects. This enum carries **structure only**; spend efficiency (ν) and decomposition
 * loss (L) are tunables read via [ManaLattice]. [school] is the parent school of an aspect (null for
 * schools and Chaos); [parent] climbs one rung toward Chaos, and [lineage] is the full spoke to the hub.
 */
enum class Faction(val tier: Tier, val school: Faction?) {
  CHAOS(Tier.CHAOS, null),
  EREBUS(Tier.SCHOOL, null),
  AETHER(Tier.SCHOOL, null),
  PHTHORA(Tier.ASPECT, EREBUS),
  PHARMAKON(Tier.ASPECT, EREBUS),
  DAIMON(Tier.ASPECT, EREBUS),
  PHYSIS(Tier.ASPECT, AETHER),
  TECHNE(Tier.ASPECT, AETHER),
  KOSMOS(Tier.ASPECT, AETHER);

  /** One rung toward the Chaos hub: aspect → its school, school → Chaos, Chaos → none. */
  val parent: Faction?
    get() =
        when (tier) {
          Tier.ASPECT -> school
          Tier.SCHOOL -> CHAOS
          Tier.CHAOS -> null
        }

  /** This faction up to CHAOS inclusive (the spoke toward the hub): e.g. PHTHORA → EREBUS → CHAOS. */
  fun lineage(): List<Faction> {
    val chain = ArrayList<Faction>(3)
    var f: Faction? = this
    while (f != null) {
      chain.add(f)
      f = f.parent
    }
    return chain
  }
}
