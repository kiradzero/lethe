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
    slotsOf(node).forEach { if (!it.filled) empties += it }
    if (node.needsSubject && node.triangle == null) subjects += node
  }

  val lowered = toValidationNodeTraced()
  val errorOrigins = IdentityHashMap<CompileError, SigilNode>()
  val result = SigilCompiler.compile(lowered.root, errorOrigins)
  val errors = (result as? SigilCompiler.Result.Err)?.errors ?: emptyList()

  val byOrigin = LinkedHashMap<EditorOrigin, MutableList<CompileError>>()
  val unanchored = mutableListOf<CompileError>()
  for (e in errors) {
    val origin = errorOrigins[e]?.let { lowered.origin[it] }
    if (origin != null) byOrigin.getOrPut(origin) { mutableListOf() } += e else unanchored += e
  }

  return EditorDiagnostics(
      empties,
      subjects,
      errors,
      byOrigin,
      unanchored,
      result is SigilCompiler.Result.Ok,
      (result as? SigilCompiler.Result.Ok)?.sigil)
}

/**
 * Input slots a node owns: root → every effect's inputs (target slot 0 included); regular → its
 * head's inputs.
 */
private fun slotsOf(node: Node): List<Slot> =
    if (node is RootNode) node.glyphs.flatMap { it.inputs } else node.head?.inputs ?: emptyList()

private fun walk(node: Node, visit: (Node) -> Unit) {
  visit(node)
  slotsOf(node).forEach { slot -> slot.child?.let { walk(it, visit) } }
}
