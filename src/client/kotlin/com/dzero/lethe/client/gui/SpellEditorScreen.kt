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
import io.wispforest.owo.ui.core.CursorStyle
import io.wispforest.owo.ui.core.Insets
import io.wispforest.owo.ui.core.Positioning
import io.wispforest.owo.ui.core.Sizing
import io.wispforest.owo.ui.core.Surface
import io.wispforest.owo.ui.core.UIComponent
import io.wispforest.owo.ui.core.VerticalAlignment
import io.wispforest.owo.ui.event.MouseDown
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

    override fun build(root: FlowLayout) {
        palette  = root.childById(FlowLayout::class.java, "palette-column")
        canvas   = root.childById(FlowLayout::class.java, "canvas")
        inspector = root.childById(FlowLayout::class.java, "inspector-column")
        spellNameField = root.childById(TextBoxComponent::class.java, "spell-name")

        populatePalette()
        bindInspectorDefault()

        root.childById(ButtonComponent::class.java, "save-btn").onPress { saveSpell() }

        // initialSpell.?.let {loadSpell(it)}
    }

    private fun populatePalette() {
        NodePhase.entries.forEach { phase -> palette.child(buildPhaseHeader(phase))
            ModNodeTypes.getByPhase(phase).forEach { nt -> palette.child(buildPaletteEntry(nt)) }
        }
    }

    private fun buildPhaseHeader(phase: NodePhase): UIComponent {
        return UIComponents.label(Component.literal(phase.name))
            .color(SpellBlockComponent.phaseColor(phase))
            .shadow(true)
            .margins(Insets.of(4, 1, 0, 0))
    }

    private fun buildPaletteEntry(nt: NodeType): UIComponent {
        val card = UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content())
            .child(UIComponents.box(Sizing.fixed(4), Sizing.fixed(12))
                .color((SpellBlockComponent.phaseColor(nt.phase)))
                .fill(true))
            .child(UIComponents.label(Component.literal(nt.id.removePrefix("lethe:"))))
            .gap(5)
            .padding(Insets.of(2))
            .verticalAlignment(VerticalAlignment.CENTER)
            .surface(Surface.PANEL_INSET)
            .cursorStyle(CursorStyle.HAND)
            .tooltip(Component.literal(nt.description))

        card.mouseDown().subscribe(MouseDown { click, _ ->
            if (click.button() != 0) return@MouseDown false
            spawnBlockOnCanvas(nt, click.x().toInt() - canvas.x() - 8, click.y().toInt() - canvas.y() - 4)
            true
        })

        return card
    }

    private fun spawnBlockOnCanvas(nt: NodeType, x: Int, y: Int) {
        val block = SpellBlockComponent(
            nodeType = nt,
            canvas = canvas,
            onSelected = { selectedBlock = it },
            onChanged = ::onCanvasChanged
        )
        block.positioning(Positioning.absolute(
            x.coerceAtLeast(4),
            y.coerceAtLeast(4)
        ))
        canvas.child(block)
    }

    private fun onCanvasChanged() {

    }

    private fun bindInspectorDefault() {

    }

    private fun saveSpell() {

    }


}