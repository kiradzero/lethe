package com.dzero.lethe.net

import kotlinx.serialization.Serializable

/**
 * Network DTOs for the user-glyph (macro) system. The Runic Tablet's grid needs only a macro's id,
 * display [name], and drawn [form] (hex `GlyphForm.code`) to list and trace it — the body stays
 * server-side until the macro editor needs it. See docs/user-glyphs.md.
 */
@Serializable data class MacroEntry(val id: String, val name: String, val form: String)

/** S2C snapshot of a player's macros: [open] = open the tablet screen, else refresh an open one. */
@Serializable data class TabletSync(val macros: List<MacroEntry>, val open: Boolean)

/** C2S: open the held Runic Tablet. */
@Serializable class OpenTabletMsg

/** C2S: delete the player's macro with [id]. */
@Serializable data class DeleteMacroMsg(val id: String)
