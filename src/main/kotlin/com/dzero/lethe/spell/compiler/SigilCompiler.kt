package com.dzero.lethe.spell.compiler

import com.dzero.lethe.Lethe
import com.dzero.lethe.spell.glyph.GlyphDef
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.glyph.GlyphReturnKind
import com.dzero.lethe.spell.glyph.GlyphType
import com.dzero.lethe.spell.glyph.ValueType
import com.dzero.lethe.spell.glyph.asList
import com.dzero.lethe.spell.ir.Activation
import com.dzero.lethe.spell.ir.SigilNode
import com.dzero.lethe.spell.metrics.SpellMetrics
import java.util.IdentityHashMap

/** Present when the root was an `embed` wrapper: the sigil is to be stored, not cast. */
data class EmbedInfo(val activation: Activation, val spellRoot: SigilNode)

object SigilCompiler {
  sealed class Result {
    /** [embed] non-null means "write the spell to a focus" instead of casting now. */
    data class Ok(val sigil: CompiledSigil, val embed: EmbedInfo? = null) : Result()

    data class Err(val errors: List<CompileError>) : Result()
  }

  /** Result of [compileValue]: a type-checked standalone expression (a macro body) + its gambit
   *  bindings, or the errors. */
  sealed class ValueResult {
    data class Ok(val expr: Expr, val bindings: Map<BindingId, Expr>) : ValueResult()

    data class Err(val errors: List<CompileError>) : ValueResult()
  }

  /**
   * [origins] (optional) is filled with each error's nearest enclosing [SigilNode] so the editor can
   * map diagnostics back to its nodes (#4). The `/cast` path passes null — same behaviour, no cost.
   */
  fun compile(
      root: SigilNode,
      origins: IdentityHashMap<CompileError, SigilNode>? = null,
  ): Result {
    val diag = Diag(origins)
    return diag.at(root) {
      val def = lookup(root.glyph, diag) ?: return@at Result.Err(diag.errors)

      // Index all Gambit binding sources (and flag in-branch ones) before compiling, so a reference
      // can resolve regardless of whether it appears before or after its source in the tree.
      collectGambits(root, diag, underBranch = false)
      // Materialise execution order (design point 4): a gambit referenced before its source runs is a
      // forward reference (the value would compute early), checked in inferExpr's gambit-leaf branch.
      assignExecOrder(root, diag.execOrder)

      if (def.returnKind == GlyphReturnKind.META) {
        val embedded = compileEmbed(root, diag)
        if (diag.errors.isEmpty() && embedded != null) Result.Ok(embedded.first, embedded.second)
        else Result.Err(diag.errors)
      } else {
        val sigil = compileRoot(root, def, diag)
        if (diag.errors.isEmpty() && sigil != null) Result.Ok(sigil) else Result.Err(diag.errors)
      }
    }
  }

  /**
   * Type-check a standalone value/list expression — a macro body, lowered on its own (not inside a
   * spell), so the spell-only checks (≥1 effect, embed/activation) don't apply. Reuses the expression
   * compiler with an ANY (⊤) expectation; gambit sources inside the body are indexed and exec-ordered
   * exactly as in a spell so in-body value reuse still resolves. [origins] mirrors [compile].
   */
  fun compileValue(
      root: SigilNode,
      origins: IdentityHashMap<CompileError, SigilNode>? = null,
  ): ValueResult {
    val diag = Diag(origins)
    return diag.at(root) {
      collectGambits(root, diag, underBranch = false)
      assignExecOrder(root, diag.execOrder)
      val expr = compileExpr(root, ValueType.ANY, diag)
      if (diag.errors.isEmpty() && expr != null) ValueResult.Ok(expr, diag.gambits.bindings.toMap())
      else ValueResult.Err(diag.errors)
    }
  }

  private fun compileRoot(node: SigilNode, def: GlyphDef, diag: Diag): CompiledSigil? {
    if (def.id != GlyphRegistry.SPELL.id) {
      diag.report(
          when (def.type) {
            GlyphType.EFFECT -> CompileError.EffectAtRoot
            GlyphType.TECHNICAL -> CompileError.TechnicalAtRoot
          })
      return null
    }
    return compileSpell(node, diag)
  }

  // ── Spell (root) ────────────────────────────────────────────────────────────
  // Children are EFFECT glyphs (the ordered list). A spell with no effects is invalid.

