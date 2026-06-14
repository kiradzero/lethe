package com.dzero.lethe.net

import com.dzero.lethe.spell.ir.SigilNode
import kotlinx.serialization.Serializable

/**
 * Network DTOs for the user-glyph (macro) system. A [MacroEntry] carries the macro's id, display
 * [name], drawn [form] (hex `GlyphForm.code`) for the grid, and its editor [payload] so opening "edit"
 * needs no extra round-trip (the lowered cast IR stays server-side). See docs/user-glyphs.md.
 */
@Serializable data class MacroEntry(val id: String, val name: String, val form: String, val payload: String)

/** S2C snapshot of a player's macros: [open] = open the tablet screen, else refresh an open one. */
@Serializable data class TabletSync(val macros: List<MacroEntry>, val open: Boolean)

/** C2S: open the held Runic Tablet. */
@Serializable class OpenTabletMsg

/** C2S: delete the player's macro with [id]. */
@Serializable data class DeleteMacroMsg(val id: String)

/**
 * C2S: save a macro from the editor. An empty [id] is a new macro (the server mints one); a non-empty
 * [id] edits that existing macro. [form] is the hex `GlyphForm.code`; [body] is the value/list IR the
 * server stores and later inlines at cast.
 */
@Serializable data class SaveMacroMsg(val id: String, val name: String, val form: String, val body: SigilNode, val payload: String)
