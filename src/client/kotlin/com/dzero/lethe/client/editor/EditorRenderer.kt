package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.EditorDiagnostics
import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.ConditionNode
import com.dzero.lethe.spell.editor.NumberNode
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.client.render.Zappy
import com.dzero.lethe.client.render.ZappyElement
import com.dzero.lethe.client.render.ZappyMesh
import com.dzero.lethe.spell.glyph.GlyphForms
import com.dzero.lethe.spell.glyph.ValueType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.network.chat.Component
import org.joml.Matrix3x2f
import java.util.IdentityHashMap

/**
 * M5.3.3: renders the editor tree from [EditorLayout]'s stored positions. Two passes — all
 * connections first, then all circles/labels on top — so wires read as a single layer *below* the
 * circles instead of cutting across outlines. Connections are cubic Béziers that leave the parent
 * and enter the child radially. Origin rules: an effect's argument starts at that effect's glyph in
 * the inner circle; a radius starts at the triangle (root centre); a regular node's inputs start at
 * its circle edge. Ordinal pips only on non-commutative parents.
 */
object EditorRenderer {

  // Per-frame shared state (set at the top of [draw]; single-threaded render thread, one draw per frame).
  private var wobble = 1f   // S1: zoom-derived wobble strength in [0,1]; below WOBBLE_EPS we draw bare.
  private var dt = 0f       // S4: per-frame delta seconds, for fly-in / decay easing
  private var alphaMul = 1f // S5: global alpha multiplier applied at submit (ghost appear, dying decay)
  // One reused mesh + pose/clip per frame: every primitive clears & refills [frameMesh] then submits,
  // avoiding a fresh ZappyMesh + Matrix/Rect allocation each. [framePose]/[frameClip] are captured once
  // (the camera pose is constant through draw — glyph rotation is baked into point math, not the pose)
  // and reset to null after, so the external [overlayLine] still captures the current (popped) pose.
  private val frameMesh = ZappyMesh()
  private var framePose: Matrix3x2f? = null
  private var frameClip: ScreenRectangle? = null
  // Reused scratch polylines for the high-frequency emitters, so a dash / mote / leader doesn't
  // allocate a throwaway FloatArray each (fed straight to Zappy.drawLineSeq).
  private val seg4 = FloatArray(4) // a single 2-point segment (dash, overlay leader)
  private val moteCircle = FloatArray((MOTE_SEG + 1) * 2) // one mote's circle outline
  private const val WOBBLE_EPS = 0.02f   // cutoff below which makeZappy/wobblyArcPts is skipped entirely

  // Subtask 5 ambient: P(drift) restlessness, set at the top of [draw]. Drives per-node depth jitter
  // (world-space, so it scales with zoom — no extra wobble when zoomed out). 0 = calm = pre-ambient.
  private var unrest = 0f
  // Subtask 2: the selected/hovered canvas element (by identity), set at the top of [draw]; each shape's
  // draw site asks [glow] to light it from the centre. Selected wins over hover; null = nothing lit.
  private var selected: Any? = null
  private var hovered: Any? = null
  // Per-element eased glow intensity (0→target), so selection/hover fade in and out. Pruned once it
  // decays to ~0 (and on delete, via kill/killGlyph) so the map stays tiny.
  private val glowAnim = IdentityHashMap<Any, Float>()
  private val depths = IdentityHashMap<Node, Int>() // node → depth, rebuilt per frame when jittering
  private const val JITTER_AMP = 2.5f    // max per-node sway, world px (at the deepest nodes, full drift)
  private const val JITTER_BASE = 1.0f   // base angular speed (rad/s) of the sway
  private const val JITTER_DEPTH_K = 0.5f // added speed per depth level (deeper = a bit faster)
  private const val JITTER_MAX_SPEED = 3.2f // speed cap — kept slow on purpose
  private const val JITTER_DEPTH_CAP = 4 // depth past which amplitude/speed stop growing

  // S4: active recognized-glyph fly-ins, keyed by the placed GlyphInstance identity.
  private val flyIns = IdentityHashMap<Any, FlyIn>()
  private class FlyIn(val fromCx: Float, val fromCy: Float, val fromScale: Float, var p: Float)
  private const val FLY_RATE = 8f   // ~0.3 s glide (tunable)

  // S5b: detached subtrees fading out (alpha eased 1→0); rendered via the normal path on the orphan.
  private val dying = mutableListOf<Dying>()
  private class Dying(val node: Node, var p: Float)
  private const val DECAY_RATE = 10f   // ~0.25 s fade-out

  // S5b: last drawn target pose per keyed glyph, so a removed glyph icon can fade from where it sat.
  private val lastGlyphPose = IdentityHashMap<Any, GlyphPose>()
  private class GlyphPose(val cx: Float, val cy: Float, val id: String, val displayR: Float, val faceAngle: Float, val seed: Double)
  private val dyingGlyphs = mutableListOf<DyingGlyph>()
  private class DyingGlyph(val pose: GlyphPose, var p: Float)

  /** Queue a detached subtree [node] to fade out (S5b). Its child links + layout positions still hold. */
  fun kill(node: Node) { dying.add(Dying(node, 1f)); glowAnim.remove(node) }

  /** Fade out a removed glyph icon from its last drawn pose (S5b). No-op if it was never drawn keyed. */
  fun killGlyph(key: Any) { glowAnim.remove(key); lastGlyphPose.remove(key)?.let { dyingGlyphs.add(DyingGlyph(it, 1f)) } }

  private val INK = EditorTheme.INK
  private val FAINT = EditorTheme.FAINT
  private val ACCENT = EditorTheme.ENTITY_ACCENT
  private val PIP = EditorTheme.PIP
  private val GHOST = EditorTheme.GHOST // empty drop targets: low-alpha placeholder
  private val TOP = (-PI / 2.0).toFloat() // screen-top; angle increases clockwise (y-down)
  private val GAP_CENTER =
      (3.0 * PI / 4.0).toFloat() // §9c: outer-arc opening at lower-left (≈7:30); y-down, so +135°
  private const val GAP_HALF_DEG = 15.0 // half-width of the outer-arc opening, degrees
  private val GLYPH_RING = 3f * EditorLayout.CELL // effect-ring + gap glyph slot radius: circumradius = 3 cells = the 6×6 frame's inscribed circle
  private const val GAP_HALF_ARC =
      0.45f // half-angle embed/activation forms spread over, around the opening
  private const val TRI_GLYPH_FIT =
      0.45f // §9a: triangle glyph fits the incircle (radius = circumR/2) with a small margin
  private const val GLYPH_W_OUTER = 1.8f // zappy glyph stroke: dark outer width (thinner, item 3)
  private const val GLYPH_W_INNER = 0.7f // zappy glyph stroke: light inner core width
  private const val GLYPH_SPOT_R = 1.0f // zappy hexagon spot radius at form nodes
  private const val IF_GLYPH_FIT = 0.55f // if_else centre-glyph display radius vs GLYPH_RING (small, leaves room for the interior)
  private const val GLYPH_VARIANCE = 1.4f // wobble strength for glyph forms (short segments)
  private const val GLYPH_FILL = 0.9f // fraction of the slot radius the glyph's circumradius fills (margin → ring gap, no overlap)
  private const val TWO_PI = (2.0 * PI).toFloat()
  // Circles (ST7): ~2× thinner than the glyph line; smooth low-frequency radial wobble (gentle lobes).
  private const val CIRCLE_W_OUTER = 0.9f
  private const val CIRCLE_W_INNER = 0.4f
  private const val CIRCLE_AMP = 1.5f   // radial bulge, world px
  private const val CIRCLE_FREQ = 2.5f  // ~lobes around the loop — the wavelength knob (lower = smoother)
  private const val CIRCLE_SPEED = 0.3f // how fast the lobes drift
  // Triangles (ST7): drawn in their own colour, slightly more present than circles.
  private const val TRI_W_OUTER = 1.0f
  private const val TRI_W_INNER = 0.45f
  private const val TRI_VARIANCE = 0.7f
  private const val TRI_KINK = 0.25f
  // Rhombus (1.6 single-glyph container): circle-thin ink weight, gentle kink so it reads as a quiet frame.
  private const val RHOMBUS_W_OUTER = 0.9f
  private const val RHOMBUS_W_INNER = 0.4f
  private const val RHOMBUS_VARIANCE = 0.7f
  private const val RHOMBUS_KINK = 0.2f
  private const val RHOMBUS_GLYPH_FIT = 0.62f // glyph display radius vs rhombus circumR; below the incircle (1/√2) for breathing room
  private const val HEX_GLYPH_FIT = 0.7f // glyph display radius vs hexagon circumR; roomier (apothem ≈ 0.866·r)
  private const val MORPH_SAMPLES = 48 // closed-loop samples for the ghost-circle→polygon container morph
  private const val WIRE_BOW =
      0.6f // 3b: chord-perpendicular bow as a fraction of chord·sin(Δ/2); 0 for radial spokes
  // Wires (ST8): a thin single zappy line; wobble animates only while a circle is being dragged, else clean.
  private const val WIRE_W = 0.9f
  private const val WIRE_SAMPLES = 16   // bezier polyline resolution
  private const val WIRE_HOPS = 3       // makeZappy subdivision per sample segment (only while dragging)
  private const val WIRE_VARIANCE = 0.8f
  private const val WIRE_DASH = 5f      // dash length (world px) for connection curves
  private const val WIRE_GAP = 4f       // gap length between dashes

