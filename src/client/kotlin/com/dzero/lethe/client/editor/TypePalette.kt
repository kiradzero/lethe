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
        ValueType.NUMBER -> EditorTheme.TYPE_NUMBER // cold blue — scalar
        ValueType.VEC3 -> EditorTheme.TYPE_VEC3 // violet — vector
        ValueType.STRING -> EditorTheme.TYPE_STRING // jade — text
        ValueType.NBT -> EditorTheme.TYPE_NBT // teal — structured
        ValueType.ENTITY -> EditorTheme.ENTITY_ACCENT // amber — link (matches the entity triangle accent)
        ValueType.INVENTORY -> EditorTheme.TYPE_INVENTORY // copper — item container
        ValueType.BOOL -> EditorTheme.TYPE_BOOL // near-white — gate/event
        ValueType.LIST_ENTITY,
        ValueType.LIST_VEC3 -> EditorTheme.TYPE_LIST // magenta — collection
        ValueType.NONE -> EditorTheme.INK // neutral ink — untyped (effects)
        ValueType.ANY -> EditorTheme.INK // neutral ink — ⊤ (polymorphic no_effect slot)
        ValueType.NEVER -> EditorTheme.INK // neutral ink — ⊥ (continue sentinel)
      }
}
