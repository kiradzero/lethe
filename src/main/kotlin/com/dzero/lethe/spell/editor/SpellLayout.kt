package com.dzero.lethe.spell.editor

import java.util.IdentityHashMap
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Pure deterministic radial ("mandala") layout of a spell's *argument* subtrees. `graph -> form` is a
 * pure function — the same graph (complete or not) yields the same shape — so the client's
 * `EditorLayout` only eases its current positions toward what this returns.
 *
 * Scope: the **root and its effects are NOT laid out here**. The root stays the fixed hub; each effect
 * already sits at a fixed, evenly-spaced angle on the root's content ring (`EditorLayout.effectAnchor`).
 * This object places only the argument [Node]s (depth >= 2) and the ghost positions of their empty
 * [Slot]s: every effect's arguments fan **outward** around the root centre, confined to that effect's
 * angular slice (~2π/N around its ring angle).
 *
 * Lives in the model source set (no MC/client types), so it is headless-provable (`/lethe layouttest`).
 *
 * Layout per effect, within its slice, a two-pass radial Reingold–Tilford:
 *   1. weight(v) = leaf count of the subtree (its angular share).
 *   2. top-down: split the slice among children proportional to weight; a leaf sits at its centre.
 *   3. bottom-up: an internal node's angle is the centroid of its children's angles.
 *
 * **Adaptive radius (option C):** ring radii are computed *per slice* from that slice's occupancy, not
 * fixed per depth. A ring at depth d must hold k_d nodes within the fan's arc, so its radius is pushed
 * out until they fit (`R_d ≥ k_d · NODE_SPAN / fanWidth`), floored by a per-depth minimum and kept
 * monotonic. A heavy branch therefore reaches further out (and reads as heavier in the silhouette)
 * while a light one stays compact — overlap becomes structurally impossible. A small deterministic
 * radius-only jitter keeps circles off perfect rings without breaking the non-overlap.
 */
object SpellLayout {

  // ── tuning (world units; mirror the editor grid CELL=6.25; tuned for real during render) ──────────
  private const val CELL = 6.25f
  private const val R_ARG1 = 27f * CELL                 // depth-2 ring floor, just outside the root (= 168.75)
  private const val MACRO_R_ARG1 = 13f * CELL           // macro body ring: just outside the small macro circle (= 81.25)
  private const val RING_MIN_STEP = 11f * CELL          // minimum radial gap between consecutive depths (= 68.75)
  private const val NODE_SPAN = 90f                     // approx node diameter + gap; the per-node arc budget
  private const val JITTER_AMP = 0.18f * RING_MIN_STEP  // max radial wobble off a ring (both signs)
  private const val FAN_PITCH = (2.0 * Math.PI / 12.0).toFloat()  // per-leaf angle a subtree wants
  private const val SLICE_FILL = 0.9f                   // fraction of an effect's 2π/N slice its fan may use
  private const val MIN_FAN = 0.15f                     // floor on fan width, so radius can't blow up
  private const val PI = Math.PI.toFloat()

  /** A target position. [depth]/[angle]/[radius] are kept so the renderer derives edge curvature
   *  (the bow ∝ angular separation) and ring decoration without re-deriving them. */
  class Pos(val x: Float, val y: Float, val depth: Int, val angle: Float, val radius: Float)

  /** Identity-keyed target positions for the argument subtrees; consumers query by the model objects
   *  they already hold. Root + effects are positioned by `EditorLayout`, not here. */
  class Result(
      val nodes: Map<Node, Pos>,
      val ghosts: Map<Slot, Pos>,
  )

  // ── internal layout-vertex union (argument side only) ─────────────────────────────────────────────
  private sealed interface V {
    class Nod(val n: Node) : V    // an argument node (depth >= 2; incl. NumberNode leaves)
    class Gho(val s: Slot) : V    // an empty argument slot leaf
  }

  private fun slotVertex(s: Slot): V = s.child?.let { V.Nod(it) } ?: V.Gho(s)

  /** Children of a layout vertex; a [NumberNode] and any **collapsed** node are leaves (2b: a collapsed
   *  subtree is not laid out, so the mandala shrinks to fit only what's shown). A [ConditionNode]'s
   *  comparison tokens are its own ring content (laid by EditorLayout), so [Node.slots] returns only its
   *  then/otherwise branches, which fan outward. */
  private fun children(v: V, isCollapsed: (Any) -> Boolean): List<V> = when (v) {
    is V.Nod -> {
      val n = v.n
      if (n is NumberNode || isCollapsed(n)) emptyList()
      // A ConditionNode also fans its compound operand inputs (length/plus) outward, beyond then/else.
      else (n.slots() + if (n is ConditionNode) n.operandSlots().map { it.second } else emptyList())
          .map(::slotVertex)
    }
    is V.Gho -> emptyList()
  }

  /** Leaf count of the subtree (the angular weight). Trees are tiny, so plain recursion is fine. */
  private fun weight(v: V, isCollapsed: (Any) -> Boolean): Int {
    val cs = children(v, isCollapsed)
    return if (cs.isEmpty()) 1 else cs.sumOf { weight(it, isCollapsed) }
  }

