package com.dzero.lethe.spell.glyph

enum class GlyphType {
  /** Performs an action on the target supplied as its first argument. */
  EFFECT,
  /** Gates a branch; reduces structural complexity when met. */
  CONDITION,
  /** Pure computation: numeric values, math, and the embedding meta-glyph. */
  TECHNICAL,
}
