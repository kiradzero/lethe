package com.dzero.lethe.client.editor

/**
 * Central colour registry for the editor — every chrome/ink/surface colour the editor draws lives
 * here as a named token so a future user theme can override the whole look in one place. Tokens are
 * ARGB ints (a few `*_RGB` ones are 24-bit hue bases where the call site applies alpha dynamically).
 *
 * Tokens are keyed by *role*: two roles that happen to share a default hex (e.g. [SELECTED] and
 * [METRIC_CAUTION]) are kept as separate tokens so they can be themed independently. Conversely, one
 * token feeds every site that shares a role (e.g. [INK] for all neutral ink). The value-type hues
 * stay grouped as `TYPE_*` and the metric severity ramp as `METRIC_*`.
 */
object EditorTheme {
  // ── State / selection ────────────────────────────────────────────────────────
  val ERROR = 0xFFFF6B6B.toInt() // unsatisfied slot / typed error / errored row
  val READY = 0xFF8AE08A.toInt() // spell validates: confirm line + outer-arc cue
  val STROKE = 0xFFFFE08A.toInt() // live + committed glyph-stroke ink
  val SELECTED = 0xFFE0C060.toInt() // selected/active accent: focused note, toggle "on", canvas centre-glow
  val MUTED = 0xFF6A6A78.toInt() // unfocused border / leader line / toggle "off"

  // ── Ink / text ───────────────────────────────────────────────────────────────
  val INK = 0xFFB6C4FF.toInt() // neutral ink (effects, untyped edges)
  val FAINT = 0xFF7C8AD0.toInt() // dimmer ink (unsatisfied-arc, faint cues)
  val ENTITY_ACCENT = 0xFFFFD08A.toInt() // entity triangle accent = ENTITY value-type hue
  val PIP = 0xFFFFFFFF.toInt() // bright pip highlight
  val GHOST = 0x55B6C4FF // empty drop targets: low-alpha ink placeholder
  val TEXT_COMMENT = 0xFFD8D2C8.toInt() // comment box body text
  val TEXT_HINT = 0x66FFFFFF // faint "…" placeholder in an empty note
  val TEXT_ERROR = 0xFFF0C0C0.toInt() // error box body text

  // ── Surfaces / backgrounds / chips ───────────────────────────────────────────
  val OVERLAY_BG = 0xE0141420.toInt() // comment box + metrics panel fill
  val OVERLAY_BG_DIM = 0xC0141420.toInt() // toggle "off" backing
  val TOGGLE_ON_BG = 0xE0322A14.toInt() // toggle "on" backing (gold-tinted)
  val ERROR_BG = 0xE0200E0E.toInt() // error box fill (red-tinted)
  val CHIP_NOTE_BG = 0xFF3A3320.toInt() // note badge dark backing
  val CHIP_ERROR_BG = 0xFF3A1A1A.toInt() // error badge dark backing

  // ── Toggle button ink ────────────────────────────────────────────────────────
  val TOGGLE_DISABLED_BORDER = 0xFF33333E.toInt()
  val TOGGLE_DISABLED_INK = 0xFF55596A.toInt()
  val TOGGLE_OFF_INK = 0xFFAAB0C0.toInt()

  // ── Tree panel chrome ────────────────────────────────────────────────────────
  val PANEL_BG = 0xE60E0E16.toInt()
  val PANEL_ICON_BG = 0xCC0E0E16.toInt() // folded icon strip backing
  val PANEL_BORDER = 0xFF3A4366.toInt()
  val PANEL_INK = 0xFFC8D0E8.toInt()
  val PANEL_FAINT = 0xFF6A7290.toInt()
  val PANEL_SEL_BG = 0x55FFD08A // selected-row highlight
  val PANEL_HANDLE = 0xFF4A5680.toInt() // resize handle
  val PANEL_GUIDE = 0x335A6890 // faint vertical indent guides (file-tree style)

  // ── Value-type hues (TypePalette; NONE = INK, ENTITY = ENTITY_ACCENT) ─────────
  val TYPE_NUMBER = 0xFF8FB4FF.toInt() // cold blue — scalar
  val TYPE_VEC3 = 0xFFB69CFF.toInt() // violet — vector
  val TYPE_STRING = 0xFF9CE0A8.toInt() // jade — text
  val TYPE_NBT = 0xFF8FD8D0.toInt() // teal — structured
  val TYPE_INVENTORY = 0xFFE0A878.toInt() // copper — item container
  val TYPE_BOOL = 0xFFEAF0FF.toInt() // near-white — gate/event
  val TYPE_LIST = 0xFFE09CD0.toInt() // magenta — collection

  // ── Metrics panel: chrome + severity ramp (drift / mana / ξ tiers) ────────────
  val METRIC_BORDER = 0x60B6C4FF // low-alpha ink outline
  val METRIC_LABEL = 0xFF8C94B4.toInt() // muted ink for static labels
  val METRIC_DASH = 0xFF6A7088.toInt() // dimmer "—" placeholder
  val METRIC_PENDING = 0xFF7A8098.toInt() // grey — last valid values, awaiting clean compile
  val METRIC_CALM = 0xFF8FB4FF.toInt() // blue — no drift / trivial ξ
  val METRIC_GOOD = 0xFF9CE0A8.toInt() // jade — minor drift / affordable mana
  val METRIC_CAUTION = 0xFFE0C060.toInt() // amber — moderate drift / mid ξ
  val METRIC_BAD = 0xFFE08A8A.toInt() // red — severe drift / over pool / heavy ξ
  val METRIC_VALUE = 0xFFD8E0FF.toInt() // bright ink — low ξ value

  // ── Metrics wave (oscilloscope): cap reference + demand band + fill ───────────
  val WAVE_CAP = 0xFFE08A8A.toInt() // red — the MANA_RATE throughput ceiling (reference sine)
  val WAVE_MIN = 0xFFB48AE0.toInt() // purple — lower edge of the demand band
  val WAVE_MAX = 0xFF9AA6C0.toInt() // light slate — upper edge of the demand band (visible on dark bg)
  val WAVE_FILL = 0x80E060D0.toInt() // translucent magenta — the divergence area between the edges

  // ── Stroke-recognition feedback (24-bit, lerped over FEEDBACK_BG) ─────────────
  val FEEDBACK_OK = 0x6AFF8A // recognized: "+name"
  val FEEDBACK_ROLE = 0xFFE08A // wrong role / not a digit
  val FEEDBACK_MISS = 0xAAAAAA // unrecognized
  val FEEDBACK_BG = 0x0B0B12 // backdrop the message fades toward

  // ── 24-bit hue bases (alpha applied at the call site) ─────────────────────────
  val GRID_RGB = 0x00B6C4FF // grid dots: alpha from fade, RGB = INK hue
  val EMBER_RGB = 0xA0381C // submit-flash screen edge ember
}
