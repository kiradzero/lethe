package com.dzero.lethe.spell.editor

import com.dzero.lethe.Lethe
import com.dzero.lethe.spell.glyph.GlyphDef
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.glyph.ValueType

/**
 * The editor's mutable authoring tree (M5.3.1). Richer than [com.dzero.lethe.spell.ir.SigilNode]:
 * it carries glyph-areas, subject triangles, the root's specials, and — crucially — *empty*
 * sprouted slots that the transport IR cannot represent. It lowers to `SigilNode` via
 * `toSigilNode()` (see EditorSerializer) only once complete. See docs/spell-editor.md.
 *
 * This layer is pure: no MC/client types, so it is console-provable (`/lethe editortest`) before
 * any UI exists. Glyph ids are normalised to `lethe:<name>` on entry.
 */
internal fun normalizeGlyph(glyph: String): String =
    if (':' in glyph) glyph else "${Lethe.MOD_ID}:$glyph"

/**
 * One auto-sprouted child slot — a typed hole the user fills with a child expression. Its index in
 * the owning [GlyphInstance.inputs] is the argument order (drag-invariant, the source of truth).
 */
class Slot(val type: ValueType, val role: String) {
  var child: Node? = null
  val filled: Boolean
    get() = child != null

  /** Fill this slot with a fresh child node whose head is [headGlyph]; returns the child. */
  fun drop(headGlyph: String): Node = Node(headGlyph).also { child = it }

  /** Fill this slot with a number circle (3.0) holding the given ordered digit/sign/point glyphs. */
  fun dropNumber(vararg digitGlyphs: String): NumberNode =
      NumberNode().also { n -> digitGlyphs.forEach { n.addDigit(it) }; child = n }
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

  init {
    if (headGlyph != null) glyphs += GlyphInstance(headGlyph)
  }

  /**
   * The single type-bearing glyph (selector/operator/effect/target). One glyph per regular node
   * now.
   */
  open val head: GlyphInstance?
    get() = glyphs.firstOrNull()

  /** True when this node's head needs a subject (accessor selectors). Root always does. */
  open val needsSubject: Boolean
    get() = head?.def?.subject == true

  fun input(index: Int): Slot = head!!.input(index)

  fun setSubject(glyph: String): Node = apply { triangle = GlyphInstance(glyph) }
}

/**
 * The spell root, drawn as a double circle. [glyphs] is the ordered EFFECT list (inner area); each
 * effect carries its own target as its first input slot (1.1 — the root no longer has a target).
 * The gap holds [embed] + [activation]; [spellConditions] are root-only Type-1 gates; [outerClosed]
 * is the commit state (closing the outer arc = finalize).
 */
class RootNode : Node(null) {
  var embed: GlyphInstance? = null
  var activation: String? = null
  val spellConditions: MutableList<String> = mutableListOf()
  var outerClosed: Boolean = false

  override val needsSubject: Boolean
    get() = false

  /**
   * Append an effect to the inner ordered list; returns it so its inputs (target, magnitude…) are
   * reachable.
   */
  fun addEffect(glyph: String): GlyphInstance = GlyphInstance(glyph).also { glyphs += it }

  fun setEmbed(embedGlyph: String, activationGlyph: String) {
    embed = GlyphInstance(embedGlyph)
    activation = normalizeGlyph(activationGlyph)
  }

  fun addSpellCondition(glyph: String) {
    spellConditions += normalizeGlyph(glyph)
  }
}

/**
 * A number circle (3.0): an ordered list of digit/sign/point glyphs ([glyphs]) the compiler folds to
 * one numeric literal. It fills any NUMBER slot; it has no head, subject, or sprouted inputs — the
 * digits are entered one at a time by drawing.
 */
class NumberNode : Node(null) {
  fun addDigit(glyph: String): GlyphInstance = GlyphInstance(glyph).also { glyphs += it }

  /** Remove the last entered digit/sign/point; returns it, or null when empty. */
  fun popDigit(): GlyphInstance? = glyphs.removeLastOrNull()

  override val needsSubject: Boolean
    get() = false
}

/** Every input [Slot] owned by a node's glyph instances (effects, or head + subject triangle). */
private fun slotsOf(node: Node): List<Slot> =
    if (node is RootNode) node.glyphs.flatMap { it.inputs }
    else (node.head?.inputs ?: emptyList()) + (node.triangle?.inputs ?: emptyList())

/**
 * Detach [target] from whichever slot in this tree currently holds it, dropping its whole subtree
 * (nothing else references it). Returns true if it was found and removed. The root is never a child,
 * so it cannot be detached.
 */
fun RootNode.detach(target: Node): Boolean {
  fun rec(node: Node): Boolean {
    for (slot in slotsOf(node)) {
      val child = slot.child ?: continue
      if (child === target) { slot.child = null; return true }
      if (rec(child)) return true
    }
    return false
  }
  return rec(this)
}
