package com.dzero.lethe.item

import com.dzero.lethe.Lethe
import com.dzero.lethe.spell.ir.Sigil
import net.minecraft.core.Registry
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.resources.Identifier

object ModDataComponents {

  /** Stores one [Sigil] on a focus item. Persisted to disk and synced to clients for tooltips. */
  val SIGIL: DataComponentType<Sigil> =
      register(
          "sigil",
          DataComponentType.builder<Sigil>()
              .persistent(Sigil.CODEC)
              .networkSynchronized(ByteBufCodecs.fromCodec(Sigil.CODEC))
              .build(),
      )

  fun initialize() {
    /* accessing this object triggers static init */
  }

  private fun <T : Any> register(name: String, type: DataComponentType<T>): DataComponentType<T> =
      Registry.register(
          BuiltInRegistries.DATA_COMPONENT_TYPE,
          Identifier.fromNamespaceAndPath(Lethe.MOD_ID, name),
          type,
      )
}
