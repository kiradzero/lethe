package com.dzero.lethe.client.editor

import com.dzero.lethe.client.render.Zappy
import com.dzero.lethe.client.render.ZappyElement
import com.dzero.lethe.client.render.ZappyMesh
import com.dzero.lethe.net.LethePackets
import com.dzero.lethe.spell.editor.GlyphInstance
import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.SerializeResult
import com.dzero.lethe.spell.editor.toSigilNode
import com.dzero.lethe.spell.editor.validate
import com.dzero.lethe.spell.glyph.GlyphDef
import com.dzero.lethe.spell.glyph.GlyphForm
import com.dzero.lethe.spell.glyph.GlyphForms
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.glyph.GlyphReturnKind
import net.minecraft.ChatFormatting
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import org.joml.Matrix3x2f
import org.lwjgl.glfw.GLFW
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Opens on an empty [RootNode] (M5.3.4): inner circle + open outer arc + empty triangle + empty gap,
 * authored from scratch with a throwaway click-take / click-drop palette ([Pane]). Click a glyph name
 * to *hold* it (right-click or re-click cancels), then click a canvas working sub-region: if the glyph's
 * role fits ([DropTarget.acceptedRoles]) it is placed via the matching model mutator and live-sprouts.
 * With nothing held, left-drag translates a circle and its whole subtree rigidly. Retained-mode render.
 */
class SpellEditorScreen : Screen(Component.literal("Sigil Editor")) {

    private val tree = RootNode()
    private var layout = EditorLayout(tree, 0f, 0f)

    private val palette: List<GlyphDef> =
        GlyphRegistry.all().sortedWith(compareBy({ it.role.ordinal }, { it.id }))
    private val paletteLabels: List<String> = palette.map { short(it.id) }
    private lateinit var pane: Pane

    private val camera = Camera()
    private var held: GlyphDef? = null
    private var dragNode: Node? = null
    private var diag = tree.validate()   // recomputed on every placement (drags don't change validity)

    // Stroke capture (T3.2c): grid cells (gi,gj, y-down) of the stroke being drawn, plus its target region.
    private val strokeCells = mutableListOf<Pair<Int, Int>>()
    private val drawnEdges = mutableSetOf<Pair<Pair<Int, Int>, Pair<Int, Int>>>()
    private var strokeTarget: DropTarget? = null
    private val snapR = GridRenderer.SPACING * 0.32f   // tight dead zones so knight moves register
    private val maxStrokeCells = 16                    // cap to stop cyclic junk strokes (e.g. 136136…)
    private val STROKE = 0xFFFFE08A.toInt()
    private val STROKE_FAINT = 0x66FFE08A
    private val STROKE_W_OUTER = 3f       // live zappy stroke widths (screen space; the stroke is zoomed-in)
    private val STROKE_W_INNER = 1.2f
    private val STROKE_VARIANCE = 0.6f    // gentle wobble so it still tracks the hand (item 1)

    // Recognition feedback (T3.3): a short message at the stroke's end, lerping to the backdrop over ~1s.
    private class Feedback(val text: String, val rgb: Int, val gi: Int, val gj: Int, val expiry: Long)
    private var feedback: Feedback? = null
    private val FEEDBACK_MS = 1000L
    private val BG_RGB = 0x0B0B12
    private val FB_OK = 0x6AFF8A; private val FB_ROLE = 0xFFE08A; private val FB_MISS = 0xAAAAAA

    override fun isPauseScreen(): Boolean = false

    override fun init() {
        layout = EditorLayout(tree, width / 2f, height * 0.6f)
        pane = Pane(6f, 6f, 92f)
    }

    override fun extractRenderState(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.extractRenderState(g, mouseX, mouseY, partialTick)

        val t = (System.currentTimeMillis() % 100_000L) / 1000f
        g.fill(0, 0, width, height, 0xC00B0B12.toInt())

        // Drawing grid sits behind the graph (dots show through open circle interiors), screen-space.
        GridRenderer.draw(g, camera, mouseX.toFloat(), mouseY.toFloat())

        // Canvas is drawn through the camera (world space); the palette/errors stay in screen space.
        val pose = g.pose()
        pose.pushMatrix()
        pose.translate(camera.panX, camera.panY)
        pose.scale(camera.scale)
        EditorRenderer.draw(g, layout, t, diag, dragNode != null)
        pose.popMatrix()

        drawStroke(g, mouseX, mouseY, t)

        val hovered = pane.rowAt(mouseX.toFloat(), mouseY.toFloat(), palette.size) ?: -1
        val selected = held?.let { palette.indexOf(it) } ?: -1
        pane.draw(g, paletteLabels, selected, hovered)

        drawErrors(g)
        held?.let { g.textRenderer().accept(TextAlignment.LEFT, mouseX + 8, mouseY - 4, Component.literal(short(it.id))) }
    }

