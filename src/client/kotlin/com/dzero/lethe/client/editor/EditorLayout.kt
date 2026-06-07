package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.GlyphInstance
import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.ConditionNode
import com.dzero.lethe.spell.editor.NumberNode
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.Slot
import com.dzero.lethe.spell.editor.SpellLayout
import com.dzero.lethe.spell.glyph.ValueType
import java.util.Collections
import java.util.IdentityHashMap
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Client-side layout for the editor canvas. The **root and its effects** keep their fixed geometry
 * (the root is the hub at the anchor; each effect sits at an evenly-spaced angle on the content ring,
 * [effectAnchor]). Everything below — the argument [Node]s and their empty-slot ghosts — is positioned
 * by the pure [SpellLayout] mandala: `graph -> form`. This class no longer stores hand-placed,
 * draggable positions; instead it **eases** its current positions toward the layout's targets each
 * [tick] (new vertices grow outward from the centre), so reflow on every edit animates.
 */
class EditorLayout(val root: RootNode, private val anchorX: Float, private val anchorY: Float) {

    class P(var x: Float, var y: Float)

    /** The hub centre — fixed; the whole mandala is laid out around it. */
    private val rootP = P(snap(anchorX), snap(anchorY))

    /** Whole-graph rotation offset (subtask 4 gesture); added to every effect's ring angle. */
    var rotation: Float = 0f

    // Collapsed targets (2b), keyed by identity. A collapsed effect/node renders as a visible leaf: its
    // subtree is dropped from [SpellLayout], hit-testing and rendering (a rotating dot badge marks it).
    private val collapsed: MutableSet<Any> = Collections.newSetFromMap(IdentityHashMap())

    // Eased current positions for the argument subtree, keyed by identity. Targets come from SpellLayout
    // (recomputed each [tick] / [refresh]); these chase them. Argument nodes are *not* pruned on remove —
    // the renderer fades a detached subtree out and calls [forget] when done.
    private val curNode = IdentityHashMap<Node, P>()
    private val curGhost = IdentityHashMap<Slot, P>()
    private val appearNode = IdentityHashMap<Node, Float>()   // 0→1 appear/fade factor (ease + fade-in)
    private val morphNode = IdentityHashMap<Node, Float>()    // 1.6: 0→1 ghost-circle→shape morph (slower, alpha-independent)
    private val appearGhost = IdentityHashMap<Slot, Float>()

    private var targetNodes: Map<Node, SpellLayout.Pos> = emptyMap()
    private var targetGhosts: Map<Slot, SpellLayout.Pos> = emptyMap()
    // if_else condition tokens: a flat ring of glyphs inside the circle, eased like number digits (a
    // fresh token grows from the centre, a reorder/repack slides it). Keyed by the token Node identity.
    private val curToken = IdentityHashMap<Node, P>()
    private val appearToken = IdentityHashMap<Node, Float>()

    // Current (eased) effect ring angle per effect glyph, keyed by identity so index shifts on add/remove
    // are handled for free; arguments follow their effect via these angles fed into SpellLayout.
    private val ringAngle = IdentityHashMap<GlyphInstance, Float>()

    // Per-digit eased position + appear factor inside number circles (3.0): digits ease around their
    // ring like effects ease around the root ring (a new digit grows out from the circle centre, a
    // reorder slides it to its new slot). Keyed by identity so index/count shifts handle themselves.
    private val curDigit = IdentityHashMap<GlyphInstance, P>()
    private val appearDigit = IdentityHashMap<GlyphInstance, Float>()

    // Per-node empty-subject ghost-triangle appear factor (0→1); subjects are decorations outside the
    // SpellLayout mandala, so they keep their own easing.
    private val subjGhostAnim = IdentityHashMap<Node, Float>()
    // Per-node *filled*-subject show factor (1=shown, 0=hidden); fades out when the node collapses (2b).
    private val subjShowAnim = IdentityHashMap<Node, Float>()

