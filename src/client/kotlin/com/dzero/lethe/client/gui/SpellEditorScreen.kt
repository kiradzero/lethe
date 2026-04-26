package com.dzero.lethe.client.gui

import com.dzero.lethe.spell.Spell
import io.wispforest.owo.ui.base.BaseUIModelScreen
import io.wispforest.owo.ui.container.FlowLayout
import net.minecraft.resources.Identifier
import net.minecraft.world.InteractionHand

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
    override fun build(rootComponent: FlowLayout) {
        // wiring добавим в шагах 5-9
    }
}