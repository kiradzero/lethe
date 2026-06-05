package com.dzero.lethe.spell.glyph

/**
 * Registry of canonical glyph drawing forms (T3.1). Recognition: a stroke captured in the editor is
 * normalized to a [GlyphForm] and matched here. Kept server-reusable (no client deps) so
 * recognition can move server-side for anti-cheat later (M7).
 *
 * The digit/sign/point glyphs (`val_0`..`val_9`, `val_neg`, `val_dot`) and the `if_*` conditions
 * are formless here for now (digit forms land with 3.0 subtask 3). Forms are hand-authored single
 * strokes; see docs/spell-editor.md §8a for the move encoding.
 */
object GlyphForms {
  private val forms: Map<String, GlyphForm> =
      mapOf(
          // Selectors (entity targets). `single` has no form yet.
          "lethe:self" to GlyphForm.parse("28e"),
          "lethe:area" to GlyphForm.parse("53db"),
          // EFFECT — drawn in the roomy inner ring.
          "lethe:effect_heal" to GlyphForm.parse("66aaeeee222266aa"),
          "lethe:effect_damage" to GlyphForm.parse("66aaeeee222266aaca00ac"),
          "lethe:effect_ignite" to GlyphForm.parse("44d44d44dc886"),
          "lethe:effect_speed" to GlyphForm.parse("4e4ea4a4"),
          "lethe:effect_slow" to GlyphForm.parse("000ccc8884400c8"),
          "lethe:effect_teleport" to GlyphForm.parse("69f28882cc6"),
          "lethe:effect_break_block" to GlyphForm.parse("aaee2266ca00ac"),
          "lethe:effect_explosion" to GlyphForm.parse("3df9b5712eeaa662c2ea6c004488"),
          // VALUE — arithmetic operators and accessors. `mul` has no form yet.
          "lethe:plus" to GlyphForm.parse("88ea00"),
          "lethe:minus" to GlyphForm.parse("488ea00"),
          "lethe:mul" to GlyphForm.parse("4400cc"),
          "lethe:div" to GlyphForm.parse("4400cc6"),
          "lethe:get_entity_xyz" to GlyphForm.parse("5e2b"),
          "lethe:get_entity_view_direction" to GlyphForm.parse("06ae2006"),
          "lethe:get_ray_block" to GlyphForm.parse("b005a006444a006"),
          // get_entity_health / get_entity_max_health have no forms yet.
          // Number digits / sign / point (3.0).
          "lethe:val_0" to GlyphForm.parse("40c8"),
          "lethe:val_1" to GlyphForm.parse("c"),
          "lethe:val_2" to GlyphForm.parse("0a0"),
          "lethe:val_3" to GlyphForm.parse("0c8"),
          "lethe:val_4" to GlyphForm.parse("2c8"),
          "lethe:val_5" to GlyphForm.parse("8e8"),
          "lethe:val_6" to GlyphForm.parse("8c06"),
          "lethe:val_7" to GlyphForm.parse("0a"),
          "lethe:val_8" to GlyphForm.parse("28e8"),
          "lethe:val_9" to GlyphForm.parse("a060c"),
          "lethe:val_dot" to GlyphForm.parse("2"),
          "lethe:val_neg" to GlyphForm.parse("0c"),
          // META — drawn in the root gap.
          "lethe:embed" to GlyphForm.parse("6ae288c004"),
          "lethe:on_use" to GlyphForm.parse("cae2"),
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