    companion object {
        // ── grid standardization (ST5) ───────────────────────────────────────
        const val K = 32                       // cells across the root inner-circle diameter
        const val ROOT_R = 100f                // = (K/2)·CELL by construction (the anchor size)
        const val CELL = 2f * ROOT_R / K       // world units per grid cell (= 6.25)

        const val NODE_BASE_R = 4 * CELL      // number-node minimum radius floor (25)
        const val SINGLE_NODE_R = 3 * CELL    // 1.6: single-glyph rhombus circumradius — compact (18.75)
        const val IF_RING_FLOOR = 3 * CELL     // minimum radius of the condition-token ring inside an if_else (18.75)
        const val IF_ELSE_ID = "lethe:if_else"
        const val GAP_W = 3 * CELL            // inner→outer band width (the root's embed slot) (18.75)
        const val ARC_HIT = 10f               // commit-gesture tolerance around the outer rim
        const val GHOST_R = 4 * CELL          // empty sprouted-slot ghost radius (25)
        const val NUM_DIGIT_R = 1.2f * CELL   // per-digit display radius in a number circle (7.5)
        const val TRI_NODE = 3 * CELL         // subject-triangle circumradius (1.2: outside the circle) (18.75)
        const val SUBJ_GAP = 2 * CELL         // clearance between a node's rim and its outside subject triangle (12.5)
        const val ROOT_CONTENT_R = 11 * CELL  // effect ring radius (68.75)
        const val GLYPH_HIT_R = 12f           // effect-ring / gap / node-head glyph hit radius
        private const val TRI_GLYPH_FIT = 0.45f
        private const val GAP_CENTER = (3.0 * Math.PI / 4.0).toFloat()  // outer-arc opening, lower-left
        private const val GAP_HALF_ARC = 0.45f
        private const val GAP_HALF_DEG = 15.0
        private const val RING_RATE = 8f          // effect-ring reflow ease rate
        private const val GHOST_RATE = 9f         // ghost appear-in ease rate
        private const val POS_RATE = 9f           // argument-node position ease rate (reflow tween)
        private const val APPEAR_RATE = 9f        // argument-node appear/fade ease rate
        private const val MORPH_RATE = 5f         // 1.6: ghost-circle→shape morph rate (slower than appear, so it reads)
        private const val FADE_GONE = 0.02f       // appear factor below which a fading-out node is dropped
        private const val TWO_PI = (Math.PI * 2.0).toFloat()
        private const val UP = (-Math.PI / 2.0).toFloat()

        /** Snap a world coordinate to the nearest grid line, so the hub centre sits on the lattice. */
        fun snap(v: Float): Float = Math.round(v / CELL) * CELL
    }

    /**
     * Anchor of root effect glyph [i] on the content ring (clockwise from top) — the single source of
     * truth for where its label sits and where its argument wires/ghosts originate.
     */
    fun effectAnchor(root: RootNode, p: P, i: Int): P {
        val a = ringAngle[root.glyphs[i]] ?: ringTarget(root, i)
        return P(p.x + cos(a) * ROOT_CONTENT_R, p.y + sin(a) * ROOT_CONTENT_R)
    }

    /** The count-derived slot angle of root effect glyph [i] (clockwise from top), plus [rotation]. */
    private fun ringTarget(root: RootNode, i: Int): Float =
        UP + rotation + TWO_PI * i / root.glyphs.size.coerceAtLeast(1)

    /** Current eased effect ring angle of glyph [i] (target if not yet seeded). */
    private fun ringAngleOf(i: Int): Float = ringAngle[root.glyphs[i]] ?: ringTarget(root, i)

    /** Recompute the mandala targets from the live graph and current eased effect angles. Called each
     *  [tick]; also call after a structural edit so on-demand reads ([pos]/[ghostPos]) are fresh. */
    fun refresh() {
        val angles = root.glyphs.indices.map { ringAngleOf(it) }
        val res = SpellLayout.compute(root, rootP.x, rootP.y, angles, ::isCollapsed)
        targetNodes = res.nodes
        targetGhosts = res.ghosts
    }

    // ── collapse (2b) ────────────────────────────────────────────────────────────

    /** Whether [target] (an effect [GlyphInstance] or a [Node]) has its subtree hidden. */
    fun isCollapsed(target: Any): Boolean = target in collapsed

    /** Toggle the collapsed state of [target]; the next [tick]/[refresh] reflows the mandala to fit. */
    fun toggleCollapse(target: Any) { if (!collapsed.remove(target)) collapsed.add(target) }

    /** The currently-collapsed targets (effects/nodes), for draft persistence. */
    fun collapsedTargets(): List<Any> = collapsed.toList()

    /** Mark [target] collapsed (idempotent) — used to restore the persisted fold state on draft load. */
    fun collapse(target: Any) { collapsed.add(target) }

