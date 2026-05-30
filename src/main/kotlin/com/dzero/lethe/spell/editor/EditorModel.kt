package com.dzero.lethe.spell.editor

import com.dzero.lethe.Lethe
import com.dzero.lethe.spell.glyph.GlyphDef
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.glyph.GlyphRole
import com.dzero.lethe.spell.glyph.ValueType

/**
 * The editor's mutable authoring tree (M5.3.1). Richer than [com.dzero.lethe.spell.ir.SigilNode]:
 * it carries glyph-areas, subject triangles, the root's specials, and — crucially — *empty* sprouted
 * slots that the transport IR cannot represent. It lowers to `SigilNode` via `toSigilNode()` (see
 * EditorSerializer) only once complete. See docs/spell-editor.md.
 *
 * This layer is pure: no MC/client types, so it is console-provable (`/lethe editortest`) before any
 * UI exists. Glyph ids are normalised to `lethe:<name>` on entry.
 */

internal fun normalizeGlyph(glyph: String): String =
    if (':' in glyph) glyph else "${Lethe.MOD_ID}:$glyph"

/**
 * One auto-sprouted child slot — a typed hole the user fills with a child expression. Its index in
 * the owning [GlyphInstance.inputs] is the argument order (drag-invariant, the source of truth).
 */
class Slot(val type: ValueType, val role: String) {
    var child: Node? = null
    val filled: Boolean get() = child != null

    /** Fill this slot with a fresh child node whose head is [headGlyph]; returns the child. */
    fun drop(headGlyph: String): Node = Node(headGlyph).also { child = it }
}

/** A glyph placed in a node, with the input slots its metadata sprouts on drop. */
class GlyphInstance(glyph: String) {
    val id: String = normalizeGlyph(glyph)
    val def: GlyphDef? = GlyphRegistry.getById(id)
    val inputs: List<Slot> = def?.inputs?.map { Slot(it.type, it.role) } ?: emptyList()

    fun input(index: Int): Slot = inputs[index]
}

/**
 * A regular editor node = one expression: a head glyph (+ optional modifier companions like `get`)
 * and an optional subject [triangle]. The head carries the sprouted [Slot]s.
 */
open class Node(headGlyph: String?) {
    val glyphs: MutableList<GlyphInstance> = mutableListOf()

    /** Filled subject/target target glyph; null while the slot is empty. */
    var triangle: GlyphInstance? = null

    init { if (headGlyph != null) glyphs += GlyphInstance(headGlyph) }

    /** The type-bearing glyph (selector/operator/effect/target); modifiers are companions, never head. */
    open val head: GlyphInstance?
        get() = glyphs.firstOrNull { it.def?.role != GlyphRole.MODIFIER }

    /** True when this node's head needs a subject (accessor selectors). Root always does. */
    open val needsSubject: Boolean
        get() = head?.def?.subject == true

    fun input(index: Int): Slot = head!!.input(index)

    fun addModifier(glyph: String): Node = apply { glyphs += GlyphInstance(glyph) }

    fun setSubject(glyph: String): Node = apply { triangle = GlyphInstance(glyph) }
}

/**
 * The spell root, drawn as a double circle. [glyphs] is the ordered EFFECT list (inner area);
 * [triangle] is the always-present target slot; the gap holds [embed] + [activation]; [spellConditions]
 * are root-only Type-1 gates; [outerClosed] is the commit state (closing the outer arc = finalize).
 */
class RootNode : Node(null) {
    var embed: GlyphInstance? = null
    var activation: String? = null
    val spellConditions: MutableList<String> = mutableListOf()
    var outerClosed: Boolean = false

    override val needsSubject: Boolean get() = true

    /** Set the target glyph in the triangle (e.g. `self`/`area`); returns it so its inputs (radius) are reachable. */
    fun setTarget(glyph: String): GlyphInstance = GlyphInstance(glyph).also { triangle = it }

    /** Append an effect to the inner ordered list; returns it so its inputs (magnitude…) are reachable. */
    fun addEffect(glyph: String): GlyphInstance = GlyphInstance(glyph).also { glyphs += it }

    fun setEmbed(embedGlyph: String, activationGlyph: String) {
        embed = GlyphInstance(embedGlyph)
        activation = normalizeGlyph(activationGlyph)
    }

    fun addSpellCondition(glyph: String) { spellConditions += normalizeGlyph(glyph) }
}
