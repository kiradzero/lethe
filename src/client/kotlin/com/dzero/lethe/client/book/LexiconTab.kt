package com.dzero.lethe.client.book

import com.dzero.lethe.spell.glyph.GlyphRegistry
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component

/**
 * Lexicon tab (S6): a paged reference of the player's **unlocked** glyphs. The two-page spread shows
 * two glyphs side by side — each its name, an animated framed [GlyphPicture] tracing the glyph's
 * stroke, and the wrapped [com.dzero.lethe.spell.glyph.GlyphDef.description]. Forward/back step the
 * spread by two. No search yet. The unlocked-id list is supplied live by [BookScreen] (synced via
 * [com.dzero.lethe.net.LibrarySync]); synthetic containers (`spell`/`number`) are hidden.
 */
class LexiconTab(private val unlocked: () -> List<String>) : BookTab {
  override val label = "Lexicon"

  private var page = 0
  private var cacheKey: List<String>? = null
  private var glyphs: List<String> = emptyList()

  /** Unlocked glyph ids in registry order, minus the synthetic containers. Cached per snapshot. */
  private fun glyphs(): List<String> {
    val u = unlocked()
    if (u !== cacheKey) {
      cacheKey = u
      val set = u.toHashSet()
      glyphs =
          GlyphRegistry.all().map { it.id }.filter {
            it in set && it != GlyphRegistry.SPELL.id && it != GlyphRegistry.NUMBER.id
          }
    }
    return glyphs
  }

  // ── geometry (native 242×158 canvas, like SpellsTab) ──────────────────────────
  private fun BookPages.sc() = left.w.toFloat() / 95
  private fun BookPages.bx() = left.x - (22 * sc()).toInt()
  private fun BookPages.by() = left.y - (9 * sc()).toInt()
  private fun BookPages.nr(x: Int, y: Int, w: Int, h: Int): Rect {
    val sc = sc(); val bx = bx(); val by = by()
    return Rect(bx + (x * sc).toInt(), by + (y * sc).toInt(),
        (w * sc).toInt().coerceAtLeast(1), (h * sc).toInt().coerceAtLeast(1))
  }

  // Per-page panel pieces, keyed by the page's native x-origin (22 = left, 132 = right).
  private fun BookPages.nameRect(ox: Int) = nr(ox, 13, 95, 9)
  // Frame at the sprite's native 80×80 (× uniform book scale) so the pixel art isn't resampled.
  private fun BookPages.frameRect(ox: Int) = nr(ox + 7, 22, 80, 80)
  private fun BookPages.descRect(ox: Int) = nr(ox + 4, 106, 87, 32)
  private fun BookPages.backRect() = nr(56, 145, 20, 15)
  private fun BookPages.fwdRect() = nr(172, 145, 20, 15)

  private fun font() = Minecraft.getInstance().font

  private fun pageCount() = (glyphs().size + 1) / 2

  // ── render ────────────────────────────────────────────────────────────────────
  override fun render(g: GuiGraphicsExtractor, pages: BookPages, mouseX: Int, mouseY: Int, partialTick: Float) {
    val ids = glyphs()
    val time = (System.currentTimeMillis() % 100_000L) / 1000f
    if (ids.isEmpty()) {
      val r = pages.book
      g.textRenderer().accept(TextAlignment.CENTER, r.cx, r.cy,
          Component.literal("(no glyphs unlocked)").withColor(BookTheme.INK_DIM).withoutShadow())
      return
    }
    page = page.coerceIn(0, pageCount() - 1)

    drawPanel(g, pages, 22, ids.getOrNull(page * 2), time)
    drawPanel(g, pages, 132, ids.getOrNull(page * 2 + 1), time)

    // Nav: hide an arrow at the corresponding end; page indicator at the spine.
    if (page > 0) drawButton(g, pages.backRect(), BookSprite.BUTTON_BACK, BookSprite.BUTTON_BACK_HOVER, mouseX, mouseY)
    if (page < pageCount() - 1)
        drawButton(g, pages.fwdRect(), BookSprite.BUTTON_FORWARD, BookSprite.BUTTON_FORWARD_HOVER, mouseX, mouseY)
    g.textRenderer().accept(TextAlignment.CENTER, pages.book.cx, pages.fwdRect().cy - font().lineHeight / 2,
        Component.literal("${page + 1} / ${pageCount()}").withColor(BookTheme.INK_DIM).withoutShadow())
  }

  private fun drawPanel(g: GuiGraphicsExtractor, pages: BookPages, ox: Int, id: String?, time: Float) {
    if (id == null) return
    val def = GlyphRegistry.getById(id)

    val nm = pages.nameRect(ox)
    g.textRenderer().accept(TextAlignment.CENTER, nm.cx, nm.y,
        Component.literal(id.substringAfter(':')).withColor(BookTheme.TITLE).withoutShadow())

    val fr = pages.frameRect(ox)
    BookSprite.blit(g, fr.x, fr.y, fr.w, fr.h, BookSprite.GLYPH_FRAME)
    val border = (fr.w * 6 / 80).coerceAtLeast(2) // the frame's native 6px border, scaled
    GlyphPicture.render(g, fr.x + border, fr.y + border, fr.w - 2 * border, fr.h - 2 * border, id, time)

    val dr = pages.descRect(ox)
    val desc = def?.description.orEmpty()
    if (desc.isNotEmpty()) {
      val lh = font().lineHeight + 1
      wrap(desc, dr.w).forEachIndexed { i, line ->
        g.textRenderer().accept(TextAlignment.CENTER, dr.cx, dr.y + i * lh,
            Component.literal(line).withColor(BookTheme.INK).withoutShadow())
      }
    }
  }

  private fun drawButton(g: GuiGraphicsExtractor, r: Rect, spr: BookSprite.Sprite, hover: BookSprite.Sprite, mx: Int, my: Int) {
    BookSprite.blit(g, r.x, r.y, r.w, r.h, if (r.contains(mx, my)) hover else spr)
  }

  /** Greedy word-wrap of [text] into lines no wider than [maxW] px (current font). */
  private fun wrap(text: String, maxW: Int): List<String> {
    val font = font()
    val lines = ArrayList<String>()
    var cur = StringBuilder()
    for (word in text.split(' ')) {
      val cand = if (cur.isEmpty()) word else "$cur $word"
      if (font.width(cand) <= maxW) {
        cur = StringBuilder(cand)
      } else {
        if (cur.isNotEmpty()) lines.add(cur.toString())
        cur = StringBuilder(word)
      }
    }
    if (cur.isNotEmpty()) lines.add(cur.toString())
    return lines
  }

  // ── input ─────────────────────────────────────────────────────────────────────
  override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean, pages: BookPages): Boolean {
    val mx = event.x().toInt(); val my = event.y().toInt()
    if (page > 0 && pages.backRect().contains(mx, my)) { page--; return true }
    if (page < pageCount() - 1 && pages.fwdRect().contains(mx, my)) { page++; return true }
    return false
  }
}
