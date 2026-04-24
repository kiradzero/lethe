package com.dzero.lethe.client.gui

import io.wispforest.owo.ui.base.BaseOwoScreen
import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.container.UIContainers
import io.wispforest.owo.ui.core.OwoUIAdapter
import io.wispforest.owo.ui.core.Surface

class ExampleScreen : BaseOwoScreen<FlowLayout>() {

  override fun createAdapter(): OwoUIAdapter<FlowLayout> {
    return OwoUIAdapter.create(this, UIContainers::verticalFlow)
  }

  override fun build(rootComponent: FlowLayout) {
    rootComponent.surface(Surface.VANILLA_TRANSLUCENT)
  }
}
