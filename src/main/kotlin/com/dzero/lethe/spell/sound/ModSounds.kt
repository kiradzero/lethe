package com.dzero.lethe.spell.sound

import com.dzero.lethe.Lethe
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.sounds.SoundEvent

/** Lethe's registered [SoundEvent]s. Mirrors `ModAttributes`: touch [initialize] to register. */
object ModSounds {
  /** Per-snap editor tone; pitch is set per play from [GlyphTone]. */
  val ADD_SEGMENT = register("add_segment")

  fun initialize() {
    /* accessing this object triggers registration */
  }

  private fun register(name: String): SoundEvent {
    val id = Identifier.fromNamespaceAndPath(Lethe.MOD_ID, name)
    return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id))
  }
}
