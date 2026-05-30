package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.RootNode
import java.util.IdentityHashMap
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/**
 * Client-side layout for the editor canvas (M5.3.3). Holds a screen position per editor [Node],
 * keyed by identity — the pure model never gets coordinates ("drag = layout only, never semantics").
 *
 * Positions are seeded once by an outward radial fan, then user-dragged. Dragging propagates with
 * decay: the grabbed node takes the full delta, every other node `delta * 0.5^hops` (graph distance),
 * so neighbours trail and the layout freezes where released. Shift-drag translates a whole subtree rigidly.
 */
class EditorLayout(val root: RootNode, private val anchorX: Float, private val anchorY: Float) {

    class P(var x: Float, var y: Float)

    private val pos = IdentityHashMap<Node, P>()

    companion object {
        const val ROOT_R = 70f
        const val NODE_R = 36f
        private const val CHILD_DIST = 132f
        private val FAN = Math.toRadians(42.0).toFloat()
        private const val FALLOFF = 0.5f
        private const val UP = (-Math.PI / 2.0).toFloat()
        private const val DOWN = (Math.PI / 2.0).toFloat()
    }

    init { pos[root] = P(anchorX, anchorY) }

    fun radiusOf(node: Node): Float = if (node === root) ROOT_R else NODE_R
    fun pos(node: Node): P = pos[node] ?: P(anchorX, anchorY)

    /** Assign positions to any not-yet-placed node (idempotent — keeps dragged ones). */
    fun ensureSeeded() = seed(root)

    private fun seed(node: Node) {
        val p = pos[node] ?: P(anchorX, anchorY).also { pos[node] = it }
        if (node is RootNode) {
            fan(p, effectChildren(node), UP)
            fan(p, radiusChildren(node), DOWN)
        } else {
            fan(p, childrenOf(node), atan2(p.y - parentY(node), p.x - parentX(node)))
        }
        childrenOf(node).forEach(::seed)
    }

    private fun fan(parent: P, children: List<Node>, base: Float) {
        val n = children.size
        children.forEachIndexed { i, child ->
            if (!pos.containsKey(child)) {
                val a = base + (i - (n - 1) / 2f) * FAN
                pos[child] = P(parent.x + cos(a) * CHILD_DIST, parent.y + sin(a) * CHILD_DIST)
            }
        }
    }

    // ── hit-testing ────────────────────────────────────────────────────────────

    /** Topmost node whose circle contains the point, or null. */
    fun nodeAt(px: Float, py: Float): Node? {
        var best: Node? = null
        var bestDist = Float.MAX_VALUE
        for (node in allNodes()) {
            val p = pos[node] ?: continue
            val d = hypot(px - p.x, py - p.y)
            if (d <= radiusOf(node) && d < bestDist) { best = node; bestDist = d }
        }
        return best
    }

    // ── dragging ─────────────────────────────────────────────────────────────

    /** Move [node] by (dx,dy); every other node trails by `0.5^hops`. */
    fun dragElastic(node: Node, dx: Float, dy: Float) {
        for ((other, hops) in hopsFrom(node)) {
            val p = pos[other] ?: continue
            val f = FALLOFF.pow(hops)
            p.x += dx * f
            p.y += dy * f
        }
    }

    /** Translate [node] and all its descendants rigidly. */
    fun dragRigid(node: Node, dx: Float, dy: Float) {
        for (n in subtree(node)) pos[n]?.let { it.x += dx; it.y += dy }
    }

    // ── graph helpers ──────────────────────────────────────────────────────────

    private fun childrenOf(node: Node): List<Node> =
        if (node is RootNode) radiusChildren(node) + effectChildren(node)
        else node.head?.inputs?.mapNotNull { it.child } ?: emptyList()

    private fun effectChildren(root: RootNode): List<Node> =
        root.glyphs.flatMap { eff -> eff.inputs.mapNotNull { it.child } }

    private fun radiusChildren(root: RootNode): List<Node> =
        root.triangle?.inputs?.mapNotNull { it.child } ?: emptyList()

    fun allNodes(): List<Node> {
        val out = mutableListOf<Node>()
        fun rec(n: Node) { out += n; childrenOf(n).forEach(::rec) }
        rec(root)
        return out
    }

    private fun subtree(node: Node): List<Node> {
        val out = mutableListOf<Node>()
        fun rec(n: Node) { out += n; childrenOf(n).forEach(::rec) }
        rec(node)
        return out
    }

    private fun parentOf(node: Node): Node? {
        for (n in allNodes()) if (childrenOf(n).any { it === node }) return n
        return null
    }

    private fun parentX(node: Node): Float = parentOf(node)?.let { pos[it]?.x } ?: anchorX
    private fun parentY(node: Node): Float = parentOf(node)?.let { pos[it]?.y } ?: anchorY

    /** Undirected graph distance (hops) from [start] to every reachable node. */
    private fun hopsFrom(start: Node): Map<Node, Int> {
        val parent = IdentityHashMap<Node, Node>()
        run {
            fun rec(n: Node) { childrenOf(n).forEach { parent[it] = n; rec(it) } }
            rec(root)
        }
        val dist = IdentityHashMap<Node, Int>()
        val queue = ArrayDeque<Node>()
        dist[start] = 0
        queue += start
        while (queue.isNotEmpty()) {
            val n = queue.removeFirst()
            val d = dist[n]!!
            val neighbours = childrenOf(n) + listOfNotNull(parent[n])
            for (m in neighbours) if (!dist.containsKey(m)) { dist[m] = d + 1; queue += m }
        }
        return dist
    }
}
