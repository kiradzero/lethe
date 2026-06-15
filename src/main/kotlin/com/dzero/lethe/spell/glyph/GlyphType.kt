package com.dzero.lethe.spell.glyph

enum class GlyphType {
  /** Performs an action on the target supplied as its first argument. */
  EFFECT,
  /** Pure computation: numeric values, math, and the embedding meta-glyph. */
  TECHNICAL,
}
