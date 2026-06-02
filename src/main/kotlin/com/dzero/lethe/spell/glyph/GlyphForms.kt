package com.dzero.lethe.spell.glyph

/**
 * Registry of canonical glyph drawing forms (T3.1). Recognition: a stroke captured in the editor is
 * normalized to a [GlyphForm] and matched here. Kept server-reusable (no client deps) so
 * recognition can move server-side for anti-cheat later (M7).
 *
 * `val_1`/`val_10` and the `if_*` conditions are intentionally formless for now (undrawable until
 * authored). Forms are hand-authored single strokes; see docs/spell-editor.md §8a for the move
 * encoding.
 */
object GlyphForms {
  private val forms: Map<String, GlyphForm> =
      mapOf(
          // TARGET — drawn inside the subject triangle, so kept compact.
          "lethe:self" to GlyphForm.parse("274"),
          "lethe:single" to GlyphForm.parse("1161"),
          "lethe:area" to GlyphForm.parse("dc98"),
          // EFFECT — drawn in the roomy inner ring.
          "lethe:heal" to GlyphForm.parse("117427"),
          "lethe:damage" to GlyphForm.parse("dc98efabbafe896666444422220000cd"),
          "lethe:ignite" to GlyphForm.parse("11c11c11c5770"),
          "lethe:speed" to GlyphForm.parse("30552"),
          "lethe:slow" to GlyphForm.parse("333555777113357"),
          "lethe:teleport" to GlyphForm.parse("11414616"),
          // VALUE — one kept literal, arithmetic operators, and accessors.
          "lethe:val_5" to GlyphForm.parse("42"),
          "lethe:plus" to GlyphForm.parse("774633"),
          "lethe:minus" to GlyphForm.parse("7720335"),
          "lethe:mul" to GlyphForm.parse("113355"),
          "lethe:div" to GlyphForm.parse("7557"),
          "lethe:coords" to GlyphForm.parse("842d"),
          "lethe:view_direction" to GlyphForm.parse("0642330"),
          "lethe:health" to GlyphForm.parse("13145750"),
          "lethe:max_health" to GlyphForm.parse("13145772"),
          // META — drawn in the root gap.
          "lethe:embed" to GlyphForm.parse("124506"),
          "lethe:on_use" to GlyphForm.parse("4201"),
      )

  init {
    // No two glyphs may share a form (identical or reverse): recognition must be unambiguous. A
    // collision is an authoring bug, so fail loudly at class-load rather than degrade silently.
    val ids = forms.keys.toList()
    for (i in ids.indices) for (j in i + 1 until ids.size) {
      require(!forms.getValue(ids[i]).matches(forms.getValue(ids[j]))) {
        "glyph forms collide: ${ids[i]} and ${ids[j]} both = ${forms.getValue(ids[i]).code}"
      }
    }
  }

  fun formOf(id: String): GlyphForm? = forms[id]

  /** All authored forms, by glyph id — for rendering committed glyphs (T3.4) and headless tests. */
  fun all(): Map<String, GlyphForm> = forms

  /**
   * The unique glyph whose form equals [drawn] (up to draw direction), or null if none/ambiguous.
   */
  fun match(drawn: GlyphForm): String? = forms.entries.singleOrNull { it.value.matches(drawn) }?.key
}