  private fun compileSpell(node: SigilNode, diag: Diag): CompiledSigil? {
    val steps = mutableListOf<Step>()
    var ok = true

    for (child in node.args) diag.at(child) {
      if (child.glyph == SigilNode.HOLE) {
        diag.report(CompileError.MissingValue(null))
        ok = false
        return@at
      }
      val cd = lookup(child.glyph, diag)
      if (cd == null) {
        ok = false
        return@at
      }
      // The timer is an inner-ring item with no entity target, so it is special-cased by id ahead of
      // the type dispatch (mirroring how the embed root special-cases `spell`/activation).
      if (cd.id == GlyphRegistry.TIMER.id) {
        compileDelay(child, cd, diag)?.let { steps += it } ?: run { ok = false }
        return@at
      }
      // The no_effect anchor is an inner-ring step with one polymorphic value input and no entity
      // target, so (like timer) it is special-cased ahead of the type dispatch.
      if (cd.id == GlyphRegistry.NO_EFFECT.id) {
        compileNoEffect(child, cd, diag)?.let { steps += it } ?: run { ok = false }
        return@at
      }
      // write_runic_tablet has the same shape (one held value-subtree, no target) but compiles to a
      // Step.Record so it counts as a real step (a record-only spell is valid); the write is a
      // submit-time directive (SpellSubmission), never reaching the runtime.
      if (cd.id == GlyphRegistry.WRITE_RUNIC_TABLET.id) {
        compileInputs(cd, child.args, diag)?.firstOrNull()?.let { steps += Step.Record(it) } ?: run { ok = false }
        return@at
      }
      // stagger wraps a child effect plus a period value — a mixed child set neither the effect nor
      // value dispatch handles, so (like timer) it is special-cased ahead of the type dispatch.
      if (cd.id == GlyphRegistry.STAGGER.id) {
        compileStagger(child, cd, diag)?.let { steps += it } ?: run { ok = false }
        return@at
      }
      // for_each is the same shape (one list child + effect-body children) — special-cased like
      // stagger ahead of the type dispatch.
      if (cd.id == GlyphRegistry.FOR_EACH.id) {
        compileForEach(child, cd, diag)?.let { steps += it } ?: run { ok = false }
        return@at
      }
      when (cd.type) {
        GlyphType.EFFECT ->
            compileEffect(child, cd, diag)?.let { (effect, period) ->
              steps += if (period != null) Step.Stagger(effect, period) else Step.Effect(effect)
            } ?: run { ok = false }
        GlyphType.TECHNICAL -> {
          diag.report(CompileError.UnexpectedChildType(node.glyph, child.glyph, cd.type))
          ok = false
        }
      }
    }

    // A spell needs at least one real effect; a body of only delays (or empty) is meaningless. A
    // stagger or for_each carries an effect body, so it counts.
    if (steps.none { it is Step.Effect || it is Step.Stagger || it is Step.Record || it is Step.ForEach }) {
      diag.report(CompileError.NoEffect)
      ok = false
    }
    // Classify bindings: a binding that reads `each` (directly, or transitively via another such
    // binding) is loop-local — memoized per for_each element, not whole-cast (docs/for-each.md §5).
    val bindings = diag.gambits.bindings.toMap()
    val loopLocal = loopLocalBindings(bindings)
    // A loop-local value is only meaningful per-iteration: referencing it outside a for_each body (or
    // in a for_each's *source*, evaluated before iteration) would memoize one element's value for the
    // whole cast — the latent bug. Forbid it; the per-element body is the only valid home.
    val outsideRefs = HashSet<BindingId>()
    for (e in outsideExprs(steps)) collectGambitIds(e, outsideRefs)
    if (outsideRefs.any { it in loopLocal }) {
      diag.report(CompileError.GambitReferencesEach)
      ok = false
    }
    // Tag each for_each with whether its body actually uses a loop-local binding — the runtime only
    // needs a per-element context copy then; otherwise it iterates in place (docs/for-each.md §4b). Run
    // unconditionally: an empty loopLocal means every loop tags false (the IR default is conservative).
    val tagged = steps.map { tagForEach(it, loopLocal) }
    // Bake each effect/hold step's functional (perCast) μ now, so the runtime charges it from a field
    // instead of re-walking the expr trees per effect per tick (docs/cast-performance.md §L1).
    val priced = tagged.map { priceStep(it, bindings) }
    return if (ok) CompiledSigil(priced, bindings, loopLocal) else null
  }

  // Recursively stamps the compile-time functional cost onto every effect/hold step (a for_each body
  // included). Pure over the IR + bindings — the live `× resist` and runtime magnitude stay
  // runtime-unknown (SpellMetrics.uncertainties names them). The for_each source/period and the stagger
  // period carry no per-tick functional charge in the runtime, so they are left unpriced here.
  private fun priceStep(step: Step, bindings: Map<BindingId, Expr>): Step =
      when (step) {
        is Step.Effect -> Step.Effect(priceEffect(step.effect, bindings))
        is Step.Stagger -> step.copy(body = priceEffect(step.body, bindings))
        is Step.ForEach -> step.copy(body = step.body.map { priceStep(it, bindings) })
        is Step.Hold -> step.copy(functionalCost = SpellMetrics.functionalCost(step.value, bindings))
        is Step.Delay,
        is Step.Record -> step
      }

  private fun priceEffect(e: CompiledEffect, bindings: Map<BindingId, Expr>): CompiledEffect =
      e.copy(functionalCost = SpellMetrics.effectFunctionalCost(e, bindings))

  // Sets [Step.ForEach.needsPerElementCtx] = "this body references a loop-local binding". Recurses into
  // a nested for_each body (none today — the body rejects nested loops — but future-proof + free).
  private fun tagForEach(step: Step, loopLocal: Set<BindingId>): Step =
      when (step) {
        is Step.ForEach -> {
          val refs = HashSet<BindingId>()
          for (b in step.body) when (b) {
            is Step.Effect -> {
              collectGambitIds(b.effect.target, refs)
              b.effect.args.forEach { collectGambitIds(it, refs) }
            }
            is Step.Hold -> collectGambitIds(b.value, refs)
            else -> {}
          }
          step.copy(
              needsPerElementCtx = refs.any { it in loopLocal },
              body = step.body.map { tagForEach(it, loopLocal) },
          )
        }
        else -> step
      }

  // ── for_each (explicit iteration) ────────────────────────────────────────────
  // `(for_each <list> [<period>] <effect>…)`: partitions children like compileStagger. The EFFECT
  // children are the body (each acting on `each`); `no_effect` is a body step (a loop-local `let`
  // anchor). The remaining value children are classified by type — the one `LIST_ENTITY` is the list
  // to iterate, an optional `NUMBER` is the stagger period (phase 2a). Phase 2b: a `delay` *between*
  // body steps (arbitrary mid-body time-spreading) is still rejected.
  private fun compileForEach(node: SigilNode, def: GlyphDef, diag: Diag): Step.ForEach? {
    val valueChildren = mutableListOf<SigilNode>()
    val body = mutableListOf<Step>()
    var ok = true

    for (child in node.args) {
      // HOLE / GAMBIT are always value slots → list or period (classified by type below).
      if (child.glyph == SigilNode.HOLE || child.glyph == SigilNode.GAMBIT) {
        valueChildren += child
        continue
      }
      val cd = diag.at(child) { lookup(child.glyph, diag) }
      if (cd == null) {
        ok = false
        continue
      }
      when (cd.type) {
        GlyphType.EFFECT ->
            diag.at(child) { compileEffect(child, cd, diag, allowStagger = false) }
                ?.let { body += Step.Effect(it.effect) } ?: run { ok = false }
        GlyphType.TECHNICAL -> {
          // A control-flow technical (timer/stagger/for_each) in the body is the deferred mid-body
          // time-spread case (2b). no_effect is a body step (Step.Hold) — the clean home for a
          // loop-local `let` anchor. Everything else (number/accessor/area/…) is a value child.
          if (cd.id == GlyphRegistry.TIMER.id ||
              cd.id == GlyphRegistry.STAGGER.id ||
              cd.id == GlyphRegistry.FOR_EACH.id) {
            diag.at(child) { diag.report(CompileError.ForEachBodyTimeSpread) }
            ok = false
          } else if (cd.id == GlyphRegistry.NO_EFFECT.id) {
            diag.at(child) { compileNoEffect(child, cd, diag) }?.let { body += it } ?: run { ok = false }
          } else {
            valueChildren += child
          }
        }
      }
    }

    // Classify the value children: a LIST_ENTITY or LIST_VEC3 is the list to iterate (entity loop vs
    // position loop — `each` is ⊤, so one body shape serves both); a NUMBER is the (optional) period.
    var source: Expr? = null
    var listCount = 0
    var period: Expr? = null
    var periodCount = 0
    for (v in valueChildren) {
      if (v.glyph == SigilNode.HOLE) {
        // An empty value slot — treat as the (missing) list so its slot badges MissingValue.
        listCount++
        if (source == null) source = compileExpr(v, ValueType.LIST_ENTITY, diag)
        continue
      }
      val e = diag.at(v) { inferExpr(v, diag) }
      if (e == null) {
        ok = false
      } else when (e.type) {
        ValueType.LIST_ENTITY,
        ValueType.LIST_VEC3 -> { listCount++; if (source == null) source = e }
        ValueType.NUMBER -> { periodCount++; if (period == null) period = e }
        else -> {
          diag.at(v) { diag.report(CompileError.TypeMismatch(v.glyph, ValueType.LIST_ENTITY, e.type)) }
          ok = false
        }
      }
    }

    if (listCount != 1) {
      diag.report(CompileError.ForEachNeedsList)
      ok = false
    }
    if (periodCount > 1) {
      diag.report(CompileError.WrongArity(def.id, 1, periodCount))
      ok = false
    }
    if (body.isEmpty()) {
      diag.report(CompileError.ForEachNeedsEffect)
      ok = false
    }
    if (!ok || source == null) return null
    return Step.ForEach(source, body, period)
  }

