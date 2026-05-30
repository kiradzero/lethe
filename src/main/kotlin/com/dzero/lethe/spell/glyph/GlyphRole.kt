package com.dzero.lethe.spell.glyph

/**
 * Where a glyph may be placed in the editor and how it behaves when dropped.
 * See docs/spell-editor.md.
 */
enum class GlyphRole {
    /** Independently applicable action in the root inner ordered list; returns [ValueType.NONE]. */
    EFFECT,
    /** Fills a triangle (subject) slot; returns [ValueType.ENTITY]. */
    TARGET,
    /** Fills a sprouted child slot; returns a value (the spec's "head"). */
    VALUE,
    /** Companion glyph inside a node (e.g. `get`); occupies no slot of its own. */
    MODIFIER,
    /** Root-only zero-input gate placed in the spell-conditions ring; feeds ξ selectivity. */
    SPELL_CONDITION,
    /** Root gap: the embedding meta-glyph and the activation glyph. */
    META,
}
