package com.dzero.lethe.client.gui

import com.dzero.lethe.spell.NodePhase
import com.dzero.lethe.spell.NodeType
import io.wispforest.owo.ui.component.UIComponents
import io.wispforest.owo.ui.container.DraggableContainer
import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.container.UIContainers
import io.wispforest.owo.ui.core.HorizontalAlignment
import io.wispforest.owo.ui.core.Insets
import io.wispforest.owo.ui.core.OwoUIGraphics
import io.wispforest.owo.ui.core.Sizing
import io.wispforest.owo.ui.core.Surface
import io.wispforest.owo.ui.core.VerticalAlignment
import net.minecraft.network.chat.Component
import java.util.UUID

class SpellBlockComponent(
    val nodeType: NodeType,
    private val editor: SpellEditorScreen,
) : DraggableContainer<FlowLayout>(
    Sizing.fixed(BLOCK_WIDTH),
    Sizing.content(),
    buildBody(),
) {

    val blockUUID: String = UUID.randomUUID().toString()
    val params: MutableMap<String, Int> = mutableMapOf()

    val inputPorts: List<PortComponent>
    val outputPort: PortComponent

    init {
        foreheadSize(HEADER_HEIGHT)
        surface(Surface.PANEL)

        val body = this.child()  // child of DraggableContainer

        // build the three columns lazily into the prepared body
        val inputsColumn = body.childById(FlowLayout::class.java, "inputs-col")!!
        val outputsColumn = body.childById(FlowLayout::class.java, "outputs-col")!!

        // input ports — one per known input name (defaults from node type)
        val inputNames = inputNamesFor(nodeType)
        inputPorts = inputNames.map { name ->
            val port = PortComponent(PortID(blockUUID, name, PortSide.INPUT), editor)
            inputsColumn.child(port)
            port
        }

        // single output port
        outputPort = PortComponent(PortID(blockUUID, "out", PortSide.OUTPUT), editor)
        outputsColumn.child(outputPort)
    }

    override fun draw(
        graphics: OwoUIGraphics,
        mouseX: Int,
        mouseY: Int,
        partialTicks: Float,
        delta: Float,
    ) {
        // header band (filled with phase color)
        graphics.fill(
            this.x(),
            this.y(),
            this.x() + this.width(),
            this.y() + HEADER_HEIGHT,
            phaseColor(nodeType.phase),
        )
        // header title text
        graphics.drawText(
            Component.literal(displayLabel(nodeType)),
            (this.x() + 4).toFloat(),
            (this.y() + 3).toFloat(),
            1.0f,
            0xFFFFFFFF.toInt(),
        )
        super.draw(graphics, mouseX, mouseY, partialTicks, delta)
    }

    /** Detach all wires touching this block and remove it from the canvas. */
    fun deleteFromCanvas(canvas: FlowLayout) {
        editor.removeAllWiresForBlock(this)
        canvas.queue { canvas.removeChild(this) }
    }

    companion object {
        const val BLOCK_WIDTH = 120
        const val HEADER_HEIGHT = 14

        private val PHASE_COLORS: Map<NodePhase, Int> = mapOf(
            NodePhase.TRIGGER to 0xFFE74C3C.toInt(),
            NodePhase.CONDITION to 0xFFF1C40F.toInt(),
            NodePhase.EFFECT to 0xFF3498DB.toInt(),
            NodePhase.TARGET to 0xFF2ECC71.toInt(),
            NodePhase.TERMINATION to 0xFF9B59B6.toInt(),
        )

        fun phaseColor(phase: NodePhase): Int = PHASE_COLORS.getValue(phase)
        private fun displayLabel(nt: NodeType): String = nt.id.substringAfter(':')

        /**
         * Hard-coded inputs per node type.
         * Replace with NodeType-driven schema when you add it to NodeType.kt.
         */
        private fun inputNamesFor(nt: NodeType): List<String> = when (nt.phase) {
            NodePhase.TRIGGER -> emptyList()
            NodePhase.CONDITION -> listOf("trigger")
            NodePhase.EFFECT -> listOf("when")
            NodePhase.TARGET -> listOf("effect")
            NodePhase.TERMINATION -> listOf("target")
        }

        private fun buildBody(): FlowLayout =
            UIContainers.horizontalFlow(Sizing.fixed(BLOCK_WIDTH), Sizing.content()).apply {
                padding(Insets.of(HEADER_HEIGHT + 2, 4, 2, 2))
                gap(4)
                horizontalAlignment(HorizontalAlignment.LEFT)
                verticalAlignment(VerticalAlignment.TOP)

                child(
                    UIContainers.verticalFlow(Sizing.fixed(8), Sizing.content()).apply {
                        id("inputs-col")
                        gap(4)
                        horizontalAlignment(HorizontalAlignment.LEFT)
                    },
                )
                child(
                    UIComponents.spacer(100),  // grow middle to push output column right
                )
                child(
                    UIContainers.verticalFlow(Sizing.fixed(8), Sizing.content()).apply {
                        id("outputs-col")
                        gap(4)
                        horizontalAlignment(HorizontalAlignment.RIGHT)
                    },
                )
            }
    }
}