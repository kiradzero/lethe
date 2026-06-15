package com.dzero.lethe.spell.glyph

/**
 * Declares a glyph in the Lethe language.
 *
 * [xi] is the primary ξ-formula parameter for this glyph (M2 interprets it per [type]):
 * - EFFECT → base weight base_e
 * - TARGET → breadth multiplier breadth(target)
 * - CONDITION → selectivity sel_c (discount factor)
 * - TECHNICAL → always 0.0
 *
 * Editor metadata (M5, drives sprouting + live type checking):
 * - [role] where the glyph may be placed and how it behaves when dropped.
 * - [returns] the value the node yields (authoritative typing).
 * - [inputs] typed child slots auto-sprouted on drop, in fixed order (= argument source of truth).
 *   An accessor simply declares an `ENTITY` input (the entity it reads) like any other arg.
 * - [commutative] when false and [inputs] has >1 slot, the editor shows ordinal markers.
 *
 * [returnKind] is the legacy discriminator the compiler still reads to spot META (embed) and
 * ACTIVATION glyphs; all effect/value typing now flows through [inputs]/[returns] (M5.1).
 */
data class GlyphDef(
    val id: String,
    val type: GlyphType,
    val role: GlyphRole,
    val returns: ValueType,
    val xi: Double,
    val inputs: List<InputSlot> = emptyList(),
    val commutative: Boolean = false,
    val returnKind: GlyphReturnKind? = null,
    // This glyph's own mana cost as a function of its magnitude; μ sums it over the whole spell.
    // Default Const(0): technical/structural glyphs are free unless they declare otherwise.
    val mana: ManaCost = ManaCost.Const(0.0),
    val description: String = "",
    // Non-null only for a user macro (`lethe:u/<id>`): the body's structural weight, so ξ counts a placed
    // macro as if its body were inlined here (no expansion needed for the HUD). Native glyphs leave null.
    val macro: MacroStructure? = null,
)

/**
 * A macro body's structural footprint for ξ: [width] = node count, [depthSum] = Σ of node depths with the
 * body root at depth 0. At a call site of depth d, the inlined body contributes `width` nodes and
 * `depthSum + width·d` to the depth sum — exactly the pre-expansion count. See docs/user-glyphs.md.
 */
data class MacroStructure(val width: Int, val depthSum: Int)

/**
 * One auto-sprouted child slot. [role] is the hover label (e.g. "minuend", "radius").
 *
 * [iterable] opts this slot into list-mapping: it then accepts either [type] or its list form
 * (`type.asList`), and the glyph runs once per element. At most one slot per glyph is iterable.
 */
data class InputSlot(val type: ValueType, val role: String, val iterable: Boolean = false)
