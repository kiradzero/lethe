package com.dzero.lethe.client.book

import com.dzero.lethe.client.ui.FieldColors

/**
 * Central colour registry for the book UI (mirrors `EditorTheme`): one named ARGB token per role, so
 * the whole book is themeable from one place and the page-texture pass later only swaps surfaces.
 * The book is a warm parchment surface (dark ink) — deliberately distinct from the editor's dark
 * canvas, which it frames.
 */
object BookTheme {
  // Surfaces
  const val BACKDROP = 0xC00A0A12.toInt() // dim behind the book
  const val BODY = 0xFF241B12.toInt() // book cover/body
  const val BODY_BORDER = 0xFF12100A.toInt()
  const val PAGE = 0xFFE6DAB8.toInt() // parchment
  const val PAGE_BORDER = 0xFF8A7A55.toInt()
  const val SPINE = 0xFF3A2C1C.toInt()

  // Tab ribbons (bookmark style, right edge)
  const val TAB = 0xFF6A5236.toInt()
  const val TAB_ACTIVE = 0xFF8A6A40.toInt()
  const val TAB_BORDER = 0xFF2A2014.toInt()
  const val TAB_INK = 0xFFEFE2C2.toInt()

  // Ink (text on parchment) — withColor takes RGB, no alpha
  const val INK = 0x2A2018
  const val INK_DIM = 0x6A5C44
  const val INK_FAINT = 0x9C8E70
  const val TITLE = 0x3A2A18
  const val NUMBER = 0x8A6A40 // the 1-based position prefix in the spell list

  // Rows
  const val ROW_SEL = 0x55C8A85C
  const val ROW_HOVER = 0x33B0945A
  const val DRAG_GHOST = 0xCCD8C896.toInt()

  // Text fields
  const val FIELD_BG = 0x40000000
  const val FIELD_BORDER = 0xFF8A7A55.toInt()
  const val FIELD_FOCUS = 0xFFB89A55.toInt()
  val FIELD = FieldColors(FIELD_BG, FIELD_BORDER, FIELD_FOCUS, INK, INK_FAINT, INK or 0xFF000000.toInt())

  // Buttons
  const val BUTTON = 0xFF6A5236.toInt()
  const val BUTTON_HOVER = 0xFF8A6A40.toInt()
  const val BUTTON_BORDER = 0xFF2A2014.toInt()
  const val BUTTON_INK = 0xEFE2C2

  // Lexicon glyph picture (Hexcasting-style trace): faint base, accent pen-trail, pen head
  const val GLYPH_FAINT = 0xFF8A7A55.toInt() // the whole stroke, dim, always drawn
  const val GLYPH_ACCENT = 0xFF2FAE74.toInt() // segments the pen has passed
  const val GLYPH_PEN = 0xFFD8463A.toInt() // the moving pen hexagon

  // Thumbnail (mini-mandala): box + the dots/edges drawn inside
  const val THUMB_BG = 0x33000000
  const val THUMB_BORDER = 0xFF8A7A55.toInt()
  const val THUMB_DOT = 0xFF2A2018.toInt()
  const val THUMB_EDGE = 0xCC6A5C44.toInt()
}
