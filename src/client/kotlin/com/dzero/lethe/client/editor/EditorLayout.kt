package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.GlyphInstance
import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.NumberNode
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

    // S3: current (eased) ring angle per multi-glyph-ring glyph, keyed by identity so index shifts on
    // add/remove are handled for free. Today only the root effect ring uses it; general for node rings later.
    private val ringAngle = IdentityHashMap<GlyphInstance, Float>()

    // S5a: per-empty-slot ghost appear factor (0→1), keyed by identity; eased in [tick], read by the renderer.
    private val ghostAnim = IdentityHashMap<Slot, Float>()

    // 1.2: per-node empty-subject ghost-triangle appear factor (0→1), eased in [tick]. Keyed by the node
    // that needs a subject but has none yet, so it fades in like a value-slot ghost.
    private val subjGhostAnim = IdentityHashMap<Node, Float>()

    companion object {
        // ── grid standardization (ST5) ───────────────────────────────────────
        // Everything is tied to one base unit: the drawing-grid cell [CELL]. The root inner circle's
        // inscribed square is exactly [K]×[K] cells, so a glyph drawn inside lands on the same lattice.
        // CELL is back-solved to preserve the current on-screen root size (Ø ≈ 200px), and every radius
        // / distance below is an integer cell count so rims and snapped centres land on grid lines.
        const val K = 32                       // cells across the root inner-circle diameter
        const val ROOT_R = 100f                // = (K/2)·CELL by construction (the anchor size)
        const val CELL = 2f * ROOT_R / K       // world units per grid cell (= 6.25; ≈ old SPACING 6)

        const val NODE_R = 52f          // legacy fixed radius (kept for reference); regular nodes are adaptive (§9b)
        const val NODE_BASE_R = 4 * CELL      // §9b: compact value/operator node; tighter around the glyph (ST6) (25)
        const val NODE_GLYPH_R = 1 * CELL     // §9b Δg: per ring glyph, so 4+ glyphs don't crowd (6.25)
        const val GAP_W = 3 * CELL            // inner→outer band width (the root's embed slot); also outer-arc offset (18.75)
        const val ARC_HIT = 10f        // commit-gesture tolerance around the outer rim (screen tolerance, not a structural size)
        const val GHOST_R = 4 * CELL          // empty sprouted-slot ghost radius (25)
        const val GHOST_DIST = 14 * CELL      // ghost centre offset from its stub origin — hugs the parent (87.5)
        const val NUM_DIGIT_R = 1.2f * CELL   // per-digit display radius in a number circle (7.5)
        const val TRI_NODE = 3 * CELL         // subject-triangle circumradius (1.2: outside the circle) (18.75)
        const val SUBJ_GAP = 2 * CELL         // clearance between a node's rim and its outside subject triangle (12.5)
        const val ROOT_CONTENT_R = 11 * CELL  // effect ring radius; nearer the rim, less glyph↔circle gap (ST6) (68.75)
        // Glyph-hit radii (subtask 2), mirroring EditorRenderer's display radii.
        const val GLYPH_HIT_R = 12f            // effect-ring / gap / node-head glyph (= renderer GLYPH_RING/GLYPH_HEAD)
        private const val TRI_GLYPH_FIT = 0.45f   // subject glyph fits the triangle incircle (= renderer)
        private const val GAP_CENTER = (3.0 * Math.PI / 4.0).toFloat()  // outer-arc opening, lower-left (= renderer)
        private const val GAP_HALF_ARC = 0.45f    // embed/activation spread around the opening (= renderer)
        private const val GAP_HALF_DEG = 15.0     // half-width of the outer-arc opening (= renderer)
        private const val RING_RATE = 8f          // S3: effect-ring reflow ease rate (~0.3 s)
        private const val GHOST_RATE = 9f         // S5a: ghost appear-in ease rate (~0.3 s)
        private const val CHILD_DIST = 30 * CELL  // (187.5)
        private val FAN = Math.toRadians(42.0).toFloat()
        private const val TWO_PI = (Math.PI * 2.0).toFloat()
        private const val UP = (-Math.PI / 2.0).toFloat()
        private const val DOWN = (Math.PI / 2.0).toFloat()

        /** Snap a world coordinate to the nearest grid line, so circle centres sit on the lattice. */
        fun snap(v: Float): Float = Math.round(v / CELL) * CELL
    }

    /**
     * Anchor of root effect glyph [i] on the content ring (clockwise from top) — the single source of
     * truth for where its label sits and where its argument wires/ghosts originate.
     */
    fun effectAnchor(root: RootNode, p: P, i: Int): P {
        // Read the eased angle (advanced only in [tick]); fall back to the target when not yet seeded
        // (e.g. recenter() right after a placement, before the next frame's tick).
        val a = ringAngle[root.glyphs[i]] ?: ringTarget(root, i)
        return P(p.x + cos(a) * ROOT_CONTENT_R, p.y + sin(a) * ROOT_CONTENT_R)
    }

    /** The count-derived slot angle of root effect glyph [i] (clockwise from top). */
    private fun ringTarget(root: RootNode, i: Int): Float =
        UP + TWO_PI * i / root.glyphs.size.coerceAtLeast(1)

    /**
     * Advance per-frame layout animations (S3). Eases each root effect glyph's ring angle toward its
     * count-derived slot (shortest angular path) so siblings slide on add/remove; a new glyph starts at
     * its target (its own entrance is S4's job), and entries for removed glyphs are pruned.
     */
    fun tick(dt: Float) {
        val glyphs = root.glyphs
        glyphs.forEachIndexed { i, g ->
            val cur = ringAngle[g]
            if (cur == null) { ringAngle[g] = ringTarget(root, i); return@forEachIndexed }
            var target = ringTarget(root, i)
            val half = TWO_PI / 2f
            while (target - cur > half) target -= TWO_PI
            while (target - cur < -half) target += TWO_PI
            ringAngle[g] = approach(cur, target, dt, RING_RATE)
        }
        ringAngle.keys.retainAll(glyphs.toSet())   // prune glyphs that left the ring

        // S5a: ease each currently-empty slot's ghost appear 0→1 (new slots start at 0); prune the rest.
        val empties = emptyGhosts()
        empties.forEach { gh -> ghostAnim[gh.slot] = approach(ghostAnim[gh.slot] ?: 0f, 1f, dt, GHOST_RATE) }
        ghostAnim.keys.retainAll(empties.map { it.slot }.toSet())

        // 1.2: ease each empty subject ghost-triangle 0→1; prune nodes that filled or lost their subject.
        val needing = subjectNeeders()
        needing.forEach { n -> subjGhostAnim[n] = approach(subjGhostAnim[n] ?: 0f, 1f, dt, GHOST_RATE) }
        subjGhostAnim.keys.retainAll(needing.toSet())
    }

    /** Current ghost appear factor (0→1) for an empty [slot]; 0 if it just sprouted / isn't tracked yet. */
    fun ghostAppear(slot: Slot): Float = ghostAnim[slot] ?: 0f

    /** Appear factor (0→1) for a node's empty subject ghost triangle; 0 until tracked. */
    fun subjectGhostAppear(node: Node): Float = subjGhostAnim[node] ?: 0f

    /** Nodes that require a subject but have none filled yet (the empty subject ghost triangles). */
    private fun subjectNeeders(): List<Node> =
        allNodes().filter { it !== root && it.needsSubject && it.triangle == null }

    /**
     * 1.2: where a node's subject triangle sits — just outside the circle rim in the outward direction
     * (away from the parent), where accessors have no competing value-slot ghosts.
     */
    fun subjectTriPos(node: Node): P {
        val p = pos(node)
        val base = atan2(p.y - parentY(node), p.x - parentX(node))
        val dist = radiusOf(node) + SUBJ_GAP + TRI_NODE
        return P(p.x + cos(base) * dist, p.y + sin(base) * dist)
    }

    /** Drop layout state for a removed [node] and its subtree, after its fade-out finishes (S5b). */
    fun forget(node: Node) { for (n in subtree(node)) pos.remove(n) }

    /**
     * A computed (never stored) position for one *empty* sprouted slot. [originX]/[originY] is the
     * parent glyph centre the stub draws from, [parentR] its fade radius; ([x],[y]) is the ghost centre.
     */
    class SlotGhost(val slot: Slot, val originX: Float, val originY: Float, val parentR: Float, val x: Float, val y: Float)

    init { pos[root] = P(snap(anchorX), snap(anchorY)) }

    /**
     * §9b: regular-node radius is continuous in content — `base + has_triangle·Δt + glyph_count·Δg` — so
     * target-bearing nodes read substantial while plain value/operator nodes stay compact. The root keeps
     * its fixed [ROOT_R] (its effect ring / gap geometry is tuned to it).
     */
    fun radiusOf(node: Node): Float {
        if (node === root) return ROOT_R
        // A number circle widens with its digit count so the digit ring fits (3.0).
        if (node is NumberNode)
            return maxOf(NODE_BASE_R, numberRingR(node.glyphs.size) + NUM_DIGIT_R + 0.5f * CELL)
        val glyphCount = if (node.head != null) 1 else 0
        // 1.2: the subject triangle is outside the circle now, so it adds no inner room.
        return NODE_BASE_R + glyphCount * NODE_GLYPH_R
    }
    /** Radius of the digit ring inside a number circle of [count] digits (0 for ≤1 — centred). */
    fun numberRingR(count: Int): Float =
        if (count <= 1) 0f else (NUM_DIGIT_R * 1.3f / Math.sin(Math.PI / count)).toFloat()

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
                pos[child] = P(snap(parent.x + cos(a) * CHILD_DIST), snap(parent.y + sin(a) * CHILD_DIST))
            }
        }
    }

    // ── hit-testing ────────────────────────────────────────────────────────────

    /**
     * The two endpoints of the outer-arc opening (item 4): invisible handles the confirm gesture drags
     * a straight chord between. Both sit on the outer ring at the gap's edges (lower-left).
     */
    fun gapEdges(): Pair<P, P> {
        val rp = pos(root)
        val outerR = ROOT_R + GAP_W
        val h = Math.toRadians(GAP_HALF_DEG).toFloat()
        return P(rp.x + outerR * cos(GAP_CENTER - h), rp.y + outerR * sin(GAP_CENTER - h)) to
            P(rp.x + outerR * cos(GAP_CENTER + h), rp.y + outerR * sin(GAP_CENTER + h))
    }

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

    /**
     * The glyph under the point (subtask 2 RMB-delete), nearest-first, or null. Mirrors the render
     * geometry, so only a drawn glyph hits — never a bare circle interior or a ghost.
     */
    fun glyphAt(px: Float, py: Float): GlyphHit? {
        var best: GlyphHit? = null
        var bestD = Float.MAX_VALUE
        fun consider(hit: GlyphHit, cx: Float, cy: Float, r: Float) {
            val d = hypot(px - cx, py - cy)
            if (d <= r && d < bestD) { best = hit; bestD = d }
        }
        for (node in allNodes()) {
            val p = pos(node)
            if (node is RootNode) {
                node.glyphs.forEachIndexed { i, _ ->
                    val a = effectAnchor(node, p, i)
                    consider(GlyphHit.EffectGlyph(node, i), a.x, a.y, GLYPH_HIT_R)
                }
                // Gap glyphs in the renderer's order: embed then activation, spread across the opening.
                val gap = buildList {
                    if (node.embed != null) add(false)
                    if (node.activation != null) add(true)
                }
                val bandR = ROOT_R + GAP_W / 2f
                gap.forEachIndexed { i, isAct ->
                    val a = GAP_CENTER + if (gap.size == 1) 0f else GAP_HALF_ARC * (2f * i / (gap.size - 1) - 1f)
                    consider(GlyphHit.GapGlyph(node, isAct), p.x + bandR * cos(a), p.y + bandR * sin(a), GLYPH_HIT_R)
                }
                // 1.2: the root no longer has a subject triangle.
            } else if (node is NumberNode) {
                // RMB anywhere on a number circle deletes the whole number.
                if (node.glyphs.isNotEmpty())
                    consider(GlyphHit.NodeHead(node), p.x, p.y, radiusOf(node))
            } else {
                // Head glyph is always centred now (the subject triangle moved outside the circle).
                node.head?.let { consider(GlyphHit.NodeHead(node), p.x, p.y, GLYPH_HIT_R) }
                if (node.triangle != null) {
                    val tp = subjectTriPos(node)
                    consider(GlyphHit.NodeSubject(node), tp.x, tp.y, TRI_NODE * TRI_GLYPH_FIT)
                }
            }
        }
        return best
    }

    /** The working sub-region under the point, innermost-first, or null. Mirrors the render geometry. */
    fun dropTargetAt(px: Float, py: Float): DropTarget? {
        // 1. empty value-slot ghosts — smallest, highest priority.
        for (g in emptyGhosts())
            if (hypot(px - g.x, py - g.y) <= GHOST_R) return DropTarget.ValueSlot(g.slot)

        // 1b. existing number circles — a drawn digit/sign/point appends to it (3.0).
        for (node in allNodes()) {
            if (node !is NumberNode) continue
            val p = pos(node)
            if (hypot(px - p.x, py - p.y) <= radiusOf(node)) return DropTarget.NumberCircle(node)
        }

        // 2. subject triangles — now just outside each node's circle (1.2).
        for (node in allNodes()) {
            if (node === root || !node.needsSubject) continue
            val tp = subjectTriPos(node)
            if (hypot(px - tp.x, py - tp.y) <= TRI_NODE + 4f) return DropTarget.Triangle(node)
        }

        // 3. root interior → effect ring; surrounding band → gap.
        val rp = pos(root)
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
                    ghostsRadiating(out, anchor, GLYPH_HIT_R, eff.inputs, radial(p, anchor))
                }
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
    fun seedAt(node: Node, x: Float, y: Float) { pos[node] = P(snap(x), snap(y)) }

    /** Ghosts whose stub starts at the parent glyph centre [origin] ([parentR] = its fade radius), fanning outward. */
    private fun ghostsRadiating(out: MutableList<SlotGhost>, origin: P, parentR: Float, slots: List<Slot>, base: Float) {
        val n = slots.size
        slots.forEachIndexed { i, slot ->
            if (slot.filled) return@forEachIndexed
            val a = base + (i - (n - 1) / 2f) * FAN
            out += SlotGhost(slot, origin.x, origin.y, parentR,
                origin.x + cos(a) * GHOST_DIST, origin.y + sin(a) * GHOST_DIST)
        }
    }

    /** Ghosts for a regular node's slots: stub from the node centre (fade radius [edgeR]), ghost fanned outward. */
    private fun ghostsFromEdge(out: MutableList<SlotGhost>, center: P, edgeR: Float, slots: List<Slot>, base: Float) {
        val n = slots.size
        slots.forEachIndexed { i, slot ->
            if (slot.filled) return@forEachIndexed
            val a = base + (i - (n - 1) / 2f) * FAN
            val dx = cos(a); val dy = sin(a)
            // The ghost sits GHOST_DIST beyond the rim so it hugs the node; the stub runs from the centre.
            out += SlotGhost(slot, center.x, center.y, edgeR,
                center.x + dx * (edgeR + GHOST_DIST), center.y + dy * (edgeR + GHOST_DIST))
        }
    }

    // ── dragging ─────────────────────────────────────────────────────────────

    /** Translate [node] and all its descendants rigidly (the only drag mode). Free motion — the subtree
     *  is re-snapped to the lattice only when the drag ends ([snapToGrid]); snapping mid-drag would round
     *  away sub-cell deltas every event and the node would never move. */
    fun drag(node: Node, dx: Float, dy: Float) {
        for (n in subtree(node)) pos[n]?.let { it.x += dx; it.y += dy }
    }

    /** Snap a just-dragged [node] back onto the lattice, shifting its whole subtree by the same offset so
     *  it stays rigid; since every node started grid-aligned, the shared offset re-aligns all of them. */
    fun snapToGrid(node: Node) {
        val p = pos[node] ?: return
        val ddx = snap(p.x) - p.x
        val ddy = snap(p.y) - p.y
        for (n in subtree(node)) pos[n]?.let { it.x += ddx; it.y += ddy }
    }

    // ── graph helpers ──────────────────────────────────────────────────────────

    private fun childrenOf(node: Node): List<Node> =
        if (node is RootNode) effectChildren(node)
        else node.head?.inputs?.mapNotNull { it.child } ?: emptyList()

    private fun effectChildren(root: RootNode): List<Node> =
        root.glyphs.flatMap { eff -> eff.inputs.mapNotNull { it.child } }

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