  // The bindings that read `each` directly, or transitively via another such binding — loop-local
  // (memoized per for_each element). A gambit cycle is already rejected (GambitCycle), so the DFS over
  // the binding graph terminates; the memo doubles as the visited guard.
  private fun loopLocalBindings(bindings: Map<BindingId, Expr>): Set<BindingId> {
    val memo = HashMap<BindingId, Boolean>()
    for (id in bindings.keys) bindingReadsEach(id, bindings, memo)
    return memo.filterValues { it }.keys
  }

  private fun bindingReadsEach(
      id: BindingId,
      bindings: Map<BindingId, Expr>,
      memo: HashMap<BindingId, Boolean>,
  ): Boolean {
    memo[id]?.let { return it }
    memo[id] = false // visited guard (acyclic, so the real value overwrites below)
    val r = bindings[id]?.let { exprReadsEach(it, bindings, memo) } ?: false
    memo[id] = r
    return r
  }

  // Whether [e] reads `each` — following a Gambit into its (transitively classified) binding.
  private fun exprReadsEach(
      e: Expr,
      bindings: Map<BindingId, Expr>,
      memo: HashMap<BindingId, Boolean>,
  ): Boolean {
    fun rec(x: Expr) = exprReadsEach(x, bindings, memo)
    return when (e) {
      is Expr.Targets ->
          e.kind == Expr.TargetKind.EACH ||
              e.radius?.let { rec(it) } == true ||
              e.center?.let { rec(it) } == true
      is Expr.Arith -> rec(e.lhs) || rec(e.rhs)
      is Expr.Compare -> rec(e.lhs) || rec(e.rhs)
      is Expr.If -> rec(e.cond) || rec(e.then) || rec(e.otherwise)
      is Expr.Read -> rec(e.subject)
      is Expr.Length -> rec(e.vector)
      is Expr.RayBlock -> rec(e.origin) || rec(e.direction)
      is Expr.RayFacing -> rec(e.origin) || rec(e.direction)
      is Expr.RayEntity -> rec(e.origin) || rec(e.direction)
      is Expr.Cube -> rec(e.cornerA) || rec(e.cornerB)
      is Expr.MakeVec3 -> rec(e.x) || rec(e.y) || rec(e.z)
      is Expr.SummonArrow -> rec(e.pos)
      is Expr.Gambit -> bindingReadsEach(e.id, bindings, memo)
      is Expr.Num,
      is Expr.Skip -> false
    }
  }

  // The exprs that run OUTSIDE per-element context: every step's exprs, except a for_each body (whose
  // exprs run per element). A for_each's *source* is outside — it is evaluated once at loop entry,
  // before `each` is bound. A loop-local binding referenced from here is the latent bug.
  private fun outsideExprs(steps: List<Step>): List<Expr> = buildList {
    for (s in steps) when (s) {
      is Step.Effect -> { add(s.effect.target); addAll(s.effect.args) }
      is Step.Hold -> add(s.value)
      is Step.Record -> add(s.value)
      is Step.Delay -> add(s.ticks)
      is Step.Stagger -> { add(s.period); add(s.body.target); addAll(s.body.args) }
      is Step.ForEach -> { add(s.source); s.period?.let { add(it) } } // body is INSIDE — not collected
    }
  }

  // Every BindingId referenced (as an Expr.Gambit) anywhere in [e]'s subtree.
  private fun collectGambitIds(e: Expr, into: MutableSet<BindingId>) {
    when (e) {
      is Expr.Gambit -> into += e.id
      is Expr.Targets -> { e.radius?.let { collectGambitIds(it, into) }; e.center?.let { collectGambitIds(it, into) } }
      is Expr.Arith -> { collectGambitIds(e.lhs, into); collectGambitIds(e.rhs, into) }
      is Expr.Compare -> { collectGambitIds(e.lhs, into); collectGambitIds(e.rhs, into) }
      is Expr.If -> { collectGambitIds(e.cond, into); collectGambitIds(e.then, into); collectGambitIds(e.otherwise, into) }
      is Expr.Read -> collectGambitIds(e.subject, into)
      is Expr.Length -> collectGambitIds(e.vector, into)
      is Expr.RayBlock -> { collectGambitIds(e.origin, into); collectGambitIds(e.direction, into) }
      is Expr.RayFacing -> { collectGambitIds(e.origin, into); collectGambitIds(e.direction, into) }
      is Expr.RayEntity -> { collectGambitIds(e.origin, into); collectGambitIds(e.direction, into) }
      is Expr.Cube -> { collectGambitIds(e.cornerA, into); collectGambitIds(e.cornerB, into) }
      is Expr.MakeVec3 -> { collectGambitIds(e.x, into); collectGambitIds(e.y, into); collectGambitIds(e.z, into) }
      is Expr.SummonArrow -> collectGambitIds(e.pos, into)
      is Expr.Num,
      is Expr.Skip -> {}
    }
  }

