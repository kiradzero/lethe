package com.dzero.lethe.spell.editor

import com.dzero.lethe.spell.compiler.CompileError
import com.dzero.lethe.spell.compiler.CompiledSigil
import com.dzero.lethe.spell.compiler.SigilCompiler
import com.dzero.lethe.spell.compiler.Step
import com.dzero.lethe.spell.glyph.GlyphForm
import com.dzero.lethe.spell.glyph.GlyphForms
import com.dzero.lethe.spell.ir.SigilNode
import java.util.Collections
import java.util.IdentityHashMap

/**
 * Live validation of the editor tree (M5.3.5, docs/spell-editor.md §5).
 *
 * Inline-marker data ([emptySlots]) is read straight off the model — the editor
 * knows its own holes by identity. [errors] and [ready] come from the reused compiler: the tree is
 * lowered leniently (holes for empties) then compiled, so structural incompleteness *and* type
 * errors (including polymorphic arithmetic, where `slot.type` is not authoritative) flow through
 * one authoritative pass.
 *
 * [errorsByOrigin] pins each compiler error onto the editor element it came from (per-node errors,
 * #4), composed from the two identity maps: error→[SigilNode] (compiler) and [SigilNode]→
 * [EditorOrigin] (lowering). [unanchoredErrors] holds any that didn't resolve (defensive; expected
 * empty). [errors] remains the full flat list = ∑ errorsByOrigin + unanchoredErrors.
 */
class EditorDiagnostics(
    val emptySlots: Set<Slot>,
    val errors: List<CompileError>,
    val errorsByOrigin: Map<EditorOrigin, List<CompileError>>,
    val unanchoredErrors: List<CompileError>,
    val ready: Boolean,
    // The compiled sigil when the lenient tree compiles cleanly (ready), else null. Surfaced so the
    // editor can run SpellMetrics on the live spell without a second compile pass.
    val sigil: CompiledSigil?,
)

fun RootNode.validate(): EditorDiagnostics {
  val empties = collectEmpties(this)
  val lowered = toValidationNodeTraced()
  val errorOrigins = IdentityHashMap<CompileError, SigilNode>()
  val result = SigilCompiler.compile(lowered.root, errorOrigins)
  val baseErrors = (result as? SigilCompiler.Result.Err)?.errors ?: emptyList()
  val mapped = mapErrors(this, lowered, baseErrors, errorOrigins)
  return EditorDiagnostics(
      empties,
      mapped.errors,
      mapped.byOrigin,
      mapped.unanchored,
      result is SigilCompiler.Result.Ok && !mapped.hasStructuralExtras,
      (result as? SigilCompiler.Result.Ok)?.sigil)
}

/**
 * Live validation of a **macro body** (subtask 2b): lower the body on its own, type-check it as a
 * value/list expression ([SigilCompiler.compileValue]), and map the errors onto its nodes exactly as
 * for a spell. The macro shows ξ only, so on success the typed body is wrapped as a [Step.Hold] in a
 * synthetic [CompiledSigil] — the existing ξ_struct pipeline then counts the body for free.
 */
fun MacroRoot.validateMacro(others: List<Pair<String, GlyphForm>> = emptyList()): EditorDiagnostics {
  val empties = collectEmpties(this)
  val lowered = bodyToValidationNodeTraced()
  val errorOrigins = IdentityHashMap<CompileError, SigilNode>()
  val result = SigilCompiler.compileValue(lowered.root, errorOrigins)
  val baseErrors = (result as? SigilCompiler.ValueResult.Err)?.errors ?: emptyList()
  val mapped = mapErrors(this, lowered, baseErrors, errorOrigins)
  val sigil =
      (result as? SigilCompiler.ValueResult.Ok)?.let {
        CompiledSigil(listOf(Step.Hold(it.expr)), emptyList(), it.bindings)
      }

  // Form check (figure-based, the cast-time recognizer): the macro needs a drawn form, and one that
  // doesn't already match an existing glyph. Surfaced as a normal root-anchored error → ErrorOverlay
  // badge + the tree "!" + blocks Save (ready=false). Mod glyphs take priority; a collision with one of
  // the player's [others] macros reuses the same error with that macro's name as the label.
  val formError =
      when (val f = form) {
        null -> CompileError.MacroNoForm
        else ->
            GlyphForms.match(f)?.let { CompileError.MacroFormTaken(it.substringAfterLast(':')) }
                ?: others.firstOrNull { it.second.matches(f) }?.let { CompileError.MacroFormTaken(it.first) }
      }
  val byOrigin =
      if (formError == null) mapped.byOrigin
      else mapped.byOrigin + (EditorOrigin.OfRoot to
          ((mapped.byOrigin[EditorOrigin.OfRoot] ?: emptyList()) + formError))

  return EditorDiagnostics(
      empties,
      mapped.errors + listOfNotNull(formError),
      byOrigin,
      mapped.unanchored,
      result is SigilCompiler.ValueResult.Ok && !mapped.hasStructuralExtras && formError == null,
      sigil)
}

