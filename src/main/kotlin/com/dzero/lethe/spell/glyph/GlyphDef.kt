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
)

/**
 * One auto-sprouted child slot. [role] is the hover label (e.g. "minuend", "radius").
 *
 * [iterable] opts this slot into list-mapping: it then accepts either [type] or its list form
 * (`type.asList`), and the glyph runs once per element. At most one slot per glyph is iterable.
 */
data class InputSlot(val type: ValueType, val role: String, val iterable: Boolean = false)