  // Mana flow (subtask 3): a bright mote rides each wire from child → parent (toward the root), fading
  // in at the child inradius and out at the parent inradius — a continuous slow current to the root.
  private const val MOTE_R = 1.3f       // mote circle radius (world px)
  private const val MOTE_W = 0.75f      // mote stroke width
  private const val MOTE_SEG = 6        // circle segments (cheap)
  private const val MOTE_SPEED = 0.08f  // traversals per second; 100·speed integer → clean 100 s wrap
  private const val MOTE_ALPHA = 0.95f  // mote brightness vs the wire's full hue
  private const val WIRE_DIM = 0.5f     // dashed-line alpha vs full hue, so motes read brighter
  // Collapsed-node badge (2b): a ring of tiny circles ("almost dots") orbiting the node, one per hidden
  // depth level, slowly rotating — a glance reads how much is folded away.
  // Selection/hover edge-bloom (subtask 2): a soft gradient band straddling the element's silhouette —
  // brightest ON the outline, fading to transparent both inward ([GLOW_INNER]·r) and outward ([GLOW_R]·r)
  // — so it simulates the shape's own glow and a wobbling outline never opens a gap. Coloured by the
  // element's own stroke colour (real bloom), select vs hover by intensity only; lifts toward white as it
  // intensifies. Conforms to the shape (polygon for selectors, circle/annulus for nodes).
  private const val GLOW_INNER = 0.82f  // inner band edge as a factor of r (covers the inward wobble)
  private const val GLOW_R = 1.28f      // outer band edge as a factor of r (the outward spread)
  private const val GLOW_SEG = 28       // annulus segments for circular elements (smooth ring)
  private const val GLOW_RATE = 12f     // fade-in/out ease rate (~0.2 s)
  private const val GLOW_HOVER = 0.4f   // hover target intensity (select = 1.0): "faint on hover"
  private const val GLOW_MAX_A = 0.85f  // rim alpha fraction at full intensity
  private const val GLOW_WHITEN = 0.5f  // how far the rim lifts toward white at full intensity (bloom core)
  private val TRI_START = (PI / 2.0).toFloat() // selector/subject triangle's first-vertex angle (matches zappyTriangle)
  private const val BADGE_GAP = 6f      // orbit radius beyond the node/effect rim
  private const val BADGE_DOT_R = 1.6f  // each dot's radius
  private const val BADGE_SPEED = 0.9f  // orbit angular speed (rad/s) — ~one turn per 7 s

  fun draw(g: GuiGraphicsExtractor, layout: EditorLayout, t: Float, diag: EditorDiagnostics, dragging: Boolean, wobble: Float, dt: Float, ambient: Ambient = Ambient.CALM, selected: Any? = null, hovered: Any? = null) {
    this.unrest = ambient.motion
    this.wobble = wobble
    this.dt = dt
    this.selected = selected
    this.hovered = hovered
    this.alphaMul = 1f
    // Capture the camera pose + clip once: constant for every submit inside this draw (see [framePose]).
    framePose = Matrix3x2f(g.pose())
    frameClip = ScreenRectangle(0, 0, g.guiWidth(), g.guiHeight())
    if (unrest > 0f) buildDepths(layout.root) else depths.clear()
    drawGhosts(g, layout, t, dragging)
    drawConnections(g, layout, layout.root, t, dragging) // wires, below
    drawCircles(g, layout, layout.root, t, diag) // circles/labels, on top
    drawDying(g, layout, t, diag) // S5b: fading detached subtrees, on top
    framePose = null // overlayLine (comment/error leaders) runs later with the popped pose
    frameClip = null
  }

  /**
   * S5b: render each still-decaying detached subtree by reusing the normal wire+circle path on the
   * orphaned node (child links + [EditorLayout] positions outlive the delete), at `alphaMul = p`. Eases
   * [p] 1→0; once faded, forgets its layout positions and drops it.
   */
  private fun drawDying(g: GuiGraphicsExtractor, layout: EditorLayout, t: Float, diag: EditorDiagnostics) {
    if (dying.isEmpty() && dyingGlyphs.isEmpty()) return
    val it = dying.iterator()
    while (it.hasNext()) {
      val d = it.next()
      d.p = approach(d.p, 0f, dt, DECAY_RATE)
      if (d.p < 0.01f) { layout.forget(d.node); it.remove(); continue }
      alphaMul = d.p
      drawConnections(g, layout, d.node, t, false)
      drawCircles(g, layout, d.node, t, diag)
    }
    // Lone removed glyph icons (effect / subject / embed) fade in place from their snapshot pose.
    val gi = dyingGlyphs.iterator()
    while (gi.hasNext()) {
      val d = gi.next()
      d.p = approach(d.p, 0f, dt, DECAY_RATE)
      if (d.p < 0.01f) { gi.remove(); continue }
      alphaMul = d.p
      val ps = d.pose
      glyph(g, ps.cx, ps.cy, ps.id, ps.displayR, t, ps.seed, ps.faceAngle)
    }
    alphaMul = 1f
  }

  /**
   * Seed a recognized-glyph fly-in (S4): [key]'s glyph eases from the drawn pose (world ([fromCx],[fromCy])
   * at the drawn cell scale, no rotation) to its live placement pose, colour gold→INK. Called by the screen
   * on a successful drawn-stroke placement; the entrance plays over the next [FLY_RATE]-paced frames.
   */
  fun flyIn(key: Any, fromCx: Float, fromCy: Float) {
    flyIns[key] = FlyIn(fromCx, fromCy, EditorLayout.CELL, 0f)
  }

