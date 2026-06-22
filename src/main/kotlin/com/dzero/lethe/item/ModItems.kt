package com.dzero.lethe.item

import com.dzero.lethe.Lethe
import net.fabricmc.api.ModInitializer
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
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

    return Registry.register(BuiltInRegistries.ITEM, itemKey, item).also { ModCreativeTab.entries.add(it) }
  }

  /** Forces object init so the items above register. Tab membership lives in [ModCreativeTab]. */
  fun initialize() {}
}

class LetheItems : ModInitializer {
  override fun onInitialize() {
    ModItems.initialize()
  }
}
