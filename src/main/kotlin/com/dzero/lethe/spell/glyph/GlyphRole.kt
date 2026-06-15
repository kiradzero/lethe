package com.dzero.lethe.spell.glyph

/**
 * Where a glyph may be placed in the editor and how it behaves when dropped. See
 * docs/spell-editor.md.
 */
enum class GlyphRole {
  /** Independently applicable action in the root inner ordered list; returns [ValueType.NONE]. */
  EFFECT,
  /** Fills a sprouted child slot; returns a value (the spec's "head"). */
  VALUE,
  /** Root gap: the embedding meta-glyph and the activation glyph. */
  META,
}
