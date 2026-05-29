package com.dzero.lethe.client.gui

import com.dzero.lethe.spell.NodePhase
import com.dzero.lethe.spell.NodeType
import io.wispforest.owo.ui.component.LabelComponent
import io.wispforest.owo.ui.component.UIComponents
import io.wispforest.owo.ui.container.DraggableContainer
import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.container.UIContainers
import io.wispforest.owo.ui.core.Color
import io.wispforest.owo.ui.core.CursorStyle
import io.wispforest.owo.ui.core.HorizontalAlignment
import io.wispforest.owo.ui.core.Insets
import io.wispforest.owo.ui.core.Sizing
import io.wispforest.owo.ui.core.Surface
import io.wispforest.owo.ui.core.UIComponent
import io.wispforest.owo.ui.core.VerticalAlignment
import io.wispforest.owo.ui.event.MouseDown
import net.minecraft.network.chat.Component
import java.util.UUID

class SpellBlockComponent(
    val nodeType: NodeType,
    private val editor: SpellEditorScreen,
) : DraggableContainer<FlowLayout>(
    Sizing.fixed(BLOCK_WIDTH),
    Sizing.content(),
    buildShell(nodeType),
) {
    val blockUUID: String = UUID.randomUUID().toString()
    val params: MutableMap<String, Int> = mutableMapOf()

    val inputPorts: List<PortComponent>
    val outputPorts: List<PortComponent>

    init {
        foreheadSize(0)
        surface(Surface.PANEL)

        val shell = this.child()
        val inputsCol  = shell.childById(FlowLayout::class.java, "inputs-col")!!
        val outputsCol = shell.childById(FlowLayout::class.java, "outputs-col")!!

        inputPorts = inputsFor(nodeType).map { name ->
            val port = PortComponent(PortID(blockUUID, name, PortSide.INPUT), editor)
            inputsCol.child(buildPortRow(port, name, alignLeft = true))
            port
        }

        outputPorts = outputsFor(nodeType).map { name ->
            val port = PortComponent(PortID(blockUUID, name, PortSide.OUTPUT), editor)
            outputsCol.child(buildPortRow(port, name, alignLeft = false))
            port
        }

        val deleteBtn = shell.childById(LabelComponent::class.java, "delete-btn")!!
        deleteBtn.mouseDown().subscribe(MouseDown { click, _ ->
            if (click.button() != 0) return@MouseDown false
            editor.deleteBlock(this@SpellBlockComponent)
            true
        })

        mouseDown().subscribe(MouseDown { click, _ ->
            if (click.button() == 0) editor.selectBlock(this@SpellBlockComponent)
            false
        })
    }

    /** Drag only when cursor is in the header band, outside the delete button zone. */
    override fun childAt(x: Int, y: Int): UIComponent? {
        if (this.isInBoundingBox(x.toDouble(), y.toDouble()) && y - this.y() < HEADER_HEIGHT) {
            if (x - this.x() > BLOCK_WIDTH - HEADER_HEIGHT - 2) return super.childAt(x, y)
            return this
        }
        return super.childAt(x, y)
    }

    fun phaseColor(): Color = Color.ofArgb(PHASE_COLORS.getValue(nodeType.phase))

    fun deleteFromCanvas(canvas: FlowLayout) {
        canvas.queue { canvas.removeChild(this) }
    }

    companion object {
        const val BLOCK_WIDTH   = 160
        const val HEADER_HEIGHT = 18
        const val PORTS_COL_W   = 76

        val PHASE_COLORS: Map<NodePhase, Int> = mapOf(
            NodePhase.TRIGGER     to 0xFFE74C3C.toInt(),
            NodePhase.CONDITION   to 0xFFF1C40F.toInt(),
            NodePhase.EFFECT      to 0xFF3498DB.toInt(),
            NodePhase.TARGET      to 0xFF2ECC71.toInt(),
            NodePhase.TERMINATION to 0xFF9B59B6.toInt(),
        )

        private fun displayLabel(nt: NodeType): String = nt.id.substringAfter(':')

        private fun inputsFor(nt: NodeType): List<String> = when (nt.phase) {
            NodePhase.TRIGGER     -> emptyList()
            NodePhase.CONDITION   -> listOf("trigger", "extra")
            NodePhase.EFFECT      -> listOf("when", "modifier")
            NodePhase.TARGET      -> listOf("effect")
            NodePhase.TERMINATION -> listOf("target")
        }

        private fun outputsFor(nt: NodeType): List<String> = when (nt.phase) {
            NodePhase.TRIGGER     -> listOf("fired")
            NodePhase.CONDITION   -> listOf("ok", "fail")
            NodePhase.EFFECT      -> listOf("done")
            NodePhase.TARGET      -> listOf("scope")
            NodePhase.TERMINATION -> listOf("end")
        }

        private fun buildShell(nt: NodeType): FlowLayout =
            UIContainers.verticalFlow(Sizing.fixed(BLOCK_WIDTH), Sizing.content()).apply {
                gap(0)

                // HEADER: drag handle + delete button
                child(
                    UIContainers.horizontalFlow(
                        Sizing.fixed(BLOCK_WIDTH),
                        Sizing.fixed(HEADER_HEIGHT),
                    ).apply {
                        surface(Surface.flat(PHASE_COLORS.getValue(nt.phase)))
                        verticalAlignment(VerticalAlignment.CENTER)
                        horizontalAlignment(HorizontalAlignment.LEFT)
                        padding(Insets.of(0, 2, 4, 4))
                        cursorStyle(CursorStyle.MOVE)

                        child(
                            UIComponents.label(Component.literal(displayLabel(nt)))
                                .shadow(true)
                                .color(Color.WHITE),
                        )
                        // Spacer pushes delete button to the right
                        child(UIComponents.box(Sizing.expand(1), Sizing.fixed(1)))
                        child(
                            UIComponents.label(Component.literal("×")).apply {
                                id("delete-btn")
                                shadow(true)
                                color(Color.ofRgb(0xFFDDDD))
                                cursorStyle(CursorStyle.HAND)
                            },
                        )
                    },
                )

                // BODY: two columns of port-rows
                child(
                    UIContainers.horizontalFlow(Sizing.fixed(BLOCK_WIDTH), Sizing.content()).apply {
                        padding(Insets.of(4, 3, 3, 3))
                        gap(4)
                        verticalAlignment(VerticalAlignment.TOP)

                        child(
                            UIContainers.verticalFlow(Sizing.fixed(PORTS_COL_W), Sizing.content()).apply {
                                id("inputs-col")
                                gap(4)
                                horizontalAlignment(HorizontalAlignment.LEFT)
                            },
                        )
                        child(
                            UIContainers.verticalFlow(Sizing.fixed(PORTS_COL_W), Sizing.content()).apply {
                                id("outputs-col")
                                gap(4)
                                horizontalAlignment(HorizontalAlignment.RIGHT)
                            },
                        )
                    },
                )
            }

        private fun buildPortRow(
            port: PortComponent,
            label: String,
            alignLeft: Boolean,
        ): FlowLayout =
            UIContainers.horizontalFlow(Sizing.fixed(PORTS_COL_W), Sizing.fixed(14)).apply {
                gap(4)
                verticalAlignment(VerticalAlignment.CENTER)
                horizontalAlignment(if (alignLeft) HorizontalAlignment.LEFT else HorizontalAlignment.RIGHT)

                if (alignLeft) {
                    child(port)
                    child(UIComponents.label(Component.literal(label)).shadow(true))
                } else {
                    child(UIComponents.label(Component.literal(label)).shadow(true))
                    child(port)
                }
            }
    }
}
