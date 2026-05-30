package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.EditorFixtures
import com.dzero.lethe.spell.editor.Node
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import org.lwjgl.glfw.GLFW

/**
 * M5.3.3: renders the Example A fixture via [EditorLayout] + [EditorRenderer] and supports dragging.
 * Left-drag a circle moves it elastically (neighbours trail by graph distance); Shift+drag translates
 * its whole subtree rigidly. Drawing goes through [extractRenderState] (26.x retained-mode, per frame).
 */
class SpellEditorScreen : Screen(Component.literal("Sigil Editor")) {

    private val tree = EditorFixtures.exampleA().also { it.outerClosed = false }
    private var layout = EditorLayout(tree, 0f, 0f)

    private var dragNode: Node? = null

    override fun isPauseScreen(): Boolean = false

    override fun init() {
        layout = EditorLayout(tree, width / 2f, height * 0.6f)
    }

    override fun extractRenderState(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.extractRenderState(g, mouseX, mouseY, partialTick)

        val t = (System.currentTimeMillis() % 100_000L) / 1000f
        g.fill(0, 0, width, height, 0xC00B0B12.toInt())

        EditorRenderer.draw(g, layout, t)
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            val hit = layout.nodeAt(event.x().toFloat(), event.y().toFloat())
            if (hit != null) {
                dragNode = hit
                return true
            }
        }
        return super.mouseClicked(event, doubleClick)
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
}
