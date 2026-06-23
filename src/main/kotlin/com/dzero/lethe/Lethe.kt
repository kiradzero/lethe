package com.dzero.lethe

import com.dzero.lethe.block.ModBlocks
import com.dzero.lethe.command.LexiconCommands
import com.dzero.lethe.command.SpellCommands
import com.dzero.lethe.config.LetheConfig
import com.dzero.lethe.item.ModCreativeTab
import com.dzero.lethe.item.ModDataComponents
import com.dzero.lethe.item.ModItems
import com.dzero.lethe.net.LethePackets
import com.dzero.lethe.spell.attribute.ModAttributes
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.runtime.PlayerMotion
import com.dzero.lethe.spell.runtime.SpellScheduler
import com.dzero.lethe.spell.sound.ModSounds
import net.fabricmc.api.ModInitializer

object Lethe : ModInitializer {
  const val MOD_ID = "lethe"

  override fun onInitialize() {
    LetheConfig.register() // load config + mirror into LetheTunables before anything reads a tunable
    ModDataComponents.initialize()
    ModItems.initialize()
    ModBlocks.initialize()
    ModCreativeTab.initialize()
    ModAttributes.initialize()
    ModSounds.initialize()
    GlyphRegistry.initialize()
    LethePackets.initialize()
    SpellScheduler.initialize()
    PlayerMotion.initialize()
    // silk commands self-register via their own registration callback; just build them here.
    SpellCommands.register()
    LexiconCommands.register()
  }
}