  /** Faint placeholder circles for every empty sprouted slot, with a stub to their origin. */
  private fun drawGhosts(g: GuiGraphicsExtractor, layout: EditorLayout, t: Float, dragging: Boolean) {
    for (gh in layout.emptyGhosts()) {
      val appear = layout.ghostAppear(gh.slot)   // S5a: 0→1 fade-in
      if (appear < 0.01f) continue
      alphaMul = appear
      // ENTITY slots (effect targets) draw a triangle sized to match subject/placed triangles
      // (TRI_NODE); every other type a circle (GHOST_R). Slight grow as it fades in.
      val isEntity = gh.slot.type == ValueType.ENTITY
      val r = (if (isEntity) EditorLayout.TRI_NODE else EditorLayout.GHOST_R) * (0.5f + 0.5f * appear)
      // Dashed curve from the parent glyph centre to the ghost centre, fading within each end's radius (1.2).
      val rc = layout.pos(layout.root)
      wire(g, gh.originX, gh.originY, gh.x, gh.y, rc.x, rc.y, GHOST, t, dragging, fadeR = r, originR = gh.parentR)
      val s = (System.identityHashCode(gh.slot) % 1000) / 7.0
      if (isEntity) zappyTriangle(g, gh.x, gh.y, r, 0f, GHOST, t, s)
      else zappyCircle(g, gh.x, gh.y, r, GHOST, t, s)
    }
    alphaMul = 1f
  }

  /** A child is rendered while it's laid out (visible) or still fading out from a collapse/delete (2b). */
  private fun drawn(layout: EditorLayout, node: Node): Boolean = layout.isVisible(node) || layout.isFading(node)

  // ── pass 1: connections (below) ──────────────────────────────────────────

  private fun drawConnections(
      g: GuiGraphicsExtractor,
      layout: EditorLayout,
      node: Node,
      t: Float,
      dragging: Boolean,
  ) {
    if (node is RootNode) {
      val rp = layout.pos(node)
      node.glyphs.forEachIndexed { ei, eff ->
        val a = layout.effectAnchor(node, rp, ei)
        eff.inputs.forEachIndexed { i, slot ->
          slot.child?.let { c ->
            if (!drawn(layout, c)) return@let   // 2b: skip a fully-hidden (collapsed) child's wire
            // Origin is the effect glyph centre; it has no container, so fade within the glyph radius.
            connectAndRecurse(
                g, layout, a.x, a.y, GLYPH_RING, c, slot.type,
                eff.def?.commutative == true, eff.inputs.size, i, t, dragging,
            )
          }
        }
      }
    } else {
      val p = nodePos(layout, node, t)
      val r = layout.radiusOf(node)
      // Children come from the node's own slots() (a ConditionNode's then/else, not a head's inputs).
      val slots = node.slots()
      val commutative = node.head?.def?.commutative == true
      slots.forEachIndexed { i, slot ->
        slot.child?.let { c ->
          if (!drawn(layout, c)) return@let   // 2b: skip a fully-hidden (collapsed) child's wire
          // Wires run centre→centre and fade within each container's circumradius (1.2). The bow
          // (3b) comes from the endpoints' angular separation about the root, not an incoming flow.
          connectAndRecurse(
              g, layout, p.x, p.y, r, c, slot.type, commutative, slots.size, i, t, dragging,
          )
        }
      }
      // Type-2: a ConditionNode's compound-operand wires originate at the *token glyph*, not the
      // condition centre, so each length/plus input visibly hangs off its own token.
      if (node is ConditionNode) node.operandSlots().forEach { (ti, slot) ->
        slot.child?.let { c ->
          if (!drawn(layout, c)) return@let
          val tp = layout.tokenPos(node, ti)
          val tok = node.tokens[ti]
          val toks = tok.slots()
          connectAndRecurse(
              g, layout, tp.x, tp.y, EditorLayout.NUM_DIGIT_R, c, slot.type,
              tok.head?.def?.commutative == true, toks.size, toks.indexOfFirst { it === slot }, t, dragging,
          )
        }
      }
    }
  }

  /**
   * Draw the wire from (ox,oy)/[lv-dir] to [child], then recurse — the child's flow is the entering
   * chord.
   */
  private fun connectAndRecurse(
      g: GuiGraphicsExtractor,
      layout: EditorLayout,
      ox: Float,
      oy: Float,
      originR: Float,
      child: Node,
      type: ValueType,
      commutative: Boolean,
      arity: Int,
      index: Int,
      t: Float,
      dragging: Boolean,
  ) {
    val cp = nodePos(layout, child, t)
    val r = layout.radiusOf(child)
    val rc = layout.pos(layout.root)
    // (ox,oy) is the parent glyph centre; run the dashed curve to the child's centre, fading within
    // each end's circumradius so it meets a circle or triangle cleanly at any angle (1.2). The wire
    // fades in with the child it leads to (multiply, preserving any decay alpha).
    val prev = alphaMul
    alphaMul = prev * layout.nodeAppear(child)
    // 1.6: the edge is hued by the value type it carries (TypePalette); the shape channel is role.
    // Flow texture: events (BOOL gate/trigger) read as discrete dots, values as a continuous stream.
    val (dash, gap) = if (type == ValueType.BOOL) 1.5f to 5f else WIRE_DASH to WIRE_GAP
    wire(g, ox, oy, cp.x, cp.y, rc.x, rc.y, TypePalette.hue(type), t, dragging,
        fadeR = r, originR = originR, dash = dash, gap = gap)
    alphaMul = prev
    if (!commutative && arity > 1) {
      // Unit direction parent→child, for placing the ordinal pips just outside the child rim.
      val dx = cp.x - ox; val dy = cp.y - oy
      val ulen = hypot(dx, dy).coerceAtLeast(1e-3f)
      pips(g, cp.x - dx / ulen * (r + 8f), cp.y - dy / ulen * (r + 8f), index + 1, PIP)
    }
    drawConnections(g, layout, child, t, dragging)
  }

  /**
   * 3b: a quadratic Bézier from (ox,oy) to (ex,ey), bowed perpendicular to the chord. The bow scales
   * with the endpoints' angular separation about the root centre ([cx],[cy]) — a radial spoke (same
   * angle) stays straight, endpoints far apart in angle arc outward (away from centre) — giving the
   * organic petal/spiral look. Drawn as a thin single zappy line (ST8); the wobble animates only while
   * a circle is being [dragging]-ged, else it's the clean curve so static wires read smooth.
   */
  private fun wire(
      g: GuiGraphicsExtractor,
      ox: Float,
      oy: Float,
      ex: Float,
      ey: Float,
      cx: Float,
      cy: Float,
      color: Int,
      t: Float,
      dragging: Boolean,
      fadeR: Float = 0f,
      originR: Float = 0f,
      dash: Float = WIRE_DASH,
      gap: Float = WIRE_GAP,
  ) {
    val len = hypot(ex - ox, ey - oy)
    if (len < 1e-3f) return
    // Angular separation of the endpoints about the centre → bow magnitude (0 for radial spokes).
    var da = atan2(ey - cy, ex - cx) - atan2(oy - cy, ox - cx)
    while (da > PI) da -= TWO_PI
    while (da < -PI) da += TWO_PI
    val bow = WIRE_BOW * len * sin(abs(da) / 2f)
    val mx = (ox + ex) / 2f; val my = (oy + ey) / 2f
    var nx = -(ey - oy) / len; var ny = (ex - ox) / len           // a unit normal to the chord
    if (nx * (mx - cx) + ny * (my - cy) < 0f) { nx = -nx; ny = -ny } // point it away from the centre
    val bare = quadPts(ox, oy, mx + nx * bow, my + ny * bow, ex, ey, WIRE_SAMPLES)
    val pts =
        if (dragging && wobble >= WOBBLE_EPS) Zappy.makeZappy(bare, hops = WIRE_HOPS, variance = WIRE_VARIANCE * wobble, seed = (ox + ey).toDouble(), time = t)
        else bare
    val mesh = frameMesh.also { it.clear() }
    // A wire connects two glyph centres ((ox,oy)→(ex,ey)); the containers are just indicators, so the
    // dashed line fades to 0 within each end's circumradius ([originR], [fadeR]) and stays solid in the
    // gap between them — clean against a circle or triangle at any angle (1.2).
    if (fadeR > 0f || originR > 0f) {
      // Dim the dashed line so the bright mote stands out against it.
      val dimA = (((color ushr 24) and 0xFF) * WIRE_DIM).toInt().coerceIn(0, 255)
      val dashColor = (dimA shl 24) or (color and 0x00FFFFFF)
      dashFade(mesh, pts, ox, oy, originR, ex, ey, fadeR, dashColor, dash, gap)
      motes(mesh, ox, oy, mx + nx * bow, my + ny * bow, ex, ey, originR, fadeR, color, t)
    } else Zappy.drawLineSeq(mesh, pts, WIRE_W, color)
    submit(g, mesh)
  }

