package com.dzero.lethe.spell.glyph

/**
 * The value a node's expression yields, used by the editor for sprouting and live type checking.
 * Authoritative typing for M5; supersedes the coarse [GlyphReturnKind] (kept only for the
 * compiler's existing META/ACTIVATION branches until M5.1 migrates it).
 *
 * Types are grouped into render [ShapeClass]es (see [shapeClass]); the "link" family (ENTITY,
 * INVENTORY, …) shares one shape but stays distinct here so slots can type-check precisely.
 */
enum class ValueType {
  /** A scalar number. */
  NUMBER,
  /** A 3D vector (position or direction). */
  VEC3,
  /** A text string. */
  STRING,
  /** Structured NBT data. */
  NBT,
  /** A resolved subject (entity/scope) — a "link" value. */
  ENTITY,
  /** An item container — a "link" value. */
  INVENTORY,
  /** A boolean gate (spell-level conditions). */
  BOOL,
  /** An ordered collection of values. */
  LIST,
  /** No value: effects and meta glyphs. */
  NONE,
  /** Top type (⊤): a polymorphic slot that accepts any value — the `no_effect` anchor's input. As an
   *  *expected* type it matches anything; no glyph ever *returns* it (a node's real type is concrete). */
  ANY,
  /** Bottom type (⊥): the `continue` control-flow sentinel. Coerces to any expected type and is
   *  never produced as a real value — evaluating it aborts the enclosing effect. */
  NEVER,
}
