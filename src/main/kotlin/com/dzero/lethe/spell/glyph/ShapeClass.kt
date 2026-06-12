package com.dzero.lethe.spell.glyph

/**
 * Decorative shape rendered around a functional glyph in the root circle to signal the type of
 * data it accepts/yields (editor spec 1.6). Several [ValueType]s collapse to one shape; the
 * mapping is the single source of truth ([ValueType.shapeClass]).
 */
enum class ShapeClass {
  /** number, vector. */
  SHAPE1,
  /** string, NBT. */
  SHAPE2,
  /** link family: entity, inventory, … */
  SHAPE3,
  /** boolean. */
  SHAPE4,
  /** list. */
  SHAPE5,
}

/** The decoration shape for this type, or null for [ValueType.NONE] (nothing to decorate). */
fun ValueType.shapeClass(): ShapeClass? =
    when (this) {
      ValueType.NUMBER,
      ValueType.VEC3 -> ShapeClass.SHAPE1
      ValueType.STRING,
      ValueType.NBT -> ShapeClass.SHAPE2
      ValueType.ENTITY,
      ValueType.INVENTORY -> ShapeClass.SHAPE3
      ValueType.BOOL -> ShapeClass.SHAPE4
      ValueType.LIST_ENTITY,
      ValueType.LIST_VEC3 -> ShapeClass.SHAPE5
      ValueType.NONE,
      ValueType.ANY,
      ValueType.NEVER -> null
    }
