package com.dzero.lethe.spell.compiler

import com.dzero.lethe.spell.glyph.GlyphType
import com.dzero.lethe.spell.glyph.ValueType

sealed class CompileError {
  data class UnknownGlyph(val id: String) : CompileError() {
    override fun toString() = "unknown glyph '$id'"
  }

  data class TypeMismatch(val nodeId: String, val expected: ValueType, val actual: ValueType) :
      CompileError() {
    override fun toString() = "'$nodeId' produces $actual but $expected was expected"
  }

  data class UnexpectedChildType(
      val parentId: String,
      val childId: String,
      val childType: GlyphType,
  ) : CompileError() {
    override fun toString() = "'$parentId' does not accept $childType child '$childId'"
  }

  data class WrongArity(val nodeId: String, val expected: Int, val actual: Int) : CompileError() {
    override fun toString() = "'$nodeId' expects $expected arg(s), got $actual"
  }

  data class ScalarError(val message: String) : CompileError() {
    override fun toString() = "scalar error: $message"
  }


  /** A slot/subject is still empty (a lowering hole). [expected] is the slot's type when known. */
  data class MissingValue(val expected: ValueType?) : CompileError() {
    override fun toString() =
        if (expected != null) "expected $expected here, but the slot is empty"
        else "incomplete: an empty slot remains"
  }

  /** A `gambit` leaf has no binding at all — placed but never wired to a source. */
  object GambitUnbound : CompileError() {
    override fun toString() = "this gambit isn't wired to a source yet"
  }

  /** A `gambit` leaf references a binding label that no source node declares. */
  data class GambitDangling(val label: Int) : CompileError() {
    override fun toString() = "gambit references binding #$label, which is not defined"
  }

  /** A gambit binding (directly or transitively) references its own subtree. */
  data class GambitCycle(val label: Int) : CompileError() {
    override fun toString() = "gambit binding #$label is cyclic (it depends on itself)"
  }

  /** A gambit source sits inside an `if_else` branch; sources must be unconditionally evaluated. */
  data class GambitSourceInBranch(val label: Int) : CompileError() {
    override fun toString() =
        "gambit source #$label cannot live inside an if_else branch — move it onto the main path"
  }

  /** Two source nodes claim the same binding label. */
  data class GambitDuplicate(val label: Int) : CompileError() {
    override fun toString() = "gambit binding #$label is defined more than once"
  }

  /**
   * A `gambit` leaf is reached *before* its source in execution order, so the value would be computed
   * early (at the reference, not the source) — breaking snapshot timing (e.g. a raycast meant to fire
   * after a delay). The source must run first; reorder so it precedes the reference.
   */
  data class GambitForwardReference(val label: Int) : CompileError() {
    override fun toString() =
        "gambit #$label is used before its source runs — move the source earlier in the spell"
  }

  object TechnicalAtRoot : CompileError() {
    override fun toString() = "a technical glyph cannot be the sigil root"
  }

  object EffectAtRoot : CompileError() {
    override fun toString() = "an effect glyph cannot be the sigil root — wrap it in a target"
  }

  object NoEffect : CompileError() {
    override fun toString() = "sigil must contain at least one effect glyph"
  }

  object EmbedNeedsTarget : CompileError() {
    override fun toString() = "embed must wrap exactly one target glyph (the spell to store)"
  }

  object EmbedNeedsActivation : CompileError() {
    override fun toString() = "embed needs exactly one activation glyph (e.g. on_use)"
  }

  object EmbedTooManyTargets : CompileError() {
    override fun toString() = "embed accepts only one target glyph"
  }

  object EmbedTooManyActivations : CompileError() {
    override fun toString() = "embed accepts only one activation glyph"
  }

  object StaggerNeedsEffect : CompileError() {
    override fun toString() = "stagger must wrap exactly one effect (the body to spread over time)"
  }

  object StaggerTooManyEffects : CompileError() {
    override fun toString() = "stagger accepts only one effect body"
  }

  object StaggerBadSlot : CompileError() {
    override fun toString() =
        "stagger only wraps an effect's list-capable argument (its target/position slot)"
  }

  object ForEachNeedsList : CompileError() {
    override fun toString() = "for_each needs exactly one list to iterate (e.g. an `area`)"
  }

  object ForEachNeedsEffect : CompileError() {
    override fun toString() = "for_each needs at least one effect in its body"
  }

  object ForEachBodyTimeSpread : CompileError() {
    override fun toString() =
        "for_each body is effects only for now — no timer/stagger/nested for_each inside the loop"
  }

  object GambitReferencesEach : CompileError() {
    override fun toString() =
        "a reused value (gambit) can't read `each` — put the shared per-element value inside the for_each body"
  }
}
