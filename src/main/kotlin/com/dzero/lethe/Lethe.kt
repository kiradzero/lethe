package com.dzero.lethe

import com.dzero.lethe.command.LexiconCommands
import com.dzero.lethe.command.SpellCommands
import com.dzero.lethe.item.ModDataComponents
import com.dzero.lethe.item.ModItems
import com.dzero.lethe.spell.attribute.ModAttributes
import com.dzero.lethe.spell.glyph.GlyphRegistry
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback

object Lethe : ModInitializer {
  const val MOD_ID = "lethe"

  override fun onInitialize() {
    ModDataComponents.initialize()
    ModItems.initialize()
    ModAttributes.initialize()
    GlyphRegistry.initialize()
    CommandRegistrationCallback.EVENT.register { dispatcher, _, _ ->
      SpellCommands.register(dispatcher)
      LexiconCommands.register(dispatcher)
    }
  }
}
