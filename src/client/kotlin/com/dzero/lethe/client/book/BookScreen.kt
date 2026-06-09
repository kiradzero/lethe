package com.dzero.lethe.client.book

import com.dzero.lethe.client.editor.BookEditContext
import com.dzero.lethe.client.editor.SpellEditorScreen
import com.dzero.lethe.net.SpellEntry
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

/**
 * The Lethe book — the player-facing front end for authoring and storing spells (the real entry
 * point, vs. the debug **G** editor). Opened server-side via `/lethe book` (and, later, by using the
 * book item), which sends a [com.dzero.lethe.net.LibrarySync] the client turns into this screen.
 *
 * S2: the shell — a two-page parchment spread with bookmark tabs down the right edge. It owns
 * geometry, chrome, the tab strip, and input routing; each [BookTab] paints its own page content
 * (Spells/Lexicon/Guidebook are stubs until S3/S6/S7). Page-texture art replaces the placeholder
 * fills later.
 */
class BookScreen(initialEntries: List<SpellEntry>, initialUnlocked: List<String>) :
    Screen(Component.literal("Lethe")) {

  /** Live library snapshot; replaced by librarySync refreshes (open = false) without reopening.
   *  NB: named distinctly from the ctor param so the [SpellsTab] supplier below binds to this
   *  *property* (not the param snapshot) and thus sees [update]s. */
  var entries: List<SpellEntry> = initialEntries
    private set

  /** Unlocked glyph ids (the Lexicon tab's source list); refreshed alongside [entries]. */
  var unlocked: List<String> = initialUnlocked
    private set

  fun update(entries: List<SpellEntry>, unlocked: List<String>) {
    this.entries = entries
    this.unlocked = unlocked
  }

  // New → empty editor; Edit → editor loaded with the entry. Save (in the editor) reopens the book.
  private val tabs: List<BookTab> =
      listOf(
          SpellsTab(
              entries = { entries },
              onNew = { Minecraft.getInstance().setScreen(SpellEditorScreen(BookEditContext(null, "", null))) },
              onEdit = { e -> Minecraft.getInstance().setScreen(SpellEditorScreen(BookEditContext(e.id, e.name, e.payload))) },
          ),
          LexiconTab(unlocked = { unlocked }),
          GuidebookTab(),
      )
  private var activeTab = 0

  private lateinit var pages: BookPages
  private var tabRects: List<Rect> = emptyList()

  override fun isPauseScreen(): Boolean = false

  override fun init() {
    val bg = BookSprite.BACKGROUND
    val bookW = (width - 60).coerceAtMost(380)
    val bookH = (bookW * bg.h.toFloat() / bg.w).toInt().coerceAtMost(height - 50)
    val bookX = (width - bookW) / 2
    val bookY = (height - bookH) / 2
    val book = Rect(bookX, bookY, bookW, bookH)

    // All positions from native canvas coordinates (242×158).
    val s = bookW.toFloat() / bg.w
    fun sx(n: Int) = (n * s).toInt()

    val left  = Rect(bookX + sx(22),  bookY + sx(9), sx(95), sx(131))
    val right = Rect(bookX + sx(132), bookY + sx(9), sx(95), sx(131))
    pages = BookPages(book, left, right)

    // Tabs: native y-positions within canvas; sprites protrude past right edge naturally.
    tabRects = listOf(31 to BookSprite.TAB_SPELLS, 56 to BookSprite.TAB_LEXICON, 82 to BookSprite.TAB_GUIDEBOOK)
        .map { (ny, spr) -> Rect(bookX + sx(226), bookY + sx(ny), sx(spr.w), sx(spr.h)) }
  }

  override fun extractRenderState(
      g: GuiGraphicsExtractor,
      mouseX: Int,
      mouseY: Int,
      partialTick: Float,
  ) {
    super.extractRenderState(g, mouseX, mouseY, partialTick)
    g.fill(0, 0, width, height, BookTheme.BACKDROP)

    // Tabs first so the book body overlaps their inner edge (tucked-under look).
    val s = pages.book.w.toFloat() / BookSprite.BACKGROUND.w
    tabRects.forEachIndexed { i, t ->
      val hovered = i != activeTab && t.contains(mouseX, mouseY)
      val dx = if (hovered) (5 * s).toInt() else 0
      BookSprite.blit(g, t.x + dx, t.y, t.w, t.h, BookSprite.TABS[i])
    }

    val b = pages.book
    BookSprite.blit(g, b.x, b.y, b.w, b.h, BookSprite.BACKGROUND)

    // Bookmark indicator at native canvas position (30,142).
    val bm = BookSprite.BOOKMARKS[activeTab]
    BookSprite.blit(g, pages.book.x + (30 * s).toInt(), pages.book.y + (142 * s).toInt(),
        (bm.w * s).toInt(), (bm.h * s).toInt(), bm)

    tabs[activeTab].render(g, pages, mouseX, mouseY, partialTick)
  }

  override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
    val mx = event.x().toInt()
    val my = event.y().toInt()
    tabRects.forEachIndexed { i, t ->
      if (t.contains(mx, my)) {
        activeTab = i
        return true
      }
    }
    if (tabs[activeTab].mouseClicked(event, doubleClick, pages)) return true
    return super.mouseClicked(event, doubleClick)
  }

  override fun mouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean {
    if (tabs[activeTab].mouseDragged(event, dragX, dragY, pages)) return true
    return super.mouseDragged(event, dragX, dragY)
  }

  override fun mouseReleased(event: MouseButtonEvent): Boolean {
    if (tabs[activeTab].mouseReleased(event, pages)) return true
    return super.mouseReleased(event)
  }

  override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
    if (tabs[activeTab].mouseScrolled(mouseX, mouseY, scrollY, pages)) return true
    return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)
  }

  override fun keyPressed(event: KeyEvent): Boolean {
    if (tabs[activeTab].keyPressed(event, pages)) return true
    return super.keyPressed(event) // Escape falls through to close
  }

  override fun charTyped(event: CharacterEvent): Boolean {
    if (tabs[activeTab].charTyped(event)) return true
    return super.charTyped(event)
  }
}
