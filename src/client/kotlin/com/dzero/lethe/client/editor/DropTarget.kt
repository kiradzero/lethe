package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.ConditionNode
import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.NumberNode
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.Slot
import com.dzero.lethe.spell.glyph.GlyphRole

/**
 * A working sub-region the user can click-drop a glyph onto (M5.3.4, docs/spell-editor.md §8
 * summary). Each variant names the model object it mutates and the glyph [acceptedRoles] it admits;
 * hit-testing ([EditorLayout.dropTargetAt]) returns one of these, and subtask 2's placement reads
 * [acceptedRoles] to gate the drop, then calls the matching existing model mutator. Type
 * compatibility (slot type vs glyph return type) is M5.3.5 — not checked here.
 */
sealed interface DropTarget {
  val acceptedRoles: Set<GlyphRole>

  /** Root inner circle: the ordered EFFECT list (`RootNode.addEffect`). */
  data class EffectRing(val root: RootNode) : DropTarget {
    override val acceptedRoles = setOf(GlyphRole.EFFECT)
  }

  /**
   * A node's subject triangle: exactly one entity-selector glyph (self/single), centered & fixed;
   * replaces any existing. Selectors are now VALUE/ENTITY glyphs (1.1, the TARGET role is gone).
   */
  data class Triangle(val owner: Node) : DropTarget {
    override val acceptedRoles = setOf(GlyphRole.VALUE)
  }

  /** Root gap: the embed meta-glyph + activation glyph (`RootNode.setEmbed`). */
  data class Gap(val root: RootNode) : DropTarget {
    override val acceptedRoles = setOf(GlyphRole.META)
  }

  /**
   * An empty sprouted child hole: a VALUE expression becomes the child node's head (`Slot.drop`).
   */
  data class ValueSlot(val slot: Slot) : DropTarget {
    override val acceptedRoles = setOf(GlyphRole.VALUE)
  }

  /**
   * An existing number circle (3.0): a drawn digit/sign/point appends to it. Accepts VALUE; the
   * screen further gates to digit glyphs only.
   */
  data class NumberCircle(val node: NumberNode) : DropTarget {
    override val acceptedRoles = setOf(GlyphRole.VALUE)
  }

  /**
   * An if_else circle (Type-2): a stroke anywhere inside appends a condition token (a comparator,
   * value glyph, or digit) to [node]'s flat condition list — the whole circle is the working area.
   */
  data class IfCircle(val node: ConditionNode) : DropTarget {
    override val acceptedRoles = setOf(GlyphRole.VALUE)
  }
}

/**
 * A *glyph* under the cursor (subtask 2: RMB delete). Distinct from [DropTarget]: this resolves only
 * when the point lands on a drawn glyph — never a bare circle interior or a ghost — and names the
 * model element to remove. [EditorLayout.glyphAt] returns one, mirroring the render geometry; the
 * screen applies the matching deletion and revalidates. Deleting a node's head takes its subtree.
 */
sealed interface GlyphHit {
  /** A root effect glyph in the inner ring → drop effect [index] (and its argument subtree). */
  data class EffectGlyph(val root: RootNode, val index: Int) : GlyphHit

  /** A gap glyph → clear `root.embed` ([activation]=false) or `root.activation` ([activation]=true). */
  data class GapGlyph(val root: RootNode, val activation: Boolean) : GlyphHit

  /** A regular node's head glyph → delete the whole node (its subtree goes with it). */
  data class NodeHead(val node: Node) : GlyphHit

  /** A single digit/sign/point glyph in a number circle → remove digit [index] from [node] (3.0). */
  data class NumberDigit(val node: NumberNode, val index: Int) : GlyphHit

  /** A regular node's subject (triangle) glyph → clear that node's `triangle`. */
  data class NodeSubject(val node: Node) : GlyphHit

  /** A condition token in an if_else circle → remove token [index] from [node] (per-glyph delete). */
  data class NodeToken(val node: ConditionNode, val index: Int) : GlyphHit
}
