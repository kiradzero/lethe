package com.dzero.lethe.client.gui

import io.wispforest.owo.ui.base.BaseUIModelScreen
import io.wispforest.owo.ui.component.ButtonComponent
import io.wispforest.owo.ui.container.FlowLayout
import net.minecraft.resources.Identifier

class ExampleScreen :
    BaseUIModelScreen<FlowLayout>(
        FlowLayout::class.java,
        DataSource.asset(Identifier.fromNamespaceAndPath("lethe", "my_ui_model"))
    ) {
  override fun build(rootComponent: FlowLayout) {
    rootComponent.childById(ButtonComponent::class.java,"the-button").onPress {
        println("click!")
    }
  }
}
