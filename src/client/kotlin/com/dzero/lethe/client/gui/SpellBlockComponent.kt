package com.dzero.lethe.client.gui

import com.dzero.lethe.spell.NodePhase
import com.dzero.lethe.spell.NodeType
import io.wispforest.owo.ui.component.UIComponents
import io.wispforest.owo.ui.container.UIContainers
import io.wispforest.owo.ui.container.DraggableContainer
import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.core.Color
import io.wispforest.owo.ui.core.Insets
import io.wispforest.owo.ui.core.Positioning
import io.wispforest.owo.ui.core.Sizing
import io.wispforest.owo.ui.core.Surface
import io.wispforest.owo.ui.core.UIComponent
import io.wispforest.owo.ui.event.MouseDrag
import io.wispforest.owo.ui.event.MouseUp
import net.minecraft.network.chat.Component
import java.util.UUID
import kotlin.math.hypot

class SpellBlockComponent(
    val nodeType: NodeType,
    val canvas: FlowLayout,
    val onSelected: ((SpellBlockComponent?) -> Unit)? = null,
    val onSnap: (block: SpellBlockComponent, target: SpellBlockComponent?) -> Unit = { _, _ -> },
    val onChanged: (() -> Unit)? = null,
) : DraggableContainer<FlowLayout>(
    Sizing.content(),
    Sizing.content(),
    buildContent(nodeType),
) {

    val blockUuid: UUID = UUID.randomUUID()
    val params: MutableMap<String, Int> = mutableMapOf()

    var attachedBelow: SpellBlockComponent? = null
    var attachedAbove: SpellBlockComponent? = null

    init {
        foreheadSize(0)
        surface(Surface.PANEL)
        padding(Insets.of(3))

        mouseDrag().subscribe(MouseDrag { _, _, _ ->
            val target = findNearestSnapTarget()
            allBlocksOnCanvas().forEach { other ->
                other.surface(if (other === target) HIGHLIGHT_SURFACE else Surface.PANEL)
            }
            false
        })

        mouseUp().subscribe(MouseUp { click ->
            allBlocksOnCanvas().forEach { it.surface(Surface.PANEL) }

            if (!canvas.isInBoundingBox(click.x(), click.y())) {
                detachAndRemove()
            } else {
                handleSnapOnDrop()
            }
            true
        })
    }

    // -- public helpers -----------------------------------------------------

    fun allBlocksOnCanvas(): List<SpellBlockComponent> {
        val acc = ArrayList<UIComponent>()
        canvas.collectDescendants(acc)
        return acc.filterIsInstance<SpellBlockComponent>()
    }

    // -- snap ---------------------------------------------------------------

    private fun handleSnapOnDrop() {
        val target = findNearestSnapTarget()
        if (target != null) {
            performSnap(target)
        }
        onSnap(this, target)
    }

    private fun findNearestSnapTarget(): SpellBlockComponent? {
        val myTopX = this.x() + this.width() / 2
        val myTopY = this.y()

        var best: SpellBlockComponent? = null
        var bestDist = SNAP_THRESHOLD.toDouble() + 1.0

        allBlocksOnCanvas().forEach { other ->
            if (other === this || other.attachedBelow != null) return@forEach

            val targetX = other.x() + other.width() / 2
            val targetY = other.y() + other.height()

            val dist = hypot(
                (myTopX - targetX).toDouble(),
                (myTopY - targetY).toDouble(),
            )
            if (dist < bestDist && phasesCompatible(other.nodeType.phase, this.nodeType.phase)) {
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
        positioning(
            Positioning.absolute(
                target.baseX(),
                target.baseY() + target.height() + 2,
            ),
        )
    }

    private fun detachAndRemove() {
        attachedAbove?.attachedBelow = null
        attachedBelow?.let { below ->
            below.attachedAbove = null
        }
        canvas.queue {
            canvas.removeChild(this)
        }
    }

    // -- companion ----------------------------------------------------------

    companion object {
        const val SNAP_THRESHOLD = 15

        val HIGHLIGHT_SURFACE: Surface =
            Surface.PANEL.and(Surface.outline(0xFFFFAA00.toInt()))

        // Lethe's NodePhase has no built-in color — table lives here:
        private val PHASE_COLORS: Map<NodePhase, Int> = mapOf(
            NodePhase.TRIGGER     to 0xFFE74C3C.toInt(),
            NodePhase.CONDITION   to 0xFFF1C40F.toInt(),
            NodePhase.EFFECT      to 0xFF3498DB.toInt(),
            NodePhase.TARGET      to 0xFF2ECC71.toInt(),
            NodePhase.TERMINATION to 0xFF9B59B6.toInt(),
        )

        internal fun phaseColor(phase: NodePhase): Color =
            Color.ofArgb(PHASE_COLORS.getValue(phase))

        private fun displayLabel(nt: NodeType): String =
            nt.id.substringAfter(':')

        private fun buildContent(nt: NodeType): FlowLayout =
            UIContainers.horizontalFlow(Sizing.content(), Sizing.content()).apply {
                gap(4)
                padding(Insets.of(3))
                child(
                    UIComponents.box(Sizing.fixed(4), Sizing.fill(100))
                        .color(phaseColor(nt.phase))
                        .fill(true),
                )
                child(
                    UIComponents.label(Component.literal(displayLabel(nt)))
                        .shadow(true),
                )
            }

        private fun phasesCompatible(targetPhase: NodePhase, droppedPhase: NodePhase): Boolean {
            val t = targetPhase.order
            val d = droppedPhase.order
            return d == t || d == t + 1
        }
    }
}