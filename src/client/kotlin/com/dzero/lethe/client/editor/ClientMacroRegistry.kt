package com.dzero.lethe.client.editor

import com.dzero.lethe.Lethe
import com.dzero.lethe.net.MacroDef
import com.dzero.lethe.spell.glyph.GlyphDef
import com.dzero.lethe.spell.glyph.GlyphForm
import com.dzero.lethe.spell.glyph.GlyphRole
import com.dzero.lethe.spell.glyph.GlyphType
import com.dzero.lethe.spell.glyph.MacroStructure
import com.dzero.lethe.spell.glyph.ValueType

/**
 * One macro as the spell editor needs it: the drawn [form] for recognition plus [returns]/[xi] to
 * synthesize a native-like glyph (no body — that stays server-side / tablet-only). Built from the
 * server's [MacroDef] snapshot.
 */
data class ClientMacro(
    val id: String,
    val name: String,
    val form: GlyphForm,
    val returns: ValueType,
    val width: Int,
    val depthSum: Int,
) {
  /** The IR glyph id a call to this macro lowers to. */
  val glyphId: String
    get() = "${Lethe.MOD_ID}:u/$id"

  /**
   * The native-like [GlyphDef] the editor treats this macro as. Phase-1 nullary: a [GlyphRole.VALUE]
   * glyph with no input slots, yielding [returns]. [macro] carries the body's structural footprint so the
   * compiler builds an `Expr.MacroCall` and ξ counts the macro inline-equivalently (ξ_struct walks the IR).
   */
  fun toDef(): GlyphDef =
      GlyphDef(
          id = glyphId,
          type = GlyphType.TECHNICAL,
          role = GlyphRole.VALUE,
          returns = returns,
          xi = 0.0,
          inputs = emptyList(),
          description = name,
          macro = MacroStructure(width, depthSum),
      )
}

/**
 * Per-session client overlay of the caster's macros, pushed alongside the book sync
 * ([com.dzero.lethe.net.LethePackets.macroRegistry]). The spell editor's recognition and glyph-def
 * synthesis read from here so a drawn macro form resolves against `(mod glyphs) ∪ (this player's macros)`.
 */
object ClientMacroRegistry {
  @Volatile private var macros: List<ClientMacro> = emptyList()

  fun set(defs: List<MacroDef>) {
    macros =
        defs.map {
          ClientMacro(it.id, it.name, GlyphForm.parse(it.form), ValueType.valueOf(it.returns), it.width, it.depthSum)
        }
  }

  fun all(): List<ClientMacro> = macros

  /** The macro whose stored form figure-matches [drawn], or null if none/ambiguous (mirrors GlyphForms.match). */
  fun match(drawn: GlyphForm): ClientMacro? = macros.singleOrNull { it.form.matches(drawn) }

  /** Lookup by IR glyph id (`lethe:u/<id>`). */
  fun byGlyphId(glyphId: String): ClientMacro? = macros.firstOrNull { it.glyphId == glyphId }
}
