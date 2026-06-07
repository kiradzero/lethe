package com.dzero.lethe.spell.editor

import com.dzero.lethe.spell.compiler.CompileError
import com.dzero.lethe.spell.compiler.CompiledSigil
import com.dzero.lethe.spell.compiler.SigilCompiler
import com.dzero.lethe.spell.ir.SigilNode
import java.util.Collections
import java.util.IdentityHashMap

/**
 * Live validation of the editor tree (M5.3.5, docs/spell-editor.md §5).
 *
 * Inline-marker data ([emptySlots], [missingSubjects]) is read straight off the model — the editor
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
    val missingSubjects: Set<Node>,
    val errors: List<CompileError>,
    val errorsByOrigin: Map<EditorOrigin, List<CompileError>>,
    val unanchoredErrors: List<CompileError>,
    val ready: Boolean,
    // The compiled sigil when the lenient tree compiles cleanly (ready), else null. Surfaced so the
    // editor can run SpellMetrics on the live spell without a second compile pass.
    val sigil: CompiledSigil?,
)

fun RootNode.validate(): EditorDiagnostics {
  val empties: MutableSet<Slot> = Collections.newSetFromMap(IdentityHashMap())
  val subjects: MutableSet<Node> = Collections.newSetFromMap(IdentityHashMap())

  walk(this) { node ->
    node.slots().forEach { if (!it.filled) empties += it }
    if (node.needsSubject && node.triangle == null) subjects += node
  }

  val lowered = toValidationNodeTraced()
  val errorOrigins = IdentityHashMap<CompileError, SigilNode>()
  val result = SigilCompiler.compile(lowered.root, errorOrigins)
  val errors = (result as? SigilCompiler.Result.Err)?.errors ?: emptyList()

  // A condition *token* (comparator/operator/digit) is drawn as a compact ring glyph inside the
  // ConditionNode, not on the mandala, so its origin has no canvas anchor — a typed error there would
  // light the header/toggle but never badge the graph. Map each token back to its ConditionNode (which IS
  // laid out) so those errors re-anchor onto it. (Operand children — length/plus inputs — ARE laid out,
  // so they are deliberately NOT redirected; their errors badge themselves.)
  val condOwner = IdentityHashMap<Node, ConditionNode>()
  walk(this) { node ->
    if (node is ConditionNode) node.tokens.forEach { registerConditionToken(it, node, condOwner) }
  }

  val byOrigin = LinkedHashMap<EditorOrigin, MutableList<CompileError>>()
  val unanchored = mutableListOf<CompileError>()
  for (e in errors) {
    val origin = errorOrigins[e]?.let { lowered.origin[it] }?.let { redirectConditionOrigin(it, condOwner) }
    if (origin != null) byOrigin.getOrPut(origin) { mutableListOf() } += e else unanchored += e
  }

  // Type-2: a malformed condition lowers to a hole → a `MissingValue` the overlay filters ("a ghost
  // already shows it"), but the condition ring has no ghost. Badge the ConditionNode directly with a
  // non-filtered ScalarError so the mistake is visible (and the spell isn't ready).
  val extraErrors = mutableListOf<CompileError>()
  walk(this) { node ->
    if (node is ConditionNode)
        conditionStructureError(node)?.let {
          val e = CompileError.ScalarError(it)
          byOrigin.getOrPut(EditorOrigin.OfNode(node)) { mutableListOf() } += e
          extraErrors += e
        }
  }

  return EditorDiagnostics(
      empties,
      subjects,
      errors + extraErrors,
      byOrigin,
      unanchored,
      result is SigilCompiler.Result.Ok && extraErrors.isEmpty(),
      (result as? SigilCompiler.Result.Ok)?.sigil)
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
        is EditorOrigin.OfSubject -> origin.owner
        else -> return origin
      }
  return condOwner[node]?.let { EditorOrigin.OfNode(it) } ?: origin
}

private fun walk(node: Node, visit: (Node) -> Unit) {
  visit(node)
  node.slots().forEach { slot -> slot.child?.let { walk(it, visit) } }
}
