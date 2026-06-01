package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.Slot
import java.util.IdentityHashMap
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Client-side layout for the editor canvas (M5.3.3). Holds a screen position per editor [Node],
 * keyed by identity — the pure model never gets coordinates ("drag = layout only, never semantics").
 *
 * Positions are seeded once by an outward radial fan, then user-dragged. A drag translates the grabbed
 * node and its whole subtree rigidly; nothing else moves.
 */
class EditorLayout(val root: RootNode, private val anchorX: Float, private val anchorY: Float) {

    class P(var x: Float, var y: Float)

    private val pos = IdentityHashMap<Node, P>()

    companion object {
        const val ROOT_R = 100f
        const val NODE_R = 52f          // legacy fixed radius (kept for reference); regular nodes are adaptive (§9b)
        const val NODE_BASE_R = 32f     // §9b: compact value/operator node
        const val NODE_TRI_R = 14f      // §9b Δt: extra room when the node carries a subject triangle
        const val NODE_GLYPH_R = 8f     // §9b Δg: per ring glyph, so 4+ glyphs don't crowd
        const val GAP_W = 18f          // inner→outer band width (the root's embed slot); also outer-arc offset
        const val ARC_HIT = 10f        // commit-gesture tolerance around the outer rim
        const val GHOST_R = 22f        // empty sprouted-slot ghost radius
        const val TRI_ROOT = 24f       // centred triangle circumradius, root inner circle (§8c) — sized to frame a 4×4 drawn glyph
        const val TRI_NODE = 20f       // centred triangle circumradius, regular node (§8c)
        const val RING_NODE = 30f      // head-glyph placement-ring radius (> triangle bbox, §8b)
        const val ROOT_CONTENT_R = 58f // effect-label ring radius inside the root inner circle
        private const val CHILD_DIST = 190f
        private val FAN = Math.toRadians(42.0).toFloat()
        private const val TWO_PI = (Math.PI * 2.0).toFloat()
        private const val UP = (-Math.PI / 2.0).toFloat()
        private const val DOWN = (Math.PI / 2.0).toFloat()
    }

    /**
     * Anchor of root effect glyph [i] on the content ring (clockwise from top) — the single source of
     * truth for where its label sits and where its argument wires/ghosts originate.
     */
    fun effectAnchor(root: RootNode, p: P, i: Int): P {
        val n = root.glyphs.size.coerceAtLeast(1)
        val a = UP + TWO_PI * i / n
        return P(p.x + cos(a) * ROOT_CONTENT_R, p.y + sin(a) * ROOT_CONTENT_R)
    }

    /** A computed (never stored) position for one *empty* sprouted slot, plus the origin its stub draws from. */
    class SlotGhost(val slot: Slot, val originX: Float, val originY: Float, val x: Float, val y: Float)

    init { pos[root] = P(anchorX, anchorY) }

    /**
     * §9b: regular-node radius is continuous in content — `base + has_triangle·Δt + glyph_count·Δg` — so
     * target-bearing nodes read substantial while plain value/operator nodes stay compact. The root keeps
     * its fixed [ROOT_R] (its effect ring / gap geometry is tuned to it).
     */
    fun radiusOf(node: Node): Float {
        if (node === root) return ROOT_R
        val tri = if (node.needsSubject) NODE_TRI_R else 0f
        val glyphCount = if (node.head != null) 1 else 0
        return NODE_BASE_R + tri + glyphCount * NODE_GLYPH_R
    }
    fun pos(node: Node): P = pos[node] ?: P(anchorX, anchorY)

    /** Assign positions to any not-yet-placed node (idempotent — keeps dragged ones). */
    fun ensureSeeded() = seed(root)

    private fun seed(node: Node) {
        val p = pos[node] ?: P(anchorX, anchorY).also { pos[node] = it }
        if (node is RootNode) {
            // Each effect's args radiate outward from that effect's glyph anchor; radius args from the centre.
            node.glyphs.forEachIndexed { i, eff ->
                val anchor = effectAnchor(node, p, i)
                fan(anchor, eff.inputs.mapNotNull { it.child }, radial(p, anchor))
            }
            fan(p, radiusChildren(node), DOWN)
        } else {
            fan(p, childrenOf(node), atan2(p.y - parentY(node), p.x - parentX(node)))
        }
        childrenOf(node).forEach(::seed)
    }

    private fun radial(from: P, to: P): Float = atan2(to.y - from.y, to.x - from.x)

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

    /** True when the point lands on the root's outer arc rim — the commit-gesture target (M5.3.6). */
    fun onOuterArc(px: Float, py: Float): Boolean {
        val rp = pos(root)
        val d = hypot(px - rp.x, py - rp.y)
        return d in (ROOT_R + GAP_W - ARC_HIT)..(ROOT_R + GAP_W + ARC_HIT)
    }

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
                // Effect-arg ghosts originate at their effect glyph; radius ghosts at the centre/triangle.
                node.glyphs.forEachIndexed { i, eff ->
                    val anchor = effectAnchor(node, p, i)
                    ghostsRadiating(out, anchor, eff.inputs, radial(p, anchor))
                }
                ghostsRadiating(out, p, node.triangle?.inputs ?: emptyList(), DOWN)
            } else {
                val base = atan2(p.y - parentY(node), p.x - parentX(node))
                ghostsFromEdge(out, p, radiusOf(node), node.head?.inputs ?: emptyList(), base)
            }
        }
        return out
    }

    /** Live ghost position of an empty [slot], or null if it isn't currently an empty sprout. */
    fun ghostPos(slot: Slot): P? = emptyGhosts().firstOrNull { it.slot === slot }?.let { P(it.x, it.y) }

    /** Seed [node] at an explicit position — used when filling a slot, so the child lands on its ghost. */
    fun seedAt(node: Node, x: Float, y: Float) { pos[node] = P(x, y) }

    /** Ghosts whose stub starts at a fixed [origin] point (a glyph anchor / the centre), fanning outward. */
    private fun ghostsRadiating(out: MutableList<SlotGhost>, origin: P, slots: List<Slot>, base: Float) {
        val n = slots.size
        slots.forEachIndexed { i, slot ->
            if (slot.filled) return@forEachIndexed
            val a = base + (i - (n - 1) / 2f) * FAN
            out += SlotGhost(slot, origin.x, origin.y,
                origin.x + cos(a) * CHILD_DIST, origin.y + sin(a) * CHILD_DIST)
        }
    }

    /** Ghosts whose stub starts on the circle edge in each ghost's own direction (regular nodes). */
    private fun ghostsFromEdge(out: MutableList<SlotGhost>, center: P, edgeR: Float, slots: List<Slot>, base: Float) {
        val n = slots.size
        slots.forEachIndexed { i, slot ->
            if (slot.filled) return@forEachIndexed
            val a = base + (i - (n - 1) / 2f) * FAN
            val dx = cos(a); val dy = sin(a)
            out += SlotGhost(slot, center.x + dx * edgeR, center.y + dy * edgeR,
                center.x + dx * CHILD_DIST, center.y + dy * CHILD_DIST)
        }
    }

    // ── dragging ─────────────────────────────────────────────────────────────

    /** Translate [node] and all its descendants rigidly (the only drag mode). */
    fun drag(node: Node, dx: Float, dy: Float) {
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
}