    /** In-progress stroke as a gentle zappy double-line (item 1), projected from grid to screen space,
     *  plus the rubber-band to the cursor and the fading recognition message at the last stroke end. */
    private fun drawStroke(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, t: Float) {
        if (strokeCells.isNotEmpty()) {
            val bare = FloatArray(strokeCells.size * 2)
            strokeCells.forEachIndexed { i, (gi, gj) ->
                bare[i * 2] = camera.toScreenX(gi * GridRenderer.SPACING)
                bare[i * 2 + 1] = camera.toScreenY(gj * GridRenderer.SPACING)
            }
            val mesh = ZappyMesh()
            val pts = Zappy.makeZappy(bare, variance = STROKE_VARIANCE, seed = 7.0, time = t)
            Zappy.drawLineSeq(mesh, pts, STROKE_W_OUTER, STROKE)
            Zappy.drawLineSeq(mesh, pts, STROKE_W_INNER, Zappy.screen(STROKE))
            val spotCol = Zappy.dodge(STROKE)
            var i = 0
            while (i < bare.size) { Zappy.drawSpot(mesh, bare[i], bare[i + 1], STROKE_W_OUTER * 0.6f, spotCol); i += 2 }
            // Rubber-band from the last committed node to the cursor — a thin faint single line.
            Zappy.drawLineSeq(
                mesh,
                floatArrayOf(bare[bare.size - 2], bare[bare.size - 1], mouseX.toFloat(), mouseY.toFloat()),
                STROKE_W_INNER,
                STROKE_FAINT,
            )
            g.guiRenderState.addGuiElement(
                ZappyElement(mesh.verts(), mesh.colors(), Matrix3x2f(g.pose()),
                    ScreenRectangle(0, 0, g.guiWidth(), g.guiHeight()), null))
        }
        val f = feedback ?: return
        val remain = f.expiry - System.currentTimeMillis()
        if (remain <= 0) { feedback = null; return }
        val color = lerpRgb(BG_RGB, f.rgb, (remain.toFloat() / FEEDBACK_MS).coerceIn(0f, 1f))
        val sx = camera.toScreenX(f.gi * GridRenderer.SPACING).roundToInt()
        val sy = camera.toScreenY(f.gj * GridRenderer.SPACING).roundToInt()
        g.textRenderer().accept(TextAlignment.CENTER, sx, sy - 12, Component.literal(f.text).withColor(color))
    }

