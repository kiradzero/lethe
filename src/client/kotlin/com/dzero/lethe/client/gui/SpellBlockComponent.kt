package com.dzero.lethe.client.gui

import io.wispforest.owo.ui.core.CursorStyle
import io.wispforest.owo.ui.core.Insets
import io.wispforest.owo.ui.core.Sizing
import io.wispforest.owo.ui.core.Surface
import io.wispforest.owo.ui.core.VerticalAlignment
import java.util.UUID
import com.dzero.lethe.spell.NodePhase
import com.dzero.lethe.spell.NodeType
import io.wispforest.owo.ui.component.Components
import io.wispforest.owo.ui.container.Containers
import io.wispforest.owo.ui.container.DraggableContainer
import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.core.*
import io.wispforest.owo.ui.event.MouseDown
import io.wispforest.owo.ui.event.MouseDrag
import io.wispforest.owo.ui.event.MouseUp
import net.minecraft.network.chat.Component as TextComponent


class SpellBlockComponent(
    val NodeType: NodeType,
    private val canvas: FlowLayout,
    private val onSelected: (SpellBlockComponent) -> Unit,
    private val onChanged: () -> Unit,
) : DraggableContainer<FlowLayout>(
    Sizing.content(),
    Sizing.content(),
    buildContent(nodeType)
) {
    var blockUUID: UUID = UUID.randomUUID()
    val params: MutableMap<String, Int> = MutableMapOf()
    var attachedAbove: SpellBlockComponent? = null
    var attachedBelow: SpellBlockComponent? = null

    init {
        foreheadSize(0)
        surface(NORMAL_SURFACE)
        padding(Insets.of(3))
        cursorStyle(CursorStyle.MOVE)

        mouseDown().subscribe({ click, _ ->
            if (click.button() == 0) {
                onSelected(this@SpellBlockComponent)
            }
            false
        })

        mouseDrag().subscribe({ _, _, _ ->
            updateHighlightForSnapTarget()
            false
        })

        mouseUp().subscribe(MouseUp { click ->
            clearAllHighlights()
            handleDrop(click.x().toInt(), click.y().toInt())
            true
        })
    }

    private fun handleDrop(mouseX: Int, mouseY: Int) {
        if (!canvas.isInBoundingBox(mouseX, mouseY)) {
            removeFromCanvas()
            onChanged()
            return
        }

        val target = findNearestSnapTarget()
        if (target != null) {
            performSnap(target)
        }
        onChanged()
    }

    private fun removeFromCanvas() {
        attachedAbove?.attachedBelow = null
        attachedBelow?.attachedAbove = null
        attachedAbove = null
        attachedBelow = null
        canvas.queue { canvas.removeChild(this) }
    }

    private fun findNearestSnapTarget(): SpellBlockComponent? {
        val myCx = this.x() + this.width() / 2
        val myTopY = this.y()

        var best: SpellBlockComponent? = null
        var bestDist = SNAP_THRESHOLD.toDouble() + 1

        canvas.collectDescendants(SpellBlockComponent::class.java).forEach { other ->
            if (other === this) return@forEach
            if (other === this.attachedBelow) return@forEach
            if (other.attachedBelow != null) return@forEach
            if (!phasesCompatible(other.nodeType.phase, this.nodeType.phase)) return@forEach

            val targetCx = other.x() + other.width() / 2
            val targetBottomY = other.y() + other.height()

            val dist = Math.hypot(
                (myCx - targetCx).toDouble(),
                (myTopY - targetBottomY).toDouble()
            )
            if (dist < bestDist) {
                best = other
                bestDist = dist
            }
        }
        return best
    }

    private fun performSnap(target: SpellBlockComponent) {
        attachedAbove?.attachedBelow = null
        this.attachedAbove = target
        target.attachedBelow = this

        xOffset = 0.0
        yOffset = 0.0
        positioning(Positioning.absolute(
            target.x() - canvas.x() + (target.width() - this.width()) / 2,
            target.y() - canvas.y() + target.height() + 2
        ))
    }

    private fun updateHighlightForSnapTarget() {
        val target = findNearestSnapTarget()
        canvas.collectDescendants(SpellBlockComponent::class.java).forEach { other ->
            if (other === this) return@forEach
            other.surface(if (other === target) HIGHLIGHT_SURFACE else NORMAL_SURFACE)
        }
    }

    private fun clearAllHighlights() {
        canvas.collectDescendants(SpellBlockComponent::class.java).forEach { other ->
            if (other === this) return@forEach
            other.surface(NORMAL_SURFACE)
        }
    }

    fun setSelectedSurface(selected: Boolean) {
        surface(if (selected) SELECTED_SURFACE else NORMAL_SURFACE)
    }

    companion object {
        const val SNAP_THRESHOLD = 18

        val NORMAL_SURFACE: Surface = Surface.PANEL
        val HIGHLIGHT_SURFACE: Surface = Surface.PANEL.and(Surface.outline(0xffffaa00.toInt()))
        val SELECTED_SURFACE: Surface = Surface.PANEL.and(Surface.outline(0xff44aaff.toInt()))

        private fun buildContent(nt: NodeType): FlowLayout {
            return Containers.horizontalFlow(Sizing.content(), Sizing.content())
                .child(Components.box(Sizing.fixed(4), Sizing.fixed(14))
                    .color(Color.ofRgb(phaseColor(nt.phase)))
                    .fill(true))
                .child(Component.label(TextComponent.literal(nt.id.removePrefix("lethe:")))
                    .shadow(true))
                .gap(5)
                .padding(Insets.of(2))
                .verticalAlignment(VerticalAlignment.CENTER)
        }

        fun phaseColor(phase: NodePhase): Int = when (phase) {
            NodePhase.TRIGGER     -> 0xff4477
            NodePhase.CONDITION   -> 0x4477ff
            NodePhase.EFFECT      -> 0xff8844
            NodePhase.TARGET      -> 0x44ff77
            NodePhase.TERMINATION -> 0xaaaaaa
        }

        fun phasesCompatible(targetPhase: NodePhase, droppedPhase: NodePhase): Boolean {
            val t = targetPhase.ordinal
            val d = droppedPhase.ordinal
            return d == t || d == t + 1
        }
    }

}