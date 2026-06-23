package com.dzero.lethe.block.altar

import com.dzero.lethe.block.altar.AltarAggregate.HeartInfo
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Pure proof for [AltarAggregate]: channel filtering, capacity sum, and the closest-first cap. */
class AltarAggregateTest {

  private val tier = AltarTier(level = 1, radius = 8, maxStructures = 3, baseThroughput = 10.0)

  @Test
  fun sumsSameChannelCapacities() {
    val hearts = listOf(HeartInfo(0, 4, 1), HeartInfo(0, 6, 2))
    val sub = AltarAggregate.aggregate(0, hearts, tier)
    assertEquals(10, sub.capacity)
    assertEquals(2, sub.memberCount)
    assertEquals(0, sub.channel)
  }

  @Test
  fun excludesOtherChannels() {
    val hearts = listOf(HeartInfo(0, 4, 1), HeartInfo(1, 99, 2), HeartInfo(0, 1, 3))
    val sub = AltarAggregate.aggregate(0, hearts, tier)
    assertEquals(5, sub.capacity)
    assertEquals(2, sub.memberCount)
  }

  @Test
  fun structureCapKeepsClosest() {
    // 4 members on channel 0, cap = 3 → drop the farthest (capacity 100, distSq 99).
    val hearts =
        listOf(HeartInfo(0, 1, 1), HeartInfo(0, 2, 2), HeartInfo(0, 3, 3), HeartInfo(0, 100, 99))
    val sub = AltarAggregate.aggregate(0, hearts, tier)
    assertEquals(6, sub.capacity)
    assertEquals(3, sub.memberCount)
  }

  @Test
  fun emptyYieldsTierThroughputOnly() {
    val sub = AltarAggregate.aggregate(0, emptyList(), tier)
    assertEquals(0, sub.capacity)
    assertEquals(0, sub.memberCount)
    assertEquals(10.0, sub.throughput)
  }
}