    /** Ring levels hidden under a collapsed [target] — drives the badge's dot count (1 per depth). 0 if
     *  not collapsed or nothing below. Walks the *full* (unpruned) subtree, so it counts what's hidden. */
    fun hiddenDepth(target: Any): Int {
        if (target !in collapsed) return 0
        // Depth below a node: its deepest filled slot-child chain, and a present subject counts as a level.
        fun depthOf(node: Node): Int {
            val kidDepth = childrenOf(node).maxOfOrNull { 1 + depthOf(it) } ?: 0
            return maxOf(kidDepth, if (node.triangle != null) 1 else 0)
        }
        return when (target) {
            is GlyphInstance -> target.inputs.mapNotNull { it.child }.maxOfOrNull { 1 + depthOf(it) } ?: 0
            is Node -> depthOf(target)
            else -> 0
        }
    }

    /**
     * Advance per-frame layout animations: ease effect ring angles, recompute mandala targets, then
     * ease argument-node + ghost positions toward them (new vertices start at the hub centre and grow
     * out), plus the empty-subject ghost triangles.
     */
    fun tick(dt: Float) {
        // 1. effect ring angles ease toward their count-derived slots (shortest angular path).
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
        ringAngle.keys.retainAll(glyphs.toSet())

        // 2. mandala targets from the eased angles.
        refresh()

        // 3. argument nodes ease toward target; a new one grows from its parent's position (so an
        //    expanded subtree unfolds outward, not from the hub centre).
        for ((node, tp) in targetNodes) {
            val c = curNode.getOrPut(node) { appearNode[node] = 0f; morphNode[node] = 0f; parentStart(node) }
            c.x = approach(c.x, tp.x, dt, POS_RATE)
            c.y = approach(c.y, tp.y, dt, POS_RATE)
            appearNode[node] = approach(appearNode[node] ?: 0f, 1f, dt, APPEAR_RATE)
            morphNode[node] = approach(morphNode[node] ?: 0f, 1f, dt, MORPH_RATE)
        }

        // 3b. nodes hidden by a collapse (still in the model, but not laid out): retract toward their
        //     parent while fading out (2b ease+fade), then drop. Deleted nodes (not in the model) are
        //     left to the renderer's own fade-out path, so we skip them here.
        val live = allNodes().toCollection(Collections.newSetFromMap(IdentityHashMap()))
        val hiding = curNode.keys.filter { it !in targetNodes && it in live }
        for (node in hiding) {
            val c = curNode[node] ?: continue
            val pp = parentStart(node)
            c.x = approach(c.x, pp.x, dt, POS_RATE)
            c.y = approach(c.y, pp.y, dt, POS_RATE)
            val a = approach(appearNode[node] ?: 1f, 0f, dt, APPEAR_RATE)
            appearNode[node] = a
            if (a < FADE_GONE) { curNode.remove(node); appearNode.remove(node) }
        }

        // 4. ghosts ease likewise, but are pruned to the live empty slots (no fade-out).
        for ((slot, tp) in targetGhosts) {
            val c = curGhost.getOrPut(slot) { appearGhost[slot] = 0f; P(rootP.x, rootP.y) }
            c.x = approach(c.x, tp.x, dt, POS_RATE)
            c.y = approach(c.y, tp.y, dt, POS_RATE)
            appearGhost[slot] = approach(appearGhost[slot] ?: 0f, 1f, dt, GHOST_RATE)
        }
        curGhost.keys.retainAll(targetGhosts.keys)
        appearGhost.keys.retainAll(targetGhosts.keys)

        // 5. subject triangles (decorations outside the mandala): fade in when shown, out when the node
        //    collapses (2b ease+fade), matching the argument nodes. Empty → ghost-triangle factor;
        //    filled → show factor (the renderer also retracts it into the node as it hides).
        val subjNodes = visibleNodes().filter { it !== root && it.needsSubject }
        val empties = subjNodes.filter { it.triangle == null }
        empties.forEach { n -> subjGhostAnim[n] = approach(subjGhostAnim[n] ?: 0f, if (isCollapsed(n)) 0f else 1f, dt, GHOST_RATE) }
        subjGhostAnim.keys.retainAll(empties.toSet())
        val filled = subjNodes.filter { it.triangle != null }
        filled.forEach { n -> subjShowAnim[n] = approach(subjShowAnim[n] ?: (if (isCollapsed(n)) 0f else 1f), if (isCollapsed(n)) 0f else 1f, dt, GHOST_RATE) }
        subjShowAnim.keys.retainAll(filled.toSet())

        // 6. number-circle digits ease toward their ring slot (mirrors the root ring): a fresh digit
        //    grows out from the circle centre, a reorder/repack slides it. Removed digits fall to the
        //    renderer's own glyph fade-out (via killGlyph), so they aren't retracted here.
        val liveDigits = Collections.newSetFromMap<GlyphInstance>(IdentityHashMap())
        for (node in visibleNodes()) {
            if (node !is NumberNode) continue
            node.glyphs.forEachIndexed { i, gi ->
                liveDigits.add(gi)
                val tp = numberDigitAnchor(node, i)
                // Copy: pos(node) hands back the node's shared mutable P — easing it would corrupt the
                // node (and every digit would alias the same point, collapsing them to the centre).
                val c = curDigit.getOrPut(gi) { appearDigit[gi] = 0f; val s = pos(node); P(s.x, s.y) }
                c.x = approach(c.x, tp.x, dt, POS_RATE)
                c.y = approach(c.y, tp.y, dt, POS_RATE)
                appearDigit[gi] = approach(appearDigit[gi] ?: 0f, 1f, dt, APPEAR_RATE)
            }
        }
        curDigit.keys.retainAll(liveDigits)
        appearDigit.keys.retainAll(liveDigits)

        // 7. if_else condition tokens ease toward their ring slot, exactly like number digits.
        val liveTokens = Collections.newSetFromMap<Node>(IdentityHashMap())
        for (node in visibleNodes()) {
            if (node !is ConditionNode) continue
            node.tokens.forEachIndexed { i, tok ->
                liveTokens.add(tok)
                val tp = conditionTokenAnchor(node, i)
                val c = curToken.getOrPut(tok) { appearToken[tok] = 0f; val s = pos(node); P(s.x, s.y) }
                c.x = approach(c.x, tp.x, dt, POS_RATE)
                c.y = approach(c.y, tp.y, dt, POS_RATE)
                appearToken[tok] = approach(appearToken[tok] ?: 0f, 1f, dt, APPEAR_RATE)
            }
        }
        curToken.keys.retainAll(liveTokens)
        appearToken.keys.retainAll(liveTokens)
    }

