package com.dzero.lethe.net

import kotlinx.serialization.Serializable

/**
 * Wire forms for the spell-library packets (kotlinx-serialization / CBOR, like the rest of
 * [LethePackets]). The book UI never needs the server to understand a spell, so [SpellEntry.payload]
 * rides as an opaque string the client alone parses.
 */
@Serializable data class SpellEntry(val id: String, val name: String, val payload: String)

/**
 * S2C snapshot of a player's library. [open] = true tells the client to open the book screen (the
 * `/lethe book` and, later, item-use path); false is a post-mutation refresh of an already-open
 * book. [savedId] echoes the id of a just-saved spell so the editor's session keeps updating that
 * entry instead of creating duplicates. [unlocked] is the world's unlocked glyph-id set (the Lexicon
 * tab's source of truth) — it rides every sync since the set is small.
 */
@Serializable
data class LibrarySync(
    val entries: List<SpellEntry>,
    val open: Boolean,
    val savedId: String? = null,
    val unlocked: List<String> = emptyList(),
)

@Serializable data class SaveSpellMsg(val id: String?, val name: String, val payload: String)

@Serializable data class RenameSpellMsg(val id: String, val name: String)

@Serializable data class DeleteSpellMsg(val id: String)

@Serializable data class ReorderSpellsMsg(val ids: List<String>)

/** C2S "open the held spellbook" request (the editor's Esc-reopen path). Payloadless. */
@Serializable class OpenBookMsg
