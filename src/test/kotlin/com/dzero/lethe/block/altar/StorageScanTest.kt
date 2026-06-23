package com.dzero.lethe.block.altar

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Pure proof for [StorageScan]: builds a sparse world as a position→mark map (default OTHER) and
 * asserts well-formed rods scan to the right capacity while malformed ones reject.
 */
class StorageScanTest {

  private class World {
    val marks = HashMap<BlockPos, BlockMark>()
    fun put(p: BlockPos, m: BlockMark) = apply { marks[p] = m }
    /** A straight rod of [len] vessels from [from] along [dir], capped both ends. */
    fun rod(from: BlockPos, dir: Direction, len: Int): World {
      var p = from
      repeat(len) {
        put(p, BlockMark.VESSEL)
        p = p.relative(dir)
      }
      put(p, BlockMark.CAP) // far cap
      put(from.relative(dir.opposite), BlockMark.CAP) // near cap
      return this
    }
    fun scan(heart: BlockPos) = StorageScan.scan(heart) { marks[it] ?: BlockMark.OTHER }
  }

  @Test
  fun verticalRodCapacityEqualsLength() {
    val base = BlockPos(0, 1, 0)
    val w = World().rod(base, Direction.UP, 3)
    val heart = BlockPos(1, 1, 0) // adjacent to a vessel, off-axis
    val rod = w.scan(heart)
    assertEquals(3, rod?.capacity)
    assertEquals(Direction.Axis.Y, rod?.axis)
  }

  @Test
  fun horizontalRodAlongX() {
    val base = BlockPos(0, 0, 0)
    val w = World().rod(base, Direction.EAST, 4)
    val rod = w.scan(BlockPos(0, 1, 0)) // heart above the first vessel
    assertEquals(4, rod?.capacity)
    assertEquals(Direction.Axis.X, rod?.axis)
  }

  @Test
  fun singleSegmentRod() {
    val w = World().rod(BlockPos(0, 0, 0), Direction.UP, 1)
    assertEquals(1, w.scan(BlockPos(1, 0, 0))?.capacity)
  }

  @Test
  fun missingCapRejected() {
    val w = World().rod(BlockPos(0, 1, 0), Direction.UP, 3)
    w.put(BlockPos(0, 4, 0), BlockMark.OTHER) // erase the far cap
    assertNull(w.scan(BlockPos(1, 1, 0)))
  }

  @Test
  fun heartTouchingNoVesselRejected() {
    val w = World().rod(BlockPos(0, 1, 0), Direction.UP, 3)
    assertNull(w.scan(BlockPos(5, 5, 5)))
  }

  @Test
  fun heartTouchingTwoRodsRejected() {
    // Two separate vessels straddling the heart on opposite faces.
    val heart = BlockPos(0, 0, 0)
    val w =
        World()
            .put(BlockPos(1, 0, 0), BlockMark.VESSEL)
            .put(BlockPos(-1, 0, 0), BlockMark.VESSEL)
    assertNull(w.scan(heart))
  }

  @Test
  fun branchRejected() {
    // A straight Y rod with a stray vessel hanging off one segment.
    val w = World().rod(BlockPos(0, 1, 0), Direction.UP, 3)
    w.put(BlockPos(1, 2, 0), BlockMark.VESSEL) // off-axis neighbour of the middle vessel
    assertNull(w.scan(BlockPos(0, 1, 0).relative(Direction.NORTH)))
  }

  @Test
  fun airGapBreaksRod() {
    // Gap in the middle → the walk stops early, the gap reads as a non-cap, scan fails.
    val w = World().rod(BlockPos(0, 1, 0), Direction.UP, 4)
    w.put(BlockPos(0, 3, 0), BlockMark.OTHER) // punch a hole mid-rod
    assertNull(w.scan(BlockPos(1, 1, 0)))
  }

  @Test
  fun cellsAreContiguousAndUnique() {
    val rod = World().rod(BlockPos(0, 0, 0), Direction.EAST, 5).scan(BlockPos(0, 1, 0))!!
    assertEquals(5, rod.cells.size)
    assertEquals(5, rod.cells.toSet().size) // no duplicates
    assertTrue(rod.cells.all { it.y == 0 && it.z == 0 }) // all on the X axis line
  }
}
