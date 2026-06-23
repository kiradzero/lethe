package com.dzero.lethe.block.altar

/**
 * Pure subsystem aggregation (altar-structure decision 12): registry-free so it is JUnit-testable.
 * The world side collects the in-range hearts and their scanned capacities; this groups them for one
 * core's channel and applies the tier's structure cap.
 */
object AltarAggregate {

  /** A member component as seen by the core: its tuned [channel], scanned [capacity], and squared
   * distance from the core (the deterministic tiebreak for the structure cap). */
  data class HeartInfo(val channel: Int, val capacity: Int, val distSq: Int)

  /** The aggregated pool a casting tablet on [channel] draws from. */
  data class Subsystem(
      val channel: Int,
      val capacity: Int,
      val memberCount: Int,
      val throughput: Double,
  )

  /**
   * Builds the subsystem for a core tuned to [channel]: keep only same-channel hearts, drop the
   * farthest beyond [AltarTier.maxStructures] (closest-first), sum their capacities. Throughput is the
   * tier base for now (Σ enhancers added once enhancer blocks exist).
   */
  fun aggregate(channel: Int, hearts: List<HeartInfo>, tier: AltarTier): Subsystem {
    val members =
        hearts.asSequence().filter { it.channel == channel }.sortedBy { it.distSq }.take(tier.maxStructures).toList()
    return Subsystem(
        channel = channel,
        capacity = members.sumOf { it.capacity },
        memberCount = members.size,
        throughput = tier.baseThroughput,
    )
  }
}
