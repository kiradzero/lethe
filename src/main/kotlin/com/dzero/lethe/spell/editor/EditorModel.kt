package com.dzero.lethe.spell.editor

import com.dzero.lethe.Lethe
import com.dzero.lethe.spell.glyph.GlyphDef
import com.dzero.lethe.spell.glyph.GlyphForm
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.glyph.ValueType

/**
 * The editor's mutable authoring tree (M5.3.1). Richer than [com.dzero.lethe.spell.ir.SigilNode]:
 * it carries glyph-areas, the root's specials, and — crucially — *empty*
 * sprouted slots that the transport IR cannot represent. It lowers to `SigilNode` via
 * `toSigilNode()` (see EditorSerializer) only once complete. See docs/spell-editor.md.
 *
 * This layer is pure: no MC/client types, so it is console-provable (`/lethe editortest`) before
 * any UI exists. Glyph ids are normalised to `lethe:<name>` on entry.
 */
internal fun normalizeGlyph(glyph: String): String =
    if (':' in glyph) glyph else "${Lethe.MOD_ID}:$glyph"

/** Sentinel for a not-yet-allocated [stableId]; replaced by [RootNode.assignIds]. */
const val UNSET_ID: Int = -1

/**
 * Construct a [Node] for a head [glyph]. Every head is a plain [Node] now (an `if_else` is a plain
 * node whose one condition slot holds a [ConditionNode]); the headless containers [NumberNode] /
 * [ConditionNode] are created by their own drop helpers, not here.
 */
internal fun nodeFor(glyph: String): Node = Node(glyph)

/**
 * One auto-sprouted child slot — a typed hole the user fills with a child expression. Its index in
 * the owning [GlyphInstance.inputs] is the argument order (drag-invariant, the source of truth).
 */
class Slot(val type: ValueType, val role: String) {
  var child: Node? = null
  val filled: Boolean
    get() = child != null

  /** Fill this slot with a fresh child node whose head is [headGlyph]; returns the child. */
  fun drop(headGlyph: String): Node = nodeFor(headGlyph).also { child = it }

  /** Fill this slot with a number circle (3.0) holding the given ordered digit/sign/point glyphs. */
  fun dropNumber(vararg digitGlyphs: String): NumberNode =
      NumberNode().also { n -> digitGlyphs.forEach { n.addDigit(it) }; child = n }

  /** Fill this slot with an empty condition circle (Type-2) — the single child of an `if_else` node. */
  fun dropCondition(): ConditionNode = ConditionNode().also { child = it }

  /** Fill this slot with a gambit reference reusing [source]'s value (or unbound — wired up later via
   *  the editor's wiring mode). Callers gate a non-null [source] with `RootNode.canBindTo`. */
  fun dropGambit(source: Node? = null): GambitNode = GambitNode().also { it.source = source; child = it }
}

/** A glyph placed in a node, with the input slots its metadata sprouts on drop. */
class GlyphInstance(glyph: String) {
  val id: String = normalizeGlyph(glyph)
  val def: GlyphDef? = GlyphRegistry.getById(id)
  val inputs: List<Slot> = def?.inputs?.map { Slot(it.type, it.role) } ?: emptyList()

  /**
   * Stable per-spell node id (VFX-annotation key), assigned by [RootNode.assignIds]. Used only for the
   * [GlyphInstance]s that lower to a [com.dzero.lethe.spell.ir.SigilNode] without a backing [Node] —
   * i.e. root effects and the embed wrapper. A regular node's head glyph carries the node's own
   * [Node.stableId] instead, so its head stays [UNSET_ID].
   */
  var stableId: Int = UNSET_ID

  fun input(index: Int): Slot = inputs[index]
}

/**
 * A regular editor node = one expression: a head glyph that carries the sprouted [Slot]s. An
 * accessor (`get_entity_*`) is just a head with an `ENTITY` input — the entity it reads from — so
 * there is no separate "subject" concept; entities are ordinary value children.
 */
