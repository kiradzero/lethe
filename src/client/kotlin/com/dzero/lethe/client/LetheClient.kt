package com.dzero.lethe.client

import com.dzero.lethe.client.book.BookScreen
import com.dzero.lethe.client.editor.MacroEditorScreen
import com.dzero.lethe.client.editor.SpellEditorScreen
import com.dzero.lethe.client.render.LetheRenderPipelines
import com.dzero.lethe.client.tablet.RunicTabletScreen
import com.dzero.lethe.net.LethePackets
import com.dzero.lethe.net.SaveMacroMsg
import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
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

  // Dev: open a blank macro editor (subtask 2b-4.4 verification). Real tablet +new/edit wiring is step 5.
  private val openMacroEditorKey =
      KeyMappingHelper.registerKeyMapping(
          KeyMapping(
              "key.lethe.open_macro_editor",
              InputConstants.Type.KEYSYM,
              GLFW.GLFW_KEY_H,
              CATEGORY,
          )
      )

  override fun onInitializeClient() {
    LetheRenderPipelines.init() // register the §10 zappy triangle pipeline before the first frame

    // S2C: the server pushed a library snapshot — open the book, or refresh an already-open one.
    LethePackets.librarySync.receiveOnClient { sync, _ ->
      val mc = Minecraft.getInstance()
      mc.execute {
        val screen = mc.screen
        when {
          sync.open -> mc.setScreen(BookScreen(sync.entries, sync.unlocked))
          screen is BookScreen -> screen.update(sync.entries, sync.unlocked)
        }
      }
    }

    // S2C: the server pushed a macro snapshot — open the Runic Tablet, or refresh an open one.
    LethePackets.tabletSync.receiveOnClient { sync, _ ->
      val mc = Minecraft.getInstance()
      mc.execute {
        val screen = mc.screen
        when {
          sync.open -> mc.setScreen(RunicTabletScreen(sync.macros))
          screen is RunicTabletScreen -> screen.update(sync.macros)
        }
      }
    }

    ClientTickEvents.END_CLIENT_TICK.register { client ->
      while (openEditorKey.consumeClick()) {
        client.setScreen(SpellEditorScreen())
      }
      while (openMacroEditorKey.consumeClick()) {
        // Dev shortcut: author a NEW macro and save it to the server (which re-syncs + opens the tablet).
        client.setScreen(
            MacroEditorScreen(onCommit = { name, form, body, payload ->
              LethePackets.saveMacro.send(SaveMacroMsg("", name, form.code, body, payload))
            }))
      }
    }
  }
}
