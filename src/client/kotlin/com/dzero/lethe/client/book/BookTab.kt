package com.dzero.lethe.client.book

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent

/** Axis-aligned integer rectangle — the book's only geometry primitive. */
data class Rect(val x: Int, val y: Int, val w: Int, val h: Int) {
  val right get() = x + w
  val bottom get() = y + h
  val cx get() = x + w / 2
  val cy get() = y + h / 2

  fun contains(px: Int, py: Int) = px in x until right && py in y until bottom
}

/** The two-page spread geometry handed to each tab; a tab lays out its content within [left]/[right]. */
data class BookPages(val book: Rect, val left: Rect, val right: Rect)

/**
 * One section of the book ([SpellsTab]/[LexiconTab]/[GuidebookTab]). The shell ([BookScreen]) owns
 * geometry, chrome, the tab strip, and input routing; a tab only paints inside the page rects and
 * may claim clicks. Further input hooks (key/drag/char/tick) get added per tab as S3/S6/S7 need them.
 */
interface BookTab {
  /** Short ribbon label (its first glyph is shown on the bookmark; full text reserved for hover). */
  val label: String

  fun render(g: GuiGraphicsExtractor, pages: BookPages, mouseX: Int, mouseY: Int, partialTick: Float)

  /** Each handler returns true if it consumed the event. Defaults ignore. */
  fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean, pages: BookPages): Boolean = false

  fun mouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double, pages: BookPages): Boolean = false

  fun mouseReleased(event: MouseButtonEvent, pages: BookPages): Boolean = false

  fun mouseScrolled(mouseX: Double, mouseY: Double, scrollY: Double, pages: BookPages): Boolean = false

  fun keyPressed(event: KeyEvent, pages: BookPages): Boolean = false

  fun charTyped(event: CharacterEvent): Boolean = false
}
