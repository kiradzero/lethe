package com.dzero.lethe

import com.dzero.lethe.item.ModItems
import net.fabricmc.api.ModInitializer

object Lethe : ModInitializer {
  const val MOD_ID = "lethe"

  override fun onInitialize() {
    ModItems.initialize()
  }
}