open class Node(headGlyph: String?) {
  val glyphs: MutableList<GlyphInstance> = mutableListOf()

  /**
   * Stable per-spell node id (VFX-annotation key), assigned by [RootNode.assignIds] and preserved
   * across edits/sessions. [UNSET_ID] until allocated. Every [Node] subtype carries one; root effects
   * and the embed (bare [GlyphInstance]s, not [Node]s) carry their own [GlyphInstance.stableId].
   */
  var stableId: Int = UNSET_ID

  init {
    if (headGlyph != null) glyphs += GlyphInstance(headGlyph)
  }

  /**
   * The single type-bearing glyph (selector/operator/effect/accessor). One glyph per regular node.
   */
  open val head: GlyphInstance?
    get() = glyphs.firstOrNull()

  fun input(index: Int): Slot = head!!.input(index)

  /**
   * This node's child-bearing input slots. A regular node's are its head's sprouted inputs;
   * [RootNode] flattens its effects' inputs; [NumberNode] has none; a [ConditionNode] exposes its two
   * branch slots. The single source of truth for tree traversal.
   */
  open fun slots(): List<Slot> = head?.inputs ?: emptyList()
}

/**
 * The spell root, drawn as a double circle. [glyphs] is the ordered EFFECT list (inner area); each
 * effect carries its own target as its first input slot (1.1 — the root no longer has a target).
 * The gap holds [embed] + [activation]; [spellConditions] are root-only Type-1 gates; [outerClosed]
 * is the commit state (closing the outer arc = finalize).
 */
open class RootNode : Node(null) {
  var embed: GlyphInstance? = null
  var activation: String? = null
  val spellConditions: MutableList<String> = mutableListOf()
  var outerClosed: Boolean = false

  /** Monotonic id source for [assignIds]; persisted with the spell so freed ids are never reused. */
  var nextStableId: Int = 0

  /**
   * Allocate a [stableId] to every unit that still has [UNSET_ID] — each effect/embed [GlyphInstance]
   * and every [Node] in the tree — drawing from [nextStableId]. Idempotent: already-assigned ids are
   * left untouched, so it is stable across edits (sprouting a child allocates only the new node) and
   * across sessions (the counter + ids persist in the draft). Call after structural mutations / before
   * commit. A subtree pasted from another spell should be [clearIds]'d first so it renumbers here.
   */
  fun assignIds() {
    for (effect in glyphs) if (effect.stableId == UNSET_ID) effect.stableId = nextStableId++
    embed?.let { if (it.stableId == UNSET_ID) it.stableId = nextStableId++ }
    walkNodes(this) { node -> if (node.stableId == UNSET_ID) node.stableId = nextStableId++ }
  }

  /**
   * Append an effect to the inner ordered list; returns it so its inputs (target, magnitude…) are
   * reachable.
   */
  fun addEffect(glyph: String): GlyphInstance = GlyphInstance(glyph).also { glyphs += it }

  fun setEmbed(embedGlyph: String, activationGlyph: String) {
    embed = GlyphInstance(embedGlyph)
    activation = normalizeGlyph(activationGlyph)
  }

  fun addSpellCondition(glyph: String) {
    spellConditions += normalizeGlyph(glyph)
  }

  override fun slots(): List<Slot> = glyphs.flatMap { it.inputs }
}

/**
 * The root of a **user-glyph (macro) body** — a single drawn-form circle holding one body child (no
 * effect ring, no gap embed/activation). Subclasses [RootNode] so all the shared editor machinery
 * (`assignIds`, [detach], [ownerInputsOf], [canBindTo], [clearIds]) works unchanged — they all route
 * through [slots]. The inherited [glyphs]/[embed]/[activation]/[spellConditions] stay empty and inert.
 *
 * The macro's drawn [form] (its in-world identity, captured in the tablet editor) and [name] live here
 * so the renderer can draw the form inside the circle. The body slot is typed [ValueType.ANY] (⊤): it
 * admits any value/list expression; the "body root may not be an effect glyph" rule is enforced at
 * commit (a later subtask), not by the slot type. See docs/user-glyphs.md.
 */
