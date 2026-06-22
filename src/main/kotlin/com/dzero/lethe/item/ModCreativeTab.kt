package com.dzero.lethe.item

import com.dzero.lethe.Lethe
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.ItemLike

/** The mod's own creative tab — every Lethe item/block lives here. */
object ModCreativeTab {

  val KEY: ResourceKey<CreativeModeTab> =
      ResourceKey.create(
          Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(Lethe.MOD_ID, "lethe"))

  /** Populated by the `register` helpers in [ModItems]/[ModBlocks], in declaration order. */
  val entries: MutableList<ItemLike> = mutableListOf()

  fun initialize() {
    val tab =
        CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
            .title(Component.literal("Lethe"))
            .icon { ItemStack(ModItems.SPELLBOOK) }
            .displayItems { _, output -> entries.forEach(output::accept) }
            .build()
    Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, KEY, tab)
  }
}
