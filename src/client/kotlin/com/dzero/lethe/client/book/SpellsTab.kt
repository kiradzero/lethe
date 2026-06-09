package com.dzero.lethe.client.book

import com.dzero.lethe.net.DeleteSpellMsg
import com.dzero.lethe.net.LethePackets
import com.dzero.lethe.net.RenameSpellMsg
import com.dzero.lethe.net.ReorderSpellsMsg
import com.dzero.lethe.net.SpellEntry
import com.dzero.lethe.client.ui.TextField
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import org.lwjgl.glfw.GLFW


/**
 * Spells tab. Left page: a searchable, drag-reorderable list (each row prefixed with its 1-based
 * position — the future quick-cast handle). Right page: the selected spell's thumbnail placeholder
 * (S5 fills it) + Edit / Rename / Remove. All mutations go through the server round-trip (C2S send →
 * server replies librarySync → [BookScreen.update]); this tab never edits the local list, so
 * selection is kept by [selectedId] across refreshes. Edit/New open the editor — wired in S4.
 */
class SpellsTab(
    private val entries: () -> List<SpellEntry>,
    private val onNew: () -> Unit,
    private val onEdit: (SpellEntry) -> Unit,
) : BookTab {
  override val label = "Spells"

  private val search = TextField(maxLen = 32)
  private var selectedId: String? = null
  private var scroll = 0
  private var rename: TextField? = null

  // Drag-reorder (only when no search filter is active).
  private var dragId: String? = null
  private var dragMoved = false
  private var dragY = 0

  private fun selected() = entries().firstOrNull { it.id == selectedId }

  // ── geometry — all coords from native 242×158 canvas ─────────────────────────
  // Scale derived from the rendered left-page width vs native page width (95px).
  private fun BookPages.sc() = left.w.toFloat() / 95
  private fun BookPages.bx() = left.x - (22 * sc()).toInt()
  private fun BookPages.by() = left.y - (9  * sc()).toInt()
  private fun BookPages.nr(x: Int, y: Int, w: Int, h: Int): Rect {
    val sc = sc(); val bx = bx(); val by = by()
    return Rect(bx + (x * sc).toInt(), by + (y * sc).toInt(),
        (w * sc).toInt().coerceAtLeast(1), (h * sc).toInt().coerceAtLeast(1))
  }

  private fun BookPages.rowHPx()      = (9  * sc()).toInt().coerceAtLeast(6)
  private fun BookPages.searchRect()  = nr(26,  13,  74,   8)
  private fun BookPages.newBtnRect()  = nr(104, 12,  10,  10)
  private fun BookPages.listRect()    = nr(22,  27,  94, 113)
  private fun BookPages.visibleCount()= (listRect().h / rowHPx()).coerceAtLeast(0)
  private fun BookPages.overlayRect() = nr(25,  12, 199, 108)
  private fun BookPages.nameRect()    = nr(135, 11,  58,  10)
  private fun BookPages.thumbRect()   = nr(143, 34,  72,  72)
  private fun BookPages.metricsRect() = nr(151, 111, 54,   5)
  private fun BookPages.editRect()    = nr(153, 123, 20,  12)
  private fun BookPages.deleteRect()  = nr(183, 123, 20,  12)

  /** Full-list indices passing the search filter, in order. */
  private fun filteredIndices(full: List<SpellEntry>): List<Int> {
    val q = search.text.trim().lowercase()
    return full.indices.filter { q.isEmpty() || full[it].name.lowercase().contains(q) }
  }

  // ── render ───────────────────────────────────────────────────────────────────
  override fun render(
      g: GuiGraphicsExtractor,
      pages: BookPages,
      mouseX: Int,
      mouseY: Int,
      partialTick: Float,
  ) {
    val time = (System.currentTimeMillis() % 100_000L) / 1000f
    val full = entries()
    val rowH = pages.rowHPx()

    // Overlay chrome (both pages: search decoration + right-page frames).
    val ov = pages.overlayRect()
    BookSprite.blit(g, ov.x, ov.y, ov.w, ov.h, BookSprite.PAGE_OVERLAY)

    // Left page: search + add button + spell list.
    val sr = pages.searchRect()
    search.render(g, sr.x, sr.y, sr.w, sr.h, "search…", time, BookTheme.FIELD, bare = true)

    val nb = pages.newBtnRect()
    val addSpr = if (nb.contains(mouseX, mouseY)) BookSprite.BUTTON_ADD_HOVER else BookSprite.BUTTON_ADD
    BookSprite.blit(g, nb.x, nb.y, nb.w, nb.h, addSpr)

    val list = pages.listRect()
    val filtered = filteredIndices(full)
    scroll = scroll.coerceIn(0, (filtered.size - pages.visibleCount()).coerceAtLeast(0))
    val window = filtered.drop(scroll).take(pages.visibleCount())
    window.forEachIndexed { slot, fullIdx ->
      val e = full[fullIdx]
      if (dragId == e.id && dragMoved) return@forEachIndexed
      val ry = list.y + slot * rowH
      val rowRect = Rect(list.x, ry, list.w, rowH)
      if (e.id == selectedId) {
        BookSprite.blit(g, rowRect.x, ry, rowRect.w, rowH, BookSprite.HIGHLIGHTER)
      } else if (rowRect.contains(mouseX, mouseY)) {
        g.fill(rowRect.x, rowRect.y, rowRect.right, rowRect.bottom, BookTheme.ROW_HOVER)
      }
      drawRow(g, rowRect, rowH, fullIdx + 1, e.name)
    }
    if (dragId != null && dragMoved) {
      full.firstOrNull { it.id == dragId }?.let { e ->
        val n = full.indexOf(e) + 1
        val ghost = Rect(list.x, dragY - rowH / 2, list.w, rowH)
        g.fill(ghost.x, ghost.y, ghost.right, ghost.bottom, BookTheme.DRAG_GHOST)
        drawRow(g, ghost, rowH, n, e.name)
      }
    }

    // Right page: detail.
    val sp = selected()
    if (sp == null) {
      val r = pages.right
      g.textRenderer().accept(TextAlignment.CENTER, r.cx, r.cy, Component.literal("(select a spell)").withColor(BookTheme.INK_DIM).withoutShadow())
      return
    }

    val th = pages.thumbRect()
    SpellThumbnail.render(g, th.x, th.y, th.w, th.h, sp.payload)

    val nr = pages.nameRect()
    val rn = rename
    if (rn != null) {
      rn.render(g, nr.x, nr.y, nr.w, nr.h, "name", time, BookTheme.FIELD)
    } else {
      val nameHovered = nr.contains(mouseX, mouseY)
      if (nameHovered) g.fill(nr.x, nr.y, nr.right, nr.bottom, BookTheme.ROW_HOVER)
      g.textRenderer().accept(TextAlignment.LEFT, nr.x + 2, nr.cy - font().lineHeight / 2, Component.literal(sp.name).withColor(BookTheme.TITLE).withoutShadow())
    }

    drawSpriteButton(g, pages.editRect(),   BookSprite.BUTTON_EDIT,   pages.editRect().contains(mouseX, mouseY))
    drawSpriteButton(g, pages.deleteRect(), BookSprite.BUTTON_DELETE, pages.deleteRect().contains(mouseX, mouseY))
  }

  private fun font() = Minecraft.getInstance().font

  private fun drawRow(g: GuiGraphicsExtractor, r: Rect, rowH: Int, number: Int, name: String) {
    val ty = r.y + (rowH - font().lineHeight) / 2
    g.textRenderer().accept(TextAlignment.LEFT, r.x + 2, ty, Component.literal("$number.").withColor(BookTheme.NUMBER).withoutShadow())
    g.textRenderer().accept(TextAlignment.LEFT, r.x + 14, ty, Component.literal(name).withColor(BookTheme.INK).withoutShadow())
  }

  private fun drawSpriteButton(g: GuiGraphicsExtractor, r: Rect, spr: BookSprite.Sprite, hovered: Boolean) {
    BookSprite.blit(g, r.x, r.y, r.w, r.h, spr)
    if (hovered) g.fill(r.x, r.y, r.right, r.bottom, BookTheme.ROW_HOVER)
  }

  // ── input ────────────────────────────────────────────────────────────────────
  override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean, pages: BookPages): Boolean {
    val mx = event.x().toInt()
    val my = event.y().toInt()
    val full = entries()
    search.blur()

    if (pages.newBtnRect().contains(mx, my)) { cancelRename(); onNew(); return true }
    if (pages.searchRect().contains(mx, my)) { cancelRename(); search.focus(); return true }

    selected()?.let { sp ->
      if (rename != null && pages.nameRect().contains(mx, my)) return true
      if (pages.nameRect().contains(mx, my)) { startRename(sp); return true }
      if (pages.editRect().contains(mx, my))   { cancelRename(); onEdit(sp); return true }
      if (pages.deleteRect().contains(mx, my)) {
        cancelRename()
        LethePackets.deleteSpell.send(DeleteSpellMsg(sp.id))
        selectedId = null
        return true
      }
    }

    val list = pages.listRect()
    val rowH = pages.rowHPx()
    if (list.contains(mx, my)) {
      val filtered = filteredIndices(full)
      val slot = (my - list.y) / rowH
      val fullIdx = filtered.drop(scroll).getOrNull(slot)
      if (fullIdx != null) {
        cancelRename()
        val e = full[fullIdx]
        selectedId = e.id
        if (search.text.isEmpty() && event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
          dragId = e.id; dragMoved = false; dragY = my
        }
        return true
      }
    }
    cancelRename()
    return false
  }

  override fun mouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double, pages: BookPages): Boolean {
    if (dragId == null) return false
    dragMoved = true
    this.dragY = event.y().toInt()
    return true
  }

  override fun mouseReleased(event: MouseButtonEvent, pages: BookPages): Boolean {
    val id = dragId ?: return false
    dragId = null
    if (dragMoved) {
      val full = entries()
      val list = pages.listRect()
      val rowH = pages.rowHPx()
      val target = ((event.y().toInt() - list.y) / rowH + scroll).coerceIn(0, (full.size - 1).coerceAtLeast(0))
      val ids = full.map { it.id }.toMutableList()
      val from = ids.indexOf(id)
      if (from >= 0 && from != target) {
        ids.removeAt(from)
        ids.add(target.coerceAtMost(ids.size), id)
        LethePackets.reorderSpells.send(ReorderSpellsMsg(ids))
      }
    }
    dragMoved = false
    return true
  }

  override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollY: Double, pages: BookPages): Boolean {
    if (!pages.listRect().contains(mouseX.toInt(), mouseY.toInt())) return false
    scroll = (scroll - scrollY.toInt()).coerceAtLeast(0)
    return true
  }

  override fun keyPressed(event: KeyEvent, pages: BookPages): Boolean {
    rename?.let { rn ->
      when (event.key()) {
        GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
          commitRename()
          return true
        }
        GLFW.GLFW_KEY_ESCAPE -> {
          cancelRename()
          return true
        }
      }
      return rn.keyPressed(event)
    }
    if (search.focused) {
      if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
        search.blur()
        return true
      }
      return search.keyPressed(event)
    }
    return false
  }

  override fun charTyped(event: CharacterEvent): Boolean =
      rename?.charTyped(event) ?: if (search.focused) search.charTyped(event) else false

  private fun startRename(sp: SpellEntry) {
    search.blur()
    rename = TextField(sp.name, maxLen = 32).also { it.focus() }
  }

  private fun cancelRename() {
    rename = null
  }

  private fun commitRename() {
    val rn = rename ?: return
    val id = selectedId
    val name = rn.text.trim()
    if (id != null && name.isNotEmpty()) LethePackets.renameSpell.send(RenameSpellMsg(id, name))
    rename = null
  }
}
