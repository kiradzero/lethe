package com.dzero.lethe.client.gui

import io.wispforest.owo.ui.component.BoxComponent
import io.wispforest.owo.ui.core.Color
import io.wispforest.owo.ui.core.OwoUIGraphics
import io.wispforest.owo.ui.core.Sizing
import io.wispforest.owo.ui.event.MouseDown
import kotlin.math.abs

enum class PortSide { INPUT, OUTPUT }
data class PortID(val blockUUID: String, val name: String, val side: PortSide)

class PortComponent(
    val portID: PortID,
    private val editor: SpellEditorScreen
) : BoxComponent(Sizing.fixed(PORT_SIZE), Sizing.fixed(PORT_SIZE)) {
    init {
        mouseDown().subscribe(MouseDown { click, _ ->
            if (click.button() != 0) return@MouseDown false
            editor.onPortMouseDown(this)
            true
        })
    }

    fun anchorX(): Int = this.x() + this.width() / 2
    fun anchorY(): Int = this.y() + this.height() / 2

    override fun draw(graphics: OwoUIGraphics, mouseX: Int, mouseY: Int, partialTicks: Float, delta: Float) {
        val cx = this.x() + PORT_SIZE / 2
        val cy = this.y() + PORT_SIZE / 2
        val r = PORT_SIZE / 2 - 1

        val isHovered = mouseX >= this.x() && mouseX < this.x() + PORT_SIZE &&
                        mouseY >= this.y() && mouseY < this.y() + PORT_SIZE
        val isActive = editor.dragSourcePort === this

        val fill = when {
            isActive                             -> Color.ofRgb(0xFFCC44)
            isHovered && portID.side == PortSide.OUTPUT -> Color.ofRgb(0x88DD5F)
            isHovered                            -> Color.ofRgb(0x7AB8FF)
            portID.side == PortSide.OUTPUT       -> Color.ofRgb(0x5FAD41)
            else                                 -> Color.ofRgb(0x4A90D9)
        }

        // Filled diamond via horizontal scanlines
        for (dy in -r..r) {
            val halfW = r - abs(dy)
            graphics.drawLine(cx - halfW, cy + dy, cx + halfW, cy + dy, 1.0, fill)
        }

        // Diamond outline (4 diagonal edges)
        graphics.drawLine(cx,      cy - r, cx + r, cy,      1.0, Color.BLACK)
        graphics.drawLine(cx + r,  cy,     cx,     cy + r,  1.0, Color.BLACK)
        graphics.drawLine(cx,      cy + r, cx - r, cy,      1.0, Color.BLACK)
        graphics.drawLine(cx - r,  cy,     cx,     cy - r,  1.0, Color.BLACK)
    }

    companion object {
        const val PORT_SIZE = 12
    }
}
