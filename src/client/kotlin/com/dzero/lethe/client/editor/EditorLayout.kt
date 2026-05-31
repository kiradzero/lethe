package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.Slot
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
        const val GAP_W = 30f          // inner→outer band width (the root's embed slot)
        const val GHOST_R = 22f        // empty sprouted-slot ghost radius
        const val TRI_ROOT = 16f       // centred triangle circumradius, root inner circle (§8c)
        const val TRI_NODE = 12f       // centred triangle circumradius, regular node (§8c)
        const val RING_NODE = 22f      // head-glyph placement-ring radius (> triangle bbox, §8b)
        private const val CHILD_DIST = 132f
        private val FAN = Math.toRadians(42.0).toFloat()
        private const val FALLOFF = 0.5f
        private const val UP = (-Math.PI / 2.0).toFloat()
        private const val DOWN = (Math.PI / 2.0).toFloat()
    }

    /** A computed (never stored) position for one *empty* sprouted slot, plus the origin its stub draws from. */
    class SlotGhost(val slot: Slot, val originX: Float, val originY: Float, val x: Float, val y: Float)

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

    /** The working sub-region under the point, innermost-first, or null. Mirrors the render geometry. */
    fun dropTargetAt(px: Float, py: Float): DropTarget? {
        // 1. empty value-slot ghosts — smallest, highest priority.
        for (g in emptyGhosts())
            if (hypot(px - g.x, py - g.y) <= GHOST_R) return DropTarget.ValueSlot(g.slot)

        // 2. triangles — centred working area in each circle (regular nodes first; smaller).
        for (node in allNodes()) {
            if (node === root || !node.needsSubject) continue
            val p = pos(node)
            if (hypot(px - p.x, py - p.y) <= TRI_NODE + 4f) return DropTarget.Triangle(node)
        }
        val rp = pos(root)
        if (hypot(px - rp.x, py - rp.y) <= TRI_ROOT + 4f) return DropTarget.Triangle(root)

        // 3. root interior → effect ring; surrounding band → gap.
        val d = hypot(px - rp.x, py - rp.y)
        if (d <= ROOT_R) return DropTarget.EffectRing(root)
        if (d <= ROOT_R + GAP_W) return DropTarget.Gap(root)
        return null
    }

    /** Every currently-empty sprouted slot, at its canonical fan home (recomputed from live positions). */
    fun emptyGhosts(): List<SlotGhost> {
        val out = mutableListOf<SlotGhost>()
        for (node in allNodes()) {
            val p = pos(node)
            if (node is RootNode) {
                ghostGroup(out, p, ROOT_R, node.glyphs.flatMap { it.inputs }, UP)
                ghostGroup(out, p, ROOT_R, node.triangle?.inputs ?: emptyList(), DOWN)
            } else {
                val base = atan2(p.y - parentY(node), p.x - parentX(node))
                ghostGroup(out, p, NODE_R, node.head?.inputs ?: emptyList(), base)
            }
        }
        return out
    }

    /** Live ghost position of an empty [slot], or null if it isn't currently an empty sprout. */
    fun ghostPos(slot: Slot): P? = emptyGhosts().firstOrNull { it.slot === slot }?.let { P(it.x, it.y) }

    /** Seed [node] at an explicit position — used when filling a slot, so the child lands on its ghost. */
    fun seedAt(node: Node, x: Float, y: Float) { pos[node] = P(x, y) }

    private fun ghostGroup(out: MutableList<SlotGhost>, center: P, originR: Float, slots: List<Slot>, base: Float) {
        val n = slots.size
        slots.forEachIndexed { i, slot ->
            if (slot.filled) return@forEachIndexed
            val a = base + (i - (n - 1) / 2f) * FAN
            val dx = cos(a); val dy = sin(a)
            out += SlotGhost(
                slot,
                center.x + dx * originR, center.y + dy * originR,
                center.x + dx * CHILD_DIST, center.y + dy * CHILD_DIST,
            )
        }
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