    /** Current ghost appear factor (0→1) for an empty [slot]; 0 if it just sprouted / isn't tracked yet. */
    fun ghostAppear(slot: Slot): Float = appearGhost[slot] ?: 0f

    /** Appear/fade factor (0→1) for an argument [node] — for the renderer's grow/fade in & out. */
    fun nodeAppear(node: Node): Float = appearNode[node] ?: 0f

    /** 1.6 ghost-circle→shape morph factor (0→1) for [node]; defaults to 1 (fully morphed) when untracked. */
    fun nodeMorph(node: Node): Float = morphNode[node] ?: 1f

    /** True while [node] is laid out (a non-collapsed argument node) — the renderer draws it at full reach. */
    fun isVisible(node: Node): Boolean = targetNodes.containsKey(node)

    /** True while [node] is hidden (collapsed/removed) but still fading out — the renderer keeps drawing
     *  it (retracting + fading) until [tick] drops it. */
    fun isFading(node: Node): Boolean =
        !targetNodes.containsKey(node) && curNode.containsKey(node) && (appearNode[node] ?: 0f) > FADE_GONE

    /** Start position for a freshly-tracked [node]: its parent's current centre (grow-from-parent). */
    private fun parentStart(node: Node): P = parentOf(node)?.let { val p = pos(it); P(p.x, p.y) } ?: P(rootP.x, rootP.y)

    /** Appear factor (0→1) for a node's empty subject ghost triangle; 0 until tracked. */
    fun subjectGhostAppear(node: Node): Float = subjGhostAnim[node] ?: 0f

    /** Show factor (1=shown, 0=hidden) for a node's *filled* subject triangle; fades out on collapse.
     *  When the anim entry is gone (node no longer in [visibleNodes] — e.g. hidden under a collapsed
     *  ancestor), a collapsed node defaults to hidden so its subject can't snap back during the
     *  ancestor's collapse animation. */
    fun subjectShow(node: Node): Float = subjShowAnim[node] ?: if (isCollapsed(node)) 0f else 1f