  // ── Delay (timer) ──────────────────────────────────────────────────────────
  // The timer's single NUMBER input slot is the tick count; it carries no entity target and applies
  // no effect — it only spaces the surrounding steps in time.
  private fun compileDelay(node: SigilNode, def: GlyphDef, diag: Diag): Step.Delay? {
    val inputs = compileInputs(def, node.args, diag) ?: return null
    val ticks = inputs.firstOrNull() ?: return null
    return Step.Delay(ticks)
  }

  // ── No-effect anchor ─────────────────────────────────────────────────────────
  // One polymorphic (ANY) input compiled to a held value; applies no behaviour. Used to put a value
  // (typically a gambit source) on the unconditional main path.
  private fun compileNoEffect(node: SigilNode, def: GlyphDef, diag: Diag): Step.Hold? {
    val inputs = compileInputs(def, node.args, diag) ?: return null
    val value = inputs.firstOrNull() ?: return null
    return Step.Hold(value)
  }

  // ── Stagger (time-spreading wrapper) ─────────────────────────────────────────
  // A mixed-child inner-ring step: exactly one EFFECT child is the body (compiled like any effect);
  // the remaining value children fill the `period` NUMBER slot. CONDITION children are rejected —
  // conditions belong on the body effect, not the wrapper. Mirrors compileEmbed's partition + count.
  private fun compileStagger(node: SigilNode, def: GlyphDef, diag: Diag): Step.Stagger? {
    var body: CompiledEffect? = null
    var bodyCount = 0
    val values = mutableListOf<SigilNode>()
    var ok = true

    for (child in node.args) {
      // HOLE / GAMBIT are always value slots → the period (resolved in compileInputs/compileExpr).
      if (child.glyph == SigilNode.HOLE || child.glyph == SigilNode.GAMBIT) {
        values += child
        continue
      }
      val cd = diag.at(child) { lookup(child.glyph, diag) }
      if (cd == null) {
        ok = false
        continue
      }
      when (cd.type) {
        GlyphType.EFFECT -> {
          bodyCount++
          diag.at(child) { compileEffect(child, cd, diag, allowStagger = false) }?.let {
            if (body == null) body = it.effect
          } ?: run { ok = false }
        }
        // A value child (number/accessor/…) for the period slot; a misplaced technical step gets a
        // "not a value expression" error downstream in compileInputs.
        GlyphType.TECHNICAL -> values += child
      }
    }

    // The wrapper text form carries exactly one value child — the period. (def.inputs describes the
    // nested editor form `stagger(values, period)`, so it is not consulted here.) The period is
    // validated even when the body is missing, so both badge.
    if (values.size != 1) {
      diag.report(CompileError.WrongArity(def.id, 1, values.size))
      ok = false
    }
    val period = values.firstOrNull()?.let { compileExpr(it, ValueType.NUMBER, diag) }
    if (bodyCount == 0) {
      diag.report(CompileError.StaggerNeedsEffect)
      ok = false
    }
    if (bodyCount > 1) {
      diag.report(CompileError.StaggerTooManyEffects)
      ok = false
    }
    if (!ok || body == null || period == null) return null
    return Step.Stagger(body, period)
  }

  // ── Embed (meta root) ──────────────────────────────────────────────────────
  // Wraps exactly one `spell` node and one activation glyph (when to fire).

  private fun compileEmbed(node: SigilNode, diag: Diag): Pair<CompiledSigil, EmbedInfo>? {
    var spellNode: SigilNode? = null
    var activation: Activation? = null
    var duplicateSpell = false
    var duplicateActivation = false
    var ok = true

    for (child in node.args) diag.at(child) {
      val cd = lookup(child.glyph, diag)
      if (cd == null) {
        ok = false
        return@at
      }
      when {
        cd.id == GlyphRegistry.SPELL.id ->
            if (spellNode == null) spellNode = child else duplicateSpell = true
        cd.returnKind == GlyphReturnKind.ACTIVATION -> {
          val a = Activation.fromGlyphId(cd.id)
          when {
            a == null -> {
              diag.report(CompileError.ScalarError("'${cd.id}' is not a known activation"))
              ok = false
            }
            activation == null -> activation = a
            else -> duplicateActivation = true
          }
        }
        else -> {
          diag.report(CompileError.UnexpectedChildType(node.glyph, child.glyph, cd.type))
          ok = false
        }
      }
    }

    if (duplicateSpell) {
      diag.report(CompileError.EmbedTooManyTargets)
      ok = false
    }
    if (duplicateActivation) {
      diag.report(CompileError.EmbedTooManyActivations)
      ok = false
    }
    if (spellNode == null) {
      diag.report(CompileError.EmbedNeedsTarget)
      ok = false
    }
    if (activation == null) {
      diag.report(CompileError.EmbedNeedsActivation)
      ok = false
    }
    if (!ok) return null

    val spell = spellNode!!
    val inner = diag.at(spell) { compileSpell(spell, diag) } ?: return null
    return inner to EmbedInfo(activation!!, spell)
  }

  // ── Effect ───────────────────────────────────────────────────────────────
  // Input slot 0 is the ENTITY target; the rest are the effect's value args.

  /** One compiled effect child plus, when its iterable slot held a `stagger(values, period)` node,
   * the lifted period — the nested surface form of [Step.Stagger] (stability-system G2). */
  private data class EffectStep(val effect: CompiledEffect, val staggerPeriod: Expr? = null)

