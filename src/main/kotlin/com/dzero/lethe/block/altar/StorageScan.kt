package com.dzero.lethe.block.altar

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction

/**
 * Classification of a single block position for storage-rod scanning. World-free (no [BlockState],
 * no registry) so the scan is JUnit-testable headless — the world adapter maps a real state onto
 * one of these in a later subtask.
 */
enum class BlockMark {
  /** A storage segment (`chaos_vessel_t1` for now). */
  VESSEL,
  /** A rod end-cap (crying obsidian). */
  CAP,
  /** Anything else, including air. */
  OTHER,
}

/**
 * Pure scanner for a single storage component (altar-structure decision 11, v1).
 *
 * Shape: a `structure_heart` is face-adjacent to exactly one [BlockMark.VESSEL]; from it the rod
 * runs **straight** along one axis as a contiguous line of vessels, capped at both ends by a
 * [BlockMark.CAP]. Straight-only — a vessel touching another vessel off the rod axis (a bend or
 * branch) is malformed. The lateral non-air surround is skipped for v1. Capacity = vessel count.
 */
object StorageScan {

  data class Rod(val axis: Direction.Axis, val cells: List<BlockPos>) {
    val length: Int
      get() = cells.size
    /** Mana capacity contributed by this component. */
    val capacity: Int
      get() = cells.size
  }

  /** Returns the rod anchored by the heart at [heart], or null if no well-formed rod is present. */
  fun scan(heart: BlockPos, mark: (BlockPos) -> BlockMark): Rod? {
    // The heart must touch exactly one rod; touching zero or several is ambiguous → reject.
    val touching = Direction.values().filter { mark(heart.relative(it)) == BlockMark.VESSEL }
    if (touching.size != 1) return null
    val start = heart.relative(touching[0])

    // The heart attaches laterally, so its facing is NOT the rod axis. Derive the axis from the
    // vessel itself: the rod runs along the one axis whose both ends are rod members (vessel/cap).
    // A corner/junction makes several axes qualify; that is malformed for a straight rod → reject.
    fun member(p: BlockPos) = mark(p).let { it == BlockMark.VESSEL || it == BlockMark.CAP }
    val axes =
        Direction.Axis.values().filter {
          member(start.relative(it.positive)) && member(start.relative(it.negative))
        }
    if (axes.size != 1) return null
    val axis = axes[0]
    val pos = axis.positive
    val neg = axis.negative

    // Walk both ways along the axis collecting contiguous vessels; the first non-vessel each way
    // is the candidate end-cap position.
    val cells = ArrayList<BlockPos>()
    cells += start
    var p = start.relative(neg)
    while (mark(p) == BlockMark.VESSEL) {
      cells += p
      p = p.relative(neg)
    }
    val negCap = p
    p = start.relative(pos)
    while (mark(p) == BlockMark.VESSEL) {
      cells += p
      p = p.relative(pos)
    }
    val posCap = p

    if (mark(negCap) != BlockMark.CAP || mark(posCap) != BlockMark.CAP) return null

    // Straight-only: no vessel may touch another vessel off the rod axis (a bend/branch).
    val offAxis = Direction.values().filter { it.axis != axis }
    for (cell in cells) {
      if (offAxis.any { mark(cell.relative(it)) == BlockMark.VESSEL }) return null
    }

    return Rod(axis, cells)
  }
}
