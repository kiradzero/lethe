package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.GlyphInstance
import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.validate
import com.dzero.lethe.spell.glyph.GlyphDef
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.glyph.GlyphReturnKind
import net.minecraft.ChatFormatting
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import org.lwjgl.glfw.GLFW

/**
 * Opens on an empty [RootNode] (M5.3.4): inner circle + open outer arc + empty triangle + empty gap,
 * authored from scratch with a throwaway click-take / click-drop palette ([Pane]). Click a glyph name
 * to *hold* it (right-click or re-click cancels), then click a canvas working sub-region: if the glyph's
 * role fits ([DropTarget.acceptedRoles]) it is placed via the matching model mutator and live-sprouts.
 * With nothing held, left-drag repositions circles (elastic; Shift = rigid subtree). Retained-mode render.
 */
class SpellEditorScreen : Screen(Component.literal("Sigil Editor")) {

    private val tree = RootNode()
    private var layout = EditorLayout(tree, 0f, 0f)

    private val palette: List<GlyphDef> =
        GlyphRegistry.all().sortedWith(compareBy({ it.role.ordinal }, { it.id }))
    private val paletteLabels: List<String> = palette.map { short(it.id) }
    private lateinit var pane: Pane

    private var held: GlyphDef? = null
    private var dragNode: Node? = null
    private var diag = tree.validate()   // recomputed on every placement (drags don't change validity)

    override fun isPauseScreen(): Boolean = false

    override fun init() {
        layout = EditorLayout(tree, width / 2f, height * 0.6f)
        pane = Pane(6f, 6f, 92f)
    }

    override fun extractRenderState(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.extractRenderState(g, mouseX, mouseY, partialTick)

        val t = (System.currentTimeMillis() % 100_000L) / 1000f
        g.fill(0, 0, width, height, 0xC00B0B12.toInt())

        EditorRenderer.draw(g, layout, t, diag)

        val hovered = pane.rowAt(mouseX.toFloat(), mouseY.toFloat(), palette.size) ?: -1
        val selected = held?.let { palette.indexOf(it) } ?: -1
        pane.draw(g, paletteLabels, selected, hovered)

        drawErrors(g)
        held?.let { g.textRenderer().accept(TextAlignment.LEFT, mouseX + 8, mouseY - 4, Component.literal(short(it.id))) }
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
                val h = held
                if (h != null) {
                    layout.dropTargetAt(mx, my)?.let { place(it, h); diag = tree.validate() }
                    held = null
                    return true
                }
                layout.nodeAt(mx, my)?.let { dragNode = it; return true }
            }
            GLFW.GLFW_MOUSE_BUTTON_RIGHT -> if (held != null) { held = null; return true }
        }
        return super.mouseClicked(event, doubleClick)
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

    override fun mouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean {
        val node = dragNode ?: return super.mouseDragged(event, dragX, dragY)
        val dx = dragX.toFloat()
        val dy = dragY.toFloat()
        if ((event.modifiers() and GLFW.GLFW_MOD_SHIFT) != 0) layout.dragRigid(node, dx, dy)
        else layout.dragElastic(node, dx, dy)
        return true
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        if (dragNode != null && event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            dragNode = null
            return true
        }
        return super.mouseReleased(event)
    }

    private fun short(id: String): String = id.substringAfter(':')
}
