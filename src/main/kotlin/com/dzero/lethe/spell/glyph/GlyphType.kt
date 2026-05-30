package com.dzero.lethe.spell.glyph

enum class GlyphType {
    /** Resolves scope: the set of entities or positions effects act upon. */
    TARGET,
    /** Performs an action within the resolved scope. */
    EFFECT,
    /** Gates a branch; reduces structural complexity when met. */
    CONDITION,
    /** Pure computation: numeric values, math, and the embedding meta-glyph. */
    TECHNICAL,
}
