package com.dzero.lethe.client

import com.dzero.lethe.client.editor.SpellEditorScreen
import com.dzero.lethe.client.render.LetheRenderPipelines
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

  // Keybinding reserved for the sigil editor (M5); no-op until then.
  private val openEditorKey =
      KeyMappingHelper.registerKeyMapping(
          KeyMapping(
              "key.lethe.open_sigil_editor",
              InputConstants.Type.KEYSYM,
              GLFW.GLFW_KEY_G,
              CATEGORY,
          )
      )

  override fun onInitializeClient() {
    LetheRenderPipelines.init() // register the §10 zappy triangle pipeline before the first frame
    ClientTickEvents.END_CLIENT_TICK.register { client ->
      while (openEditorKey.consumeClick()) {
        client.setScreen(SpellEditorScreen())
      }
    }
  }
}