    /**
     * Where a node's subject triangle sits — just outside the circle rim in the outward direction
     * (away from the parent), where accessors have no competing value-slot ghosts.
     */
    fun subjectTriPos(node: Node): P {
        val p = pos(node)
        val base = atan2(p.y - parentY(node), p.x - parentX(node))
        val dist = radiusOf(node) + SUBJ_GAP + TRI_NODE
        return P(p.x + cos(base) * dist, p.y + sin(base) * dist)
    }

    /** Drop eased layout state for a removed [node] and its subtree, after its fade-out finishes. */
    fun forget(node: Node) {
        for (n in subtree(node)) { curNode.remove(n); appearNode.remove(n); morphNode.remove(n) }
    }

    /**
     * A computed (never stored) position for one *empty* sprouted slot. [originX]/[originY] is the
     * parent glyph centre the stub draws from, [parentR] its fade radius; ([x],[y]) is the ghost centre.
     */
    class SlotGhost(val slot: Slot, val originX: Float, val originY: Float, val parentR: Float, val x: Float, val y: Float)

    /**
     * Regular-node radius: `base + glyph_count·Δg`. A number circle widens with its digit count so the
     * digit ring fits (3.0). The root keeps its fixed [ROOT_R].
     */
    fun radiusOf(node: Node): Float {
        if (node === root) return ROOT_R
        // if_else container: a circle sized to hold its condition-token ring (like a number circle).
        if (node is ConditionNode)
            return conditionRingR(node.tokens.size) + NUM_DIGIT_R + 0.5f * CELL
        if (node is NumberNode)
            return maxOf(NODE_BASE_R, numberRingR(node.glyphs.size) + NUM_DIGIT_R + 0.5f * CELL)
        // An entity selector renders as a triangle; keep it the same compact size as a subject triangle
        // (not the larger circle-node radius), so target triangles match subject triangles everywhere.
        if (node.head?.def?.returns == ValueType.ENTITY) return TRI_NODE
        return SINGLE_NODE_R
    }

    /** Radius of the digit ring inside a number circle of [count] digits (0 for ≤1 — centred). */
    fun numberRingR(count: Int): Float =
        if (count <= 1) 0f else (NUM_DIGIT_R * 1.3f / Math.sin(Math.PI / count)).toFloat()

    /** Radius of the condition-token ring inside an if_else circle — always > 0 (the centre holds the
     *  if_else glyph, so even a single token sits on the ring), floored so few tokens stay readable. */
    fun conditionRingR(count: Int): Float =
        maxOf(IF_RING_FLOOR, (NUM_DIGIT_R * 1.3f / Math.sin(Math.PI / maxOf(count, 2))).toFloat())

    /** Eased screen/world position of [node]: the hub for the root, else the eased mandala position
     *  (falling back to the freshly-computed target when not yet eased — e.g. right after a placement). */
    fun pos(node: Node): P {
        if (node === root) return rootP
        curNode[node]?.let { return it }
        return targetNodes[node]?.let { P(it.x, it.y) } ?: P(rootP.x, rootP.y)
    }

    /**
     * Seed a freshly-created [node]'s *current* eased position (and mark it already appeared) so it
     * eases out from ([x],[y]) instead of flying in from the hub centre — used when a node fills a
     * ghost, so it starts where the user saw the ghost. Targets still come from [SpellLayout].
     */
    fun seedAt(node: Node, x: Float, y: Float) {
        curNode[node] = P(x, y)
        appearNode[node] = 1f
    }

    /** Anchor of digit [i] in number circle [node] (clockwise from top; a lone digit sits centred) —
     *  the single source of truth shared by the renderer and per-digit hit-testing (3.0). */
    fun numberDigitAnchor(node: NumberNode, i: Int): P {
        val p = pos(node)
        val n = node.glyphs.size
        if (n <= 1) return p
        val a = UP + TWO_PI * i / n
        val ringR = numberRingR(n)
        return P(p.x + ringR * cos(a), p.y + ringR * sin(a))
    }

    /** Eased screen position of digit [i] in number circle [node] (its target if not yet ticked). */
    fun digitPos(node: NumberNode, i: Int): P =
        node.glyphs.getOrNull(i)?.let { curDigit[it] } ?: numberDigitAnchor(node, i)

    /** Appear factor (0→1) of a digit glyph; 0 while it is freshly added / not yet ticked. */
    fun digitAppear(gi: GlyphInstance): Float = appearDigit[gi] ?: 0f

