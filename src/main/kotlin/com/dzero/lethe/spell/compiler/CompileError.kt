package com.dzero.lethe.spell.compiler

import com.dzero.lethe.spell.glyph.GlyphType
import com.dzero.lethe.spell.glyph.ValueType

sealed class CompileError {
    data class UnknownGlyph(val id: String) : CompileError() {
        override fun toString() = "unknown glyph '$id'"
    }
    data class TypeMismatch(val nodeId: String, val expected: ValueType, val actual: ValueType) : CompileError() {
        override fun toString() = "'$nodeId' produces $actual but $expected was expected"
    }
    data class UnexpectedChildType(val parentId: String, val childId: String, val childType: GlyphType) : CompileError() {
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
    object TechnicalAtRoot : CompileError() {
        override fun toString() = "a technical glyph cannot be the sigil root"
    }
    object ConditionAtRoot : CompileError() {
        override fun toString() = "a condition glyph cannot be the sigil root"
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
}
