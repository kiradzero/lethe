package com.dzero.lethe.spell.macro

import com.dzero.lethe.spell.glyph.GlyphForm
import com.dzero.lethe.spell.ir.SigilNode
import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder

/**
 * One user-defined glyph (macro): a per-player, reusable, typed function over the sigil language.
 *
 * [body] is the function body IR — a value/list expression. Unlike a `SavedSpell` payload (opaque JSON
 * the server never parses), the body is stored as a real [SigilNode] because the server **does** parse
 * it: at cast it inlines the body, type-checks it, and re-gates it against the lexicon. [form] is the
 * macro's user-drawn shape (its in-world identity, collision-checked at save); [id] is the per-player
 * handle — a call to this macro lowers to a node with glyph `lethe:u/<id>`.
 *
 * Derived signature/metrics (return type, parameter types, intrinsic ξ) are intentionally **not** stored
 * yet — nothing computes them until the tablet-commit path exists; they will be added as *optional*
 * codec fields then (forward-compatible, as `SigilNode.id` was). See docs/user-glyphs.md.
 */
data class UserGlyph(
    val id: String,
    val name: String,
    val form: GlyphForm,
    val body: SigilNode,
    /**
     * The macro's *authoring* tree as the editor's opaque JSON ([EditorDraft] payload) — the source the
     * tablet reloads to **edit** the macro, round-tripping the full node tree (the server never parses
     * it). [body] is the lowered cast form the server inlines; this is its editable counterpart. Optional
     * for forward-compat (a macro saved before this field, or a headless one, has none).
     */
    val editorPayload: String = "",
) {
  companion object {
    /** A [GlyphForm] serialises as its hex move string ([GlyphForm.code] / [GlyphForm.parse]). */
    private val FORM_CODEC: Codec<GlyphForm> = Codec.STRING.xmap(GlyphForm::parse) { it.code }

    val CODEC: Codec<UserGlyph> =
        RecordCodecBuilder.create { inst ->
          inst
              .group(
                  Codec.STRING.fieldOf("id").forGetter { it.id },
                  Codec.STRING.fieldOf("name").forGetter { it.name },
                  FORM_CODEC.fieldOf("form").forGetter { it.form },
                  SigilNode.CODEC.fieldOf("body").forGetter { it.body },
                  Codec.STRING.optionalFieldOf("editor", "").forGetter { it.editorPayload },
              )
              .apply(inst, ::UserGlyph)
        }
  }
}
