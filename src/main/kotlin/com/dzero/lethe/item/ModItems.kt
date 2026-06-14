package com.dzero.lethe.item

import com.dzero.lethe.Lethe
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.world.item.CreativeModeTabs
import net.minecraft.world.item.Item

object ModItems {

  val SUSPICIOUS_SUBSTANCE = register("suspicious_substance", ::Item, Item.Properties())

  val FOCUS = register("focus", ::FocusItem, Item.Properties().stacksTo(1))

  val SPELLBOOK = register("spellbook", ::SpellbookItem, Item.Properties().stacksTo(1))

  val RUNIC_TABLET = register("runic_tablet", ::RunicTabletItem, Item.Properties().stacksTo(1))

  private fun <T : Item> register(
      name: String,
      itemFactory: (Item.Properties) -> T,
      settings: Item.Properties,
  ): T {
    val itemKey: ResourceKey<Item> =
        ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Lethe.MOD_ID, name))

    val item: T = itemFactory(settings.setId(itemKey))

    return Registry.register(BuiltInRegistries.ITEM, itemKey, item)
  }

  fun initialize() {
    CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register { creativeTab ->
      creativeTab.accept(ModItems.SUSPICIOUS_SUBSTANCE)
      creativeTab.accept(ModItems.FOCUS)
      creativeTab.accept(ModItems.SPELLBOOK)
      creativeTab.accept(ModItems.RUNIC_TABLET)
    }
  }
}

class LetheItems : ModInitializer {
  override fun onInitialize() {
    ModItems.initialize()
  }
}
