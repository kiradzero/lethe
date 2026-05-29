package com.dzero.lethe.client.gui

import com.dzero.lethe.spell.ModNodeTypes
import com.dzero.lethe.spell.NodePhase
import com.dzero.lethe.spell.NodeType
import com.dzero.lethe.spell.Spell
import io.wispforest.owo.ui.base.BaseUIModelScreen
import io.wispforest.owo.ui.component.ButtonComponent
import io.wispforest.owo.ui.component.UIComponents
import io.wispforest.owo.ui.component.TextBoxComponent
import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.container.UIContainers
import io.wispforest.owo.ui.core.Color
import io.wispforest.owo.ui.core.CursorStyle
import io.wispforest.owo.ui.core.HorizontalAlignment
import io.wispforest.owo.ui.core.Insets
import io.wispforest.owo.ui.core.OwoUIGraphics
import io.wispforest.owo.ui.core.Positioning
import io.wispforest.owo.ui.core.Sizing
import io.wispforest.owo.ui.core.Surface
import io.wispforest.owo.ui.core.UIComponent
import io.wispforest.owo.ui.core.VerticalAlignment
import io.wispforest.owo.ui.event.MouseDown
import io.wispforest.owo.ui.event.MouseUp
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.resources.Identifier
import net.minecraft.world.InteractionHand
import net.minecraft.network.chat.Component

