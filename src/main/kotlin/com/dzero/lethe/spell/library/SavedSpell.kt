package com.dzero.lethe.spell.library

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder

/**
 * One named spell in a player's [SpellLibrary]. [payload] is the editor's authoring-tree JSON, kept
 * **opaque** server-side — the server never parses it (tamper-resistance + simplicity); only the
 * client serializes/deserializes it (for editing + thumbnails). [id] is a stable per-spell UUID
 * string so rename/delete/reorder address an entry independently of its name or list position.
 */
data class SavedSpell(val id: String, val name: String, val payload: String) {
  companion object {
    val CODEC: Codec<SavedSpell> =
        RecordCodecBuilder.create { inst ->
          inst
              .group(
                  Codec.STRING.fieldOf("id").forGetter { it.id },
                  Codec.STRING.fieldOf("name").forGetter { it.name },
                  Codec.STRING.fieldOf("payload").forGetter { it.payload },
              )
              .apply(inst, ::SavedSpell)
        }
  }
}