  /**
   * Mana-flow motes (subtask 3): a small bright circle riding the wire's quadratic bézier
   * (P0=parent → control Q → P2=child) from the child toward the parent — net flow toward the root.
   * Phase advances with time [t] independent of the fade, so a mote starts moving the instant it
   * spawns at the child; its alpha is the same envelope as [dashFade] (0 at the child inradius [fr],
   * rising, then 0 at the parent inradius [oR]). Hued [color] = the wire's value type.
   */
  private fun motes(
      mesh: ZappyMesh,
      ox: Float, oy: Float, qx: Float, qy: Float, ex: Float, ey: Float,
      oR: Float, fr: Float, color: Int, t: Float,
  ) {
    val baseA = ((color ushr 24) and 0xFF) * MOTE_ALPHA
    val rgb = color and 0x00FFFFFF
    val phase = (t * MOTE_SPEED) % 1f // one mote per wire at a time
    val u = 1f - phase // u: 1 = child (P2), 0 = parent (P0); the mote drifts child → parent
    val omu = 1f - u
    val px = omu * omu * ox + 2f * omu * u * qx + u * u * ex
    val py = omu * omu * oy + 2f * omu * u * qy + u * u * ey
    val f0 = if (oR > 0f) (hypot(px - ox, py - oy) / oR).coerceIn(0f, 1f) else 1f // 0 at parent
    val f1 = if (fr > 0f) (hypot(px - ex, py - ey) / fr).coerceIn(0f, 1f) else 1f // 0 at child
    val a = (baseA * f0 * f1).toInt()
    if (a > 2) {
      Zappy.circlePtsInto(moteCircle, px, py, MOTE_R, MOTE_SEG)
      Zappy.drawLineSeq(mesh, moteCircle, MOTE_W, (a shl 24) or rgb)
    }
  }

  /** Render [pts] as dashes; each dash's alpha fades to 0 within [oR] of the origin and [fr] of the end. */
  private fun dashFade(
      mesh: ZappyMesh, pts: FloatArray,
      ox: Float, oy: Float, oR: Float, fcx: Float, fcy: Float, fr: Float, color: Int,
      dash: Float = WIRE_DASH, gap: Float = WIRE_GAP,
  ) {
    val period = dash + gap
    val baseA = (color ushr 24) and 0xFF
    val rgb = color and 0x00FFFFFF
    var traveled = 0f
    for (s in 0 until pts.size / 2 - 1) {
      val ax = pts[2 * s]; val ay = pts[2 * s + 1]
      val bx = pts[2 * s + 2]; val by = pts[2 * s + 3]
      val segLen = hypot(bx - ax, by - ay)
      if (segLen < 1e-4f) continue
      var u0 = 0f
      while (u0 < segLen) {
        val phase = (traveled + u0) % period
        val on = phase < dash
        val span = if (on) dash - phase else period - phase
        val u1 = minOf(segLen, u0 + span)
        if (on) {
          val x0 = ax + (bx - ax) * (u0 / segLen); val y0 = ay + (by - ay) * (u0 / segLen)
          val x1 = ax + (bx - ax) * (u1 / segLen); val y1 = ay + (by - ay) * (u1 / segLen)
          val mx = (x0 + x1) * 0.5f; val my = (y0 + y1) * 0.5f
          val f0 = if (oR > 0f) (hypot(mx - ox, my - oy) / oR).coerceIn(0f, 1f) else 1f
          val f1 = if (fr > 0f) (hypot(mx - fcx, my - fcy) / fr).coerceIn(0f, 1f) else 1f
          val a = (baseA * f0 * f1).toInt()
          if (a > 1) {
            seg4[0] = x0; seg4[1] = y0; seg4[2] = x1; seg4[3] = y1
            Zappy.drawLineSeq(mesh, seg4, WIRE_W, (a shl 24) or rgb)
          }
        }
        u0 = u1
      }
      traveled += segLen
    }
  }

  /** Sample a quadratic Bézier (P0, control Q, P2) into [n]+1 interleaved x,y points. */
  private fun quadPts(
      p0x: Float, p0y: Float, qx: Float, qy: Float, p2x: Float, p2y: Float, n: Int,
  ): FloatArray {
    val out = FloatArray((n + 1) * 2)
    for (i in 0..n) {
      val u = i.toFloat() / n; val m = 1f - u
      out[i * 2] = m * m * p0x + 2f * m * u * qx + u * u * p2x
      out[i * 2 + 1] = m * m * p0y + 2f * m * u * qy + u * u * p2y
    }
    return out
  }

  /** Ordinal marker: [count] small axis-aligned dots in a row centred on (x,y). */
  private fun pips(g: GuiGraphicsExtractor, x: Float, y: Float, count: Int, color: Int) {
    val spacing = 4f
    val start = x - (count - 1) * spacing / 2f
    for (i in 0 until count) {
      val px = (start + i * spacing).toInt(); val py = y.toInt()
      g.fill(px - 1, py - 1, px + 1, py + 1, color)
    }
  }

  // ── pass 2: circles / labels (on top) ──────────────────────────────────────

  private fun drawCircles(
      g: GuiGraphicsExtractor,
      layout: EditorLayout,
      node: Node,
      t: Float,
      diag: EditorDiagnostics,
  ) {
    if (node is RootNode) {
      drawRootShape(g, layout, node, t, diag)
      node.glyphs.forEach { eff ->
        if (layout.isCollapsed(eff)) {   // 2b: collapsed effect — fan hidden, badge instead.
          val a = layout.effectAnchor(node, layout.pos(node), node.glyphs.indexOf(eff))
          collapsedBadge(g, a.x, a.y, GLYPH_RING + BADGE_GAP, layout.hiddenDepth(eff), t)
        }
        // Recurse into children still shown (laid out) or fading out from a fresh collapse (2b ease+fade).
        eff.inputs.forEach { it.child?.let { c -> if (drawn(layout, c)) drawCircles(g, layout, c, t, diag) } }
      }
    } else {
      // Grow/fade: a node's alpha eases 0→1 (appear) or 1→0 (collapsing/dying); multiply, so a dying
      // subtree's decay alpha still applies. Root is excluded — it has no appear entry.
      val prev = alphaMul
      alphaMul = prev * layout.nodeAppear(node)
      drawNodeShape(g, layout, node, t, diag)
      if (layout.isCollapsed(node)) {  // 2b: badge orbits the collapsed node, one dot per hidden depth.
        val p = nodePos(layout, node, t)
        collapsedBadge(g, p.x, p.y, layout.radiusOf(node) + BADGE_GAP, layout.hiddenDepth(node), t)
      }
      alphaMul = prev
      node.slots().forEach { it.child?.let { c -> if (drawn(layout, c)) drawCircles(g, layout, c, t, diag) } }
      // Type-2: a ConditionNode's compound-operand subtrees (length/plus inputs) render like any node.
      if (node is ConditionNode)
          node.operandSlots().forEach { it.second.child?.let { c -> if (drawn(layout, c)) drawCircles(g, layout, c, t, diag) } }
    }
  }