class MacroRoot : RootNode() {
  val body: Slot = Slot(ValueType.ANY, "body")
  var name: String = ""
  var form: GlyphForm? = null

  override fun slots(): List<Slot> = listOf(body)
}

/**
 * A number circle (3.0): an ordered list of digit/sign/point glyphs ([glyphs]) the compiler folds to
 * one numeric literal. It fills any NUMBER slot; it has no head, subject, or sprouted inputs — the
 * digits are entered one at a time by drawing.
 */
class NumberNode : Node(null) {
  fun addDigit(glyph: String): GlyphInstance = GlyphInstance(glyph).also { glyphs += it }

  /** Remove the last entered digit/sign/point; returns it, or null when empty. */
  fun popDigit(): GlyphInstance? = glyphs.removeLastOrNull()

  override fun slots(): List<Slot> = emptyList()
}

/**
 * A Gambit value-reuse reference (docs/gambit-value-reuse.md): a value leaf that reuses the result of
 * another node — its [source], bound by reference identity (`===`). It fills any value slot; it is a
 * leaf (the `gambit` glyph sprouts no inputs) and has no subject. An *unbound* gambit (source == null)
 * lowers to a [com.dzero.lethe.spell.ir.SigilNode.HOLE] ("bind me"); a gambit whose source was later
 * deleted is detected at serialize time — the source is no longer in the live tree, so no node carries
 * its binding label and the compiler reports it dangling (mark-dangling delete semantics).
 */
class GambitNode : Node("gambit") {
  /** The node whose value this gambit reuses; null while unbound (wiring not yet committed). */
  var source: Node? = null

  override fun slots(): List<Slot> = emptyList()
}

/**
 * True when [this] node lowers to a reusable value — a legal Gambit source: a [NumberNode] or any
 * value-returning head. Effects (NONE), the ⊥ `continue` sentinel (NEVER), the root, headless
 * condition circles, and other [GambitNode]s are excluded.
 */
fun Node.producesValue(): Boolean {
  if (this is GambitNode) return false
  if (this is NumberNode) return true
  val returns = head?.def?.returns ?: return false
  return returns != ValueType.NONE && returns != ValueType.NEVER
}

/** Bind [this] gambit to [source] (or null to clear). Callers gate with [RootNode.canBindTo]. */
fun GambitNode.bindTo(source: Node?) {
  this.source = source
}

/**
 * Whether [candidate] is a legal Gambit source for [gambit] right now: it [producesValue], is not the
 * gambit itself, and sits on the spell's **unconditional path** — never inside an `if_else`
 * `then`/`else` branch (the source-not-in-branch rule, docs/gambit-value-reuse.md). Walks the live
 * tree from the root, so a candidate that is no longer reachable (already detached) is rejected.
 * Cycles and value-type mismatches are left to the compiler; binding to another gambit is refused
 * here (via [producesValue]).
 */
fun RootNode.canBindTo(gambit: GambitNode, candidate: Node): Boolean {
  if (candidate === gambit || !candidate.producesValue()) return false
  return reachableUnconditionally(candidate)
}

/** Child slots tagged with whether descending into them enters an `if_else` branch (a [ConditionNode]'s
 *  two branch slots). Mirrors [slotsOf] for traversal. */
private fun childSlotsTagged(node: Node): List<Pair<Slot, Boolean>> {
  val branch = node is ConditionNode
  // A ConditionNode's compound-operand inputs (length/plus) are unconditional, not a branch.
  val operand = if (node is ConditionNode) node.operandSlots().map { it.second to false } else emptyList()
  return node.slots().map { it to branch } + operand
}

/** DFS for [target] over the live tree; true only when it is reached without crossing any branch slot
 *  (i.e. it lives on the unconditional main path). */
