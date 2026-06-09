package com.dzero.lethe.client.book

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier

object BookSprite {
  private fun id(name: String) = Identifier.fromNamespaceAndPath("lethe", "book/$name")

  /** Sprite identifier + native pixel size. */
  data class Sprite(val id: Identifier, val w: Int, val h: Int)

  val BACKGROUND     = Sprite(id("background"),      242, 158)
  val PAGE_OVERLAY   = Sprite(id("page_overlay"),     199, 108)
  val GLYPH_FRAME    = Sprite(id("glyph_frame"),       80,  80) // 6px border → 74×74 working area

  val TAB_SPELLS     = Sprite(id("tab_spells"),        27,  17)
  val TAB_LEXICON    = Sprite(id("tab_lexicon"),       28,  18)
  val TAB_GUIDEBOOK  = Sprite(id("tab_guidebook"),     28,  17)
  val TABS           = listOf(TAB_SPELLS, TAB_LEXICON, TAB_GUIDEBOOK)

  val BOOKMARK_SPELLS    = Sprite(id("bookmark_spells"),    15, 19)
  val BOOKMARK_LEXICON   = Sprite(id("bookmark_lexicon"),   15, 19)
  val BOOKMARK_GUIDEBOOK = Sprite(id("bookmark_guidebook"), 15, 19)
  val BOOKMARKS          = listOf(BOOKMARK_SPELLS, BOOKMARK_LEXICON, BOOKMARK_GUIDEBOOK)

  val HIGHLIGHTER    = Sprite(id("highlighter_spells"), 86,  9)

  val BUTTON_ADD         = Sprite(id("button_add"),         10, 10)
  val BUTTON_ADD_HOVER   = Sprite(id("button_add_hover"),   10, 10)
  val BUTTON_RENAME      = Sprite(id("button_rename"),      26, 12)
  val BUTTON_EDIT        = Sprite(id("button_edit"),        20, 12)
  val BUTTON_DELETE      = Sprite(id("button_delete"),      20, 12)
  val BUTTON_BACK        = Sprite(id("button_back"),        20, 15)
  val BUTTON_BACK_HOVER  = Sprite(id("button_back_hover"),  20, 15)
  val BUTTON_FORWARD     = Sprite(id("button_forward"),     20, 15)
  val BUTTON_FORWARD_HOVER = Sprite(id("button_forward_hover"), 20, 15)

  /** Blit scaled to [dw]×[dh]. */
  fun blit(g: GuiGraphicsExtractor, x: Int, y: Int, dw: Int, dh: Int, spr: Sprite) =
      g.blitSprite(RenderPipelines.GUI_TEXTURED, spr.id, x, y, dw, dh)

  /** Blit at native pixel size. */
  fun blit(g: GuiGraphicsExtractor, x: Int, y: Int, spr: Sprite) =
      blit(g, x, y, spr.w, spr.h, spr)
}
