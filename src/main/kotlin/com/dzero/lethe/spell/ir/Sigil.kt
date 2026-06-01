package com.dzero.lethe.spell.ir

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder

/**
 * A complete, named sigil ready for storage on a focus item. [root] is the inner target subtree
 * (the castable spell, with the embed wrapper stripped); [activation] selects when the focus fires
 * it. [name] is a placeholder until the editor / spellbook era — not yet user-set.
 */
data class Sigil(
    val name: String,
    val root: SigilNode,
    val activation: Activation,
) {
  companion object {
    val CODEC: Codec<Sigil> =
        RecordCodecBuilder.create { inst ->
          inst
              .group(
                  Codec.STRING.fieldOf("name").forGetter { it.name },
                  SigilNode.CODEC.fieldOf("root").forGetter { it.root },
                  Activation.CODEC.fieldOf("activation").forGetter { it.activation },
              )
              .apply(inst, ::Sigil)
        }
  }
}