    /** Anchor of condition token [i] in if_else [node] (clockwise from top; always on the ring, since
     *  the centre holds the if_else glyph). Shared by the renderer and per-token hit-testing. */
    fun conditionTokenAnchor(node: ConditionNode, i: Int): P {
        val p = pos(node)
        val n = node.tokens.size
        if (n == 0) return p
        val a = UP + TWO_PI * i / n
        val ringR = conditionRingR(n)
        return P(p.x + ringR * cos(a), p.y + ringR * sin(a))
    }

    /** Eased screen position of condition token [i] in if_else [node] (its anchor if not yet ticked). */
    fun tokenPos(node: ConditionNode, i: Int): P =
        node.tokens.getOrNull(i)?.let { curToken[it] } ?: conditionTokenAnchor(node, i)

    /** Appear factor (0→1) of a condition token; 0 while it is freshly added / not yet ticked. */
    fun tokenAppear(token: Node): Float = appearToken[token] ?: 0f

    /** Nearest condition-token slot index in if_else [node] to a world point (live reorder). */
    fun conditionSlotAt(node: ConditionNode, wx: Float, wy: Float): Int {
        val n = node.tokens.size
        if (n <= 1) return 0
        val p = pos(node)
        val a = atan2(wy - p.y, wx - p.x)
        val k = Math.round((a - UP) / (TWO_PI / n))
        return ((k % n) + n) % n
    }

    /** Subject triangle position of an accessor condition token [i] — just outside the if_else circle,
     *  radially out past the token (mirrors EditorRenderer.drawTokenSubject). */
    fun tokenSubjectPos(node: ConditionNode, i: Int): P {
        val c = pos(node)
        val tp = tokenPos(node, i)
        val dx = tp.x - c.x
        val dy = tp.y - c.y
        val len = hypot(dx, dy).coerceAtLeast(1e-3f)
        val triR = TRI_NODE * 0.55f
        val dist = radiusOf(node) + CELL + triR
        return P(c.x + dx / len * dist, c.y + dy / len * dist)
    }

    /** Nearest effect-ring slot index to a world point — the live-reorder drop index (3.0). */
    fun effectSlotAt(wx: Float, wy: Float): Int {
        val n = root.glyphs.size
        if (n <= 1) return 0
        val a = atan2(wy - rootP.y, wx - rootP.x)
        val k = Math.round((a - (UP + rotation)) / (TWO_PI / n))
        return ((k % n) + n) % n
    }

    /** Nearest digit slot index in number circle [node] to a world point (live reorder, 3.0). */
    fun digitSlotAt(node: NumberNode, wx: Float, wy: Float): Int {
        val n = node.glyphs.size
        if (n <= 1) return 0
        val p = pos(node)
        val a = atan2(wy - p.y, wx - p.x)
        val k = Math.round((a - UP) / (TWO_PI / n))
        return ((k % n) + n) % n
    }

    /** The value slot currently holding [node] (its parent slot), or null. Call before detaching. */
    fun slotHolding(node: Node): Slot? {
        for (n in allNodes()) {
            for (s in n.slots()) if (s.child === node) return s
        }
        return null
    }

    /** Seed an empty [slot]'s ghost at its *current* eased position so it eases out from ([x],[y])
     *  (the deleted child's spot) instead of flying in from the hub centre. */
    fun seedGhost(slot: Slot, x: Float, y: Float) {
        curGhost[slot] = P(x, y)
        appearGhost[slot] = 1f
    }

    // ── hit-testing ────────────────────────────────────────────────────────────

    /**
     * The two endpoints of the outer-arc opening: invisible handles the confirm gesture drags a
     * straight chord between. Both sit on the outer ring at the gap's edges (lower-left).
     */
    fun gapEdges(): Pair<P, P> {
        val outerR = ROOT_R + GAP_W
        val h = Math.toRadians(GAP_HALF_DEG).toFloat()
        return P(rootP.x + outerR * cos(GAP_CENTER - h), rootP.y + outerR * sin(GAP_CENTER - h)) to
            P(rootP.x + outerR * cos(GAP_CENTER + h), rootP.y + outerR * sin(GAP_CENTER + h))
    }

    /** True when the point lands on the root's outer arc rim — the commit-gesture target. */
    fun onOuterArc(px: Float, py: Float): Boolean {
        val d = hypot(px - rootP.x, py - rootP.y)
        return d in (ROOT_R + GAP_W - ARC_HIT)..(ROOT_R + GAP_W + ARC_HIT)
    }

