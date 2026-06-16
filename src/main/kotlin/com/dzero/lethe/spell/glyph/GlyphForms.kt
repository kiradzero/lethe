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
          // Selectors (entity targets).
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
          "lethe:effect_place_water" to GlyphForm.parse("ae26be25"),
          "lethe:effect_remove_liquid" to GlyphForm.parse("26ae36ad"),
          "lethe:add_entity_velocity" to GlyphForm.parse("ae26f9"),
          "lethe:timer" to GlyphForm.parse("6ae28c"),
          "lethe:write_runic_tablet" to GlyphForm.parse("6266aae22"),
          "lethe:read_runic_tablet" to GlyphForm.parse("2466aae"),
          // VALUE — arithmetic operators and accessors.
          "lethe:plus" to GlyphForm.parse("006a"),
          "lethe:minus" to GlyphForm.parse("600a4"),
          "lethe:mul" to GlyphForm.parse("42ec88"),
          "lethe:div" to GlyphForm.parse("6400ca44"),
          "lethe:pow" to GlyphForm.parse("42ec882e"),
          "lethe:get_entity_feet" to GlyphForm.parse("5e2b4"),
          "lethe:get_entity_eyes" to GlyphForm.parse("e5b24"),
          "lethe:get_entity_view_direction" to GlyphForm.parse("06ae2006"),
          "lethe:get_entity_velocity" to GlyphForm.parse("b2e5ae26c"),
          "lethe:get_ray_block" to GlyphForm.parse("06ae2007ea1400cc884"),
          "lethe:make_vec3" to GlyphForm.parse("7ea1"),
          "lethe:vec_x" to GlyphForm.parse("7ea15e2b"),
          "lethe:vec_y" to GlyphForm.parse("7ea11ae7"),
          "lethe:vec_z" to GlyphForm.parse("7ea1b2e5"),
          "lethe:vec_one" to GlyphForm.parse("7ea1b2e5f6293a6d"),
          "lethe:get_ray_facing" to GlyphForm.parse("06ae2007ea11ae7400cc884"),
          "lethe:get_raycast_entity" to GlyphForm.parse("06ae2007ea120aa0288"),
          "lethe:summon_entity_arrow_nograv" to GlyphForm.parse("b005a006444a006be252c86c0"),
          // List generators / time-spreading (stability-system G).
          // cube: an isometric wireframe box — hexagon + the two top-face spokes (the full 3-spoke
          // cube has four odd vertices, no Eulerian path; capture forbids retracing an edge). Two
          // odd vertices (NE, NW) → single stroke NE→C→NW→N→NE→SE→S→SW→NW.
          "lethe:cube" to GlyphForm.parse("971fcc9744"),
          // stagger: a three-step descending staircase — elements spaced out in time.
          "lethe:stagger" to GlyphForm.parse("0c0c0c"),
          // get_entity_health / get_entity_max_health have no forms yet.
          // Comparisons + branching. `if` (ca006) lands with the statement-level glyph.
          "lethe:gt" to GlyphForm.parse("44d4e88"),
          "lethe:ge" to GlyphForm.parse("6c05c"),
          "lethe:lt" to GlyphForm.parse("2c3cc88"),
          "lethe:le" to GlyphForm.parse("24b04"),
          "lethe:eq" to GlyphForm.parse("4e2c88"),
          "lethe:neq" to GlyphForm.parse("6c8d440"),
          "lethe:if_else" to GlyphForm.parse("ca006c"),
          "lethe:continue" to GlyphForm.parse("0004ea46ae2"),
          "lethe:break" to GlyphForm.parse("02e4e2cc6a4a6"),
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
          // Value reuse (Gambit) + the vector-length operator + the no-op anchor.
          "lethe:length" to GlyphForm.parse("44d44d44"),
          "lethe:gambit" to GlyphForm.parse("62ee26"),
          "lethe:no_effect" to GlyphForm.parse("62ea"),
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
    // Every form must be single-stroke drawable (Eulerian); a non-traceable figure can never be matched
    // by a player's stroke, so it's a silent dead glyph — fail loudly at load instead.
    for ((id, form) in forms) require(form.isDrawable) { "glyph form not single-stroke drawable: $id = ${form.code}" }
  }

  fun formOf(id: String): GlyphForm? = forms[id]

  /** All authored forms, by glyph id — for rendering committed glyphs (T3.4) and headless tests. */
  fun all(): Map<String, GlyphForm> = forms

  /**
   * The unique glyph whose form equals [drawn] (up to draw direction), or null if none/ambiguous.
   */
  fun match(drawn: GlyphForm): String? = forms.entries.singleOrNull { it.value.matches(drawn) }?.key
}
