package com.dzero.lethe.client.editor

import net.minecraft.client.gui.Font

/**
 * Pure text/colour helpers shared by the comment (1.8) and error (#4) overlay boxes: greedy
 * word-wrap with raw-offset tracking (so a caret can map text offset ↔ screen position), box-width
 * sizing, caret position, and alpha fade. No game state — only a [Font] for glyph metrics. The box
 * dimension constants live here too, since both overlays size against them.
 */
object OverlayText {
  const val MAX_W = 120 // *max* box width (screen px); a short note shrinks to fit
  const val MIN_W = 12 // tiny floor so an empty/short box stays visible & clickable
  const val PAD = 4
  const val FADE_RATE = 14f // eased appear/disappear rate for the overlay badges/boxes

  /**
   * One wrapped display line: its rendered text + the raw source index of its first char, so the
   * caret can map between text offset and screen position.
   */
  class WLine(val text: String, val start: Int)

  /**
   * Greedy word-wrap of [text] to the box's inner width, tracking each display line's raw start
   * index. Honours explicit newlines (incl. a trailing blank line); a word wider than the box is
   * hard-broken by characters. Empty text yields a single empty line at index 0.
   */
  fun wrap(font: Font, text: String): List<WLine> {
    val inner = MAX_W - PAD * 2
    val out = mutableListOf<WLine>()
    var paraStart = 0
    while (true) {
      val nl = text.indexOf('\n', paraStart)
      val end = if (nl < 0) text.length else nl
      wrapParagraph(font, text, paraStart, end, inner, out)
      if (nl < 0) break
      paraStart = nl + 1
    }
    if (out.isEmpty()) out += WLine("", 0)
    return out
  }

  /** Wrap one newline-free run [start, end) of [text] into [out], collapsing runs of spaces. */
  private fun wrapParagraph(
      font: Font,
      text: String,
      start: Int,
      end: Int,
      inner: Int,
      out: MutableList<WLine>,
  ) {
    val before = out.size
    var line = StringBuilder()
    var lineStart = -1
    fun flush() {
      if (lineStart >= 0) {
        out += WLine(line.toString(), lineStart)
        line = StringBuilder()
        lineStart = -1
      }
    }
    var k = start
    while (k < end) {
      if (text[k] == ' ') { k++; continue } // collapse/skip leading & inter-word spaces
      val ws = k
      while (k < end && text[k] != ' ') k++
      val word = text.substring(ws, k)
      val cand = if (line.isEmpty()) word else "$line $word"
      if (font.width(cand) <= inner) {
        if (lineStart < 0) lineStart = ws
        line = StringBuilder(cand)
      } else {
        flush()
        var w = word
        var wpos = ws
        while (font.width(w) > inner) { // hard-break an over-wide word by characters
          var cut = 1
          while (cut < w.length && font.width(w.substring(0, cut + 1)) <= inner) cut++
          out += WLine(w.substring(0, cut), wpos)
          w = w.substring(cut)
          wpos += cut
        }
        lineStart = wpos
        line = StringBuilder(w)
      }
    }
    flush()
    if (out.size == before) out += WLine("", start) // a blank paragraph is one empty line
  }

  /** Drawn box width: the widest wrapped line plus padding, capped at [MAX_W], floored at [MIN_W]. */
  fun boxWidth(font: Font, lines: List<WLine>): Int =
      (lines.maxOf { font.width(it.text) } + PAD * 2).coerceIn(MIN_W, MAX_W)

  /** Map caret offset [ci] to a (displayLineIndex, columnWithinLine) over wrapped [lines]. */
  fun caretPos(lines: List<WLine>, ci: Int): Pair<Int, Int> {
    var idx = 0
    for (j in lines.indices) if (lines[j].start <= ci) idx = j else break
    val col = (ci - lines[idx].start).coerceIn(0, lines[idx].text.length)
    return idx to col
  }

  /** Scale a colour's alpha channel by [a] (0..1) for fade in/out. */
  fun fade(argb: Int, a: Float): Int {
    val al = (((argb ushr 24) and 0xFF) * a).toInt().coerceIn(0, 255)
    return (al shl 24) or (argb and 0xFFFFFF)
  }
}