  private fun drawRootShape(
      g: GuiGraphicsExtractor,
      layout: EditorLayout,
      root: RootNode,
      t: Float,
      diag: EditorDiagnostics,
  ) {
    val p = layout.pos(root)
    val innerR = EditorLayout.ROOT_R
    val outerR = innerR + EditorLayout.GAP_W

    zappyCircle(g, p.x, p.y, innerR, INK, t, seed(root).toDouble())
    // §9c: outer-arc opening at lower-left — leaving a gap centred on GAP_CENTER.
    val gapDeg = Math.toDegrees(GAP_CENTER.toDouble())
    if (root.outerClosed)
        zappyCircle(g, p.x, p.y, outerR, FAINT, t, seed(root) + 9.0)
    else
        zappyArc(
            g, p.x, p.y, outerR,
            rad(gapDeg - GAP_HALF_DEG),
            rad(gapDeg + GAP_HALF_DEG - 360.0),
            if (diag.ready) EditorTheme.READY else FAINT,
            t, seed(root) + 9.0,
        )

    // Root gap (embed slot): embed + activation as separate forms, spread across the opening (the
    // unfilled span of the outer arc, now lower-left); a faint marker when both are empty.
    val bandR = (innerR + outerR) / 2f
    // No empty-gap indicator circle: the band/arc itself is the slot. Glyphs drawn only when present.
    val gapGlyphs: List<Pair<String, Any?>> = buildList {
      root.embed?.let { add(it.id to it) }                 // embed has identity → can fade on removal
      root.activation?.let { add(it to null) }             // activation is a bare id → no fade key
    }
    val gapN = gapGlyphs.size
    gapGlyphs.forEachIndexed { i, (gid, key) ->
      val a = GAP_CENTER + if (gapN == 1) 0f else GAP_HALF_ARC * (2f * i / (gapN - 1) - 1f)
      glyph(g, p.x + bandR * cos(a), p.y + bandR * sin(a), gid, GLYPH_RING, t, seed(root) + 80.0 + i, a - TOP, key = key)
    }

    // Inner ordered effect list on a ring, clockwise from top; each effect faces the centre (§ST6).
    // 1.2: the root no longer has a target triangle — targeting is per-effect (each effect's target
    // is an argument circle).
    root.glyphs.forEachIndexed { i, eff ->
      val a = layout.effectAnchor(root, p, i)
      // (no edge-bloom on root effect glyphs for now — they share the inner circle, no own container)
      glyph(g, a.x, a.y, eff.id, GLYPH_RING, t, seed(root) + 100.0 + i, atan2(a.y - p.y, a.x - p.x) - TOP, key = eff)
    }
  }

  private fun drawNodeShape(
      g: GuiGraphicsExtractor,
      layout: EditorLayout,
      node: Node,
      t: Float,
      diag: EditorDiagnostics,
  ) {
    val p = nodePos(layout, node, t)
    val r = layout.radiusOf(node)

    // 3.0: a number circle shows its digit/sign/point glyphs evenly on a ring, clockwise from top
    // (a lone digit sits centred). Digits stay upright — not rotated to face the centre.
    if (node is NumberNode) {
      glow(g, p.x, p.y, r, node, sides = 0, startAngle = 0f, color = INK)
      zappyCircle(g, p.x, p.y, r, INK, t, seed(node).toDouble())
      node.glyphs.forEachIndexed { i, gi ->
        val ap = layout.digitAppear(gi) // 0→1 grow/fade-in (and slide on reorder), eased in EditorLayout
        if (ap < 0.01f) return@forEachIndexed
        val dp = layout.digitPos(node, i)
        val prev = alphaMul
        alphaMul = prev * ap
        glyph(g, dp.x, dp.y, gi.id, EditorLayout.NUM_DIGIT_R, t, seed(node) + 50.0 + i, key = gi)
        alphaMul = prev
      }
      return
    }

    val head = node.head

    // Type-2: a ConditionNode is a headless container circle with a flat ring of comparison tokens
    // (bare glyphs, like number digits) inside; its then/otherwise branches fan outside (normal
    // recursion). It is itself the single child of an if_else node.
    if (node is ConditionNode) {
      glow(g, p.x, p.y, r, node, sides = 0, startAngle = 0f, color = INK)
      drawCondition(g, layout, node, p, r, t)
      return
    }

    // 1.2: a placed entity selector (self/single/area) is a triangle, not a circle; its glyph sits
    // inside it and any sub-input (area's radius) hangs off as a normal child circle.
    if (head?.def?.returns == ValueType.ENTITY) {
      glow(g, p.x, p.y, r, node, sides = 3, startAngle = TRI_START, color = ACCENT)
      zappyTriangle(g, p.x, p.y, r, 0f, ACCENT, t, seed(node) + 3.0)
      glyph(g, p.x, p.y, head.id, r * TRI_GLYPH_FIT, t, seed(node) + 50.0, key = head)
      return
    }

    // 1.6: a single-glyph node container encodes its structural role (circles are reserved for the
    // multi-glyph root + number). The shape morphs out of the ghost circle as the node appears.
    val spec = containerSpec(node)
    glow(g, p.x, p.y, r, node, sides = spec.sides, startAngle = spec.startAngle, color = INK)
    containerShape(g, p.x, p.y, r, spec, layout.nodeMorph(node), INK, t, seed(node).toDouble())

    // Head glyph is always centred now (1.2 — the subject triangle moved outside the circle).
    if (head != null) glyph(g, p.x, p.y, head.id, r * spec.glyphFit, t, seed(node) + 50.0, key = head)
    else label(g, p.x, p.y, "?")

    if (node.needsSubject) drawSubject(g, layout, node, p, r, t)
  }

  /**
   * 1.2: a node's subject triangle sits just outside the circle, joined by a short stub. Filled →
   * a solid triangle holding the selector glyph; empty → a faint ghost triangle that fades in like
   * a value-slot ghost (the missing-required cue moves to the tree panel, item 2.0).
   */
  private fun drawSubject(g: GuiGraphicsExtractor, layout: EditorLayout, node: Node, p: EditorLayout.P, r: Float, t: Float) {
    val tp = layout.subjectTriPos(node)
    val rc = layout.pos(layout.root)
    val triR = EditorLayout.TRI_NODE
    val filled = node.triangle
    // 2b: the subject lives off the mandala, so it eases/fades on its own — fading out and retracting
    // into the node as it collapses (show: 1→0), in (0→1) on expand. Position lerps centre↔outside.
    val prev = alphaMul
    if (filled != null) {
      val show = layout.subjectShow(node)
      if (show < 0.01f) return
      val sx = lerp(p.x, tp.x, show); val sy = lerp(p.y, tp.y, show)
      alphaMul = prev * show
      wire(g, p.x, p.y, sx, sy, rc.x, rc.y, ACCENT, t, false, fadeR = triR, originR = r)
      glow(g, sx, sy, triR, filled, sides = 3, startAngle = TRI_START, color = ACCENT) // subject triangle: its own element
      zappyTriangle(g, sx, sy, triR, 0f, ACCENT, t, seed(node) + 3.0)
      glyph(g, sx, sy, filled.id, triR * TRI_GLYPH_FIT, t, seed(node) + 70.0, key = filled)
      alphaMul = prev
    } else {
      val appear = layout.subjectGhostAppear(node)
      if (appear < 0.01f) return
      val sx = lerp(p.x, tp.x, appear); val sy = lerp(p.y, tp.y, appear)
      alphaMul = prev * appear
      wire(g, p.x, p.y, sx, sy, rc.x, rc.y, GHOST, t, false, fadeR = triR, originR = r)
      zappyTriangle(g, sx, sy, triR, 0f, GHOST, t, seed(node) + 3.0)
      alphaMul = prev
    }
  }

