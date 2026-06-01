package com.dzero.lethe.spell.attribute

import com.dzero.lethe.Lethe
import net.minecraft.core.Holder
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.world.entity.ai.attributes.Attribute
import net.minecraft.world.entity.ai.attributes.RangedAttribute

// θ (mastery) and max mana, exposed as vanilla attributes so the /attribute command,
// status effects and equipment can all drive them. PlayerAttributesMixin attaches both
// to the player's default attribute supplier.
object ModAttributes {

  // θ — mage mastery. Default 0.0 so a fresh player can cast only structurally trivial sigils.
  val THETA: Holder<Attribute> =
      register(
          "theta",
          RangedAttribute("attribute.${Lethe.MOD_ID}.theta", 0.0, 0.0, 1024.0),
      )

  // Maximum mana pool. Current mana is tracked separately in ManaPool.
  val MANA_MAX: Holder<Attribute> =
      register(
          "mana_max",
          RangedAttribute("attribute.${Lethe.MOD_ID}.mana_max", 100.0, 0.0, 1.0e9),
      )

  fun initialize() {
    /* accessing this object triggers registration */
  }

  @Suppress("UNCHECKED_CAST")
  private fun register(name: String, attr: Attribute): Holder<Attribute> =
      Registry.registerForHolder(
          BuiltInRegistries.ATTRIBUTE,
          Identifier.fromNamespaceAndPath(Lethe.MOD_ID, name),
          attr.setSyncable(true),
      ) as Holder<Attribute>
}