    /** Topmost node whose circle contains the point, or null. */
    fun nodeAt(px: Float, py: Float): Node? {
        var best: Node? = null
        var bestDist = Float.MAX_VALUE
        for (node in visibleNodes()) {
            val p = pos(node)
            val d = hypot(px - p.x, py - p.y)
            if (d <= radiusOf(node) && d < bestDist) { best = node; bestDist = d }
        }
        return best
    }

    /**
     * The glyph under the point (RMB-delete), nearest-first, or null. Mirrors the render geometry, so
     * only a drawn glyph hits — never a bare circle interior or a ghost.
     */
    fun glyphAt(px: Float, py: Float): GlyphHit? {
        var best: GlyphHit? = null
        var bestD = Float.MAX_VALUE
        fun consider(hit: GlyphHit, cx: Float, cy: Float, r: Float) {
            val d = hypot(px - cx, py - cy)
            if (d <= r && d < bestD) { best = hit; bestD = d }
        }
        for (node in visibleNodes()) {
            val p = pos(node)
            if (node is RootNode) {
                node.glyphs.forEachIndexed { i, _ ->
                    val a = effectAnchor(node, p, i)
                    consider(GlyphHit.EffectGlyph(node, i), a.x, a.y, GLYPH_HIT_R)
                }
                val gap = buildList {
                    if (node.embed != null) add(false)
                    if (node.activation != null) add(true)
                }
                val bandR = ROOT_R + GAP_W / 2f
                gap.forEachIndexed { i, isAct ->
                    val a = GAP_CENTER + if (gap.size == 1) 0f else GAP_HALF_ARC * (2f * i / (gap.size - 1) - 1f)
                    consider(GlyphHit.GapGlyph(node, isAct), p.x + bandR * cos(a), p.y + bandR * sin(a), GLYPH_HIT_R)
                }
            } else if (node is NumberNode) {
                node.glyphs.forEachIndexed { i, _ ->
                    val a = digitPos(node, i) // hit the eased position so clicks match the drawn glyph
                    consider(GlyphHit.NumberDigit(node, i), a.x, a.y, NUM_DIGIT_R)
                }
            } else if (node is ConditionNode) {
                node.head?.let { consider(GlyphHit.NodeHead(node), p.x, p.y, GLYPH_HIT_R) } // centre → whole node
                node.tokens.forEachIndexed { i, tok ->
                    val tpos = tokenPos(node, i)
                    consider(GlyphHit.NodeToken(node, i), tpos.x, tpos.y, NUM_DIGIT_R)
                    if (tok.triangle != null) {
                        val sp = tokenSubjectPos(node, i)
                        consider(GlyphHit.NodeSubject(tok), sp.x, sp.y, TRI_NODE * 0.55f * TRI_GLYPH_FIT)
                    }
                }
            } else {
                node.head?.let { consider(GlyphHit.NodeHead(node), p.x, p.y, GLYPH_HIT_R) }
                if (node.triangle != null && !isCollapsed(node)) {   // collapsed → subject hidden (2b)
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
        for (node in visibleNodes()) {
            if (node !is NumberNode) continue
            val p = pos(node)
            if (hypot(px - p.x, py - p.y) <= radiusOf(node)) return DropTarget.NumberCircle(node)
        }

        // 1c. if_else circles — an accessor token's subject (just outside) takes a value glyph; else a
        //     stroke anywhere inside the circle appends a condition token (the whole circle is working area).
        for (node in visibleNodes()) {
            if (node !is ConditionNode) continue
            node.tokens.forEachIndexed { i, tok ->
                if (tok.needsSubject) {
                    val sp = tokenSubjectPos(node, i)
                    if (hypot(px - sp.x, py - sp.y) <= TRI_NODE * 0.55f + 4f) return DropTarget.Triangle(tok)
                }
            }
            val p = pos(node)
            if (hypot(px - p.x, py - p.y) <= radiusOf(node)) return DropTarget.IfCircle(node)
        }

        // 2. subject triangles — just outside each node's circle (1.2); a collapsed node hides its subject.
        for (node in visibleNodes()) {
            if (node === root || !node.needsSubject || isCollapsed(node)) continue
            val tp = subjectTriPos(node)
            if (hypot(px - tp.x, py - tp.y) <= TRI_NODE + 4f) return DropTarget.Triangle(node)
        }

        // 3. root interior → effect ring; surrounding band → gap.
        val d = hypot(px - rootP.x, py - rootP.y)
        if (d <= ROOT_R) return DropTarget.EffectRing(root)
        if (d <= ROOT_R + GAP_W) return DropTarget.Gap(root)
        return null
    }

    /** Every currently-empty sprouted slot, at its eased mandala position (origin = its parent glyph). */
    fun emptyGhosts(): List<SlotGhost> {
        val out = mutableListOf<SlotGhost>()
        for (node in visibleNodes()) {
            if (node is RootNode) {
                node.glyphs.forEachIndexed { i, eff ->
                    if (isCollapsed(eff)) return@forEachIndexed   // collapsed effect: no argument ghosts
                    val anchor = effectAnchor(node, rootP, i)
                    eff.inputs.forEach { slot ->
                        if (!slot.filled) { val g = ghostP(slot); out += SlotGhost(slot, anchor.x, anchor.y, GLYPH_HIT_R, g.x, g.y) }
                    }
                }
            } else if (!isCollapsed(node)) {   // collapsed node: its empty-slot ghosts are hidden too
                val p = pos(node)
                val r = radiusOf(node)
                node.slots().forEach { slot ->
                    if (!slot.filled) { val g = ghostP(slot); out += SlotGhost(slot, p.x, p.y, r, g.x, g.y) }
                }
                // Compound-operand input ghosts (length/plus): the leader stubs from the token glyph.
                if (node is ConditionNode) node.operandSlots().forEach { (ti, slot) ->
                    if (!slot.filled) {
                        val g = ghostP(slot); val tp = tokenPos(node, ti)
                        out += SlotGhost(slot, tp.x, tp.y, NUM_DIGIT_R, g.x, g.y)
                    }
                }
            }
        }
        return out
    }

    /** Eased ghost position of an empty [slot] (target if not yet eased; hub centre as a last resort). */
    private fun ghostP(slot: Slot): P =
        curGhost[slot] ?: targetGhosts[slot]?.let { P(it.x, it.y) } ?: P(rootP.x, rootP.y)

    /** Live ghost position of an empty [slot], or null if it isn't currently an empty sprout. */
    fun ghostPos(slot: Slot): P? =
        if (targetGhosts.containsKey(slot)) ghostP(slot) else null

    // ── graph helpers ──────────────────────────────────────────────────────────

    private fun childrenOf(node: Node): List<Node> =
        if (node is RootNode) effectChildren(node)
        else node.slots().mapNotNull { it.child } + operandChildren(node)

    /** A ConditionNode's compound-operand children (length/plus inputs) — sprouted mandala children
     *  outside the ring; empty for any other node. */
    private fun operandChildren(node: Node): List<Node> =
        if (node is ConditionNode) node.operandSlots().mapNotNull { it.second.child } else emptyList()

    private fun effectChildren(root: RootNode): List<Node> =
        root.glyphs.flatMap { eff -> eff.inputs.mapNotNull { it.child } }

    fun allNodes(): List<Node> {
        val out = mutableListOf<Node>()
        fun rec(n: Node) { out += n; childrenOf(n).forEach(::rec) }
        rec(root)
        return out
    }

    /** Children of [node] that are actually shown — empty for a collapsed node, and a collapsed effect
     *  contributes none of its argument children (2b). The node/effect itself stays visible; only its
     *  subtree is hidden. */
    private fun visibleChildrenOf(node: Node): List<Node> =
        if (node is RootNode)
            root.glyphs.flatMap { eff -> if (isCollapsed(eff)) emptyList() else eff.inputs.mapNotNull { it.child } }
        else if (isCollapsed(node)) emptyList()
        else node.slots().mapNotNull { it.child } + operandChildren(node)

    /** Every node currently shown on the canvas (hidden subtrees of collapsed nodes pruned) — the set
     *  hit-testing, ghosts and rendering work over, so a collapsed subtree can't be clicked or sprout. */
    fun visibleNodes(): List<Node> {
        val out = mutableListOf<Node>()
        fun rec(n: Node) { out += n; visibleChildrenOf(n).forEach(::rec) }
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

    private fun parentX(node: Node): Float = parentOf(node)?.let { pos(it).x } ?: rootP.x
    private fun parentY(node: Node): Float = parentOf(node)?.let { pos(it).y } ?: rootP.y
}
