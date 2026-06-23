package com.dzero.lethe.block.altar

/**
 * Per-tier altar capabilities. A core's tier is **not** the core block's tier — it is earned by
 * surrounding the core with tier-specific blocks + a confirming ritual (a later subtask). For now the
 * tier is a stored field on the core (default I); this table just maps the level to its caps.
 *
 * - [radius]: block reach within which same-channel hearts join the core's subsystem.
 * - [maxStructures]: how many member structures the core can manage (closest-first beyond this).
 * - [baseThroughput]: μ/tick the core contributes before any throughput enhancers (rate is per tick).
 *
 * Values are placeholders, tuned in playtest.
 */
data class AltarTier(
    val level: Int,
    val radius: Int,
    val maxStructures: Int,
    val baseThroughput: Double,
) {
  companion object {
    private val TABLE =
        listOf(
            AltarTier(level = 1, radius = 8, maxStructures = 8, baseThroughput = 10.0),
        )

    /** Caps for tier [level] (1-based); clamps to the highest defined tier. */
    fun of(level: Int): AltarTier = TABLE.getOrElse(level - 1) { TABLE.last() }

    /** Largest radius any tier reaches — the cube a casting tablet must search to find its core. */
    val maxRadius: Int = TABLE.maxOf { it.radius }
  }
}
