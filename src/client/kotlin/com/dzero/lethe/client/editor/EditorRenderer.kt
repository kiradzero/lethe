package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.EditorDiagnostics
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.network.chat.Component
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * M5.3.3: renders the editor tree from [EditorLayout]'s stored positions. Two passes — all connections
 * first, then all circles/labels on top — so wires read as a single layer *below* the circles instead
 * of cutting across outlines. Connections are cubic Béziers that leave the parent and enter the child
 * radially. Origin rules: an effect's argument starts at that effect's glyph in the inner circle; a
 * radius starts at the triangle (root centre); a regular node's inputs start at its circle edge.
 * Ordinal pips only on non-commutative parents.
 */
object EditorRenderer {

    private val INK = 0xFFB6C4FF.toInt()
    private val FAINT = 0xFF7C8AD0.toInt()
    private val ACCENT = 0xFFFFD08A.toInt()
    private val PIP = 0xFFFFFFFF.toInt()
    private val GHOST = 0x55B6C4FF            // empty drop targets: low-alpha placeholder
    private val WARN = 0xFFFF6B6B.toInt()     // unsatisfied required slot (e.g. missing subject)
    private val READY = 0xFF8AE08A.toInt()    // spell validates: outer arc cue
    private val TOP = (-PI / 2.0).toFloat()   // screen-top; angle increases clockwise (y-down)

    fun draw(g: GuiGraphicsExtractor, layout: EditorLayout, t: Float, diag: EditorDiagnostics) {
        layout.ensureSeeded()
        drawGhosts(g, layout, t)
        drawConnections(g, layout, layout.root)        // wires, below
        drawCircles(g, layout, layout.root, t, diag)    // circles/labels, on top
    }

    /** Faint placeholder circles for every empty sprouted slot, with a stub to their origin. */
    private fun drawGhosts(g: GuiGraphicsExtractor, layout: EditorLayout, t: Float) {
        for (gh in layout.emptyGhosts()) {
            val (ux, uy) = unit(gh.originX, gh.originY, gh.x, gh.y)
            wire(g, gh.originX, gh.originY, gh.x - ux * EditorLayout.GHOST_R, gh.y - uy * EditorLayout.GHOST_R, GHOST)
            val s = (System.identityHashCode(gh.slot) % 1000) / 7f
            CanvasRenderer.ring(g, gh.x, gh.y, EditorLayout.GHOST_R, GHOST, 1f, 32, t, 1.0f, s)
        }
    }

    // ── pass 1: connections (below) ──────────────────────────────────────────

    private fun drawConnections(g: GuiGraphicsExtractor, layout: EditorLayout, node: Node) {
        if (node is RootNode) {
            val p = layout.pos(node)
            effectPositions(layout, node).forEach { (eff, a) ->
                eff.inputs.forEachIndexed { i, slot ->
                    slot.child?.let { c ->
                        connect(g, layout, a.x, a.y, c, eff.def?.commutative == true, eff.inputs.size, i)
                        drawConnections(g, layout, c)
                    }
                }
            }
            node.triangle?.let { tri ->
                tri.inputs.forEachIndexed { i, slot ->
                    slot.child?.let { c ->
                        connect(g, layout, p.x, p.y, c, tri.def?.commutative == true, tri.inputs.size, i)
                        drawConnections(g, layout, c)
                    }
                }
            }
        } else {
            val p = layout.pos(node)
            val r = EditorLayout.NODE_R
            val head = node.head ?: return
            head.inputs.forEachIndexed { i, slot ->
                slot.child?.let { c ->
                    val cp = layout.pos(c)
                    val (ux, uy) = unit(p.x, p.y, cp.x, cp.y)
                    connect(g, layout, p.x + ux * r, p.y + uy * r, c, head.def?.commutative == true, head.inputs.size, i)
                    drawConnections(g, layout, c)
                }
            }
        }
    }

    /** Dashed bezier wire from origin (ox,oy) to the [child] circle edge, with optional ordinal pips. */
    private fun connect(
        g: GuiGraphicsExtractor, layout: EditorLayout, ox: Float, oy: Float,
        child: Node, commutative: Boolean, arity: Int, index: Int,
    ) {
        val cp = layout.pos(child)
        val (ux, uy) = unit(ox, oy, cp.x, cp.y)
        val r = layout.radiusOf(child)
        val ex = cp.x - ux * r          // arrival point on the child edge
        val ey = cp.y - uy * r
        wire(g, ox, oy, ex, ey, FAINT)
        if (!commutative && arity > 1) CanvasRenderer.pips(g, ex - ux * 8f, ey - uy * 8f, index + 1, PIP)
    }

    /** A dashed cubic Bézier with a consistent perpendicular bow (∝ length), so every wire curves alike. */
    private fun wire(g: GuiGraphicsExtractor, ox: Float, oy: Float, ex: Float, ey: Float, color: Int) {
        val dx = ex - ox; val dy = ey - oy
        val len = hypot(dx, dy)
        if (len < 1e-3f) return
        val nx = -dy / len; val ny = dx / len   // chord normal (rotate +90°)
        val bow = 0.15f * len
        CanvasRenderer.bezierDashed(g, ox, oy,
            ox + dx / 3f + nx * bow, oy + dy / 3f + ny * bow,
            ox + 2f * dx / 3f + nx * bow, oy + 2f * dy / 3f + ny * bow,
            ex, ey, color)
    }