  /**
   * Lay out a [RootNode]'s argument subtrees. For a spell root each effect's arguments fan within its
   * own ring slice ([effectAngles] holds each effect's eased ring angle, same order as `root.glyphs`);
   * for a [MacroRoot] the single body child fans around the circle, centred straight up. [cx],[cy] is
   * the root centre.
   */
  fun compute(
      root: RootNode,
      cx: Float,
      cy: Float,
      effectAngles: List<Float>,
      isCollapsed: (Any) -> Boolean = { false },
  ): Result {
    val nodes = IdentityHashMap<Node, Pos>()
    val ghosts = IdentityHashMap<Slot, Pos>()

    if (root is MacroRoot) {
      // A macro has no effect ring: its one body child fans straight up with the full slice budget,
      // and its first ring sits just outside the small macro circle (not the big spell-root radius).
      layoutFan(listOf(slotVertex(root.body)), -PI / 2f, PI * SLICE_FILL, cx, cy, isCollapsed, "body", nodes, ghosts, MACRO_R_ARG1)
      return Result(nodes, ghosts)
    }

    val n = root.glyphs.size
    val sliceHalf = if (n <= 0) 0f else (PI / n) * SLICE_FILL   // half an effect's angular slice
    root.glyphs.forEachIndexed { ei, eff ->
      if (isCollapsed(eff)) return@forEachIndexed   // 2b: collapsed effect hides its whole argument fan
      val theta = effectAngles.getOrElse(ei) { -PI / 2f }
      layoutFan(eff.inputs.map(::slotVertex), theta, sliceHalf, cx, cy, isCollapsed, "$ei", nodes, ghosts)
    }
    return Result(nodes, ghosts)
  }

  /**
   * Lay out one fan of sibling subtrees [cs] centred on angle [theta], confined to ±[sliceHalf]
   * (radians) around it — the per-effect (and macro body) layout primitive. [pathPrefix] seeds the
   * deterministic jitter so identical subtrees in different slices wobble differently. Results are
   * written into [nodes]/[ghosts]; an empty [cs] is a no-op.
   */
  private fun layoutFan(
      cs: List<V>,
      theta: Float,
      sliceHalf: Float,
      cx: Float,
      cy: Float,
      isCollapsed: (Any) -> Boolean,
      pathPrefix: String,
      nodes: IdentityHashMap<Node, Pos>,
      ghosts: IdentityHashMap<Slot, Pos>,
      ring0: Float = R_ARG1,
  ) {
    if (cs.isEmpty()) return
    val totalWeight = cs.sumOf { weight(it, isCollapsed) }
    // Fan is bounded by both the slice and what its leaves want, centred on [theta].
    val half = min(sliceHalf, totalWeight * FAN_PITCH / 2f)
    val fanWidth = maxOf(2f * half, MIN_FAN)

    // Occupancy-driven ring radii for THIS slice: count nodes per depth, then push each ring out
    // until its nodes fit the fan arc; floor by the per-depth minimum and keep rings monotonic.
    val perDepth = HashMap<Int, Int>()
    fun countDepth(v: V, d: Int) { perDepth[d] = (perDepth[d] ?: 0) + 1; children(v, isCollapsed).forEach { countDepth(it, d + 1) } }
    cs.forEach { countDepth(it, 2) }
    val maxD = perDepth.keys.maxOrNull() ?: 2
    val radii = HashMap<Int, Float>()
    var prevR = 0f
    for (d in 2..maxD) {
      val occ = (perDepth[d] ?: 0) * NODE_SPAN / fanWidth          // arc must hold all depth-d nodes
      val floor = ring0 + (d - 2) * RING_MIN_STEP
      val r = maxOf(floor, occ, prevR + RING_MIN_STEP)
      radii[d] = r; prevR = r
    }

    fun place(v: V, depth: Int, angle: Float, path: String) {
      val r = (radii[depth] ?: R_ARG1) + jitter(v, path)
      val pos = Pos(cx + cos(angle) * r, cy + sin(angle) * r, depth, angle, r)
      when (v) {
        is V.Nod -> nodes[v.n] = pos
        is V.Gho -> ghosts[v.s] = pos
      }
    }

    // Assign [v] into the angular interval [lo,hi]; returns its angle (leaf centre / children centroid).
    fun assign(v: V, lo: Float, hi: Float, depth: Int, path: String): Float {
      val ch = children(v, isCollapsed)
      val angle: Float
      if (ch.isEmpty()) {
        angle = (lo + hi) / 2f
      } else {
        val w = ch.sumOf { weight(it, isCollapsed) }.toFloat()
        var a = lo
        var sum = 0f
        ch.forEachIndexed { i, c ->
          val span = (hi - lo) * weight(c, isCollapsed) / w
          sum += assign(c, a, a + span, depth + 1, "$path.$i")
          a += span
        }
        angle = sum / ch.size
      }
      place(v, depth, angle, path)
      return angle
    }

    val w = totalWeight.toFloat()
    var a = theta - half
    cs.forEachIndexed { i, c ->
      val span = (2f * half) * weight(c, isCollapsed) / w
      assign(c, a, a + span, 2, "$pathPrefix.$i")
      a += span
    }
  }

  /** Deterministic radius-only wobble in [-JITTER_AMP, +JITTER_AMP], keyed on glyph id + structural
   *  path so it depends solely on the graph (purity) yet differs between siblings. */
  private fun jitter(v: V, path: String): Float {
    val seed = (vid(v) + "|" + path).hashCode()
    return JITTER_AMP * ((seed and 0xFFFF) / 65535f * 2f - 1f)
  }

  private fun vid(v: V): String = when (v) {
    is V.Nod -> if (v.n is NumberNode) "lethe:number" else (v.n.head?.id ?: "node")
    is V.Gho -> "ghost:" + v.s.role
  }
}