  private fun compileEffect(
      node: SigilNode,
      def: GlyphDef,
      diag: Diag,
      allowStagger: Boolean = true,
  ): EffectStep? {
    val values = mutableListOf<SigilNode>()
    var ok = true

    for (child in node.args) {
      // Every child is a value (empty slot, gambit ref, or a real value glyph) — typed in compileInputs.
      if (child.glyph != SigilNode.HOLE && child.glyph != SigilNode.GAMBIT) {
        if (diag.at(child) { lookup(child.glyph, diag) } == null) {
          ok = false
          continue
        }
      }
      values += child
    }

    // The nested stagger form (G2 lift): `stagger(values, period)` drawn into an *iterable* slot
    // lifts out — its list child takes the slot (typed there by compileInputs) and the period turns
    // the whole step into a Step.Stagger. Anywhere else — a non-iterable slot, a wrapper-form body
    // (allowStagger = false), or deep in a value tree (inferExpr) — stagger is an error.
    var period: Expr? = null
    for (i in values.indices) {
      val v = values[i]
      if (fullId(v.glyph) != GlyphRegistry.STAGGER.id) continue
      diag.at(v) {
        val slot = def.inputs.getOrNull(i)
        if (!allowStagger || slot?.iterable != true || period != null) {
          diag.report(CompileError.StaggerBadSlot)
          ok = false
        } else if (v.args.size != 2) {
          diag.report(CompileError.WrongArity(v.glyph, 2, v.args.size))
          ok = false
        } else {
          period = compileExpr(v.args[1], ValueType.NUMBER, diag) ?: run { ok = false; null }
          values[i] = v.args[0] // the list child takes the slot
        }
      }
    }

    val inputs = compileInputs(def, values, diag)
    if (inputs == null) return null
    val target = inputs.firstOrNull() ?: return null // slot 0 is always the target by metadata
    return if (ok) EffectStep(CompiledEffect(def, target, inputs.drop(1), node.id), period) else null
  }

  // ── Input slots → typed exprs ─────────────────────────────────────────────
  // The positional value children must match def.inputs one-for-one (= argument source of truth).

  private fun compileInputs(def: GlyphDef, values: List<SigilNode>, diag: Diag): List<Expr>? {
    if (values.size != def.inputs.size) {
      diag.report(CompileError.WrongArity(def.id, def.inputs.size, values.size))
      return null
    }
    var ok = true
    val out = mutableListOf<Expr>()
    for ((i, slot) in def.inputs.withIndex()) compileExpr(
            values[i], slot.type, diag, iterable = slot.iterable)
        ?.let { out += it } ?: run { ok = false }
    return if (ok) out else null
  }

  // ── Value expressions (live-typed) ─────────────────────────────────────────

  // [iterable] slots additionally accept the list form of [expected] (`expected.asList`); the glyph
  // then maps over the list's elements (handled downstream by the runtime).
  private fun compileExpr(
      node: SigilNode,
      expected: ValueType,
      diag: Diag,
      iterable: Boolean = false
  ): Expr? =
      diag.at(node) {
        if (node.glyph == SigilNode.HOLE) {
          diag.report(CompileError.MissingValue(expected))
          return@at null
        }
        val expr = inferExpr(node, diag) ?: return@at null
        // ⊥ (continue) coerces to any expected type; ⊤ (ANY) is bidirectional — an ANY *slot* (no_effect)
        // accepts any value, and an ANY *value* (`each`, resolved by the consuming slot at runtime) fits
        // any slot. So a position loop's `break_block(each)` and an entity loop's `ignite(each)` both
        // type-check off the one `each` glyph (docs/for-each.md §6).
        val matches =
            expr.type == ValueType.NEVER ||
                expected == ValueType.ANY ||
                expr.type == ValueType.ANY ||
                expr.type == expected ||
                (iterable && expr.type == expected.asList)
        if (!matches) {
          diag.report(CompileError.TypeMismatch(node.glyph, expected, expr.type))
          return@at null
        }
        expr
      }

  private fun inferExpr(node: SigilNode, diag: Diag): Expr? {
    // A gambit reference leaf resolves to its binding's Expr.Gambit.
    if (node.glyph == SigilNode.GAMBIT) {
      val lbl = node.label
      if (lbl == null) {
        diag.report(CompileError.GambitUnbound)
        return null
      }
      // Forward reference: this leaf executes at or before its source, so the runtime's first-touch
      // memoization would compute the binding here instead of at the source. Reject (badge the leaf).
      val source = diag.gambits.sources[lbl]
      if (source != null) {
        val ref = diag.execOrder[node]
        val src = diag.execOrder[source]
        if (ref != null && src != null && ref <= src) {
          diag.report(CompileError.GambitForwardReference(lbl))
          return null
        }
      }
      return resolveLabel(lbl, diag)
    }
    // A labeled *source* node also lowers to a reference (the home use is per-reference too) — except
    // while we are compiling that very binding's body (label in inProgress), where it is the body.
    node.label?.let { lbl ->
      if (lbl !in diag.gambits.inProgress) return resolveLabel(lbl, diag)
    }

    val def = lookup(node.glyph, diag) ?: return null
    return when (def.id) {
      GlyphRegistry.NUMBER.id -> number(node, diag)
      GlyphRegistry.PLUS.id -> arith(node, Expr.Op.PLUS, diag)
      GlyphRegistry.MINUS.id -> arith(node, Expr.Op.MINUS, diag)
      GlyphRegistry.MUL.id -> arith(node, Expr.Op.MUL, diag)
      GlyphRegistry.DIV.id -> arith(node, Expr.Op.DIV, diag)
      GlyphRegistry.POW.id -> arith(node, Expr.Op.POW, diag)
      GlyphRegistry.LENGTH.id -> length(node, diag)
      GlyphRegistry.LT.id -> compare(node, Expr.CmpOp.LT, diag)
      GlyphRegistry.GT.id -> compare(node, Expr.CmpOp.GT, diag)
      GlyphRegistry.LE.id -> compare(node, Expr.CmpOp.LE, diag)
      GlyphRegistry.GE.id -> compare(node, Expr.CmpOp.GE, diag)
      GlyphRegistry.EQ.id -> compare(node, Expr.CmpOp.EQ, diag)
      GlyphRegistry.NEQ.id -> compare(node, Expr.CmpOp.NEQ, diag)
      GlyphRegistry.IF_ELSE.id -> ifElse(node, diag)
      GlyphRegistry.CONTINUE.id -> skip(node, diag)
      GlyphRegistry.BREAK.id -> skip(node, diag, abort = true)
      GlyphRegistry.GET_RAY_BLOCK.id -> rayBlock(node, diag)
      GlyphRegistry.GET_RAY_FACING.id -> rayFacing(node, diag)
      GlyphRegistry.GET_RAYCAST_ENTITY.id -> rayEntity(node, diag)
      GlyphRegistry.CUBE.id -> cube(node, diag)
      GlyphRegistry.MAKE_VEC3.id -> makeVec3(node, diag)
      GlyphRegistry.SUMMON_ENTITY_ARROW_NOGRAV.id -> summonArrow(node, diag, noGravity = true)
      GlyphRegistry.VEC_X.id -> constVec(node, 1.0, 0.0, 0.0, diag)
      GlyphRegistry.VEC_Y.id -> constVec(node, 0.0, 1.0, 0.0, diag)
      GlyphRegistry.VEC_Z.id -> constVec(node, 0.0, 0.0, 1.0, diag)
      GlyphRegistry.VEC_ONE.id -> constVec(node, 1.0, 1.0, 1.0, diag)
      GlyphRegistry.SELF.id -> targets(node, Expr.TargetKind.SELF, diag)
      GlyphRegistry.EACH.id -> targets(node, Expr.TargetKind.EACH, diag)
      GlyphRegistry.AREA.id -> area(node, diag)
      // A stagger reached as a plain value (deep in an expr tree) is misplaced — it only lifts from
      // an effect's iterable slot (compileEffect) or wraps a body in the (stagger period effect) form.
      GlyphRegistry.STAGGER.id -> {
        diag.report(CompileError.StaggerBadSlot)
        null
      }
      else ->
          when {
            isAccessor(def.id) -> accessor(node, def, diag)
            isDigitPart(def.id) -> {
              diag.report(
                  CompileError.ScalarError("'${def.id}' is only valid inside a number circle"))
              null
            }
            else -> {
              diag.report(CompileError.ScalarError("'${def.id}' is not a value expression"))
              null
            }
          }
    }
  }

