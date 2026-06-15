package com.dzero.lethe.item

import com.dzero.lethe.Lethe
import com.dzero.lethe.spell.ir.Sigil
import com.dzero.lethe.spell.ir.SigilNode
import com.dzero.lethe.spell.library.SpellbookContent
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

  /** A spellbook item's contents (owner + named spells). Persistent only — the (potentially large)
   *  payloads are never network-synced; the book loads them via the librarySync packet on open. */
  val SPELLBOOK: DataComponentType<SpellbookContent> =
      register(
          "spellbook",
          DataComponentType.builder<SpellbookContent>().persistent(SpellbookContent.CODEC).build(),
      )

  /** The subtree recorded on a Runic Tablet (absent = blank). Network-synchronized so the editor's
   *  read_runic_tablet can bake the held tablet's subtree client-side. Written by write_runic_tablet. */
  val RECORDED_SUBTREE: DataComponentType<SigilNode> =
      register(
          "recorded_subtree",
          DataComponentType.builder<SigilNode>()
              .persistent(SigilNode.CODEC)
              .networkSynchronized(ByteBufCodecs.fromCodec(SigilNode.CODEC))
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
