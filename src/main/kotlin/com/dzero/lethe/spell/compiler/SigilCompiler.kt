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
      return if (errors.isEmpty() && embedded != null) Result.Ok(embedded.first, embedded.second)
      else Result.Err(errors)
    }

    val sigil = compileRoot(root, def, errors)
    return if (errors.isEmpty() && sigil != null) Result.Ok(sigil) else Result.Err(errors)
  }

  private fun compileRoot(
      node: SigilNode,
      def: GlyphDef,
      errs: MutableList<CompileError>,
  ): CompiledSigil? {
    if (def.id != nid("spell")) {
      errs +=
          when (def.type) {
            GlyphType.CONDITION -> CompileError.ConditionAtRoot
            GlyphType.EFFECT -> CompileError.EffectAtRoot
            GlyphType.TECHNICAL -> CompileError.TechnicalAtRoot
          }
      return null
    }
    return compileSpell(node, errs)
  }

  // ── Spell (root) ────────────────────────────────────────────────────────────
  // Children are EFFECT glyphs (the ordered list) and root-only CONDITION gates. A spell with no
  // effects is invalid.

  private fun compileSpell(node: SigilNode, errs: MutableList<CompileError>): CompiledSigil? {
    val effects = mutableListOf<CompiledEffect>()
    val conditions = mutableListOf<CompiledCondition>()
    var ok = true

    for (child in node.args) {
      if (child.glyph == SigilNode.HOLE) {
        errs += CompileError.MissingValue(null)
        ok = false
        continue
      }
      val cd = lookup(child.glyph, errs)
      if (cd == null) {
        ok = false
        continue
      }
      when (cd.type) {
        GlyphType.EFFECT ->
            compileEffect(child, cd, errs)?.let { effects += it } ?: run { ok = false }
        GlyphType.CONDITION ->
            compileCondition(child, cd, errs)?.let { conditions += it } ?: run { ok = false }
        GlyphType.TECHNICAL -> {
          errs += CompileError.UnexpectedChildType(node.glyph, child.glyph, cd.type)
          ok = false
        }
      }
    }

    if (effects.isEmpty()) {
      errs += CompileError.NoEffect
      ok = false
    }
    return if (ok) CompiledSigil(effects, conditions) else null
  }

  // ── Embed (meta root) ──────────────────────────────────────────────────────
  // Wraps exactly one `spell` node and one activation glyph (when to fire).

  private fun compileEmbed(
      node: SigilNode,
      errs: MutableList<CompileError>,
  ): Pair<CompiledSigil, EmbedInfo>? {
    var spellNode: SigilNode? = null
    var activation: Activation? = null
    var duplicateSpell = false
    var duplicateActivation = false
    var ok = true

    for (child in node.args) {
      val cd = lookup(child.glyph, errs)
      if (cd == null) {
        ok = false
        continue
      }
      when {
        cd.id == nid("spell") ->
            if (spellNode == null) spellNode = child else duplicateSpell = true
        cd.returnKind == GlyphReturnKind.ACTIVATION -> {
          val a = Activation.fromGlyphId(cd.id)
          when {
            a == null -> {
              errs += CompileError.ScalarError("'${cd.id}' is not a known activation")
              ok = false
            }
            activation == null -> activation = a
            else -> duplicateActivation = true
          }
        }
        else -> {
          errs += CompileError.UnexpectedChildType(node.glyph, child.glyph, cd.type)
          ok = false
        }
      }
    }

    if (duplicateSpell) {
      errs += CompileError.EmbedTooManyTargets
      ok = false
    }
    if (duplicateActivation) {
      errs += CompileError.EmbedTooManyActivations
      ok = false
    }
    if (spellNode == null) {
      errs += CompileError.EmbedNeedsTarget
      ok = false
    }
    if (activation == null) {
      errs += CompileError.EmbedNeedsActivation
      ok = false
    }
    if (!ok) return null

    val inner = compileSpell(spellNode!!, errs) ?: return null
    return inner to EmbedInfo(activation!!, spellNode)
  }

  // ── Effect ───────────────────────────────────────────────────────────────
  // Input slot 0 is the ENTITY target; the rest are the effect's value args. CONDITION children
  // are per-effect gates.

  private fun compileEffect(
      node: SigilNode,
      def: GlyphDef,
      errs: MutableList<CompileError>,
  ): CompiledEffect? {
    val conditions = mutableListOf<CompiledCondition>()
    val values = mutableListOf<SigilNode>()
    var ok = true

    for (child in node.args) {
      if (child.glyph == SigilNode.HOLE) {
        values += child
        continue
      } // empty value slot → typed in compileInputs
      val cd = lookup(child.glyph, errs)
      if (cd == null) {
        ok = false
        continue
      }
      if (cd.type == GlyphType.CONDITION)
          compileCondition(child, cd, errs)?.let { conditions += it } ?: run { ok = false }
      else values += child
    }

    val inputs = compileInputs(def, values, errs)
    if (inputs == null) return null
    val target = inputs.firstOrNull() ?: return null // slot 0 is always the target by metadata
    return if (ok) CompiledEffect(def, target, inputs.drop(1), conditions) else null
  }

  // ── Condition ────────────────────────────────────────────────────────────

  private fun compileCondition(
      node: SigilNode,
      def: GlyphDef,
      errs: MutableList<CompileError>,
  ): CompiledCondition? {
    val args = compileInputs(def, node.args, errs) ?: return null
    return CompiledCondition(def, args.getOrNull(0))
  }

  // ── Input slots → typed exprs ─────────────────────────────────────────────
  // The positional value children must match def.inputs one-for-one (= argument source of truth).

  private fun compileInputs(
      def: GlyphDef,
      values: List<SigilNode>,
      errs: MutableList<CompileError>,
  ): List<Expr>? {
    if (values.size != def.inputs.size) {
      errs += CompileError.WrongArity(def.id, def.inputs.size, values.size)
      return null
    }
    var ok = true
    val out = mutableListOf<Expr>()
    for ((i, slot) in def.inputs.withIndex()) compileExpr(values[i], slot.type, errs)?.let {
      out += it
    } ?: run { ok = false }
    return if (ok) out else null
  }

  // ── Value expressions (live-typed) ─────────────────────────────────────────

  private fun compileExpr(
      node: SigilNode,
      expected: ValueType,
      errs: MutableList<CompileError>,
  ): Expr? {
    if (node.glyph == SigilNode.HOLE) {
      errs += CompileError.MissingValue(expected)
      return null
    }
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
      nid("number") -> number(node, errs)
      nid("plus") -> arith(node, Expr.Op.PLUS, errs)
      nid("minus") -> arith(node, Expr.Op.MINUS, errs)
      nid("mul") -> arith(node, Expr.Op.MUL, errs)
      nid("div") -> arith(node, Expr.Op.DIV, errs)
      nid("self") -> targets(node, Expr.TargetKind.SELF, errs)
      nid("single") -> targets(node, Expr.TargetKind.LOOK, errs)
      nid("area") -> area(node, errs)
      else ->
          when {
            def.subject -> accessor(node, def, errs)
            isDigitPart(def.id) -> {
              errs += CompileError.ScalarError("'${def.id}' is only valid inside a number circle")
              null
            }
            else -> {
              errs += CompileError.ScalarError("'${def.id}' is not a value expression")
              null
            }
          }
    }
  }

  // Folds an ordered digit/sign/point sequence into one literal (3.0). Positional decimal: the glyph
  // order is the written order, so `(number val_1 val_3 val_5)` = 135.
  private fun number(node: SigilNode, errs: MutableList<CompileError>): Expr? {
    val sb = StringBuilder()
    var digits = 0
    var dot = false
    var ok = true
    node.args.forEachIndexed { i, child ->
      if (child.args.isNotEmpty()) {
        errs += CompileError.WrongArity(child.glyph, 0, child.args.size)
        ok = false
        return@forEachIndexed
      }
      val cid = if (':' in child.glyph) child.glyph else "${Lethe.MOD_ID}:${child.glyph}"
      when {
        cid == SigilNode.HOLE -> {
          errs += CompileError.MissingValue(ValueType.NUMBER)
          ok = false
        }
        cid == nid("val_neg") ->
            if (i != 0) {
              errs += CompileError.ScalarError("a number's sign must be its first glyph")
              ok = false
            } else sb.append('-')
        cid == nid("val_dot") ->
            if (dot) {
              errs += CompileError.ScalarError("a number has at most one decimal point")
              ok = false
            } else {
              dot = true
              sb.append('.')
            }
        else -> {
          val d = digitOf(cid)
          if (d == null) {
            errs += CompileError.ScalarError("'${child.glyph}' is not a digit")
            ok = false
          } else {
            sb.append(d)
            digits++
          }
        }
      }
    }
    if (digits == 0) errs += CompileError.ScalarError("a number circle has no digits").also { ok = false }
    if (digits > 12) errs += CompileError.ScalarError("a number has at most 12 digits").also { ok = false }
    if (!ok) return null
    val v =
        sb.toString().toDoubleOrNull()
            ?: run {
              errs += CompileError.ScalarError("'$sb' is not a valid number")
              return null
            }
    return Expr.Num(v)
  }

  /** '0'..'9' for a `val_0`..`val_9` id, else null. */
  private fun digitOf(fullId: String): Char? =
      (0..9).firstOrNull { fullId == nid("val_$it") }?.digitToChar()

  private fun isDigitPart(fullId: String): Boolean =
      digitOf(fullId) != null || fullId == nid("val_neg") || fullId == nid("val_dot")

  // self/single take no args; their entity set is resolved at cast time.
  private fun targets(
      node: SigilNode,
      kind: Expr.TargetKind,
      errs: MutableList<CompileError>,
  ): Expr? {
    if (node.args.isNotEmpty()) {
      errs += CompileError.WrongArity(node.glyph, 0, node.args.size)
      return null
    }
    return Expr.Targets(kind)
  }

  // area takes a NUMBER radius and resolves to the entities within it.
  private fun area(node: SigilNode, errs: MutableList<CompileError>): Expr? {
    if (node.args.size != 1) {
      errs += CompileError.WrongArity(node.glyph, 1, node.args.size)
      return null
    }
    val radius = compileExpr(node.args[0], ValueType.NUMBER, errs) ?: return null
    return Expr.Targets(Expr.TargetKind.AREA, radius)
  }

  // plus/minus combine two same-typed operands; mul/div scale a vec3 by a scalar. Result type is
  // inferred here (the NUMBER slot metadata is for the editor's number-only palette, not binding).
  private fun arith(node: SigilNode, op: Expr.Op, errs: MutableList<CompileError>): Expr? {
    if (node.args.size != 2) {
      errs += CompileError.WrongArity(node.glyph, 2, node.args.size)
      return null
    }
    val a = inferExpr(node.args[0], errs) ?: return null
    val b = inferExpr(node.args[1], errs) ?: return null
    val type = arithType(node.glyph, op, a.type, b.type, errs) ?: return null
    return Expr.Arith(op, a, b, type)
  }

  private fun arithType(
      glyph: String,
      op: Expr.Op,
      a: ValueType,
      b: ValueType,
      errs: MutableList<CompileError>,
  ): ValueType? {
    val N = ValueType.NUMBER
    val V = ValueType.VEC3
    val result =
        when (op) {
          Expr.Op.PLUS,
          Expr.Op.MINUS ->
              when {
                a == N && b == N -> N
                a == V && b == V -> V
                else -> null
              }
          Expr.Op.MUL ->
              when {
                a == N && b == N -> N
                a == V && b == N -> V
                a == N && b == V -> V
                else -> null
              }
          Expr.Op.DIV ->
              when {
                a == N && b == N -> N
                a == V && b == N -> V
                else -> null
              }
        }
    if (result == null)
        errs += CompileError.ScalarError("'$glyph' cannot combine operands $a and $b")
    return result
  }

  // Selector head (coords/health/…) carries the read type; its single arg is the subject entity.
  private fun accessor(node: SigilNode, def: GlyphDef, errs: MutableList<CompileError>): Expr? {
    if (node.args.size != 1) {
      errs += CompileError.WrongArity(node.glyph, 1, node.args.size)
      return null
    }
    val subjNode = node.args[0]
    val subjDef = lookup(subjNode.glyph, errs) ?: return null
    if (subjNode.args.isNotEmpty()) {
      errs += CompileError.WrongArity(subjNode.glyph, 0, subjNode.args.size)
      return null
    }
    val subject =
        when (subjDef.id) {
          nid("self") -> Expr.Subject.CASTER
          nid("single") -> Expr.Subject.LOOK
          else -> {
            errs += CompileError.ScalarError("'${subjDef.id}' cannot be an accessor subject")
            return null
          }
        }
    val property =
        when (def.id) {
          nid("get_entity_xyz") -> Expr.Property.COORDS
          nid("get_entity_view_direction") -> Expr.Property.VIEW_DIRECTION
          nid("get_entity_health") -> Expr.Property.HEALTH
          nid("get_entity_max_health") -> Expr.Property.MAX_HEALTH
          else -> {
            errs += CompileError.ScalarError("'${def.id}' is not a known accessor")
            return null
          }
        }
    return Expr.Read(property, subject, def.returns)
  }

  private fun nid(name: String) = "${Lethe.MOD_ID}:$name"

  // ── Registry lookup (accepts bare names without namespace) ───────────────

  private fun lookup(id: String, errs: MutableList<CompileError>): GlyphDef? {
    val fullId = if (':' in id) id else "${Lethe.MOD_ID}:$id"
    // A hole reaching any non-value position (accessor subject, activation, arith operand) is a
    // generic "incomplete"; value slots get the typed message earlier in compileExpr.
    if (fullId == SigilNode.HOLE) {
      errs += CompileError.MissingValue(null)
      return null
    }
    return GlyphRegistry.getById(fullId)
        ?: run {
          errs += CompileError.UnknownGlyph(id)
          null
        }
  }
}
