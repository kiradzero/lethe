package com.dzero.lethe.spell.mana

import kotlin.math.abs
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ManaLatticeTest {

  private val aspects = listOf(Faction.PHTHORA, Faction.PHARMAKON, Faction.DAIMON,
      Faction.PHYSIS, Faction.TECHNE, Faction.KOSMOS)

  // ── lattice structure (verifies the inline enum forward-references resolved correctly) ──

  @Test
  fun erebusAspectsParentToErebus() {
    for (a in listOf(Faction.PHTHORA, Faction.PHARMAKON, Faction.DAIMON))
        assertEquals(Faction.EREBUS, a.school, "$a should belong to Erebus")
  }

  @Test
  fun aetherAspectsParentToAether() {
    for (a in listOf(Faction.PHYSIS, Faction.TECHNE, Faction.KOSMOS))
        assertEquals(Faction.AETHER, a.school, "$a should belong to Aether")
  }

  @Test
  fun lineageClimbsToChaos() {
    assertEquals(listOf(Faction.PHTHORA, Faction.EREBUS, Faction.CHAOS), Faction.PHTHORA.lineage())
    assertEquals(listOf(Faction.EREBUS, Faction.CHAOS), Faction.EREBUS.lineage())
    assertEquals(listOf(Faction.CHAOS), Faction.CHAOS.lineage())
  }

  @Test
  fun everyAspectLineageIsAspectSchoolChaos() {
    for (a in aspects) {
      val l = a.lineage()
      assertEquals(3, l.size, "$a lineage")
      assertEquals(Tier.ASPECT, l[0].tier)
      assertEquals(Tier.SCHOOL, l[1].tier)
      assertEquals(Faction.CHAOS, l[2])
    }
  }

  // ── efficiency curves ──

  @Test
  fun effectEfficiencyRewardsPurity() {
    val chaos = ManaLattice.efficiency(CostClass.EFFECT, Faction.CHAOS)
    val school = ManaLattice.efficiency(CostClass.EFFECT, Faction.EREBUS)
    val aspect = ManaLattice.efficiency(CostClass.EFFECT, Faction.PHTHORA)
    assertTrue(chaos < school && school < aspect, "effect: chaos < school < aspect")
    assertEquals(1.0, aspect, 1e-9, "aspect spends 1:1")
  }

  @Test
  fun functionalEfficiencyPinsChaosAtOneToOne() {
    val chaos = ManaLattice.efficiency(CostClass.FUNCTIONAL, Faction.CHAOS)
    val school = ManaLattice.efficiency(CostClass.FUNCTIONAL, Faction.AETHER)
    val aspect = ManaLattice.efficiency(CostClass.FUNCTIONAL, Faction.PHYSIS)
    assertEquals(1.0, chaos, 1e-9, "functional chaos is the 1:1 baseline (no premium)")
    assertTrue(chaos < school && school < aspect, "functional: purer ichor is cheaper")
  }

  @Test
  fun functionalChaosCostsFarLessThanEffectChaos() {
    // The whole point of the split: overhead glyphs are cheap on Chaos, effects are not.
    val func = ManaLattice.drain(CostClass.FUNCTIONAL, Faction.CHAOS, 10.0)
    val eff = ManaLattice.drain(CostClass.EFFECT, Faction.CHAOS, 10.0)
    assertEquals(10.0, func, 1e-9)
    assertTrue(eff > func, "effect cost on Chaos pays the premium")
  }

  // ── conversion ──

  @Test
  fun synthesisUpIsLossless() {
    assertEquals(10.0, ManaLattice.convert(10.0, Faction.PHTHORA, Faction.EREBUS), 1e-9)
    assertEquals(10.0, ManaLattice.convert(10.0, Faction.PHTHORA, Faction.CHAOS), 1e-9)
    assertEquals(10.0, ManaLattice.convert(10.0, Faction.AETHER, Faction.CHAOS), 1e-9)
  }

  @Test
  fun decompositionDownLosesPerStep() {
    val l = com.dzero.lethe.config.LetheTunables.manaDecompLoss
    assertEquals(10.0 * (1 - l), ManaLattice.convert(10.0, Faction.EREBUS, Faction.PHTHORA), 1e-9)
    assertEquals(10.0 * (1 - l) * (1 - l), ManaLattice.convert(10.0, Faction.CHAOS, Faction.PHTHORA), 1e-9)
  }

  @Test
  fun crossAspectGoesThroughChaosHub() {
    // PHTHORA → PHYSIS: up to Chaos lossless, then two down-steps lossy.
    val l = com.dzero.lethe.config.LetheTunables.manaDecompLoss
    assertEquals(10.0 * (1 - l) * (1 - l), ManaLattice.convert(10.0, Faction.PHTHORA, Faction.PHYSIS), 1e-9)
  }

  @Test
  fun identityConversion() {
    assertEquals(7.0, ManaLattice.convert(7.0, Faction.DAIMON, Faction.DAIMON), 1e-9)
  }

  @Test
  fun everyRoundTripIsAtMostOne() {
    // The §4 anti-exploit invariant: no a→b→a cycle can ever produce more than you put in.
    val all = Faction.entries
    for (a in all) for (b in all) {
      val back = ManaLattice.convert(ManaLattice.convert(100.0, a, b), b, a)
      assertTrue(back <= 100.0 + 1e-9, "round-trip $a→$b→$a produced $back > 100")
    }
  }
}
