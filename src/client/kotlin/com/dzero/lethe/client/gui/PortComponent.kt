package com.dzero.lethe.client.gui

import io.wispforest.owo.ui.component.BoxComponent
import io.wispforest.owo.ui.core.Color
import io.wispforest.owo.ui.core.OwoUIGraphics
import io.wispforest.owo.ui.core.Sizing
import io.wispforest.owo.ui.event.MouseDown
import io.wispforest.owo.ui.event.MouseUp
import net.minecraft.client.input.MouseButtonEvent

enum class PortSide { INPUT, OUTPUT }
data class PortID(val blockUUID: String, val name: String, val side: PortSide)

class PortComponent(
    val portID: PortID,
    private val editor: SpellEditorScreen
) : BoxComponent(Sizing.fixed(8), Sizing.fixed(8)) {
    init {
        color(Color.ofRgb(0xCCCCCC))
        fill(true)

        mouseDown().subscribe(MouseDown { click, _ ->
            if (click.button() != 0) return@MouseDown false
            editor.onPortMouseDown(this)
            true
        })

        mouseUp().subscribe(MouseUp { _ ->
            editor.onPortMouseUp(this)
            true
        })
    }

    fun anchorX(): Int = this.x() + this.width() / 2
    fun anchorY(): Int = this.y() + this.height() / 2

    override fun draw(graphics: OwoUIGraphics, mouseX: Int, mouseY: Int, partialTicks: Float, delta: Float) {
        super.draw(graphics, mouseX, mouseY, partialTicks, delta)
        graphics.drawRectOutline(
            this.x(), this.y(),
            this.width(), this.height(),
            0xFF000000.toInt()
        )
    }
}
