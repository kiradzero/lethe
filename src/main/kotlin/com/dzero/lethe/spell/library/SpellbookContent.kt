package com.dzero.lethe.spell.library

import com.dzero.lethe.config.LetheTunables
import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import java.util.Optional
import java.util.UUID
import net.minecraft.core.UUIDUtil

/**
 * The contents of one spellbook item ([com.dzero.lethe.item.SpellbookItem]'s data component). Spells
 * live here — on the item, in the holder's inventory NBT — not in world SavedData, so they save
 * reliably and travel with the (owner-bound) book. [owner] is null until the book is first opened,
 * then stamped so only that player can open it. Immutable; mutators return a new copy to `stack.set`.
 */
data class SpellbookContent(
    val owner: UUID?,
    val ownerName: String,
    val spells: List<SavedSpell>,
) {
  /** Create (id null → mint) or replace by id; returns the new content + the entry's id. */
  fun upsert(id: String?, name: String, payload: String): Pair<SpellbookContent, String> {
    val realId = id ?: UUID.randomUUID().toString()
    val entry = SavedSpell(realId, name, payload)
    val idx = spells.indexOfFirst { it.id == realId }
    val next = if (idx >= 0) spells.toMutableList().also { it[idx] = entry } else spells + entry
    return copy(spells = next) to realId
  }

  fun rename(id: String, name: String): SpellbookContent {
    val idx = spells.indexOfFirst { it.id == id }
    if (idx < 0) return this
    return copy(spells = spells.toMutableList().also { it[idx] = it[idx].copy(name = name) })
  }

  fun delete(id: String) = copy(spells = spells.filterNot { it.id == id })

  /** Reorder to match [ids]; unknown ids skipped, any not mentioned appended in original order. */
  fun reorder(ids: List<String>): SpellbookContent {
    val byId = spells.associateBy { it.id }
    return copy(spells = ids.mapNotNull { byId[it] } + spells.filter { it.id !in ids })
  }

  companion object {
    val EMPTY = SpellbookContent(null, "", emptyList())

    // ── Storage caps (M7 hardening) ──────────────────────────────────────────────
    // Bound what a client can write into the spellbook's item NBT. Names truncate; an over-cap
    // payload or a book already at [MAX_SPELLS] is rejected by the save receiver.
    val MAX_NAME_LEN get() = LetheTunables.maxNameLen
    val MAX_PAYLOAD_LEN get() = LetheTunables.maxPayloadLen
    val MAX_SPELLS get() = LetheTunables.maxSpells

    /** Clamp a client-supplied spell name to [MAX_NAME_LEN]. */
    fun clampName(name: String): String = name.take(MAX_NAME_LEN)

    val CODEC: Codec<SpellbookContent> =
        RecordCodecBuilder.create { inst ->
          inst
              .group(
                  UUIDUtil.STRING_CODEC.optionalFieldOf("owner").forGetter { Optional.ofNullable(it.owner) },
                  Codec.STRING.optionalFieldOf("owner_name", "").forGetter { it.ownerName },
                  SavedSpell.CODEC.listOf().optionalFieldOf("spells", emptyList()).forGetter { it.spells },
              )
              .apply(inst) { owner, name, spells -> SpellbookContent(owner.orElse(null), name, spells) }
        }
  }
}
