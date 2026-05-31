package com.dzero.lethe.spell.compiler

import com.dzero.lethe.Lethe
import com.dzero.lethe.spell.glyph.GlyphDef
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.glyph.GlyphReturnKind
import com.dzero.lethe.spell.glyph.GlyphType
import com.dzero.lethe.spell.glyph.ValueType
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
    // Children split by glyph type: EFFECT → effect list, CONDITION → target gates, everything
    // else → positional value inputs matched against def.inputs (e.g. area's radius).

    private fun compileTarget(node: SigilNode, def: GlyphDef, errs: MutableList<CompileError>): CompiledTarget? {
        val effects    = mutableListOf<CompiledEffect>()
        val conditions = mutableListOf<CompiledCondition>()
        val values     = mutableListOf<SigilNode>()
        var ok = true

        for (child in node.args) {
            if (child.glyph == SigilNode.HOLE) { values += child; continue }  // empty value slot → typed in compileInputs
            val cd = lookup(child.glyph, errs)
            if (cd == null) { ok = false; continue }
            when (cd.type) {
                GlyphType.EFFECT    -> compileEffect(child, cd, errs)?.let { effects += it } ?: run { ok = false }
                GlyphType.CONDITION -> compileCondition(child, cd, errs)?.let { conditions += it } ?: run { ok = false }
                GlyphType.TARGET    -> {
                    errs += CompileError.UnexpectedChildType(def.id, child.glyph, GlyphType.TARGET); ok = false
                }
                GlyphType.TECHNICAL -> values += child
            }
        }

        val inputs = compileInputs(def, values, errs)
        if (inputs == null) ok = false
        return if (ok) CompiledTarget(def, inputs?.getOrNull(0), conditions, effects) else null
    }

    // ── Effect ───────────────────────────────────────────────────────────────

    private fun compileEffect(node: SigilNode, def: GlyphDef, errs: MutableList<CompileError>): CompiledEffect? {
        val conditions = mutableListOf<CompiledCondition>()
        val values     = mutableListOf<SigilNode>()
        var ok = true

        for (child in node.args) {
            if (child.glyph == SigilNode.HOLE) { values += child; continue }  // empty value slot → typed in compileInputs
            val cd = lookup(child.glyph, errs)
            if (cd == null) { ok = false; continue }
            if (cd.type == GlyphType.CONDITION)
                compileCondition(child, cd, errs)?.let { conditions += it } ?: run { ok = false }
            else
                values += child
        }

        val args = compileInputs(def, values, errs)
        if (args == null) ok = false
        return if (ok) CompiledEffect(def, args ?: emptyList(), conditions) else null
    }

    // ── Condition ────────────────────────────────────────────────────────────

    private fun compileCondition(node: SigilNode, def: GlyphDef, errs: MutableList<CompileError>): CompiledCondition? {
        val args = compileInputs(def, node.args, errs) ?: return null
        return CompiledCondition(def, args.getOrNull(0))
    }

    // ── Input slots → typed exprs ─────────────────────────────────────────────
    // The positional value children must match def.inputs one-for-one (= argument source of truth).

    private fun compileInputs(def: GlyphDef, values: List<SigilNode>, errs: MutableList<CompileError>): List<Expr>? {
        if (values.size != def.inputs.size) {
            errs += CompileError.WrongArity(def.id, def.inputs.size, values.size)
            return null
        }
        var ok = true
        val out = mutableListOf<Expr>()
        for ((i, slot) in def.inputs.withIndex())
            compileExpr(values[i], slot.type, errs)?.let { out += it } ?: run { ok = false }
        return if (ok) out else null
    }

    // ── Value expressions (live-typed) ─────────────────────────────────────────

    private fun compileExpr(node: SigilNode, expected: ValueType, errs: MutableList<CompileError>): Expr? {
        if (node.glyph == SigilNode.HOLE) { errs += CompileError.MissingValue(expected); return null }
        val expr = inferExpr(node, errs) ?: return null
        if (expr.type != expected) {
            errs += CompileError.TypeMismatch(node.glyph, expected, expr.type)
            return null
        }
        return expr
    }

    private fun inferExpr(node: SigilNode, errs: MutableList<CompileError>): Expr? {
        val def = lookup(node.glyph, errs) ?: return null
        return when (def.id) {
            nid("val_1")  -> literal(node, 1.0, errs)
            nid("val_5")  -> literal(node, 5.0, errs)
            nid("val_10") -> literal(node, 10.0, errs)
            nid("plus")   -> arith(node, Expr.Op.PLUS, errs)
            nid("minus")  -> arith(node, Expr.Op.MINUS, errs)
            nid("mul")    -> arith(node, Expr.Op.MUL, errs)
            nid("div")    -> arith(node, Expr.Op.DIV, errs)
            else ->
                if (def.subject) accessor(node, def, errs)
                else { errs += CompileError.ScalarError("'${def.id}' is not a value expression"); null }
        }
    }

    private fun literal(node: SigilNode, value: Double, errs: MutableList<CompileError>): Expr? {
        if (node.args.isNotEmpty()) { errs += CompileError.WrongArity(node.glyph, 0, node.args.size); return null }
        return Expr.Num(value)
    }

    // plus/minus combine two same-typed operands; mul/div scale a vec3 by a scalar. Result type is
    // inferred here (the NUMBER slot metadata is for the editor's number-only palette, not binding).
    private fun arith(node: SigilNode, op: Expr.Op, errs: MutableList<CompileError>): Expr? {
        if (node.args.size != 2) { errs += CompileError.WrongArity(node.glyph, 2, node.args.size); return null }
        val a = inferExpr(node.args[0], errs) ?: return null
        val b = inferExpr(node.args[1], errs) ?: return null
        val type = arithType(node.glyph, op, a.type, b.type, errs) ?: return null
        return Expr.Arith(op, a, b, type)
    }

    private fun arithType(
        glyph: String, op: Expr.Op, a: ValueType, b: ValueType, errs: MutableList<CompileError>,
    ): ValueType? {
        val N = ValueType.NUMBER; val V = ValueType.VEC3
        val result = when (op) {
            Expr.Op.PLUS, Expr.Op.MINUS -> when {
                a == N && b == N -> N
                a == V && b == V -> V
                else -> null
            }
            Expr.Op.MUL -> when {
                a == N && b == N -> N
                a == V && b == N -> V
                a == N && b == V -> V
                else -> null
            }
            Expr.Op.DIV -> when {
                a == N && b == N -> N
                a == V && b == N -> V
                else -> null
            }
        }
        if (result == null)
            errs += CompileError.ScalarError("'$glyph' cannot combine operands $a and $b")
        return result
    }

    // Selector head (coords/health/…) carries the read type; its single arg is the subject target.
    private fun accessor(node: SigilNode, def: GlyphDef, errs: MutableList<CompileError>): Expr? {
        if (node.args.size != 1) { errs += CompileError.WrongArity(node.glyph, 1, node.args.size); return null }
        val subjNode = node.args[0]
        val subjDef = lookup(subjNode.glyph, errs) ?: return null
        if (subjDef.type != GlyphType.TARGET) {
            errs += CompileError.ScalarError("'${def.id}' subject must be a target glyph, got '${subjDef.id}'")
            return null
        }
        if (subjNode.args.isNotEmpty()) {
            errs += CompileError.WrongArity(subjNode.glyph, 0, subjNode.args.size); return null
        }
        val subject = when (subjDef.id) {
            nid("self")   -> Expr.Subject.CASTER
            nid("single") -> Expr.Subject.LOOK
            else -> { errs += CompileError.ScalarError("'${subjDef.id}' cannot be an accessor subject"); return null }
        }
        val property = when (def.id) {
            nid("coords")         -> Expr.Property.COORDS
            nid("view_direction") -> Expr.Property.VIEW_DIRECTION
            nid("health")         -> Expr.Property.HEALTH
            nid("max_health")     -> Expr.Property.MAX_HEALTH
            else -> { errs += CompileError.ScalarError("'${def.id}' is not a known accessor"); return null }
        }
        return Expr.Read(property, subject, def.returns)
    }

    private fun nid(name: String) = "${Lethe.MOD_ID}:$name"

    // ── Registry lookup (accepts bare names without namespace) ───────────────

    private fun lookup(id: String, errs: MutableList<CompileError>): GlyphDef? {
        val fullId = if (':' in id) id else "${Lethe.MOD_ID}:$id"
        // A hole reaching any non-value position (root target, accessor subject, activation, arith operand)
        // is a generic "incomplete"; value slots get the typed message earlier in compileExpr.
        if (fullId == SigilNode.HOLE) { errs += CompileError.MissingValue(null); return null }
        return GlyphRegistry.getById(fullId) ?: run {
            errs += CompileError.UnknownGlyph(id)
            null
        }
    }
}
