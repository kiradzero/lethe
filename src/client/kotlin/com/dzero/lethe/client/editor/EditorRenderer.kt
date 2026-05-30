package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.RootNode
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.network.chat.Component
import kotlin.math.PI
import kotlin.math.hypot

/**
 * M5.3.3: renders the editor tree from [EditorLayout]'s stored positions. Connection directions are
 * derived from the live positions, so they track drags. Origin rules: an effect's argument starts at
 * that effect's glyph in the inner circle; a radius starts at the triangle; a regular node's inputs
 * start at its circle edge. Ordinal pips only on non-commutative parents.
 */
object EditorRenderer {

    private val INK = 0xFFB6C4FF.toInt()
    private val FAINT = 0xFF7C8AD0.toInt()
    private val ACCENT = 0xFFFFD08A.toInt()
    private val PIP = 0xFFFFFFFF.toInt()

    fun draw(g: GuiGraphicsExtractor, layout: EditorLayout, t: Float) {
        layout.ensureSeeded()
        drawRoot(g, layout, layout.root, t)
    }

    private fun drawRoot(g: GuiGraphicsExtractor, layout: EditorLayout, root: RootNode, t: Float) {
        val p = layout.pos(root)
        val innerR = EditorLayout.ROOT_R
        val outerR = innerR + 30f

        CanvasRenderer.ring(g, p.x, p.y, innerR, INK, 1.5f, 72, t, 1.3f, seed(root))
        if (root.outerClosed) CanvasRenderer.ring(g, p.x, p.y, outerR, FAINT, 1.5f, 80, t, 1.8f, seed(root) + 9f)
        else CanvasRenderer.arc(g, p.x, p.y, outerR, rad(255.0), rad(-75.0), FAINT, 1.5f, 80, t, 1.8f, seed(root) + 9f)

        root.embed?.let { label(g, p.x, p.y - (innerR + outerR) / 2f, short(it.id) + "+" + short(root.activation ?: "?")) }

        // Inner ordered effect list, stacked in the upper half; each effect's arg connects from its label.
        val effectY = root.glyphs.mapIndexed { i, eff -> eff to (p.y - 36f + i * 15f) }
        effectY.forEach { (eff, ey) -> label(g, p.x, ey, short(eff.id)) }

        val triY = p.y + 14f
        root.triangle?.let { tri ->
            CanvasRenderer.triangle(g, p.x, triY, 13f, 0f, ACCENT, 1.5f, t, 0.8f, seed(root) + 3f)
            label(g, p.x, triY + 15f, short(tri.id))
        }

        // Effect-argument connections originate at the effect glyph.
        effectY.forEach { (eff, ey) ->
            eff.inputs.forEachIndexed { i, slot ->
                slot.child?.let { child ->
                    connect(g, layout, p.x, ey, child, eff.def?.commutative == true, eff.inputs.size, i)
                    drawNode(g, layout, child, t)
                }
            }
        }
        // Radius connections originate at the triangle.
        root.triangle?.let { tri ->
            tri.inputs.forEachIndexed { i, slot ->
                slot.child?.let { child ->
                    connect(g, layout, p.x, triY, child, tri.def?.commutative == true, tri.inputs.size, i)
                    drawNode(g, layout, child, t)
                }
            }
        }
    }

    private fun drawNode(g: GuiGraphicsExtractor, layout: EditorLayout, node: Node, t: Float) {
        val p = layout.pos(node)
        val r = EditorLayout.NODE_R
        CanvasRenderer.ring(g, p.x, p.y, r, INK, 1.5f, 56, t, 1.0f, seed(node))
        label(g, p.x, p.y - if (node.needsSubject) 14f else 0f, short(node.head?.id ?: "?"))

        if (node.needsSubject) {
            val ty = p.y + 7f
            CanvasRenderer.triangle(g, p.x, ty, 8f, 0f, ACCENT, 1.2f, t, 0.6f, seed(node) + 3f)
            node.triangle?.let { label(g, p.x, ty + 11f, short(it.id)) }
        }

        val head = node.head ?: return
        head.inputs.forEachIndexed { i, slot ->
            slot.child?.let { child ->
                val cp = layout.pos(child)
                val (ux, uy) = unit(p.x, p.y, cp.x, cp.y)
                connect(g, layout, p.x + ux * r, p.y + uy * r, child, head.def?.commutative == true, head.inputs.size, i)
                drawNode(g, layout, child, t)
            }
        }
    }

    /** Draw a connection from (ox,oy) to the [child] circle edge, with optional ordinal pips. */
    private fun connect(
        g: GuiGraphicsExtractor, layout: EditorLayout, ox: Float, oy: Float, child: Node,
        commutative: Boolean, arity: Int, index: Int,
    ) {
        val cp = layout.pos(child)
        val (ux, uy) = unit(ox, oy, cp.x, cp.y)
        val ex = cp.x - ux * layout.radiusOf(child)
        val ey = cp.y - uy * layout.radiusOf(child)
        CanvasRenderer.line(g, ox, oy, ex, ey, 1f, FAINT)
        if (!commutative && arity > 1) CanvasRenderer.pips(g, ex - ux * 8f, ey - uy * 8f, index + 1, PIP)
    }

    // ── helpers ──────────────────────────────────────────────────────────────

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
