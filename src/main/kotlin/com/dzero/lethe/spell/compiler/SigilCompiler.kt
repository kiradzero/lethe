package com.dzero.lethe.spell.compiler

import com.dzero.lethe.Lethe
import com.dzero.lethe.spell.glyph.GlyphDef
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.glyph.GlyphReturnKind
import com.dzero.lethe.spell.glyph.GlyphType
import com.dzero.lethe.spell.ir.Activation
import com.dzero.lethe.spell.ir.SigilNode

/** Present when the root was an `embed` wrapper: the sigil is to be stored, not cast. */
data class EmbedInfo(val activation: Activation, val spellRoot: SigilNode)

object SigilCompiler {
    sealed class Result {
        /** [embed] non-null means "write the spell to a focus" instead of casting now. */
        data class Ok(val sigil: CompiledSigil, val embed: EmbedInfo? = null) : Result()
        data class Err(val errors: List<CompileError>) : Result()
    }

    fun compile(root: SigilNode): Result {
        val errors = mutableListOf<CompileError>()
        val def = lookup(root.glyph, errors) ?: return Result.Err(errors)

        if (def.returnKind == GlyphReturnKind.META) {
            val embedded = compileEmbed(root, errors)
            return if (errors.isEmpty() && embedded != null)
                Result.Ok(embedded.first, embedded.second) else Result.Err(errors)
        }

        val sigil = compileRoot(root, def, errors)
        return if (errors.isEmpty() && sigil != null) Result.Ok(sigil) else Result.Err(errors)
    }

    private fun compileRoot(node: SigilNode, def: GlyphDef, errs: MutableList<CompileError>): CompiledSigil? {
        when (def.type) {
            GlyphType.TECHNICAL  -> { errs += CompileError.TechnicalAtRoot;  return null }
            GlyphType.CONDITION  -> { errs += CompileError.ConditionAtRoot;  return null }
            GlyphType.EFFECT     -> { errs += CompileError.EffectAtRoot;     return null }
            GlyphType.TARGET     -> { /* ok */ }
        }
        val target = compileTarget(node, def, errs) ?: return null
        if (target.effects.isEmpty()) { errs += CompileError.NoEffect; return null }
        return CompiledSigil(target)
    }

    // ── Embed (meta root) ──────────────────────────────────────────────────────
    // Wraps exactly one target glyph (the spell) and one activation glyph (when to fire).
    // The inner target is compiled as a normal root so all the usual checks still apply.

    private fun compileEmbed(node: SigilNode, errs: MutableList<CompileError>): Pair<CompiledSigil, EmbedInfo>? {
        var targetNode: SigilNode? = null
        var activation: Activation? = null
        var duplicateTarget = false
        var duplicateActivation = false
        var ok = true

        for (child in node.args) {
            val cd = lookup(child.glyph, errs)
            if (cd == null) { ok = false; continue }
            when {
                cd.type == GlyphType.TARGET ->
                    if (targetNode == null) targetNode = child else duplicateTarget = true
                cd.returnKind == GlyphReturnKind.ACTIVATION -> {
                    val a = Activation.fromGlyphId(cd.id)
                    when {
                        a == null          -> { errs += CompileError.ScalarError("'${cd.id}' is not a known activation"); ok = false }
                        activation == null -> activation = a
                        else               -> duplicateActivation = true
                    }
                }
                else -> { errs += CompileError.UnexpectedChildType(node.glyph, child.glyph, cd.type); ok = false }
            }
        }

        if (duplicateTarget)     { errs += CompileError.EmbedTooManyTargets;     ok = false }
        if (duplicateActivation) { errs += CompileError.EmbedTooManyActivations; ok = false }
        if (targetNode == null)  { errs += CompileError.EmbedNeedsTarget;        ok = false }
        if (activation == null)  { errs += CompileError.EmbedNeedsActivation;    ok = false }
        if (!ok) return null

        val targetDef = lookup(targetNode!!.glyph, errs) ?: return null
        val inner = compileRoot(targetNode, targetDef, errs) ?: return null
        return inner to EmbedInfo(activation!!, targetNode)
    }

    // ── Target ───────────────────────────────────────────────────────────────

    private fun compileTarget(node: SigilNode, def: GlyphDef, errs: MutableList<CompileError>): CompiledTarget? {
        val effects    = mutableListOf<CompiledEffect>()
        val conditions = mutableListOf<CompiledCondition>()
        var radius     = 0.0
        var scalarCount = 0
        val expectedScalars = def.argTypes.count { it == GlyphType.TECHNICAL }
        var ok = true

        for (child in node.args) {
            val cd = lookup(child.glyph, errs)
            if (cd == null) { ok = false; continue }
            when (cd.type) {
                GlyphType.EFFECT -> compileEffect(child, cd, errs)
                    ?.let { effects += it } ?: run { ok = false }
                GlyphType.CONDITION -> compileCondition(child, cd, errs)
                    ?.let { conditions += it } ?: run { ok = false }
                GlyphType.TECHNICAL -> {
                    if (expectedScalars == 0) {
                        errs += CompileError.UnexpectedChildType(def.id, child.glyph, GlyphType.TECHNICAL)
                        ok = false
                    } else {
                        scalarCount++
                        evalScalar(child, errs)?.let { radius = it } ?: run { ok = false }
                    }
                }
                GlyphType.TARGET -> {
                    errs += CompileError.UnexpectedChildType(def.id, child.glyph, GlyphType.TARGET)
                    ok = false
                }
            }
        }

        if (scalarCount != expectedScalars) {
            errs += CompileError.WrongArity(def.id, expectedScalars, scalarCount)
            ok = false
        }

        return if (ok) CompiledTarget(def, radius, conditions, effects) else null
    }

