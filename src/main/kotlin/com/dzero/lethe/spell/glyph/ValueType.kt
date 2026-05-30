package com.dzero.lethe.spell.glyph

/**
 * The value a node's expression yields, used by the editor for sprouting and live type checking.
 * Authoritative typing for M5; supersedes the coarse [GlyphReturnKind] (kept only for the
 * compiler's existing META/ACTIVATION branches until M5.1 migrates it).
 */
enum class ValueType {
    /** A scalar number. */
    NUMBER,
    /** A 3D vector (position or direction). */
    VEC3,
    /** A resolved subject (entity/scope) supplied by a triangle target slot. */
    ENTITY,
    /** A boolean gate (spell-level conditions). */
    BOOL,
    /** No value: effects and meta glyphs. */
    NONE,
}