private fun RootNode.reachableUnconditionally(target: Node): Boolean {
  fun rec(node: Node, underBranch: Boolean): Boolean {
    for ((slot, branch) in childSlotsTagged(node)) {
      val child = slot.child ?: continue
      val nowBranch = underBranch || branch
      if (child === target) return !nowBranch
      if (rec(child, nowBranch)) return true
    }
    return false
  }
  return rec(this, false)
}

/** Every input [Slot] reachable from a node for subtree traversal: its own [Node.slots] plus a
 *  ConditionNode's compound-operand inputs. */
private fun slotsOf(node: Node): List<Slot> =
    node.slots() +
        (if (node is ConditionNode) node.operandSlots().map { it.second } else emptyList())

/** Every child [Node] of [node] for a once-each tree walk: its [Node.slots] children plus a
 *  ConditionNode's own ring [tokens] (themselves [Node]s — gambit/accessor operands). A token's own
 *  inputs (the [ConditionNode.operandSlots]) are reached by recursing *into* the token, so they are
 *  deliberately excluded here to avoid double-visiting. The traversal backbone for id (de)allocation. */
private fun childNodesOf(node: Node): List<Node> =
    node.slots().mapNotNull { it.child } +
        (if (node is ConditionNode) node.tokens else emptyList())

/** Pre-order DFS over the whole node tree from [root] (inclusive), descending through [childNodesOf]. */
private fun walkNodes(root: Node, visit: (Node) -> Unit) {
  visit(root)
  childNodesOf(root).forEach { walkNodes(it, visit) }
}

/** Reset [stableId] to [UNSET_ID] across [subtree] so a paste from another spell renumbers under the
 *  destination's [RootNode.assignIds] instead of colliding. */
fun clearIds(subtree: Node) = walkNodes(subtree) { it.stableId = UNSET_ID }

/** Every allocated unit's [stableId] in traversal order — effects, embed, then all [Node]s. Testing/
 *  serialization seam (a missing id reads as [UNSET_ID]). */
internal fun RootNode.stableIds(): List<Int> =
    buildList {
      glyphs.forEach { add(it.stableId) }
      embed?.let { add(it.stableId) }
      walkNodes(this@stableIds) { add(it.stableId) }
    }

/**
 * The input-slot list of the [GlyphInstance] that owns [child] — its **sibling slots** — or null if
 * [child] is not held in any glyph's inputs. Candidate groups are each effect's inputs and each node
 * head's inputs. The live list is returned, so a caller can swap two of its slots' children in place
 * (subtask 3: same-typed argument reorder). Headless containers (the root effect list, number digits,
 * condition tokens/branches) reorder through their own paths.
 */
fun RootNode.ownerInputsOf(child: Node): List<Slot>? {
  val groups = mutableListOf<List<Slot>>()
  fun collect(node: Node) {
    when {
      node is RootNode -> node.glyphs.forEach { groups += it.inputs }
      // An if_else's two branch slots form a swap pair (their placeholder type matches), so dragging
      // one branch's result onto the other swaps then/else — inverting the decision.
      node is ConditionNode -> groups += node.slots()
      else -> node.head?.let { groups += it.inputs }
    }
    slotsOf(node).forEach { it.child?.let(::collect) }
  }
  collect(this)
  return groups.firstOrNull { grp -> grp.any { it.child === child } }
}

/**
 * Detach [target] from whichever slot in this tree currently holds it, dropping its whole subtree
 * (nothing else references it). Returns true if it was found and removed. The root is never a child,
 * so it cannot be detached.
 */
fun RootNode.detach(target: Node): Boolean {
  fun rec(node: Node): Boolean {
    for (slot in slotsOf(node)) {
      val child = slot.child ?: continue
      if (child === target) { slot.child = null; return true }
      if (rec(child)) return true
    }
    return false
  }
  return rec(this)
}
