package com.dzero.lethe.client.render

/**
 * Growable POSITION_COLOR **quad** accumulator (docs/spell-editor.md §10). Positions are world-space
 * (interleaved x,y); one packed ARGB per vertex; four vertices per quad — the GUI renderer indexes every
 * element through the QUADS sequential buffer (0,1,2,2,3,0), so quads are the only primitive it can draw.
 * A triangle is emitted as a degenerate quad (4th vertex = 3rd). Built fresh each frame and handed to a
 * [ZappyElement] via [verts]/[colors].
 */
class ZappyMesh(initialVerts: Int = 256) {
    private var xy = FloatArray(initialVerts * 2)
    private var col = IntArray(initialVerts)
    private var n = 0

    val isEmpty: Boolean get() = n == 0

    /** Reset to empty for reuse across primitives, keeping the backing arrays (no realloc). */
    fun clear() { n = 0 }

    fun vertex(x: Float, y: Float, color: Int) {
        if (n >= col.size) { xy = xy.copyOf(col.size * 4); col = col.copyOf(col.size * 2) }
        xy[n * 2] = x; xy[n * 2 + 1] = y; col[n] = color; n++
    }

    /** A quad with corners in perimeter order (A,B,C,D) → tris (A,B,C)+(C,D,A) via the quad index buffer. */
    fun quad(
        ax: Float, ay: Float, bx: Float, by: Float,
        cx: Float, cy: Float, dx: Float, dy: Float, color: Int,
    ) {
        vertex(ax, ay, color); vertex(bx, by, color); vertex(cx, cy, color); vertex(dx, dy, color)
    }

    /** A triangle as a degenerate quad (4th vertex = 3rd): the second indexed tri (C,C,A) is zero-area. */
    fun tri(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float, color: Int) {
        vertex(ax, ay, color); vertex(bx, by, color); vertex(cx, cy, color); vertex(cx, cy, color)
    }

    fun verts(): FloatArray = xy.copyOf(n * 2)
    fun colors(): IntArray = col.copyOf(n)
}
