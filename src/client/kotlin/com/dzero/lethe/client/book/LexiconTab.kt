package com.dzero.lethe.client.book

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.network.chat.Component

/**
 * Lexicon tab: a full-spread reference of unlocked glyphs (picture + animated step-by-step path +
 * [com.dzero.lethe.spell.glyph.GlyphDef.description]). S2 stub: a placeholder. Built in S6.
 */
class LexiconTab : BookTab {
  override val label = "Lexicon"

  override fun render(
      g: GuiGraphicsExtractor,
      pages: BookPages,
      mouseX: Int,
      mouseY: Int,
      partialTick: Float,
  ) {
    g.textRenderer().accept(TextAlignment.CENTER, pages.book.cx, pages.book.cy, Component.literal("Lexicon").withColor(BookTheme.INK_DIM))
  }
}
