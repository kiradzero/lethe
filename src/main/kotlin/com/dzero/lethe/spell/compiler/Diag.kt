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
