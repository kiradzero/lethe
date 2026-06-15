package com.dzero.lethe.client.tablet

import com.dzero.lethe.client.book.GlyphPicture
import com.dzero.lethe.client.book.Rect
import com.dzero.lethe.client.editor.MacroEditorScreen
import com.dzero.lethe.client.editor.approach
import com.dzero.lethe.net.DeleteMacroMsg
import com.dzero.lethe.net.LethePackets
import com.dzero.lethe.net.MacroEntry
import com.dzero.lethe.net.SaveMacroMsg
import com.dzero.lethe.spell.glyph.GlyphForm
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import kotlin.math.roundToInt

/**
 * The Runic Tablet — the player-facing surface for authoring/managing user glyphs (macros). Phase-1
 * subtask 2a: the **grid list**. Two macros per row, name above an editor-style wobbly [GlyphPicture]
 * trace of the macro's drawn form, with `edit`/`remove` text buttons below; a `+ new` button on the
 * bezel. The grid scrolls smoothly (eased), scissor-clipped to the slate, and the [TabletSprite.FRAME]
 * overlay masks any residue at the edges. Macros come from [LethePackets.tabletSync]; `remove` is wired,
 * while `edit`/`+ new` are stubbed until the macro editor (subtask 2b).
 */
class RunicTabletScreen(macros: List<MacroEntry>) : Screen(Component.literal("Runic Tablet")) {

  var macros: List<MacroEntry> = macros
    private set

  fun update(macros: List<MacroEntry>) {
    this.macros = macros
    scrollTarget = scrollTarget.coerceIn(0f, maxScroll())
  }

  private var scroll = 0f // current (eased) scroll offset, px
  private var scrollTarget = 0f
  private var lastNanos = 0L

  private val forms = HashMap<String, GlyphForm?>()
  private fun formOf(e: MacroEntry): GlyphForm? =
      forms.getOrPut(e.form) { runCatching { GlyphForm.parse(e.form) }.getOrNull() }

  // ── native (121×170) layout constants ──────────────────────────────────────────
  private companion object {
    const val ROW_H = 58
    const val GLYPH = 34 // glyph fit area side
    const val NAME_Y = 1
    const val GLYPH_Y = 11
    const val BTN_Y = 48

    const val NAME_COLOR = 0xE8E9F2
    const val BTN_COLOR = 0xAEB2C4
    const val BTN_HOVER = 0xFFFFFF
    const val DIM_COLOR = 0x8A8FA0
  }

  private lateinit var tablet: Rect
  private var s: Float = 1f
  private lateinit var work: Rect

  // Click targets rebuilt every frame (geometry depends on the live scroll position).
  private enum class Action { EDIT, REMOVE, NEW }
  private data class Target(val r: Rect, val action: Action, val macroId: String?)
  private val targets = mutableListOf<Target>()

  override fun isPauseScreen() = false

  private fun font() = Minecraft.getInstance().font

  private fun rowCount() = (macros.size + 1) / 2
  private fun rowHpx() = (ROW_H * s).toInt().coerceAtLeast(1)
  private fun maxScroll() = (rowCount() * rowHpx() - work.h).coerceAtLeast(0).toFloat()

  override fun init() {
    val tabletH = (height - 40).coerceIn(140, 330)
    val tabletW = tabletH * 121 / 170
    tablet = Rect((width - tabletW) / 2, (height - tabletH) / 2, tabletW, tabletH)
    s = tabletW / 121f
    work =
        Rect(
            tablet.x + (TabletSprite.WORK_X * s).toInt(),
            tablet.y + (TabletSprite.WORK_Y * s).toInt(),
            (TabletSprite.WORK_W * s).toInt(),
            (TabletSprite.WORK_H * s).toInt(),
        )
    scrollTarget = scrollTarget.coerceIn(0f, maxScroll())
  }

  override fun extractRenderState(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
    super.extractRenderState(g, mouseX, mouseY, partialTick)
    g.fill(0, 0, width, height, 0xB0000000.toInt())
    targets.clear()

    // Ease the scroll toward its target.
    val now = System.nanoTime()
    val dt = if (lastNanos == 0L) 0f else ((now - lastNanos) / 1e9f).coerceAtMost(0.1f)
    lastNanos = now
    scrollTarget = scrollTarget.coerceIn(0f, maxScroll())
    scroll = approach(scroll, scrollTarget, dt, 16f)

    // Slate behind the grid.
    TabletSprite.blit(g, tablet.x, tablet.y, tablet.w, tablet.h, TabletSprite.WORKING_AREA)

    if (macros.isEmpty()) {
      g.textRenderer().accept(TextAlignment.CENTER, work.cx, work.cy - font().lineHeight / 2,
          Component.literal("no glyphs yet").withColor(DIM_COLOR).withoutShadow())
    } else {
      val time = (System.currentTimeMillis() % 100_000L) / 1000f
      val colW = (TabletSprite.WORK_W / 2f * s).toInt()
      val rowH = rowHpx()
      g.enableScissor(work.x, work.y, work.right, work.bottom)
      val first = (scroll / rowH).toInt().coerceAtLeast(0)
      val last = ((scroll + work.h) / rowH).toInt().coerceAtMost(rowCount() - 1)
      for (row in first..last) {
        val rowTop = work.y + (row * rowH - scroll).roundToInt()
        for (col in 0..1) {
          val e = macros.getOrNull(row * 2 + col) ?: continue
          drawCell(g, work.x + col * colW, rowTop, colW, e, time, mouseX, mouseY)
        }
      }
      g.disableScissor()
    }

    // Bezel on top — masks any row bleeding past the slate edges.
    TabletSprite.blit(g, tablet.x, tablet.y, tablet.w, tablet.h, TabletSprite.FRAME)

    // `+ new` on the bottom bezel (drawn over the frame).
    val newR = textButton(g, tablet.x + (60 * s).toInt(), tablet.y + (162 * s).toInt(), "+ new", mouseX, mouseY)
    targets += Target(newR, Action.NEW, null)
  }