    /** Linear RGB interpolation [from]→[to] at fraction [t] (no alpha; text colour is 24-bit). */
    private fun lerpRgb(from: Int, to: Int, t: Float): Int {
        fun ch(shift: Int): Int {
            val a = (from shr shift) and 0xFF; val b = (to shr shift) and 0xFF
            return (a + (b - a) * t).roundToInt().coerceIn(0, 255)
        }
        return (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    /** Live error list (bottom-left, capped) — the rich expected/got/empty feedback from validation. */
    private fun drawErrors(g: GuiGraphicsExtractor) {
        val errors = diag.errors
        if (errors.isEmpty()) return
        val maxLines = 6
        val shown = errors.take(maxLines)
        val baseY = height - 8 - shown.size * 11
        shown.forEachIndexed { i, e ->
            g.textRenderer().accept(TextAlignment.LEFT, 6, baseY + i * 11,
                Component.literal("• $e").withStyle(ChatFormatting.RED))
        }
        if (errors.size > maxLines)
            g.textRenderer().accept(TextAlignment.LEFT, 6, baseY - 11,
                Component.literal("(+${errors.size - maxLines} more)").withStyle(ChatFormatting.DARK_RED))
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        val mx = event.x().toFloat()
        val my = event.y().toFloat()
        when (event.button()) {
            GLFW.GLFW_MOUSE_BUTTON_LEFT -> {
                pane.rowAt(mx, my, palette.size)?.let { row ->
                    held = if (held === palette[row]) null else palette[row]
                    return true
                }
                val wx = camera.toWorldX(mx); val wy = camera.toWorldY(my)   // canvas queries are world-space
                val h = held
                if (h != null) {
                    layout.dropTargetAt(wx, wy)?.let { place(it, h); diag = tree.validate() }
                    held = null
                    return true
                }
                if (commitIfReady(wx, wy)) return true
                // Zoomed in + inside a working sub-region → draw a stroke (shadows node-drag here).
                if (camera.scale >= GridRenderer.ZOOM_MIN) {
                    layout.dropTargetAt(wx, wy)?.let { target ->
                        strokeTarget = target
                        strokeCells.clear()
                        drawnEdges.clear()
                        strokeCells += nearestNode(wx, wy)
                        return true
                    }
                }
                layout.nodeAt(wx, wy)?.let { dragNode = it; return true }
            }
            GLFW.GLFW_MOUSE_BUTTON_MIDDLE -> return true   // consume so the drag pans the camera
            GLFW.GLFW_MOUSE_BUTTON_RIGHT -> if (held != null) { held = null; return true }
        }
        return super.mouseClicked(event, doubleClick)
    }

    /**
     * Commit (M5.3.6): clicking the open outer arc while the spell validates closes it, sends the strictly
     * lowered tree to the server, and shuts the editor. No-op (returns false → falls through to drag) when
     * the rim isn't clicked or the spell isn't ready — the arc stays open while editing.
     */
    private fun commitIfReady(wx: Float, wy: Float): Boolean {
        if (tree.outerClosed || !diag.ready || !layout.onOuterArc(wx, wy)) return false
        val lowered = tree.toSigilNode() as? SerializeResult.Ok ?: return false
        LethePackets.submitSpell.send(lowered.node)
        tree.outerClosed = true
        onClose()
        return true
    }

    /** Apply a click-drop: gate by role, then call the matching model mutator (lets the tree re-sprout). */
    private fun place(target: DropTarget, def: GlyphDef) {
        if (def.role !in target.acceptedRoles) return
        when (target) {
            is DropTarget.EffectRing -> target.root.addEffect(def.id)
            is DropTarget.Triangle -> target.owner.setSubject(def.id)
            is DropTarget.Gap ->
                if (def.returnKind == GlyphReturnKind.ACTIVATION) target.root.activation = def.id
                else target.root.embed = GlyphInstance(def.id)
            is DropTarget.ValueSlot -> {
                val ghost = layout.ghostPos(target.slot)
                val child = target.slot.drop(def.id)
                if (ghost != null) layout.seedAt(child, ghost.x, ghost.y)
            }
        }
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
        if (scrollY != 0.0) {
            camera.zoomAt(mouseX.toFloat(), mouseY.toFloat(), if (scrollY > 0) 1.1f else 1f / 1.1f)
            return true
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)
    }

    override fun mouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
            camera.pan(dragX.toFloat(), dragY.toFloat())
            return true
        }
        if (strokeTarget != null) {
            appendStroke(camera.toWorldX(event.x().toFloat()), camera.toWorldY(event.y().toFloat()))
            return true
        }
        val node = dragNode ?: return super.mouseDragged(event, dragX, dragY)
        layout.drag(node, dragX.toFloat() / camera.scale, dragY.toFloat() / camera.scale)   // screen Δ → world Δ
        return true
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (strokeTarget != null) { finalizeStroke(); strokeTarget = null; return true }
            dragNode?.let { layout.snapToGrid(it); dragNode = null; return true }
        }
        return super.mouseReleased(event)
    }

    /** Nearest grid node (gi,gj; y-down world) to a world point. */
    private fun nearestNode(wx: Float, wy: Float): Pair<Int, Int> =
        (wx / GridRenderer.SPACING).roundToInt() to (wy / GridRenderer.SPACING).roundToInt()

    /** Append the cursor's grid node to the stroke when it's a snapped, valid 16-neighbour step. */
    private fun appendStroke(wx: Float, wy: Float) {
        val node = nearestNode(wx, wy)
        val last = strokeCells.last()
        if (node == last) return
        if (hypot(wx - node.first * GridRenderer.SPACING, wy - node.second * GridRenderer.SPACING) > snapR) return
        // Backtrack onto the previous node = undo the last move (kills 4040… and lets you correct).
        if (strokeCells.size >= 2 && node == strokeCells[strokeCells.size - 2]) {
            strokeCells.removeAt(strokeCells.size - 1)
            drawnEdges.remove(edgeOf(node, last))
            return
        }
        if (strokeCells.size > maxStrokeCells) return
        // form delta is y-up, so flip the y step.
        if (GlyphForm.moveIndex(node.first - last.first, -(node.second - last.second)) == null) return
        // Each line may be drawn once (revisiting a node is fine, retracing an edge isn't) — kills 35713571….
        val edge = edgeOf(last, node)
        if (edge in drawnEdges) return
        drawnEdges += edge
        strokeCells += node
    }

    /** Canonical (order-independent) key for the undirected segment between two grid nodes. */
    private fun edgeOf(a: Pair<Int, Int>, b: Pair<Int, Int>): Pair<Pair<Int, Int>, Pair<Int, Int>> =
        if (a.first < b.first || (a.first == b.first && a.second <= b.second)) a to b else b to a

    private fun finalizeStroke() {
        val anchor = strokeCells.lastOrNull()
        val form = if (strokeCells.size >= 2) GlyphForm((1 until strokeCells.size).map { i ->
            val (px, py) = strokeCells[i - 1]; val (cx, cy) = strokeCells[i]
            GlyphForm.moveIndex(cx - px, -(cy - py))!!   // every appended step was validated
        }) else null
        strokeCells.clear()
        drawnEdges.clear()
        if (form != null && anchor != null) commitStroke(form, anchor)
    }

    /** Match the drawn [form]; place its glyph if the role fits the stroke's region, else report why (T3.3). */
    private fun commitStroke(form: GlyphForm, anchor: Pair<Int, Int>) {
        val target = strokeTarget ?: return
        val def = GlyphForms.match(form)?.let { GlyphRegistry.getById(it) }
        val (text, rgb) = when {
            def == null -> "unrecognized" to FB_MISS
            def.role !in target.acceptedRoles -> "${short(def.id)} can't go here" to FB_ROLE
            else -> { place(target, def); diag = tree.validate(); "+${short(def.id)}" to FB_OK }
        }
        feedback = Feedback(text, rgb, anchor.first, anchor.second, System.currentTimeMillis() + FEEDBACK_MS)
    }

    private fun short(id: String): String = id.substringAfter(':')
}