class SpellEditorScreen(
    private val initialSpell: Spell? = null,
    private val hand: InteractionHand = InteractionHand.MAIN_HAND,
) : BaseUIModelScreen<FlowLayout>(
    FlowLayout::class.java,
    DataSource.asset(Identifier.fromNamespaceAndPath(
        "lethe",
        "spell_editor_model"
    ))
) {
    private lateinit var palette: FlowLayout
    private lateinit var canvas: FlowLayout
    private lateinit var inspector: FlowLayout
    private lateinit var spellNameField: TextBoxComponent

    private var selectedBlock: SpellBlockComponent? = null
    private var spawnOffset = 0

    val wires: MutableList<Wire> = mutableListOf()
    var dragSourcePort: PortComponent? = null
        private set
    private val portIndex: MutableMap<PortID, PortComponent> = mutableMapOf()
    private lateinit var wireOverlay: WireOverlay

    fun findPort(id: PortID): PortComponent? = portIndex[id]

    override fun build(root: FlowLayout) {
        canvas        = root.childById(FlowLayout::class.java, "canvas")
        palette       = root.childById(FlowLayout::class.java, "palette-column")
        inspector     = root.childById(FlowLayout::class.java, "inspector-column")
        spellNameField = root.childById(TextBoxComponent::class.java, "spell-name")

        wireOverlay = WireOverlay(this)

        populatePalette()
        bindInspectorDefault()

        root.childById(ButtonComponent::class.java, "save-btn").onPress { saveSpell() }

        // Wire completion: mouseUp always routes to the focused component (the output port),
        // not to whatever port the cursor is over. Subscribe at root level and hit-test manually.
        root.mouseUp().subscribe(MouseUp { click ->
            val src = dragSourcePort ?: return@MouseUp false
            dragSourcePort = null
            val target = canvas.childAt(click.x().toInt(), click.y().toInt()) as? PortComponent
                ?: return@MouseUp false
            if (target.portID.side != PortSide.INPUT) return@MouseUp false
            if (target.portID.blockUUID == src.portID.blockUUID) return@MouseUp false
            wires.removeIf { it.to == target.portID }
            wires.add(Wire(from = src.portID, to = target.portID))
            true
        })

        // Deselect when clicking empty canvas
        canvas.mouseDown().subscribe(MouseDown { _, _ ->
            selectBlock(null)
            false
        })

        // initialSpell?.let { loadSpell(it) }
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        super.extractRenderState(graphics, mouseX, mouseY, delta)
        val g = OwoUIGraphics.of(graphics)

        selectedBlock?.let { block ->
            g.drawRectOutline(block.x() - 2, block.y() - 2, block.width() + 4, block.height() + 4, 0xFFFFCC00.toInt())
        }

        wireOverlay.draw(g, mouseX, mouseY)
    }

    fun onPortMouseDown(port: PortComponent) {
        if (port.portID.side != PortSide.OUTPUT) return
        dragSourcePort = port
    }

    fun selectBlock(block: SpellBlockComponent?) {
        selectedBlock = block
        inspector.clearChildren()
        if (block == null) {
            bindInspectorDefault()
        } else {
            bindInspectorForBlock(block)
        }
    }

    fun deleteBlock(block: SpellBlockComponent) {
        removeAllWiresForBlock(block)
        unregisterBlockPorts(block)
        block.deleteFromCanvas(canvas)
        if (selectedBlock === block) selectBlock(null)
    }

    fun removeAllWiresForBlock(block: SpellBlockComponent) {
        wires.removeIf {
            it.from.blockUUID == block.blockUUID ||
            it.to.blockUUID   == block.blockUUID
        }
    }

    private fun registerBlockPorts(block: SpellBlockComponent) {
        block.inputPorts.forEach  { portIndex[it.portID] = it }
        block.outputPorts.forEach { portIndex[it.portID] = it }
    }

    private fun unregisterBlockPorts(block: SpellBlockComponent) {
        block.inputPorts.forEach  { portIndex.remove(it.portID) }
        block.outputPorts.forEach { portIndex.remove(it.portID) }
    }

    private fun populatePalette() {
        NodePhase.entries.forEach { phase ->
            palette.child(buildPhaseHeader(phase))
            ModNodeTypes.getByPhase(phase).forEach { nt -> palette.child(buildPaletteEntry(nt)) }
        }
    }

    private fun buildPhaseHeader(phase: NodePhase): UIComponent {
        val argb = SpellBlockComponent.PHASE_COLORS.getValue(phase)
        return UIContainers.horizontalFlow(Sizing.fill(100), Sizing.fixed(14)).apply {
            surface(Surface.flat(argb))
            verticalAlignment(VerticalAlignment.CENTER)
            padding(Insets.of(2, 2, 2, 4))
            margins(Insets.of(4, 0, 1, 0))
            child(
                UIComponents.label(Component.literal(phase.name))
                    .shadow(true)
                    .color(Color.WHITE)
            )
        }
    }

    private fun buildPaletteEntry(nt: NodeType): UIComponent {
        val card = UIContainers.horizontalFlow(Sizing.fill(100), Sizing.fixed(16))
            .child(UIComponents.box(Sizing.fixed(3), Sizing.fixed(10))
                .fill(true)
                .color(Color.ofArgb(SpellBlockComponent.PHASE_COLORS.getValue(nt.phase))))
            .child(UIComponents.label(Component.literal(nt.id.removePrefix("lethe:"))))
            .gap(5)
            .padding(Insets.of(2, 2, 2, 3))
            .verticalAlignment(VerticalAlignment.CENTER)
            .surface(Surface.PANEL_INSET)
            .cursorStyle(CursorStyle.HAND)
            .tooltip(Component.literal(nt.description))

        card.mouseDown().subscribe(MouseDown { click, _ ->
            if (click.button() != 0) return@MouseDown false
            val o = (spawnOffset++ % 8) * 20
            spawnBlockOnCanvas(nt, 10 + o, 10 + o)
            true
        })

        return card
    }

    private fun spawnBlockOnCanvas(nt: NodeType, x: Int, y: Int) {
        val block = SpellBlockComponent(nt, this)
        block.positioning(Positioning.absolute(x, y))
        canvas.queue { canvas.child(block) }
        registerBlockPorts(block)
    }

    private fun bindInspectorDefault() {
        inspector.child(
            UIComponents.label(Component.literal("Inspector"))
                .shadow(true)
                .margins(Insets.of(0, 6, 0, 0))
        )
        inspector.child(
            UIContainers.horizontalFlow(Sizing.fill(100), Sizing.fixed(1)).apply {
                surface(Surface.flat(0xFF555555.toInt()))
                margins(Insets.of(0, 4, 0, 0))
            }
        )
        inspector.child(
            UIComponents.label(Component.literal("Select a node\nto inspect it"))
                .color(Color.ofRgb(0x888888))
                .margins(Insets.of(6, 0, 0, 0))
        )
    }

    private fun bindInspectorForBlock(block: SpellBlockComponent) {
        val name = block.nodeType.id.substringAfter(':')
        val phaseName = block.nodeType.phase.name
        val phaseColor = block.phaseColor()

        inspector.child(
            UIComponents.label(Component.literal(name))
                .shadow(true)
                .margins(Insets.of(0, 6, 0, 0))
        )
        inspector.child(
            UIContainers.horizontalFlow(Sizing.fill(100), Sizing.fixed(1)).apply {
                surface(Surface.flat(0xFF555555.toInt()))
                margins(Insets.of(0, 4, 0, 0))
            }
        )
        inspector.child(
            UIComponents.label(Component.literal("Phase"))
                .color(Color.ofRgb(0x888888))
                .margins(Insets.of(6, 0, 2, 0))
        )
        inspector.child(
            UIContainers.horizontalFlow(Sizing.fill(100), Sizing.fixed(14)).apply {
                surface(Surface.flat(SpellBlockComponent.PHASE_COLORS.getValue(block.nodeType.phase)))
                verticalAlignment(VerticalAlignment.CENTER)
                padding(Insets.of(0, 2, 2, 2))
                child(UIComponents.label(Component.literal(phaseName)).shadow(true).color(Color.WHITE))
            }
        )
        inspector.child(
            UIComponents.label(Component.literal("Inputs: ${block.inputPorts.size}  Outputs: ${block.outputPorts.size}"))
                .color(Color.ofRgb(0x888888))
                .margins(Insets.of(6, 0, 0, 0))
        )
    }

    private fun saveSpell() {

    }
}
