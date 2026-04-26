package com.dzero.lethe.client

import com.dzero.lethe.client.gui.SpellEditorScreen
import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.minecraft.client.KeyMapping
import net.minecraft.resources.Identifier
import org.lwjgl.glfw.GLFW

object LetheClient : ClientModInitializer {

  private val CATEGORY =
      KeyMapping.Category.register(Identifier.fromNamespaceAndPath("lethe", "custom_category"))

  private val openScreenKey =
      KeyMappingHelper.registerKeyMapping(
          KeyMapping(
              "key.lethe.open_example_screen",
              InputConstants.Type.KEYSYM,
              GLFW.GLFW_KEY_G,
              CATEGORY,
          )
      )

  override fun onInitializeClient() {
    ClientTickEvents.END_CLIENT_TICK.register { client ->
      while (openScreenKey.consumeClick()) {
        client.setScreen(SpellEditorScreen())
      }
    }
  }
}
