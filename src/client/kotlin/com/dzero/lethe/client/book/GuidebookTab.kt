package com.dzero.lethe.client.book

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.network.chat.Component

/**
 * Guidebook tab: a full-spread of mod info/help. S2 stub: a placeholder. Built last (S7), once the
 * mechanics it documents have settled.
 */
class GuidebookTab : BookTab {
  override val label = "Guide"

  override fun render(
      g: GuiGraphicsExtractor,
      pages: BookPages,
      mouseX: Int,
      mouseY: Int,
      partialTick: Float,
  ) {
    g.textRenderer().accept(TextAlignment.CENTER, pages.book.cx, pages.book.cy, Component.literal("Guidebook").withColor(BookTheme.INK_DIM))
  }
}