  // Folds an ordered digit/sign/point sequence into one literal (3.0). Positional decimal: the glyph
  // order is the written order, so `(number val_1 val_3 val_5)` = 135.
  private fun number(node: SigilNode, diag: Diag): Expr? {
    val sb = StringBuilder()
    var digits = 0
    var dot = false
    var ok = true
    node.args.forEachIndexed { i, child ->
      if (child.args.isNotEmpty()) {
        diag.report(CompileError.WrongArity(child.glyph, 0, child.args.size))
        ok = false
        return@forEachIndexed
      }
      val cid = if (':' in child.glyph) child.glyph else "${Lethe.MOD_ID}:${child.glyph}"
      when {
        cid == SigilNode.HOLE -> {
          diag.report(CompileError.MissingValue(ValueType.NUMBER))
          ok = false
        }
        cid == GlyphRegistry.NEG.id ->
            if (i != 0) {
              diag.report(CompileError.ScalarError("a number's sign must be its first glyph"))
              ok = false
            } else sb.append('-')
        cid == GlyphRegistry.DOT.id ->
            if (dot) {
              diag.report(CompileError.ScalarError("a number has at most one decimal point"))
              ok = false
            } else {
              dot = true
              sb.append('.')
            }
        else -> {
          val d = digitOf(cid)
          if (d == null) {
            diag.report(CompileError.ScalarError("'${child.glyph}' is not a digit"))
            ok = false
          } else {
            sb.append(d)
            digits++
          }
        }
      }
    }
    if (digits == 0) {
      diag.report(CompileError.ScalarError("a number circle has no digits"))
      ok = false
    }
    if (digits > 12) {
      diag.report(CompileError.ScalarError("a number has at most 12 digits"))
      ok = false
    }
    if (!ok) return null
    val v =
        sb.toString().toDoubleOrNull()
            ?: run {
              diag.report(CompileError.ScalarError("'$sb' is not a valid number"))
              return null
            }
    return Expr.Num(v)
  }

  /** '0'..'9' for a `val_0`..`val_9` id, else null. */
  private fun digitOf(fullId: String): Char? =
      (0..9).firstOrNull { fullId == nid("val_$it") }?.digitToChar()

  private fun isDigitPart(fullId: String): Boolean =
      digitOf(fullId) != null || fullId == GlyphRegistry.NEG.id || fullId == GlyphRegistry.DOT.id

  // self/single take no args; their entity set is resolved at cast time.
  private fun targets(node: SigilNode, kind: Expr.TargetKind, diag: Diag): Expr? {
    if (node.args.isNotEmpty()) {
      diag.report(CompileError.WrongArity(node.glyph, 0, node.args.size))
      return null
    }
    return Expr.Targets(kind)
  }

  // area takes a NUMBER radius and a VEC3 center, resolving to the entities within radius of it.
  // Both args compile before bailing so empty slots badge independently.
  private fun area(node: SigilNode, diag: Diag): Expr? {
    if (node.args.size != 2) {
      diag.report(CompileError.WrongArity(node.glyph, 2, node.args.size))
      return null
    }
    val radius = compileExpr(node.args[0], ValueType.NUMBER, diag)
    val center = compileExpr(node.args[1], ValueType.VEC3, diag)
    if (radius == null || center == null) return null
    return Expr.Targets(Expr.TargetKind.AREA, radius, center)
  }

  // plus/minus combine two same-typed operands; mul scales a vec3 by a scalar OR dots two vec3s
  // (V·V→N); div scales a vec3 by a scalar; pow is scalar-only. Result type is inferred here (the
  // NUMBER slot metadata is for the editor's number-only palette, not binding).
  private fun arith(node: SigilNode, op: Expr.Op, diag: Diag): Expr? {
    if (node.args.size != 2) {
      diag.report(CompileError.WrongArity(node.glyph, 2, node.args.size))
      return null
    }
    // Each operand owns its own diagnostics so a bad sub-expression badges the operand, not the op.
    val a = diag.at(node.args[0]) { inferExpr(node.args[0], diag) } ?: return null
    val b = diag.at(node.args[1]) { inferExpr(node.args[1], diag) } ?: return null
    val type = arithType(node.glyph, op, a.type, b.type, diag) ?: return null
    return Expr.Arith(op, a, b, type)
  }