    // ── pass 2: circles / labels (on top) ──────────────────────────────────────

    private fun drawCircles(g: GuiGraphicsExtractor, layout: EditorLayout, node: Node, t: Float, diag: EditorDiagnostics) {
        if (node is RootNode) {
            drawRootShape(g, layout, node, t, diag)
            node.glyphs.forEach { eff -> eff.inputs.forEach { it.child?.let { c -> drawCircles(g, layout, c, t, diag) } } }
            node.triangle?.inputs?.forEach { it.child?.let { c -> drawCircles(g, layout, c, t, diag) } }
        } else {
            drawNodeShape(g, layout, node, t, diag)
            node.head?.inputs?.forEach { it.child?.let { c -> drawCircles(g, layout, c, t, diag) } }
        }
    }

    private fun drawRootShape(g: GuiGraphicsExtractor, layout: EditorLayout, root: RootNode, t: Float, diag: EditorDiagnostics) {
        val p = layout.pos(root)
        val innerR = EditorLayout.ROOT_R
        val outerR = innerR + EditorLayout.GAP_W

        CanvasRenderer.ring(g, p.x, p.y, innerR, INK, 1f, 72, t, 1.3f, seed(root))
        if (root.outerClosed) CanvasRenderer.ring(g, p.x, p.y, outerR, FAINT, 1f, 80, t, 1.8f, seed(root) + 9f)
        else CanvasRenderer.arc(g, p.x, p.y, outerR, rad(255.0), rad(-75.0),
            if (diag.ready) READY else FAINT, 1f, 80, t, 1.8f, seed(root) + 9f)

        // Root gap (embed slot): show the embed+activation pair, or a faint marker when empty.
        val gapY = p.y - (innerR + outerR) / 2f
        val embed = root.embed
        if (embed != null) label(g, p.x, gapY, short(embed.id) + "+" + short(root.activation ?: "?"))
        else CanvasRenderer.ring(g, p.x, gapY, 7f, GHOST, 1f, 20, t, 0.6f, seed(root) + 6f)

        // Inner ordered effect list on a ring, clockwise from top (root always shows its target triangle).
        effectPositions(layout, root).forEach { (eff, a) -> label(g, a.x, a.y, short(eff.id)) }

        // Triangle is a permanent, centred working area; red while its required target is empty (§8c).
        val triColor = if (root in diag.missingSubjects) WARN else ACCENT
        CanvasRenderer.triangle(g, p.x, p.y, EditorLayout.TRI_ROOT, 0f, triColor, 1f, t, 0.8f, seed(root) + 3f)
        root.triangle?.let { label(g, p.x, p.y, short(it.id)) }
    }

    private fun drawNodeShape(g: GuiGraphicsExtractor, layout: EditorLayout, node: Node, t: Float, diag: EditorDiagnostics) {
        val p = layout.pos(node)
        CanvasRenderer.ring(g, p.x, p.y, EditorLayout.NODE_R, INK, 1f, 56, t, 1.0f, seed(node))

        // Head glyph: centred when the node has no subject triangle, else on the ring at top (clears it).
        val (hx, hy) = contentPos(p.x, p.y, EditorLayout.RING_NODE, 0, 1, node.needsSubject)
        label(g, hx, hy, short(node.head?.id ?: "?"))

        if (node.needsSubject) {
            val triColor = if (node in diag.missingSubjects) WARN else ACCENT
            CanvasRenderer.triangle(g, p.x, p.y, EditorLayout.TRI_NODE, 0f, triColor, 1f, t, 0.6f, seed(node) + 3f)
            node.triangle?.let { label(g, p.x, p.y, short(it.id)) }
        }
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    /** Each root effect glyph paired with its anchor (clockwise from top), from the layout's geometry. */
    private fun effectPositions(layout: EditorLayout, root: RootNode) =
        layout.pos(root).let { p -> root.glyphs.mapIndexed { i, eff -> eff to layout.effectAnchor(root, p, i) } }

    /** Placement rule: lone glyph + no triangle → centred; else evenly on a ring, clockwise from top. */
    private fun contentPos(cx: Float, cy: Float, radius: Float, i: Int, n: Int, hasTriangle: Boolean): Pair<Float, Float> {
        if (n == 1 && !hasTriangle) return cx to cy
        val a = TOP + (2f * PI.toFloat()) * i / n
        return (cx + radius * cos(a)) to (cy + radius * sin(a))
    }

    private fun unit(ax: Float, ay: Float, bx: Float, by: Float): Pair<Float, Float> {
        val dx = bx - ax; val dy = by - ay
        val len = hypot(dx, dy).coerceAtLeast(1e-3f)
        return dx / len to dy / len
    }

    private fun seed(node: Node): Float = (System.identityHashCode(node) % 1000) / 7f

    private fun short(id: String): String = id.substringAfter(':')

    private fun label(g: GuiGraphicsExtractor, cx: Float, cy: Float, text: String) {
        g.textRenderer().accept(TextAlignment.CENTER, cx.toInt(), (cy - 4f).toInt(), Component.literal(text))
    }

    private fun rad(deg: Double): Float = (deg * PI / 180.0).toFloat()
}
