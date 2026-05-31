package com.dzero.lethe.spell.editor

import com.dzero.lethe.spell.compiler.CompileError
import com.dzero.lethe.spell.compiler.SigilCompiler
import java.util.Collections
import java.util.IdentityHashMap

/**
 * Live validation of the editor tree (M5.3.5, docs/spell-editor.md §5).
 *
 * Inline-marker data ([emptySlots], [missingSubjects]) is read straight off the model — the editor knows
 * its own holes by identity. [errors] and [ready] come from the reused compiler: the tree is lowered
 * leniently (holes for empties) then compiled, so structural incompleteness *and* type errors (including
 * polymorphic arithmetic, where `slot.type` is not authoritative) flow through one authoritative pass.
 */
class EditorDiagnostics(
    val emptySlots: Set<Slot>,
    val missingSubjects: Set<Node>,
    val errors: List<CompileError>,
    val ready: Boolean,
)

fun RootNode.validate(): EditorDiagnostics {
    val empties: MutableSet<Slot> = Collections.newSetFromMap(IdentityHashMap())
    val subjects: MutableSet<Node> = Collections.newSetFromMap(IdentityHashMap())

    walk(this) { node ->
        slotsOf(node).forEach { if (!it.filled) empties += it }
        if (node.needsSubject && node.triangle == null) subjects += node
    }

    val result = SigilCompiler.compile(toValidationNode())
    val errors = (result as? SigilCompiler.Result.Err)?.errors ?: emptyList()
    return EditorDiagnostics(empties, subjects, errors, result is SigilCompiler.Result.Ok)
}

/** Input slots a node owns: root → triangle radius + every effect's inputs; regular → its head's inputs. */
private fun slotsOf(node: Node): List<Slot> =
    if (node is RootNode) (node.triangle?.inputs ?: emptyList()) + node.glyphs.flatMap { it.inputs }
    else node.head?.inputs ?: emptyList()

private fun walk(node: Node, visit: (Node) -> Unit) {
    visit(node)
    slotsOf(node).forEach { slot -> slot.child?.let { walk(it, visit) } }
}