  private fun drawCell(g: GuiGraphicsExtractor, cx: Int, cy: Int, cellW: Int, e: MacroEntry, time: Float, mx: Int, my: Int) {
    // Name.
    g.textRenderer().accept(TextAlignment.CENTER, cx + cellW / 2, cy + (NAME_Y * s).toInt(),
        Component.literal(e.name.ifBlank { "(unnamed)" }).withColor(NAME_COLOR).withoutShadow())

    // Editor-style wobbly glyph trace (no frame, no guide base), clipped to the slate.
    val side = (GLYPH * s).toInt().coerceAtLeast(8)
    val fx = cx + (cellW - side) / 2
    val fy = cy + (GLYPH_Y * s).toInt()
    formOf(e)?.let {
      GlyphPicture.renderWobbly(g, fx, fy, side, side, it, time, e.id.hashCode().toDouble(),
          ScreenRectangle(work.x, work.y, work.w, work.h))
    }

    // edit / remove, centred below the glyph. Only clickable while their row is within the slate.
    val by = cy + (BTN_Y * s).toInt()
    val clickable = by >= work.y && by + font().lineHeight <= work.bottom
    val f = font()
    val gap = 6
    val total = f.width("edit") + gap + f.width("remove")
    val startX = cx + cellW / 2 - total / 2
    val editR = textButtonAt(g, startX, by, "edit", mx, my)
    val removeR = textButtonAt(g, startX + f.width("edit") + gap, by, "remove", mx, my)
    if (clickable) {
      targets += Target(editR, Action.EDIT, e.id)
      targets += Target(removeR, Action.REMOVE, e.id)
    }
  }

  /** A left-anchored text button; returns its hit rect. */
  private fun textButtonAt(g: GuiGraphicsExtractor, x: Int, y: Int, label: String, mx: Int, my: Int): Rect {
    val f = font()
    val r = Rect(x, y, f.width(label), f.lineHeight)
    g.textRenderer().accept(TextAlignment.LEFT, x, y,
        Component.literal(label).withColor(if (r.contains(mx, my)) BTN_HOVER else BTN_COLOR).withoutShadow())
    return r
  }

  /** A centre-anchored text button; returns its hit rect. */
  private fun textButton(g: GuiGraphicsExtractor, cxp: Int, y: Int, label: String, mx: Int, my: Int): Rect {
    val f = font()
    return textButtonAt(g, cxp - f.width(label) / 2, y, label, mx, my)
  }

  override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
    if (work.contains(mouseX.toInt(), mouseY.toInt()) && scrollY != 0.0) {
      scrollTarget = (scrollTarget - scrollY.toFloat() * rowHpx()).coerceIn(0f, maxScroll())
      return true
    }
    return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)
  }

  override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
    val mx = event.x().toInt(); val my = event.y().toInt()
    for (t in targets) {
      if (!t.r.contains(mx, my)) continue
      when (t.action) {
        Action.REMOVE -> t.macroId?.let { LethePackets.deleteMacro.send(DeleteMacroMsg(it)) }
        Action.NEW -> openEditor("", "", null, "")
        Action.EDIT ->
            t.macroId?.let { id -> macros.firstOrNull { it.id == id } }
                ?.let { e -> openEditor(e.id, e.name, formOf(e), e.payload) }
      }
      return true
    }
    return super.mouseClicked(event, doubleClick)
  }

  /** Open the macro editor for a new ([id] = "") or existing macro; Save sends it to the server, which
   *  stores it and re-syncs, reopening this tablet. */
  private fun openEditor(id: String, name: String, form: GlyphForm?, payload: String) {
    // The player's other macros (self excluded by id) feed the editor's own-macro form-collision check.
    val others = macros.filter { it.id != id }.mapNotNull { e -> formOf(e)?.let { e.name to it } }
    Minecraft.getInstance().setScreen(
        MacroEditorScreen(name, form, payload, others) { n, f, body, p ->
          LethePackets.saveMacro.send(SaveMacroMsg(id, n, f.code, body, p))
        })
  }
}