/** Every empty (unfilled) [Slot] reachable from [root] — the inline ghost markers. */
private fun collectEmpties(root: Node): MutableSet<Slot> {
  val empties: MutableSet<Slot> = Collections.newSetFromMap(IdentityHashMap())
  walk(root) { node -> node.slots().forEach { if (!it.filled) empties += it } }
  return empties
}

private class MappedErrors(
    val errors: List<CompileError>,
    val byOrigin: Map<EditorOrigin, List<CompileError>>,
    val unanchored: List<CompileError>,
    val hasStructuralExtras: Boolean,
)

/**
 * Pin each compiler error onto the editor element it came from (#4), shared by spell + macro validation.
 * A condition *token* (comparator/operator/digit) is drawn as a compact ring glyph inside the
 * ConditionNode, not on the mandala, so its origin has no canvas anchor — a typed error there would
 * light the header/toggle but never badge the graph. Map each token back to its ConditionNode (which IS
 * laid out) so those errors re-anchor onto it. (Operand children — length/plus inputs — ARE laid out, so
 * they are deliberately NOT redirected; their errors badge themselves.) Then add the non-filtered
 * condition-structure extras (a malformed condition has no ghost, so it would otherwise show nothing).
 */
private fun mapErrors(
    root: Node,
    lowered: LoweredForValidation,
    baseErrors: List<CompileError>,
    errorOrigins: IdentityHashMap<CompileError, SigilNode>,
): MappedErrors {
  val condOwner = IdentityHashMap<Node, ConditionNode>()
  walk(root) { node ->
    if (node is ConditionNode) node.tokens.forEach { registerConditionToken(it, node, condOwner) }
  }

  val byOrigin = LinkedHashMap<EditorOrigin, MutableList<CompileError>>()
  val unanchored = mutableListOf<CompileError>()
  for (e in baseErrors) {
    val origin = errorOrigins[e]?.let { lowered.origin[it] }?.let { redirectConditionOrigin(it, condOwner) }
    if (origin != null) byOrigin.getOrPut(origin) { mutableListOf() } += e else unanchored += e
  }

  val extraErrors = mutableListOf<CompileError>()
  walk(root) { node ->
    if (node is ConditionNode)
        conditionStructureError(node)?.let {
          val e = CompileError.ScalarError(it)
          byOrigin.getOrPut(EditorOrigin.OfNode(node)) { mutableListOf() } += e
          extraErrors += e
        }
  }

  return MappedErrors(baseErrors + extraErrors, byOrigin, unanchored, extraErrors.isNotEmpty())
}

/** Register only the bare ring [token] as owned by [owner]. A token (a comparator/operator/digit ring
 *  glyph) has no canvas anchor, so its errors redirect onto the ConditionNode — but its compound-operand
 *  children (length/plus inputs) are laid-out mandala nodes now, so their errors badge themselves. */
private fun registerConditionToken(token: Node, owner: ConditionNode, map: IdentityHashMap<Node, ConditionNode>) {
  map[token] = owner
}

/** If [origin]'s node lives inside a condition subtree, re-anchor it onto the enclosing ConditionNode. */
private fun redirectConditionOrigin(origin: EditorOrigin, condOwner: Map<Node, ConditionNode>): EditorOrigin {
  val node =
      when (origin) {
        is EditorOrigin.OfNode -> origin.node
        else -> return origin
      }
  return condOwner[node]?.let { EditorOrigin.OfNode(it) } ?: origin
}

private fun walk(node: Node, visit: (Node) -> Unit) {
  visit(node)
  node.slots().forEach { slot -> slot.child?.let { walk(it, visit) } }
}
