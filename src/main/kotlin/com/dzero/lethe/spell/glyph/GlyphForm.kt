package com.dzero.lethe.spell.glyph

/** A grid point in form space (y is up), relative to the stroke's starting point at (0,0). */
data class Cell(val x: Int, val y: Int)

/**
 * A glyph's drawn shape: a single-stroke path on a square grid, encoded as a sequence of relative
 * 16-neighbour moves (hex 0x0..0xf). **y is up.** Translation-invariant by construction (moves are
 * relative). Moves are ordered **radially, CCW**: index i is the direction at i·22.5° — even indices
 * are the eight king steps (0°=(+1,0), 45°=(+1,+1), …), odd indices the eight knight steps
 * (22.5°=(+2,+1), 67.5°=(+1,+2), …). So 0xf = 337.5° = (+2,-1), and the opposite of a move is i+8 (mod 16).
 * See docs/spell-editor.md §8a.
 */
data class GlyphForm(val moves: List<Int>) {

  init {
    require(moves.all { it in 0..15 }) { "move out of range: $moves" }
  }

  /** Hex encoding, e.g. "38633d". */
  val code: String
    get() = moves.joinToString("") { it.toString(16) }

  /**
   * Absolute path from (0,0), one cell per step — for rendering and capture→match. Cells may
   * repeat.
   */
  fun cells(): List<Cell> {
    var x = 0
    var y = 0
    val out = mutableListOf(Cell(0, 0))
    for (m in moves) {
      x += DX[m]
      y += DY[m]
      out += Cell(x, y)
    }
    return out
  }

  /** The same stroke drawn from the other end: reverse the order and invert each move. */
  fun reversed(): GlyphForm = GlyphForm(moves.asReversed().map { inverse(it) })

  /** A closed loop — the path returns to its start, so it has no distinguished first vertex. */
  val isClosed: Boolean
    get() = moves.isNotEmpty() && cells().let { it.first() == it.last() }

  /**
   * The stroke's *figure*: the translation-normalized set of undirected unit segments it draws.
   * This is what the eye sees — independent of where on the grid it was drawn, which end it was
   * started from, the order/direction segments were traced in, and (for a self-symmetric figure) its
   * orientation. Repeated traces of the same segment collapse (a set), matching the ink. The drawn
   * orientation of an *asymmetric* figure survives, since a rotation or mirror moves its segments to
   * a different set.
   */
  private fun figure(): Set<Pair<Cell, Cell>> {
    val cs = cells()
    val minX = cs.minOf { it.x }
    val minY = cs.minOf { it.y }
    fun norm(c: Cell) = Cell(c.x - minX, c.y - minY)
    val out = HashSet<Pair<Cell, Cell>>()
    for (i in 1 until cs.size) {
      val a = norm(cs[i - 1])
      val b = norm(cs[i])
      if (a == b) continue // a zero step draws no segment
      out += if (a.x < b.x || (a.x == b.x && a.y < b.y)) a to b else b to a // undirected, canonical
    }
    return out
  }

  /** Same shape iff same [figure] — see [figure] for exactly what is and isn't tolerated. */
  fun matches(other: GlyphForm): Boolean = figure() == other.figure()

  /**
   * Whether the [figure] can be drawn in one stroke without retracing — an Eulerian path. A player's
   * input is always a single stroke (its repeated segments collapse in [figure]), so a glyph whose
   * figure is *not* Euler-traceable can never be matched: no one can draw it. The figure is connected by
   * construction (one walk), so this reduces to "at most two vertices of odd degree". An asymmetric
   * authored form that retraces a segment fails this — catch it at load, not as a silent no-match.
   */
  val isDrawable: Boolean
    get() {
      val degree = HashMap<Cell, Int>()
      for ((a, b) in figure()) {
        degree[a] = (degree[a] ?: 0) + 1
        degree[b] = (degree[b] ?: 0) + 1
      }
      return degree.values.count { it % 2 == 1 } <= 2
    }

  companion object {
    // (dx,dy) per move index; y up. Radial CCW: index i = direction at i·22.5°.
    //          0°     22.5°  45°    67.5°  90°    112.5° 135°   157.5° 180°   202.5° 225°   247.5° 270°   292.5° 315°   337.5°
    private val DX = intArrayOf(1, 2, 1, 1, 0, -1, -1, -2, -1, -2, -1, -1, 0, 1, 1, 2)
    private val DY = intArrayOf(0, 1, 1, 2, 1, 2, 1, 1, 0, -1, -1, -2, -1, -2, -1, -1)

    fun parse(hex: String): GlyphForm =
        GlyphForm(
            hex.map { c ->
              Character.digit(c, 16).also { require(it >= 0) { "not a hex move: '$c'" } }
            }
        )

    /**
     * The move index for a (dx,dy) step (form space, y up), or null if it isn't a 16-neighbour
     * step.
     */
    fun moveIndex(dx: Int, dy: Int): Int? {
      for (i in 0..15) if (DX[i] == dx && DY[i] == dy) return i
      return null
    }

    /** Opposite step: a half-turn = +8 indices (180° = 8·22.5°). */
    fun inverse(m: Int): Int = (m + 8) and 15
  }
}
