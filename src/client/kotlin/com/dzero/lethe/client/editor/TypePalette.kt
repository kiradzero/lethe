package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.glyph.ValueType

/**
 * Data-type → wire hue (editor 1.6 data-type decoration, relocated onto the connection: the shape
 * channel encodes structural role, so the *edge* carries the value type flowing along it).
 *
 * Single source of truth for the type palette. Hues are low-saturation/luminous to sit in the
 * editor's periwinkle-ink + amber world; [ValueType.ENTITY] reuses the amber accent so entity wires
 * read as the same family as the entity triangles. [ValueType.NONE] (effects/untyped) falls back to
 * the neutral ink.
 */
object TypePalette {
  fun hue(type: ValueType): Int =
      when (type) {
        ValueType.NUMBER -> 0xFF8FB4FF.toInt() // cold blue — scalar
        ValueType.VEC3 -> 0xFFB69CFF.toInt() // violet — vector
        ValueType.STRING -> 0xFF9CE0A8.toInt() // jade — text
        ValueType.NBT -> 0xFF8FD8D0.toInt() // teal — structured
        ValueType.ENTITY -> 0xFFFFD08A.toInt() // amber — link (matches the entity triangle accent)
        ValueType.INVENTORY -> 0xFFE0A878.toInt() // copper — item container
        ValueType.BOOL -> 0xFFEAF0FF.toInt() // near-white — gate/event
        ValueType.LIST -> 0xFFE09CD0.toInt() // magenta — collection
        ValueType.NONE -> 0xFFB6C4FF.toInt() // neutral ink — untyped (effects)
      }
}