    // ── Effect ───────────────────────────────────────────────────────────────

    private fun compileEffect(node: SigilNode, def: GlyphDef, errs: MutableList<CompileError>): CompiledEffect? {
        val conditions     = mutableListOf<CompiledCondition>()
        var magnitude      = 0.0
        var scalarCount    = 0
        val expectedScalars = def.argTypes.count { it == GlyphType.TECHNICAL }
        var ok = true

        for (child in node.args) {
            val cd = lookup(child.glyph, errs)
            if (cd == null) { ok = false; continue }
            when (cd.type) {
                GlyphType.TECHNICAL -> {
                    scalarCount++
                    evalScalar(child, errs)?.let { magnitude = it } ?: run { ok = false }
                }
                GlyphType.CONDITION -> compileCondition(child, cd, errs)
                    ?.let { conditions += it } ?: run { ok = false }
                else -> {
                    errs += CompileError.UnexpectedChildType(def.id, child.glyph, cd.type)
                    ok = false
                }
            }
        }

        if (scalarCount != expectedScalars) {
            errs += CompileError.WrongArity(def.id, expectedScalars, scalarCount)
            ok = false
        }

        return if (ok) CompiledEffect(def, magnitude, conditions) else null
    }

    // ── Condition ────────────────────────────────────────────────────────────

    private fun compileCondition(node: SigilNode, def: GlyphDef, errs: MutableList<CompileError>): CompiledCondition? {
        var threshold      = 0.0
        var scalarCount    = 0
        val expectedScalars = def.argTypes.count { it == GlyphType.TECHNICAL }
        var ok = true

        for (child in node.args) {
            val cd = lookup(child.glyph, errs)
            if (cd == null) { ok = false; continue }
            when (cd.type) {
                GlyphType.TECHNICAL -> {
                    scalarCount++
                    evalScalar(child, errs)?.let { threshold = it } ?: run { ok = false }
                }
                else -> {
                    errs += CompileError.UnexpectedChildType(def.id, child.glyph, cd.type)
                    ok = false
                }
            }
        }

        if (scalarCount != expectedScalars) {
            errs += CompileError.WrongArity(def.id, expectedScalars, scalarCount)
            ok = false
        }

        return if (ok) CompiledCondition(def, threshold) else null
    }

    // ── Scalar evaluator ─────────────────────────────────────────────────────

    private fun evalScalar(node: SigilNode, errs: MutableList<CompileError>): Double? {
        val def = lookup(node.glyph, errs) ?: return null
        if (def.type != GlyphType.TECHNICAL) {
            errs += CompileError.ScalarError("'${def.id}' is not a technical glyph")
            return null
        }
        return when (def.id) {
            "${Lethe.MOD_ID}:val_1"  -> { expectArity(node, 0, errs) ?: return null; 1.0 }
            "${Lethe.MOD_ID}:val_5"  -> { expectArity(node, 0, errs) ?: return null; 5.0 }
            "${Lethe.MOD_ID}:val_10" -> { expectArity(node, 0, errs) ?: return null; 10.0 }
            "${Lethe.MOD_ID}:plus"   -> binaryOp(node, errs) { a, b -> a + b }
            "${Lethe.MOD_ID}:mul"    -> binaryOp(node, errs) { a, b -> a * b }
            else -> { errs += CompileError.ScalarError("'${def.id}' produces no scalar value"); null }
        }
    }

    private fun expectArity(node: SigilNode, n: Int, errs: MutableList<CompileError>): Unit? {
        if (node.args.size != n) {
            errs += CompileError.WrongArity(node.glyph, n, node.args.size)
            return null
        }
        return Unit
    }

    private fun binaryOp(node: SigilNode, errs: MutableList<CompileError>, op: (Double, Double) -> Double): Double? {
        expectArity(node, 2, errs) ?: return null
        val a = evalScalar(node.args[0], errs) ?: return null
        val b = evalScalar(node.args[1], errs) ?: return null
        val result = op(a, b)
        if (!result.isFinite()) {
            errs += CompileError.ScalarError("overflow in '${node.glyph}'")
            return null
        }
        return result
    }

    // ── Registry lookup (accepts bare names without namespace) ───────────────

    private fun lookup(id: String, errs: MutableList<CompileError>): GlyphDef? {
        val fullId = if (':' in id) id else "${Lethe.MOD_ID}:$id"
        return GlyphRegistry.getById(fullId) ?: run {
            errs += CompileError.UnknownGlyph(id)
            null
        }
    }
}
