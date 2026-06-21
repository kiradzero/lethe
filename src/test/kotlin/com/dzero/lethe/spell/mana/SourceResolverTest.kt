package com.dzero.lethe.spell.mana

import com.dzero.lethe.config.LetheTunables
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SourceResolverTest {

  private val effChaosEff = LetheTunables.effEffChaos // < 1: the EFFECT premium on Chaos
  private val effAspectEff = LetheTunables.effEffAspect // 1.0: aspect spends 1:1

  // ── Stage-1 reality: empty balances, personal pool is Chaos-only ──

  @Test
  fun effectEmptyBalancePaysChaosAtPremium() {
    val r = SourceResolver.resolve(CostClass.EFFECT, Faction.PHTHORA, 10.0)
    assertEquals(1, r.draws.size)
    assertEquals(Faction.CHAOS, r.draws[0].faction)
    assertEquals(10.0 / effChaosEff, r.totalDrained, 1e-9, "effect on Chaos pays nominal/eff (the ~8x premium)")
  }

  @Test
  fun functionalEmptyBalancePaysChaosAtPar() {
    val r = SourceResolver.resolve(CostClass.FUNCTIONAL, null, 10.0)
    assertEquals(1, r.draws.size)
    assertEquals(Faction.CHAOS, r.draws[0].faction)
    assertEquals(10.0, r.totalDrained, 1e-9, "functional on Chaos is 1:1")
  }

  // ── ladder cascade (Stage-3 forward-proofing: finite aspect/school balances) ──

  @Test
  fun effectFullAspectBalanceSpendsAspectOnly() {
    val r = SourceResolver.resolve(CostClass.EFFECT, Faction.PHTHORA, 10.0, mapOf(Faction.PHTHORA to 100.0))
    assertEquals(1, r.draws.size)
    assertEquals(Faction.PHTHORA, r.draws[0].faction)
    assertEquals(10.0 / effAspectEff, r.totalDrained, 1e-9, "ample aspect mana covers it at 1:1")
  }

  @Test
  fun effectPartialAspectCascadesRemainderToChaos() {
    // 4 μ of PHTHORA covers 4*effAspectEff of nominal; Chaos absorbs the rest at the premium.
    val r = SourceResolver.resolve(CostClass.EFFECT, Faction.PHTHORA, 10.0, mapOf(Faction.PHTHORA to 4.0))
    assertEquals(2, r.draws.size)
    assertEquals(Faction.PHTHORA, r.draws[0].faction)
    assertEquals(4.0, r.draws[0].drained, 1e-9, "spends all available aspect mana")
    assertEquals(Faction.CHAOS, r.draws[1].faction)
    val covered = 4.0 * effAspectEff
    assertEquals((10.0 - covered) / effChaosEff, r.draws[1].drained, 1e-9, "remainder via Chaos at premium")
  }

  @Test
  fun effectCascadesAspectThenSchoolThenChaos() {
    val r = SourceResolver.resolve(
        CostClass.EFFECT, Faction.PHTHORA, 10.0,
        mapOf(Faction.PHTHORA to 1.0, Faction.EREBUS to 1.0))
    assertEquals(listOf(Faction.PHTHORA, Faction.EREBUS, Faction.CHAOS), r.draws.map { it.faction })
    val coveredAspect = 1.0 * LetheTunables.effEffAspect
    val coveredSchool = 1.0 * LetheTunables.effEffSchool
    assertEquals((10.0 - coveredAspect - coveredSchool) / effChaosEff, r.draws[2].drained, 1e-9)
  }

  @Test
  fun functionalSpendsChaosFirstConservingAspect() {
    // Even with aspect mana on hand, a functional cost burns the bottomless Chaos rung first.
    val r = SourceResolver.resolve(
        CostClass.FUNCTIONAL, Faction.PHTHORA, 10.0,
        mapOf(Faction.PHTHORA to 100.0))
    assertEquals(1, r.draws.size)
    assertEquals(Faction.CHAOS, r.draws[0].faction)
    assertEquals(10.0, r.totalDrained, 1e-9)
  }

  // ── guards ──

  @Test
  fun nonPositiveNominalResolvesEmpty() {
    assertTrue(SourceResolver.resolve(CostClass.EFFECT, Faction.PHTHORA, 0.0).draws.isEmpty())
    assertTrue(SourceResolver.resolve(CostClass.EFFECT, Faction.PHTHORA, -5.0).draws.isEmpty())
    assertTrue(SourceResolver.resolve(CostClass.EFFECT, Faction.PHTHORA, Double.NaN).draws.isEmpty())
  }
}
