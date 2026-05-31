package com.dzero.lethe.spell.glyph

/**
 * Registry of canonical glyph drawing forms (T3.1). Recognition: a stroke captured in the editor is
 * normalized to a [GlyphForm] and matched here. Kept server-reusable (no client deps) so recognition
 * can move server-side for anti-cheat later (M7). Only a test subset is authored while the drawing
 * pipeline is built; the rest follow once the loop works end-to-end.
 */
object GlyphForms {
    private val forms: Map<String, GlyphForm> = mapOf(
        "lethe:self"  to GlyphForm.parse("274"),    // common, short
        "lethe:heal"  to GlyphForm.parse("72552"),  // revisits the origin node
        "lethe:val_5" to GlyphForm.parse("42"),     // a "V"
    )

    fun formOf(id: String): GlyphForm? = forms[id]

    /** The unique glyph whose form equals [drawn] (up to draw direction), or null if none/ambiguous. */
    fun match(drawn: GlyphForm): String? = forms.entries.singleOrNull { it.value.matches(drawn) }?.key
}
