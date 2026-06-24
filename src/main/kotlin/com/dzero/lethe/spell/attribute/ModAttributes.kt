package com.dzero.lethe.spell.attribute

import com.dzero.lethe.Lethe
import net.minecraft.core.Holder
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.world.entity.ai.attributes.Attribute
import net.minecraft.world.entity.ai.attributes.RangedAttribute

// Mana attributes, exposed as vanilla attributes so the /attribute command, status effects and
// equipment can all drive them. PlayerAttributesMixin attaches them to the player's default attribute
// supplier. (θ/ξ/φ were excised by the throughput model — there is no mastery attribute; complexity is
// gated by the μ/tick cap MANA_RATE, not skill.)
object ModAttributes {

  // Maximum mana pool. Current mana is tracked separately in ManaPool.
  val MANA_MAX: Holder<Attribute> =
      register(
          "mana_max",
          RangedAttribute("attribute.${Lethe.MOD_ID}.mana_max", 100.0, 0.0, 1.0e9),
      )

  // μ/tick cap — mana the caster can spend per tick without strain. A burst's amortised rate above
  // this (instant = spend/1 tick; a time-spread element = cost on its own tick) triggers OverdrawDebuff;
  // the effect still fires (no throttle). Default a placeholder that lets a 1-tick burst of cheap blocks
  // pass but punishes instant area dumps. Tuned in playtest.
  val MANA_RATE: Holder<Attribute> =
      register(
          "mana_rate",
          RangedAttribute("attribute.${Lethe.MOD_ID}.mana_rate", 10.0, 0.0, 1.0e9),
      )

  // Magic resistance (rev 2 step 4) — multiplies the μ cost of direct magical effects on this target.
  // Only players carry it as an attribute (so gear/leveling/debuffs drive it, like any progression
  // stat); mobs derive their resistance from max health (MagicResist.entity), no attribute needed.
  // Default 5.0 calibrates a fresh player to an iron golem (100 HP / REF 20) — above common mobs,
  // below bosses. Tuned in playtest.
  val MAGIC_RESIST: Holder<Attribute> =
      register(
          "magic_resist",
          RangedAttribute("attribute.${Lethe.MOD_ID}.magic_resist", 5.0, 0.0, 1.0e9),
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
