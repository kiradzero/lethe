package com.dzero.lethe.spell.compiler

import com.dzero.lethe.spell.ir.SigilNode
import java.util.IdentityHashMap

/**
 * The compiler's diagnostics sink. Collects [CompileError]s and, when [origins] is supplied,
 * records which [SigilNode] each error concerns so the editor can pin it onto the originating node
 * (per-node errors, redesign #4). The node is the **nearest enclosing** one: [at] pushes a node for
 * the duration of a recursion, and [report] tags against the top of that stack, so a deeper node
 * (e.g. a bad operand) wins over its parent.
 *
 * Glyph ids are not unique, so identity is the only reliable key — hence [origins] is an
 * [IdentityHashMap] keyed by the [CompileError] instance (each `report` adds a fresh one). When
 * `origins` is null (the `/cast` path) tagging is skipped entirely, so there is no overhead and no
 * behaviour change.
 */
class Diag(private val origins: IdentityHashMap<CompileError, SigilNode>? = null) {
  val errors: MutableList<CompileError> = mutableListOf()
  private val stack = ArrayDeque<SigilNode>()

  /** Gambit (value-reuse) resolution state for this compile; empty when the spell has no labels. */
  val gambits: GambitScope = GambitScope()

  /**
   * Execution-order index per node (pre-order: step order, and within a step target before args),
   * set once before lowering. Used to reject a gambit referenced before its source runs
   * ([CompileError.GambitForwardReference]). Empty until [SigilCompiler] populates it.
   */
  val execOrder: IdentityHashMap<SigilNode, Int> = IdentityHashMap()

  fun report(error: CompileError) {
    errors += error
    if (origins != null) stack.lastOrNull()?.let { origins[error] = it }
  }

  /** Run [block] with [node] as the current enclosing node for any errors it reports. */
  inline fun <R> at(node: SigilNode, block: () -> R): R {
    push(node)
    try {
      return block()
    } finally {
      pop()
    }
  }

  // public for the inline [at]; not meant for direct use.
  fun push(node: SigilNode) = stack.addLast(node)

  fun pop() {
    stack.removeLast()
  }
}

/**
 * Compile-time Gambit (value-reuse) state. SigilNode [label][SigilNode.label]s name shared subtrees
 * (Option A — in-tree DAG spine); resolution turns every label occurrence (the home use and each
 * `gambit` reference leaf) into one [Expr.Gambit] and accumulates the [bindings] table the
 * [CompiledSigil] carries. [BindingId]s are assigned lazily in first-resolution order.
 */
class GambitScope {
  /** label → its binding *source* subtree (a real glyph node, not a reference leaf). */
  val sources: MutableMap<Int, SigilNode> = HashMap()

  /** labels whose source sits inside an `if_else` branch (illegal — must be unconditional). */
  val inBranch: MutableSet<Int> = HashSet()

  /** Compiled shared subtrees, keyed by their assigned id — handed to [CompiledSigil.bindings]. */
  val bindings: MutableMap<BindingId, Expr> = HashMap()

  /** label → its resolved reference expr; doubles as the "already compiled" memo. */
  val resolved: MutableMap<Int, Expr.Gambit> = HashMap()

  /** labels currently being compiled — cycle guard, and the "this is the source body" signal. */
  val inProgress: MutableSet<Int> = HashSet()

  private var nextId = 0

  fun newId(): BindingId = BindingId(nextId++)
}
