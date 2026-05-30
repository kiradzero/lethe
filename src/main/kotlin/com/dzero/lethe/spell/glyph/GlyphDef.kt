package com.dzero.lethe.spell.glyph

/**
 * Declares a glyph in the Lethe language.
 *
 * [xi] is the primary ξ-formula parameter for this glyph (M2 interprets it per [type]):
 *  - EFFECT    → base weight base_e
 *  - TARGET    → breadth multiplier breadth(target)
 *  - CONDITION → selectivity sel_c (discount factor)
 *  - TECHNICAL → always 0.0
 *
 * Editor metadata (M5, drives sprouting + live type checking):
 *  - [role]     where the glyph may be placed and how it behaves when dropped.
 *  - [returns]  the value the node yields (authoritative typing).
 *  - [inputs]   typed child slots auto-sprouted on drop, in fixed order (= argument source of truth).
 *  - [commutative] when false and [inputs] has >1 slot, the editor shows ordinal markers.
 *  - [subject]  the node needs its own triangle (a subject target inside it).
 *  - [companionOf] this MODIFIER satisfies the named companion category.
 *  - [requiresCompanion] the node is invalid without exactly one glyph whose [companionOf] matches.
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
    val subject: Boolean = false,
    val companionOf: String? = null,
    val requiresCompanion: String? = null,
    val returnKind: GlyphReturnKind? = null,
    val description: String = "",
)

/** One auto-sprouted child slot. [role] is the hover label (e.g. "minuend", "radius"). */
data class InputSlot(val type: ValueType, val role: String)