  /**
   * Type-2 condition container: a headless circle with the comparison token list on a ring inside it —
   * each token a *bare* glyph (no outline) eased + faded like a number digit, an accessor token also
   * drawing its subject just outside the circle. then/otherwise (this node's two slots) are drawn by
   * the normal recursion.
   */
  private fun drawCondition(
      g: GuiGraphicsExtractor,
      layout: EditorLayout,
      node: ConditionNode,
      p: EditorLayout.P,
      r: Float,
      t: Float,
  ) {
    zappyCircle(g, p.x, p.y, r, INK, t, seed(node).toDouble())

    node.tokens.forEachIndexed { i, tok ->
      val ap = layout.tokenAppear(tok)
      if (ap < 0.01f) return@forEachIndexed
      val tp = layout.tokenPos(node, i)
      val prev = alphaMul
      alphaMul = prev * ap
      val th = tok.head
      if (th != null) glyph(g, tp.x, tp.y, th.id, EditorLayout.NUM_DIGIT_R, t, seed(tok) + 50.0, key = th)
      else label(g, tp.x, tp.y, "?")
      if (tok.needsSubject) drawTokenSubject(g, layout, node, tok, i, tp, t)
      alphaMul = prev
    }
  }

  /** An accessor condition token's subject: a small triangle just outside the circle (position owned by
   *  [EditorLayout.tokenSubjectPos] so hit-testing matches), joined by a short stub (filled → glyph;
   *  empty → faint ghost). */
  private fun drawTokenSubject(
      g: GuiGraphicsExtractor,
      layout: EditorLayout,
      ifNode: ConditionNode,
      tok: Node,
      i: Int,
      tp: EditorLayout.P,
      t: Float,
  ) {
    val sp = layout.tokenSubjectPos(ifNode, i)
    val triR = EditorLayout.TRI_NODE * 0.55f
    val rc = layout.pos(layout.root)
    val filled = tok.triangle
    if (filled != null) {
      wire(g, tp.x, tp.y, sp.x, sp.y, rc.x, rc.y, ACCENT, t, false, fadeR = triR, originR = EditorLayout.NUM_DIGIT_R)
      zappyTriangle(g, sp.x, sp.y, triR, 0f, ACCENT, t, seed(tok) + 3.0)
      glyph(g, sp.x, sp.y, filled.id, triR * TRI_GLYPH_FIT, t, seed(tok) + 70.0, key = filled)
    } else {
      zappyTriangle(g, sp.x, sp.y, triR, 0f, GHOST, t, seed(tok) + 3.0)
    }
  }

  // ── helpers ──────────────────────────────────────────────────────────────

  /**
   * Each root effect glyph paired with its anchor (clockwise from top), from the layout's geometry.
   */
  private fun seed(node: Node): Float = (System.identityHashCode(node) % 1000) / 7f

  // One O(n) DFS mirroring the render recursion (effects' arg children = depth 1, nested deeper), so
  // jitter doesn't pay an O(n²) parent-scan per node. Effects and the root aren't entered → depth 0.
  private fun buildDepths(root: RootNode) {
    depths.clear()
    root.glyphs.forEach { eff -> eff.inputs.forEach { s -> s.child?.let { depthWalk(it, 1) } } }
  }

  private fun depthWalk(node: Node, d: Int) {
    depths[node] = d
    node.slots().forEach { s -> s.child?.let { depthWalk(it, d + 1) } }
  }

  // Ambient depth jitter: a node sways slowly about its laid-out position, amplitude and speed both
  // growing (capped) with depth so the extremities strain most. Scaled by [unrest] (P(drift)); the
  // root/effects (depth 0) never move. Deterministic in (node, t), so a node's shape and the wire
  // endpoints that reference it stay coincident within a frame.
  private fun nodePos(layout: EditorLayout, node: Node, t: Float): EditorLayout.P {
    val p = layout.pos(node)
    if (unrest <= 0f) return p
    val depth = (depths[node] ?: 0).coerceAtMost(JITTER_DEPTH_CAP)
    if (depth <= 0) return p
    val df = depth.toFloat() / JITTER_DEPTH_CAP
    val speed = (JITTER_BASE + JITTER_DEPTH_K * depth).coerceAtMost(JITTER_MAX_SPEED)
    val amp = unrest * JITTER_AMP * df
    val ph = seed(node)
    return EditorLayout.P(p.x + amp * sin(t * speed + ph), p.y + amp * cos(t * speed * 1.3f + ph))
  }

  private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

  /** Shortest signed equivalent of angle [a] in (−π, π], so a fly-in rotation lerps the short way from 0. */
  private fun normRot(a: Float): Float {
    var x = a
    while (x > PI.toFloat()) x -= TWO_PI
    while (x < -PI.toFloat()) x += TWO_PI
    return x
  }

