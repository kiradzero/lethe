package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.Node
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
   * A node's triangle working area: exactly one TARGET glyph, centered & fixed (§8c); replaces any
   * existing.
   */
  data class Triangle(val owner: Node) : DropTarget {
    override val acceptedRoles = setOf(GlyphRole.TARGET)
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

  /** The root's centred target glyph → clear `root.triangle` (and the radius subtree). */
  data class RootSubject(val root: RootNode) : GlyphHit

  /** A gap glyph → clear `root.embed` ([activation]=false) or `root.activation` ([activation]=true). */
  data class GapGlyph(val root: RootNode, val activation: Boolean) : GlyphHit

  /** A regular node's head glyph → delete the whole node (its subtree goes with it). */
  data class NodeHead(val node: Node) : GlyphHit

  /** A regular node's subject (triangle) glyph → clear that node's `triangle`. */
  data class NodeSubject(val node: Node) : GlyphHit
}