  private fun arithType(
      glyph: String,
      op: Expr.Op,
      a: ValueType,
      b: ValueType,
      diag: Diag,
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
                a == V && b == V -> N // dot product
                else -> null
              }
          Expr.Op.DIV ->
              when {
                a == N && b == N -> N
                a == V && b == N -> V
                else -> null
              }
          Expr.Op.POW ->
              when {
                a == N && b == N -> N
                else -> null
              }
        }
    if (result == null)
        diag.report(CompileError.ScalarError("'$glyph' cannot combine operands $a and $b"))
    return result
  }

  // lt/gt/le/ge/eq/neq: two NUMBER operands → BOOL (NUMBER-only for v1). Both operands compile before
  // bailing so each slot badges independently.
  private fun compare(node: SigilNode, op: Expr.CmpOp, diag: Diag): Expr? {
    if (node.args.size != 2) {
      diag.report(CompileError.WrongArity(node.glyph, 2, node.args.size))
      return null
    }
    val a = compileExpr(node.args[0], ValueType.NUMBER, diag)
    val b = compileExpr(node.args[1], ValueType.NUMBER, diag)
    if (a == null || b == null) return null
    return Expr.Compare(op, a, b)
  }

  // if_else(condition: BOOL, then: T, otherwise: T) → T. Polymorphic like arith: T is inferred from
  // the `then` branch and `otherwise` is required to match (decision D). All three slots compile so
  // each badges independently.
  private fun ifElse(node: SigilNode, diag: Diag): Expr? {
    if (node.args.size != 3) {
      diag.report(CompileError.WrongArity(node.glyph, 3, node.args.size))
      return null
    }
    val cond = compileExpr(node.args[0], ValueType.BOOL, diag)
    val then = diag.at(node.args[1]) { inferExpr(node.args[1], diag) }
    val otherwise = diag.at(node.args[2]) { inferExpr(node.args[2], diag) }
    if (cond == null || then == null || otherwise == null) return null
    // ⊥ (continue) in a branch is absorbed: the result type is the other branch (or ⊥ if both skip).
    val resultType = if (then.type == ValueType.NEVER) otherwise.type else then.type
    val typesClash =
        then.type != ValueType.NEVER && otherwise.type != ValueType.NEVER && then.type != otherwise.type
    if (typesClash) {
      diag.at(node.args[2]) {
        diag.report(CompileError.TypeMismatch(node.args[2].glyph, then.type, otherwise.type))
      }
      return null
    }
    return Expr.If(cond, then, otherwise, resultType)
  }

  // continue/break: bottom-typed (⊥) arity-0 sentinels. Carry no value — reaching one at cast aborts
  // either the enclosing effect (continue) or the whole cast (break, abort = true). Coerce to any
  // expected type (see compileExpr / ifElse).
  private fun skip(node: SigilNode, diag: Diag, abort: Boolean = false): Expr? {
    if (node.args.isNotEmpty()) {
      diag.report(CompileError.WrongArity(node.glyph, 0, node.args.size))
      return null
    }
    return Expr.Skip(abort)
  }

  // length(vector: VEC3) → NUMBER. The single arg compiles as VEC3.
  private fun length(node: SigilNode, diag: Diag): Expr? {
    if (node.args.size != 1) {
      diag.report(CompileError.WrongArity(node.glyph, 1, node.args.size))
      return null
    }
    val vector = compileExpr(node.args[0], ValueType.VEC3, diag) ?: return null
    return Expr.Length(vector)
  }

  // ray_block(origin: VEC3, direction: VEC3) → VEC3. Both args compile before bailing so two empty
  // slots badge independently.
  private fun rayBlock(node: SigilNode, diag: Diag): Expr? {
    if (node.args.size != 2) {
      diag.report(CompileError.WrongArity(node.glyph, 2, node.args.size))
      return null
    }
    val origin = compileExpr(node.args[0], ValueType.VEC3, diag)
    val direction = compileExpr(node.args[1], ValueType.VEC3, diag)
    if (origin == null || direction == null) return null
    return Expr.RayBlock(origin, direction)
  }

  // ray_entity(origin: VEC3, direction: VEC3) → ENTITY (first living entity hit). Mirrors rayBlock.
  private fun rayEntity(node: SigilNode, diag: Diag): Expr? {
    if (node.args.size != 2) {
      diag.report(CompileError.WrongArity(node.glyph, 2, node.args.size))
      return null
    }
    val origin = compileExpr(node.args[0], ValueType.VEC3, diag)
    val direction = compileExpr(node.args[1], ValueType.VEC3, diag)
    if (origin == null || direction == null) return null
    return Expr.RayEntity(origin, direction)
  }

  // cube(corner_a: VEC3, corner_b: VEC3) → LIST_VEC3 (every block position in the box). Mirrors
  // rayBlock; both corners compile before bailing so empty slots badge independently.
  private fun cube(node: SigilNode, diag: Diag): Expr? {
    if (node.args.size != 2) {
      diag.report(CompileError.WrongArity(node.glyph, 2, node.args.size))
      return null
    }
    val cornerA = compileExpr(node.args[0], ValueType.VEC3, diag)
    val cornerB = compileExpr(node.args[1], ValueType.VEC3, diag)
    if (cornerA == null || cornerB == null) return null
    return Expr.Cube(cornerA, cornerB)
  }

  // summon_entity_arrow_nograv(position: VEC3) → ENTITY. Spawns the arrow at cast and yields the
  // handle; the runtime owns the side effect (see SigilRuntime.spawnArrow).
  private fun summonArrow(node: SigilNode, diag: Diag, noGravity: Boolean): Expr? {
    if (node.args.size != 1) {
      diag.report(CompileError.WrongArity(node.glyph, 1, node.args.size))
      return null
    }
    val pos = compileExpr(node.args[0], ValueType.VEC3, diag) ?: return null
    return Expr.SummonArrow(pos, noGravity)
  }

  // ray_facing(origin: VEC3, direction: VEC3) → VEC3 (hit block's face normal). Mirrors rayBlock.
  private fun rayFacing(node: SigilNode, diag: Diag): Expr? {
    if (node.args.size != 2) {
      diag.report(CompileError.WrongArity(node.glyph, 2, node.args.size))
      return null
    }
    val origin = compileExpr(node.args[0], ValueType.VEC3, diag)
    val direction = compileExpr(node.args[1], ValueType.VEC3, diag)
    if (origin == null || direction == null) return null
    return Expr.RayFacing(origin, direction)
  }

  // make_vec3(x, y, z: NUMBER) → VEC3. All three args compile before bailing so empty slots badge
  // independently.
  private fun makeVec3(node: SigilNode, diag: Diag): Expr? {
    if (node.args.size != 3) {
      diag.report(CompileError.WrongArity(node.glyph, 3, node.args.size))
      return null
    }
    val x = compileExpr(node.args[0], ValueType.NUMBER, diag)
    val y = compileExpr(node.args[1], ValueType.NUMBER, diag)
    val z = compileExpr(node.args[2], ValueType.NUMBER, diag)
    if (x == null || y == null || z == null) return null
    return Expr.MakeVec3(x, y, z)
  }

  // A 0-arity constant vector glyph (vec_x/y/z/one): lowers to make_vec3 of literal components.
  private fun constVec(node: SigilNode, x: Double, y: Double, z: Double, diag: Diag): Expr? {
    if (node.args.isNotEmpty()) {
      diag.report(CompileError.WrongArity(node.glyph, 0, node.args.size))
      return null
    }
    return Expr.MakeVec3(Expr.Num(x), Expr.Num(y), Expr.Num(z))
  }

  // The accessor glyphs: a head reading one property of an entity. Their sole arg is that ENTITY.
  private fun isAccessor(id: String): Boolean =
      id in
          setOf(
              GlyphRegistry.GET_ENTITY_FEET.id,
              GlyphRegistry.GET_ENTITY_EYES.id,
              GlyphRegistry.GET_ENTITY_VIEW_DIRECTION.id,
              GlyphRegistry.GET_ENTITY_VELOCITY.id,
              GlyphRegistry.GET_ENTITY_HEALTH.id,
              GlyphRegistry.GET_ENTITY_MAX_HEALTH.id,
          )

  // Accessor head (coords/health/…) carries the read type; its single arg is the entity read from.
  private fun accessor(node: SigilNode, def: GlyphDef, diag: Diag): Expr? {
    if (node.args.size != 1) {
      diag.report(CompileError.WrongArity(node.glyph, 1, node.args.size))
      return null
    }
    // The subject is any ENTITY expr (self, or get_raycast_entity(...)). It owns its own diagnostics
    // (compileExpr badges the triangle, not the head) and the runtime reads its first entity.
    val subject = compileExpr(node.args[0], ValueType.ENTITY, diag) ?: return null
    val property =
        when (def.id) {
          GlyphRegistry.GET_ENTITY_FEET.id -> Expr.Property.COORDS
          GlyphRegistry.GET_ENTITY_EYES.id -> Expr.Property.EYES
          GlyphRegistry.GET_ENTITY_VIEW_DIRECTION.id -> Expr.Property.VIEW_DIRECTION
          GlyphRegistry.GET_ENTITY_VELOCITY.id -> Expr.Property.VELOCITY
          GlyphRegistry.GET_ENTITY_HEALTH.id -> Expr.Property.HEALTH
          GlyphRegistry.GET_ENTITY_MAX_HEALTH.id -> Expr.Property.MAX_HEALTH
          else -> {
            diag.report(CompileError.ScalarError("'${def.id}' is not a known accessor"))
            return null
          }
        }
    return Expr.Read(property, subject, def.returns)
  }

  // ── Gambit (value reuse) ───────────────────────────────────────────────────

  // Pre-order index = runtime evaluation order: a node is reached before everything in its subtree,
  // and slot 0 (an effect's target) before later slots (its magnitude args) — matching how the runtime
  // walks steps → target → args. A lower index means "computed earlier", so source < reference is the
  // legal-ordering test. (Conditions are checked just before an effect's target; their fine-grained
  // order is approximated by authored slot position — irrelevant unless a source lives in a condition.)
  private fun assignExecOrder(node: SigilNode, out: IdentityHashMap<SigilNode, Int>) {
    out[node] = out.size
    node.args.forEach { assignExecOrder(it, out) }
  }

  // Pre-pass: record every binding source (a labeled node that is not a reference leaf) and whether
  // it sits inside an if_else branch. References are not sources, so we don't descend into a leaf.
  private fun collectGambits(node: SigilNode, diag: Diag, underBranch: Boolean) {
    if (node.glyph == SigilNode.GAMBIT) return
    node.label?.let { lbl ->
      if (diag.gambits.sources.containsKey(lbl))
          diag.at(node) { diag.report(CompileError.GambitDuplicate(lbl)) }
      else {
        diag.gambits.sources[lbl] = node
        if (underBranch) diag.gambits.inBranch += lbl
      }
    }
    // if_else lowers to (if_else cond then else): arg0 is unconditional, args 1/2 are the branches.
    if (fullId(node.glyph) == GlyphRegistry.IF_ELSE.id && node.args.size == 3) {
      collectGambits(node.args[0], diag, underBranch)
      collectGambits(node.args[1], diag, underBranch = true)
      collectGambits(node.args[2], diag, underBranch = true)
    } else {
      node.args.forEach { collectGambits(it, diag, underBranch) }
    }
  }

  // Compiles a binding once (memoized in resolved) and returns the shared Expr.Gambit reference.
  // Cycles, dangling labels, and in-branch sources each report and yield null.
  private fun resolveLabel(label: Int, diag: Diag): Expr.Gambit? {
    val g = diag.gambits
    g.resolved[label]?.let {
      return it
    }
    if (label in g.inProgress) {
      diag.report(CompileError.GambitCycle(label))
      return null
    }
    val source = g.sources[label]
    if (source == null) {
      diag.report(CompileError.GambitDangling(label))
      return null
    }
    if (label in g.inBranch) {
      diag.at(source) { diag.report(CompileError.GambitSourceInBranch(label)) }
      return null
    }
    g.inProgress += label
    val expr = diag.at(source) { inferExpr(source, diag) } // inProgress flag = "compile the body"
    g.inProgress -= label
    if (expr == null) return null
    val id = g.newId()
    g.bindings[id] = expr
    return Expr.Gambit(id, expr.type).also { g.resolved[label] = it }
  }

  private fun fullId(id: String) = if (':' in id) id else "${Lethe.MOD_ID}:$id"

  // Namespaced id for a computed glyph-name family (e.g. the val_0..val_9 digits). Single named
  // glyphs use the typed `GlyphRegistry.X.id` instead — keep this only for generated families.
  private fun nid(name: String) = "${Lethe.MOD_ID}:$name"

  // ── Registry lookup (accepts bare names without namespace) ───────────────

  private fun lookup(id: String, diag: Diag): GlyphDef? {
    val fullId = if (':' in id) id else "${Lethe.MOD_ID}:$id"
    // A hole reaching any non-value position (accessor subject, activation, arith operand) is a
    // generic "incomplete"; value slots get the typed message earlier in compileExpr.
    if (fullId == SigilNode.HOLE) {
      diag.report(CompileError.MissingValue(null))
      return null
    }
    return GlyphRegistry.getById(fullId)
        ?: run {
          diag.report(CompileError.UnknownGlyph(id))
          null
        }
  }
}
