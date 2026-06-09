package com.dzero.lethe.client.ui

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.network.chat.Component
import org.lwjgl.glfw.GLFW

/** Palette for a [TextField]; [ink]/[faint] are text colours (RGB), the rest ARGB fills/outlines. */
data class FieldColors(
    val bg: Int,
    val border: Int,
    val borderFocus: Int,
    val ink: Int,
    val faint: Int,
    val caret: Int,
)

/**
 * Minimal single-line editable text field, theme-agnostic (caller supplies geometry + [FieldColors]).
 * Custom rather than vanilla `EditBox`, matching the editor's own text handling. Reused by the book
 * (search/rename) and the editor (book-mode spell name).
 */
class TextField(text: String = "", private val maxLen: Int = 48) {
  var text: String = text
    private set

  var caret: Int = text.length
  var focused: Boolean = false
    private set

  fun set(s: String) {
    text = s.take(maxLen)
    caret = text.length
  }

  fun focus() {
    focused = true
    caret = text.length
  }

  fun blur() {
    focused = false
  }

  /** Edit/navigation keys; returns true if consumed (only while focused). Letters arrive via [charTyped]. */
  fun keyPressed(event: KeyEvent): Boolean {
    if (!focused) return false
    when (event.key()) {
      GLFW.GLFW_KEY_BACKSPACE -> {
        if (caret > 0) {
          text = text.removeRange(caret - 1, caret)
          caret--
        }
      }
      GLFW.GLFW_KEY_DELETE -> if (caret < text.length) text = text.removeRange(caret, caret + 1)
      GLFW.GLFW_KEY_LEFT -> if (caret > 0) caret--
      GLFW.GLFW_KEY_RIGHT -> if (caret < text.length) caret++
      GLFW.GLFW_KEY_HOME -> caret = 0
      GLFW.GLFW_KEY_END -> caret = text.length
      else -> return false
    }
    return true
  }

  fun charTyped(event: CharacterEvent): Boolean {
    if (!focused) return false
    val s = event.codepointAsString().filter { it != '\n' && it != '\r' }
    if (s.isNotEmpty() && text.length < maxLen) {
      text = text.substring(0, caret) + s + text.substring(caret)
      caret += s.length
    }
    return true
  }

  /** Draw box + text (or [placeholder] when empty & unfocused) + a blinking caret.
   *  [bare] = skip background fill and border (for transparent/overlay fields). */
  fun render(
      g: GuiGraphicsExtractor,
      x: Int,
      y: Int,
      w: Int,
      h: Int,
      placeholder: String,
      time: Float,
      c: FieldColors,
      bare: Boolean = false,
  ) {
    if (!bare) {
      g.fill(x, y, x + w, y + h, c.bg)
      g.outline(x, y, w, h, if (focused) c.borderFocus else c.border)
    }
    val font = Minecraft.getInstance().font
    val ty = y + (h - font.lineHeight) / 2
    if (text.isEmpty() && !focused) {
      g.textRenderer().accept(TextAlignment.LEFT, x + 4, ty, Component.literal(placeholder).withColor(c.faint).withoutShadow())
    } else {
      g.textRenderer().accept(TextAlignment.LEFT, x + 4, ty, Component.literal(text).withColor(c.ink).withoutShadow())
      if (focused && (time * 2f).toLong() % 2L == 0L) {
        val cx = x + 4 + font.width(text.substring(0, caret))
        g.fill(cx, y + 3, cx + 1, y + h - 3, c.caret)
      }
    }
  }
}
