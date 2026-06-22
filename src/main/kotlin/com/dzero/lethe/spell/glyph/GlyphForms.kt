package com.dzero.lethe.spell.glyph

/**
 * Recognition index over the glyph drawing forms. Each form is declared **inline** on its
 * [GlyphDef] (`form = GlyphForm.parse(...)`, colocated with the glyph); this object only derives the
 * by-id map from the registry and validates it. Kept server-reusable (no client deps) so recognition
 * can move server-side for anti-cheat later (M7).
 *
 * Formless glyphs (a `null` [GlyphDef.form]) fall back to a text label and are simply absent here.
 * Forms are hand-authored single strokes; see docs/spell-editor.md §8a for the move encoding.
 */
object GlyphForms {
  private val forms: Map<String, GlyphForm> =
      GlyphRegistry.all().mapNotNull { def -> def.form?.let { def.id to it } }.toMap()

  init {
    // No two glyphs may share a form (identical or reverse): recognition must be unambiguous. A
    // collision is an authoring bug, so fail loudly at class-load rather than degrade silently.
    val ids = forms.keys.toList()
    for (i in ids.indices) for (j in i + 1 until ids.size) {
      require(!forms.getValue(ids[i]).matches(forms.getValue(ids[j]))) {
        "glyph forms collide: ${ids[i]} and ${ids[j]} both = ${forms.getValue(ids[i]).code}"
      }
    }
    // Every form must be single-stroke drawable (Eulerian); a non-traceable figure can never be
    // matched by a player's stroke, so it's a silent dead glyph — fail loudly at load instead.
    for ((id, form) in forms) require(form.isDrawable) {
      "glyph form not single-stroke drawable: $id = ${form.code}"
    }
  }

  fun formOf(id: String): GlyphForm? = forms[id]

  /** All authored forms, by glyph id — for rendering committed glyphs (T3.4) and headless tests. */
  fun all(): Map<String, GlyphForm> = forms

  /** The unique glyph whose form equals [drawn] (up to draw direction), or null if none/ambiguous. */
  fun match(drawn: GlyphForm): String? = forms.entries.singleOrNull { it.value.matches(drawn) }?.key
}
