package com.dzero.lethe.spell.glyph

enum class GlyphReturnKind {
    /** A resolved set of entities/positions (TARGET glyphs). */
    SCOPE,
    /** A side-effectful action; no value returned (EFFECT glyphs). */
    VOID,
    /** A boolean gate (CONDITION glyphs). */
    GATE,
    /** A numeric value (TECHNICAL value glyphs: constants, math). */
    SCALAR,
    /** Marks that the sigil should be stored on an item rather than cast (embedding meta-glyph). */
    META,
    /** Selects when an embedded sigil fires (activation glyph: use, attack, …). */
    ACTIVATION,
}