  /** Per-channel ARGB lerp [a]→[b] at [t] (alpha included). */
  private fun lerpArgb(a: Int, b: Int, t: Float): Int {
    fun ch(sh: Int): Int {
      val x = (a ushr sh) and 0xFF; val y = (b ushr sh) and 0xFF
      return (x + (y - x) * t).toInt().coerceIn(0, 255)
    }
    return (ch(24) shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
  }

  private fun label(g: GuiGraphicsExtractor, cx: Float, cy: Float, text: String) {
    g.textRenderer()
        .accept(TextAlignment.CENTER, cx.toInt(), (cy - 4f).toInt(), Component.literal(text))
  }

  /**
   * A committed glyph (T3.4): its canonical drawing form, centred on [cx],[cy]. Scale is grid-tied
   * (item 4): the form's bbox diagonal is normalized to the slot (radius [displayR]) with a sublinear
   * size curve (GLYPH_SIZE_K), so a 10×10 form ~fills the slot and smaller forms read only mildly smaller (the
   * slot budget — keeps tight triangle targets from overflowing). Form space is y-up, screen y-down.
   * The stroke is a Hex-style zappy double line (§10): the bare grid polyline is wobbled by
   * [Zappy.makeZappy] (animated by [t], noise lane chosen by [seed]) then drawn as a dark outer +
   * light inner pass, with hexagon spots at the bare nodes (makeZappy keeps them un-wobbled, so the
   * spots sit on the line). A closed form's polyline already closes (first==last). Formless glyphs
   * (`val_1`/`val_10`/`if_*`) fall back to the text label.
   */
  private fun glyph(
      g: GuiGraphicsExtractor,
      cx: Float,
      cy: Float,
      id: String,
      displayR: Float,
      t: Float,
      seed: Double,
      faceAngle: Float = 0f,
      key: Any? = null,
  ) {
    val form = GlyphForms.formOf(id) ?: return label(g, cx, cy, shortId(id))
    if (key != null) lastGlyphPose[key] = GlyphPose(cx, cy, id, displayR, faceAngle, seed) // S5b: for a fade on removal
    val cells = form.cells()
    // One pass for the bbox (was four minOf/maxOf scans).
    var minX = cells[0].x; var maxX = minX; var minY = cells[0].y; var maxY = minY
    for (i in cells.indices) {
      val c = cells[i]
      if (c.x < minX) minX = c.x; if (c.x > maxX) maxX = c.x
      if (c.y < minY) minY = c.y; if (c.y > maxY) maxY = c.y
    }
    val bx = (minX + maxX) / 2f
    val by = (minY + maxY) / 2f
    // Rotation-invariant fit: scale so the cell farthest from the pivot (the bbox centre = the rotation
    // pivot) lands at GLYPH_FILL·displayR. The glyph then fills the same circular slot at every facing
    // angle — a square no longer bulges past the frame at 45°, a diamond no longer shrinks. [displayR] is
    // the slot *radius*. s = world units per form-cell.
    var maxR = 0.5f
    for (i in cells.indices) { val d = hypot(cells[i].x - bx, cells[i].y - by); if (d > maxR) maxR = d }
    val s = GLYPH_FILL * displayR / maxR

    // S4 fly-in: ease the just-recognized glyph from its drawn pose to this live target pose (which still
    // tracks the S3-reflowed anchor), colour gold→INK. Absent key / no record → draw at the target pose.
    var fcx = cx; var fcy = cy; var fs = s; var frot = faceAngle; var col = INK
    key?.let { flyIns[it] }?.let { fly ->
      fly.p = approach(fly.p, 1f, dt, FLY_RATE)
      val p = fly.p
      fcx = lerp(fly.fromCx, cx, p)
      fcy = lerp(fly.fromCy, cy, p)
      fs = lerp(fly.fromScale, s, p)
      frot = lerp(0f, normRot(faceAngle), p)
      col = lerpArgb(EditorTheme.STROKE, INK, p) // fly-in lerps stroke ink → neutral ink as it lands
      if (p > 0.99f) flyIns.remove(key)
    }

    // §ST6: rotate the form so its bottom faces the circle centre (frot clockwise, screen y-down).
    val ca = cos(frot); val sa = sin(frot)
    val bare = FloatArray(cells.size * 2)
    cells.forEachIndexed { i, c ->
      val lx = (c.x - bx) * fs
      val ly = -(c.y - by) * fs           // form is y-up, screen y-down
      bare[i * 2] = fcx + lx * ca - ly * sa
      bare[i * 2 + 1] = fcy + lx * sa + ly * ca
    }
    val pts =
        if (wobble < WOBBLE_EPS) bare
        else Zappy.makeZappy(bare, variance = GLYPH_VARIANCE * wobble, seed = seed, time = t)
    val mesh = frameMesh.also { it.clear() }
    Zappy.drawLineSeq(mesh, pts, GLYPH_W_OUTER, col)
    Zappy.drawLineSeq(mesh, pts, GLYPH_W_INNER, Zappy.screen(col))
    val spotCol = Zappy.dodge(col)
    var i = 0
    while (i < bare.size) {
      Zappy.drawSpot(mesh, bare[i], bare[i + 1], GLYPH_SPOT_R, spotCol)
      i += 2
    }
    submit(g, mesh)
  }

  /**
   * 2b: [count] tiny zappy dots evenly spaced on an orbit of radius [orbitR] around ([cx],[cy]), the
   * whole ring rotating with time [t]. One dot per hidden depth level marks a collapsed subtree; faded
   * by the caller's [alphaMul]. No dots → nothing drawn (defensive; a collapsible node has ≥1).
   */
  private fun collapsedBadge(g: GuiGraphicsExtractor, cx: Float, cy: Float, orbitR: Float, count: Int, t: Float) {
    if (count <= 0) return
    val base = t * BADGE_SPEED
    val mesh = frameMesh.also { it.clear() }
    val h = BADGE_DOT_R
    for (i in 0 until count) {
      val a = base + TWO_PI * i / count
      val dx = cx + orbitR * cos(a); val dy = cy + orbitR * sin(a)
      // Crisp filled square (a tiny circle wobbles at this size), spun by its orbit angle so it floats.
      val ca = cos(a); val sa = sin(a)
      fun corner(ox: Float, oy: Float) = (dx + (ox * ca - oy * sa)) to (dy + (ox * sa + oy * ca))
      val (ax, ay) = corner(-h, -h); val (bx, by) = corner(h, -h)
      val (px, py) = corner(h, h); val (qx, qy) = corner(-h, h)
      mesh.quad(ax, ay, bx, by, px, py, qx, qy, FAINT)
    }
    submit(g, mesh)
  }

  // ── zappy shape helpers (ST7) ──────────────────────────────────────────────

  /** A thin straight zappy line in the *current* pose space — used for the screen-space comment leader
   *  (1.8), drawn after the camera pose is popped so it stays a constant size. */
  fun overlayLine(g: GuiGraphicsExtractor, x0: Float, y0: Float, x1: Float, y1: Float, color: Int) {
    val mesh = frameMesh.also { it.clear() }
    seg4[0] = x0; seg4[1] = y0; seg4[2] = x1; seg4[3] = y1
    Zappy.drawLineSeq(mesh, seg4, 1f, color)
    submit(g, mesh)
  }

  /** Hand one frame's [mesh] to the GUI as a world-space [ZappyElement] (camera baked into the pose). */
  private fun submit(g: GuiGraphicsExtractor, mesh: ZappyMesh) {
    if (mesh.isEmpty) return
    val colors = mesh.colors()
    if (alphaMul < 0.999f) {
      for (i in colors.indices) {
        val a = (((colors[i] ushr 24) and 0xFF) * alphaMul).toInt().coerceIn(0, 255)
        colors[i] = (a shl 24) or (colors[i] and 0x00FFFFFF)
      }
    }
    // Inside draw() the pose/clip are captured once; overlayLine (outside draw) falls back to live values.
    val pose = framePose ?: Matrix3x2f(g.pose())
    val clip = frameClip ?: ScreenRectangle(0, 0, g.guiWidth(), g.guiHeight())
    g.guiRenderState.addGuiElement(ZappyElement(mesh.verts(), colors, pose, clip, null))
  }

  /** Draw a prebuilt polyline [pts] as the double-line in [color] (outer) + [Zappy.screen] (inner core). */
  private fun drawDouble(g: GuiGraphicsExtractor, pts: FloatArray, outerW: Float, innerW: Float, color: Int) {
    val mesh = frameMesh.also { it.clear() }
    Zappy.drawLineSeq(mesh, pts, outerW, color)
    Zappy.drawLineSeq(mesh, pts, innerW, Zappy.screen(color))
    submit(g, mesh)
  }

  /** A [makeZappy]-wobbled double-line over [bare] (per-segment hop wobble — for short forms/triangles). */
  private fun zappyStroke(
      g: GuiGraphicsExtractor, bare: FloatArray, outerW: Float, innerW: Float, color: Int,
      variance: Float, kink: Float, hops: Int, seed: Double, t: Float,
  ) = drawDouble(
      g,
      if (wobble < WOBBLE_EPS) bare
      else Zappy.makeZappy(bare, hops = hops, variance = variance * wobble, kinkChance = kink, seed = seed, time = t),
      outerW, innerW, color)

  private fun zappyCircle(g: GuiGraphicsExtractor, cx: Float, cy: Float, r: Float, color: Int, t: Float, seed: Double) {
    val seg = (r * 0.6f).toInt().coerceIn(28, 72)
    val pts =
        if (wobble < WOBBLE_EPS) Zappy.circlePts(cx, cy, r, seg)
        else Zappy.wobblyArcPts(cx, cy, r, 0f, TWO_PI, seg, CIRCLE_AMP * wobble, CIRCLE_FREQ, CIRCLE_SPEED, t, seed, taperEnds = false)
    drawDouble(g, pts, CIRCLE_W_OUTER, CIRCLE_W_INNER, color)
  }

  private fun zappyArc(
      g: GuiGraphicsExtractor, cx: Float, cy: Float, r: Float, a0: Float, a1: Float, color: Int, t: Float, seed: Double,
  ) {
    val seg = (r * 0.6f * abs(a1 - a0) / TWO_PI).toInt().coerceIn(8, 72)
    val pts =
        if (wobble < WOBBLE_EPS) Zappy.arcPts(cx, cy, r, a0, a1, seg)
        else Zappy.wobblyArcPts(cx, cy, r, a0, a1, seg, CIRCLE_AMP * wobble, CIRCLE_FREQ, CIRCLE_SPEED, t, seed, taperEnds = true)
    drawDouble(g, pts, CIRCLE_W_OUTER, CIRCLE_W_INNER, color)
  }

  /**
   * A closed regular [sides]-gon (circumradius [r]) as a zappy loop. The first vertex sits at
   * [rotation]+[startAngle]; the loop repeats the first corner so [Zappy.makeZappy] pins & closes it.
   * Shared by the triangle (target/subject) and rhombus (single-glyph) containers.
   */
  private fun zappyPolygon(
      g: GuiGraphicsExtractor, cx: Float, cy: Float, r: Float, sides: Int, rotation: Float, startAngle: Float,
      color: Int, t: Float, seed: Double, outerW: Float, innerW: Float, variance: Float, kink: Float,
  ) {
    val bare = FloatArray((sides + 1) * 2)
    for (i in 0..sides) {
      val a = rotation + startAngle + TWO_PI * (i % sides) / sides
      bare[i * 2] = cx + r * cos(a)
      bare[i * 2 + 1] = cy + r * sin(a)
    }
    zappyStroke(g, bare, outerW, innerW, color, variance, kink, 6, seed, t)
  }

  /**
   * Subtask 2: bloom [element]'s silhouette when it is the selected (bright) or hovered (faint) target —
   * selected wins. The intensity eases per element ([glowAnim]) so it fades in/out. The bloom is a band
   * brightest ON the outline (in [color], lifted toward white as it intensifies) fading to transparent
   * both inward ([GLOW_INNER]·r) and outward ([GLOW_R]·r), so the shape appears to glow and a wobbling
   * outline never opens a gap. [sides]=0 draws a circular annulus (nodes); [sides]≥3 a [sides]-gon band
   * from [startAngle] (selectors, matching [zappyPolygon]). Call **before** the shape/glyph so the light
   * reads behind it; runs inside the element's current [alphaMul], so it fades with collapse/decay too.
   */
  private fun glow(g: GuiGraphicsExtractor, cx: Float, cy: Float, r: Float, element: Any, sides: Int, startAngle: Float, color: Int) {
    val target = when {
      element === selected -> 1f
      element === hovered -> GLOW_HOVER
      else -> 0f
    }
    val cur = approach(glowAnim[element] ?: 0f, target, dt, GLOW_RATE)
    if (cur < 0.01f) { glowAnim.remove(element); return }
    glowAnim[element] = cur
    val a = (cur * GLOW_MAX_A * 255f).toInt().coerceIn(0, 255)
    val rim = (lerpArgb(color, -0x1, cur * GLOW_WHITEN) and 0x00FFFFFF) or (a shl 24) // peak, on the outline
    val edge = rim and 0x00FFFFFF // same hue, alpha 0 → the fade-out edges
    val n = if (sides <= 0) GLOW_SEG else sides
    val start = if (sides <= 0) 0f else startAngle
    val mesh = frameMesh
    mesh.clear()
    glowBand(cx, cy, n, start, r * GLOW_INNER, edge, r, rim) // inward bloom
    glowBand(cx, cy, n, start, r, rim, r * GLOW_R, edge)     // outward bloom
    submit(g, mesh)
  }

  /** One gradient band between two concentric [n]-point rings (radii [r0]/[r1], colours [c0]/[c1]),
   *  appended to [frameMesh]; the per-vertex colour gives a perpendicular [c0]→[c1] gradient. */
  private fun glowBand(cx: Float, cy: Float, n: Int, start: Float, r0: Float, c0: Int, r1: Float, c1: Int) {
    val mesh = frameMesh
    var p0x = cx + r0 * cos(start); var p0y = cy + r0 * sin(start)
    var p1x = cx + r1 * cos(start); var p1y = cy + r1 * sin(start)
    for (k in 1..n) {
      val ang = start + TWO_PI * k / n
      val a0x = cx + r0 * cos(ang); val a0y = cy + r0 * sin(ang)
      val a1x = cx + r1 * cos(ang); val a1y = cy + r1 * sin(ang)
      mesh.vertex(p0x, p0y, c0); mesh.vertex(p1x, p1y, c1); mesh.vertex(a1x, a1y, c1); mesh.vertex(a0x, a0y, c0)
      p0x = a0x; p0y = a0y; p1x = a1x; p1y = a1y
    }
  }

  /** Equilateral triangle (circumradius [r], [rotation] rad) as a closed zappy loop in its own [color]. */
  private fun zappyTriangle(
      g: GuiGraphicsExtractor, cx: Float, cy: Float, r: Float, rotation: Float, color: Int, t: Float, seed: Double,
  ) = zappyPolygon(
      g, cx, cy, r, 3, rotation, (PI / 2.0).toFloat(), color, t, seed,
      TRI_W_OUTER, TRI_W_INNER, TRI_VARIANCE, TRI_KINK)

  /**
   * 1.6: the single-glyph container's shape, by structural role. An accessor (reads a property from a
   * subject) is a pointy-top **hexagon** (vertices top & bottom → flat vertical left/right edges); an
   * operator (transforms value inputs) is a **rhombus**. A future glyph just supplies its own
   * ([sides], [startAngle]) here and the canonical draw + ghost morph follow automatically.
   */
  private data class ContainerSpec(val sides: Int, val startAngle: Float, val glyphFit: Float)

  private fun containerSpec(node: Node): ContainerSpec =
      if (node.needsSubject) ContainerSpec(6, (-PI / 2.0).toFloat(), HEX_GLYPH_FIT)
      else ContainerSpec(4, (-PI / 2.0).toFloat(), RHOMBUS_GLYPH_FIT)

  /**
   * Draw a single-glyph container, morphing the ghost **circle** into the [spec] polygon by [morph]
   * (= [EditorLayout.nodeMorph], a slower, alpha-independent factor so the transition reads). At
   * `morph=0` it's the [EditorLayout.GHOST_R] circle the empty slot showed; as `morph→1` the radial
   * profile lerps to the polygon (edges deflate to corners while it shrinks to [r]) — one continuous
   * "the ghost springs into the glyph's shape". Settled (`morph≈1`) draws the crisp canonical polygon
   * so the resting look matches [zappyPolygon].
   */
  private fun containerShape(
      g: GuiGraphicsExtractor, cx: Float, cy: Float, r: Float, spec: ContainerSpec,
      morph: Float, color: Int, t: Float, seed: Double,
  ) {
    if (morph >= 0.999f) {
      zappyPolygon(g, cx, cy, r, spec.sides, 0f, spec.startAngle, color, t, seed,
          RHOMBUS_W_OUTER, RHOMBUS_W_INNER, RHOMBUS_VARIANCE, RHOMBUS_KINK)
      return
    }
    val ghostR = EditorLayout.GHOST_R
    val bare = FloatArray((MORPH_SAMPLES + 1) * 2)
    for (i in 0..MORPH_SAMPLES) {
      val th = TWO_PI * (i % MORPH_SAMPLES) / MORPH_SAMPLES
      val rr = lerp(ghostR, polyRadius(th, r, spec.sides, spec.startAngle), morph)
      bare[i * 2] = cx + rr * cos(th)
      bare[i * 2 + 1] = cy + rr * sin(th)
    }
    val pts =
        if (wobble < WOBBLE_EPS) bare
        else Zappy.makeZappy(bare, variance = RHOMBUS_VARIANCE * wobble, seed = seed, time = t)
    drawDouble(g, pts, RHOMBUS_W_OUTER, RHOMBUS_W_INNER, color)
  }

  /**
   * Boundary distance from the centre along angle [th] for a regular [sides]-gon of circumradius [R]
   * with its first vertex at [startAngle]: [R] at a vertex, the apothem `R·cos(π/n)` at an edge midpoint.
   */
  private fun polyRadius(th: Float, R: Float, sides: Int, startAngle: Float): Float {
    val seg = TWO_PI / sides
    var a = (th - startAngle) % seg
    if (a < 0f) a += seg
    val half = (PI / sides).toFloat()
    return R * cos(half) / cos(a - half)
  }

  private fun rad(deg: Double): Float = (deg * PI / 180.0).toFloat()
}
