package com.dzero.lethe.client.editor

import com.dzero.lethe.client.ui.FieldColors
import com.dzero.lethe.client.ui.TextField
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.network.chat.Component
import org.lwjgl.glfw.GLFW

/**
 * Book mode (S4) top bar: a name field + Save button authoring straight into the server library.
 * Owns the field/box geometry and its input; the actual save ([onSave], called with the trimmed
 * non-empty name) stays in the Screen, since serialization + networking are shell-owned. Only
 * constructed when the editor opens from the book — the debug G editor has no bar.
 */
class BookBar(
    initialName: String,
    private val font: () -> Font,
    private val width: () -> Int,
    private val onSave: (String) -> Unit,
    private val placeholder: String = "spell name…",
) {
  private val field = TextField(initialName, maxLen = 32)
  private val colors =
      FieldColors(EditorTheme.OVERLAY_BG, EditorTheme.MUTED, EditorTheme.SELECTED, EditorTheme.INK, EditorTheme.FAINT, EditorTheme.INK)

  private fun nameBox() = intArrayOf(width() / 2 - 99, 6, 150, 16)
  private fun saveBox() = intArrayOf(width() / 2 + 56, 6, 44, 16)
  private fun inBox(b: IntArray, mx: Int, my: Int) = mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3]

  /** An empty name refocuses the field instead of saving. */
  private fun save() {
    val name = field.text.trim()
    if (name.isEmpty()) {
      field.focus()
      return
    }
    onSave(name)
  }

  fun render(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, time: Float) {
    val nb = nameBox()
    field.render(g, nb[0], nb[1], nb[2], nb[3], placeholder, time, colors)
    val sb = saveBox()
    val hov = inBox(sb, mouseX, mouseY)
    g.fill(sb[0], sb[1], sb[0] + sb[2], sb[1] + sb[3], if (hov) EditorTheme.TOGGLE_ON_BG else EditorTheme.OVERLAY_BG)
    g.outline(sb[0], sb[1], sb[2], sb[3], if (hov) EditorTheme.SELECTED else EditorTheme.MUTED)
    g.textRenderer()
        .accept(TextAlignment.CENTER, sb[0] + sb[2] / 2, sb[1] + (sb[3] - font().lineHeight) / 2, Component.literal("Save").withColor(EditorTheme.READY))
  }

  /** Keys while the name field is focused (Enter saves, Esc unfocuses); null = not focused. */
  fun keyPressed(event: KeyEvent): Boolean? {
    if (!field.focused) return null
    when (event.key()) {
      GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> save()
      GLFW.GLFW_KEY_ESCAPE -> field.blur()
      else -> field.keyPressed(event)
    }
    return true
  }

  /** Char entry while the name field is focused; null = not focused (caller falls through). */
  fun charTyped(event: CharacterEvent): Boolean? =
      if (field.focused) field.charTyped(event) else null

  /** Top-bar click: Save button / name field consume; clicking elsewhere unfocuses the field. */
  fun mouseClicked(mx: Int, my: Int): Boolean {
    if (inBox(saveBox(), mx, my)) {
      save()
      return true
    }
    if (inBox(nameBox(), mx, my)) {
      field.focus()
      return true
    }
    field.blur()
    return false
  }
}
