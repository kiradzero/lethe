package com.dzero.lethe.spell.glyph

/** A grid point in form space (y is up), relative to the stroke's starting point at (0,0). */
data class Cell(val x: Int, val y: Int)

/**
 * A glyph's drawn shape: a single-stroke path on a square grid, encoded as a sequence of relative
 * 16-neighbour moves (hex 0x0..0xf). **y is up.** Translation-invariant by construction (moves are
 * relative). King moves 0–7 run clockwise from top-left (NW); knight moves 8–f likewise from NNW.
 * See docs/spell-editor.md §8a. Example: "38633d" = (+1,0),(-1,+2),(-1,-1),(+1,0),(+1,0),(-1,-2).
 */
data class GlyphForm(val moves: List<Int>) {

    init { require(moves.all { it in 0..15 }) { "move out of range: $moves" } }

    /** Hex encoding, e.g. "38633d". */
    val code: String get() = moves.joinToString("") { it.toString(16) }

    /** Absolute path from (0,0), one cell per step — for rendering and capture→match. Cells may repeat. */
    fun cells(): List<Cell> {
        var x = 0; var y = 0
        val out = mutableListOf(Cell(0, 0))
        for (m in moves) { x += DX[m]; y += DY[m]; out += Cell(x, y) }
        return out
    }

    /** The same stroke drawn from the other end: reverse the order and invert each move. */
    fun reversed(): GlyphForm = GlyphForm(moves.asReversed().map { inverse(it) })

    /** Exact match, up to draw direction (a backwards stroke counts). */
    fun matches(other: GlyphForm): Boolean = moves == other.moves || reversed().moves == other.moves

    companion object {
        // (dx,dy) per move index; y up. King 0–7 (CW from NW), knight 8–f (CW from NNW).
        private val DX = intArrayOf(-1, 0, 1, 1, 1, 0, -1, -1, -1, 1, 2, 2, 1, -1, -2, -2)
        private val DY = intArrayOf( 1, 1, 1, 0, -1, -1, -1, 0, 2, 2, 1, -1, -2, -2, -1, 1)

        fun parse(hex: String): GlyphForm =
            GlyphForm(hex.map { c -> Character.digit(c, 16).also { require(it >= 0) { "not a hex move: '$c'" } } })

        /** The move index for a (dx,dy) step (form space, y up), or null if it isn't a 16-neighbour step. */
        fun moveIndex(dx: Int, dy: Int): Int? {
            for (i in 0..15) if (DX[i] == dx && DY[i] == dy) return i
            return null
        }

        /** Opposite step: same group (king/knight), rotated 180° within the group. */
        fun inverse(m: Int): Int = (m and 8) or (((m and 7) + 4) and 7)
    }
}
