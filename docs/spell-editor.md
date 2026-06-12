# Spell Editor — Specification (as-built)

A node-graph spell editor where the graph is an expression tree rendered as
circles. Layout is purely cosmetic; all semantics live in the tree structure and
in per-glyph metadata. This doc reflects the editor after the 1.1/1.2/3.0
redesign; superseded sketches have been removed.

---

## 1. Core model

A spell is a **tree** of nodes.

- **Root node** — drawn as two concentric circles (§3). Its inner circle holds an
  **ordered list of effect glyphs** (the spell is invalid with zero effects),
  optionally interleaved with `timer` glyphs that delay the following effects by
  their `ticks` argument (drag-reorder sets where a delay falls). The root has **no
  target** of its own: targeting is per-effect (1.1).
- **Regular node** — one *head* glyph holding one expression. Its shape signals its
  role (§8b): an ENTITY value is a triangle, an accessor a hexagon, an operator a
  rhombus. An accessor's entity is an ordinary `ENTITY` input child (no special
  "subject" — entities compose like any other value).
- **Number circle** — an ordered sequence of digit/sign/point glyphs, folded to
  one numeric literal (§6).

### Sprouting (central mechanic)

The user never places child circles manually. A glyph's metadata declares its
inputs (ordered, typed); on drop the editor **sprouts** one empty child per
unfilled input, connected by a wire. Children may sprout further children.

- A node is **closed** when every sprouted input holds a type-compatible child.
- The spell is **ready** when every node is closed and no empty sprout remains.

An effect's **slot 0 is always its `ENTITY` target**; remaining slots are its
value args (magnitude, destination, …). So `effect_heal` sprouts a target slot +
a magnitude slot.

### Connections

A wire runs from the parent glyph's centre to the child glyph's centre. It is
drawn dashed, its alpha fading to zero within each end's circumradius, so it meets
any container (circle or triangle) cleanly — **the container is just an indicator
of a working area; the connection is between glyphs** (1.2).

---

## 2. Glyphs and roles (metadata-driven)

A regular node holds exactly one head glyph. The two multi-glyph containers are
the root inner circle (effects) and a number circle (digits).

- **Effect glyphs** (`effect_heal`, `effect_ignite`, …) — independently
  applicable actions, only in the root inner ordered list. Input slot 0 is the
  `ENTITY` target; order is application order.
- **Selectors** (`self`, `area`, `get_raycast_entity`) — `ENTITY`-valued value glyphs that
  fill an effect's (or accessor's) target slot. `area` carries radius + center inputs;
  `get_raycast_entity` carries origin + direction. Rendered as triangles (§8b).
- **Accessors** (`get_entity_feet`, `get_entity_health`, `get_entity_max_health`,
  `get_entity_view_direction`) — a head that reads one property and carries the return
  type; its single `ENTITY` input is the entity read from (any ENTITY value — `self` or
  `get_raycast_entity`), an ordinary child node. There is no `get` companion glyph and no
  "subject" concept.
- **Arithmetic** (`plus`/`minus`/`mul`/`div`) — polymorphic; `plus`/`minus`
  combine two same-typed operands, `mul`/`div` scale a vec3 by a number. Result
  type inferred from operands.

Glyph names follow a **coding convention only** (no enforcement): `effect_`,
`get_`, `block_`, `player_`, `entity_`, with `get` before `entity_`.

---

## 3. Root geometry — the double circle

```
   ┌─ outer arc (open while editing; close it = finalise/commit)
   │   ┌─ gap / "embed slot" (root only)
   │   │   ┌─ inner circle (closed; ordered effect list)
   ▼   ▼   ▼
( (   ( effect_heal  effect_ignite ) ) )
```

- **Inner circle**: the ordered effect list. With >1 glyph they distribute to the
  rim, leaving an emergent empty centre (no explicit central work area, and no
  root triangle — 1.1/1.2).
- **Gap**: empty → bare castable; drop `embed` + an activation (`on_use`) → the
  spell is written to the held focus.
- **Outer arc**: open while editing; closing it commits (gated on validation).
- **Spell-conditions** (Type 1, addendum): root-only zero-arity gates in a
  dedicated ring.

---

## 4. Argument order (correctness-critical)

Order is the **slot index** (assigned at sprout time), never *inferred* from
spatial position. It can be **changed deliberately** by a drag-swap (`ArgSwap`):
dragging a node onto a **same-typed** sibling slot exchanges the two slots'
children — type-gated, so a swap can never make a type-valid-but-wrong arrangement
across differing types, and the ordinal pip keeps the true post-swap order visible.
(This relaxes the original "drag-invariant" rule for the cases where reorder is
actually wanted, e.g. a raycast's origin/direction or `minus`'s two operands.)
Display: an always-visible ordinal pip where each child's wire enters its parent,
shown **only for non-commutative** parents (`minus`, `div`, …); commutative glyphs
(`plus`, `mul`) show none. The same mechanism orders the root effect list; number
digits and condition tokens reorder through their own flat-list drag.

---

## 5. Validation — live

Type checking runs live (the lenient lowering emits a `HOLE` per empty slot, then
`SigilCompiler` reports missing/mismatched values + `ready`). Closing the outer
arc is gated on a clean compile.

> Error presentation is moving into a left tree panel (spec item 2.0); the inline
> red cue for a missing subject was removed in 1.2 pending that panel.

---

## 6. Numbers — digit by digit (3.0)

Numbers are written one glyph at a time inside a single **number circle**: digit
glyphs `val_0`..`val_9`, a sign `val_neg` (×−1, leading only), and `val_dot`
(decimal point, ≤1). The ordered sequence is a positional decimal — `val_1 val_3
val_5` = 135 — folded by the compiler to one `Expr.Num` literal (≤12 digits).

Editor: drawing a digit into an empty `NUMBER` slot creates a `NumberNode`;
drawing more digits over that circle appends them. Digits render evenly on a ring
inside the circle (clockwise from top, upright), the circle widening to fit.

---

## 7. Data type on the edge — hue, flow texture, mana flow (1.6)

The container **shape** channel was taken over by structural role (§9: rhombus /
hexagon / triangle / circle), so data type moved onto the **connection** instead.

- **Edge hue** — each wire is coloured by the `ValueType` it carries (the slot's
  `type`). `client/editor/TypePalette.hue(ValueType)` is the single source of truth
  (low-sat arcane hues; `ENTITY` reuses the amber accent so it matches the entity
  triangle). `EditorRenderer.connectAndRecurse` threads `slot.type` into `wire`.
- **Flow texture** — `BOOL` (gate/trigger) wires dash as discrete **dots**
  (`dash 1.5 / gap 5`); all value types stay the continuous `5/4` stream.
- **Mana flow** — one small bright type-hued mote rides each wire along its bézier
  from child → parent (net current toward the root), fading in at the child
  inradius and out at the parent inradius (same envelope as `dashFade`). Phase is
  time-driven (`MOTE_SPEED`), independent of the fade. The dashed line is dimmed
  (`WIRE_DIM`) so the mote reads brighter. `EditorRenderer.motes`.

`ValueType.shapeClass()` (5 `ShapeClass` buckets) is retained as latent data but is
**not** used for rendering. Pending: role-personality animations (rhombus breathe /
hexagon flash / triangle micro-rotation) and metrics-driven ambient (φ/ξ/μ/drift).

---

## 8. Drawing and placement

Two independent coordinate systems — do not conflate.

### 8a. Drawing grid (shape authoring)

A stroke moves by **16-neighbour** steps encoded as a `GlyphForm` hex string,
**y-up**, translation-invariant and reverse-tolerant. Move indices are **radial,
CCW**: index `i` is the direction at `i·22.5°` — even indices the eight king steps
(`0x0`=(+1,0), `0x2`=(+1,+1), …), odd indices the eight knight steps
(`0x1`=(+2,+1), …); `0xf`=337.5°=(+2,−1); the opposite of a move is `i+8 (mod 16)`.
The grid is hidden until the user zooms in (it is finer than the circles). Strokes
must land in a working sub-region (a circle interior, a triangle, the gap, or an
existing number circle) — strokes on empty canvas are inert annotations.
`StrokeCapture` (extracted from the Screen) owns the capture and logs each
committed stroke's code (logger `LetheGlyphForm`) for authoring.

### 8b. Placement — shape by type

**Render rule: an `ENTITY`-typed value is a triangle; everything else is a
circle** (1.2).

- Every empty slot → a ghost **circle**; the node that fills it morphs the circle
  into its role shape (`nodeMorph`). A placed entity value (`self`/`area`/
  `get_raycast_entity`) → a **triangle** holding the glyph (`area`'s radius/center and
  `get_raycast_entity`'s origin/direction hang off as normal child nodes).
- An accessor's entity is just one of its child nodes (an `ENTITY` input), laid out
  in the mandala fan like any other argument.
- Effect glyphs sit on a ring inside the root inner circle, clockwise from top,
  rotated to face centre. A `NumberNode`'s digits sit on their own ring, upright.
  A lone head glyph is centred.

---

## 9. Rendering — Hex-style "zappy"

All strokes are per-frame animated **zappy double-lines** ported from Hex
Casting's `RenderLib` (`makeZappy`/`drawLineSeq`/`drawSpot`), in `client/render/`
(`Zappy`, `ZappyMesh`, `ZappyElement`, `LetheRenderPipelines`). Geometry constants
live inline in `EditorRenderer`/`Zappy`; **all colours** are named tokens in
`EditorTheme`. `EditorRenderer` reuses one mesh + cached pose/clip + scratch
buffers per frame to keep allocation near-zero.

**26.x GUI seam.** `GuiGraphicsExtractor` exposes only axis-aligned `fill`/`blit`
+ a 2D pose. Arbitrary geometry goes through a custom
`GuiElementRenderState.buildVertices(VertexConsumer)`
(`vc.addVertexWith2DPose(pose, x, y).setColor(argb)`, `POSITION_COLOR`) on a
registered `RenderPipeline`. **Gotcha:** `GuiRenderer.draw` hardwires the QUADS
index buffer for every element regardless of `Mode`, so geometry MUST be
`Mode.QUADS` (4 verts → 0,1,2,2,3,0); a triangle is a degenerate quad. The pose
carries the camera, so geometry is world-space.

**Grid.** One base unit `CELL = 2·ROOT_R/K`, `K=32` (`CELL=6.25`). Node positions
are **not** hand-placed — they come from `SpellLayout` (§10); the grid only governs
glyph-stroke authoring.

| Primitive | How |
|---|---|
| circle / inner / outer ring | smooth low-frequency radial wobble (`wobblyArcPts`), thin double-line |
| triangle (ENTITY value node) | closed 3-pt zappy loop in its own colour, morphed from the ghost circle |
| glyph | form polyline → `makeZappy` → double-line + corner `drawSpot`s |
| wire | **quadratic** bézier centre→centre, bowed perpendicular ∝ angular separation about the root (3b), **dashed**, alpha fading within each end's circumradius (`dashFade`); wobbles only while a node is dragged |
| collapse badge (2b) | rotating filled squares orbiting a collapsed node/effect, one per hidden depth |

---

## 10. Layout — deterministic radial mandala

`SpellLayout` (model source set, headless-provable via `/lethe layouttest`) is a
**pure function `graph → form`**: the same graph — complete or not — yields the
same shape, so `EditorLayout` only **eases** its live positions toward the targets
each `tick` (no node dragging; the lone manual override is whole-graph `rotation`).

- **Scope.** The root is the fixed hub; each effect sits at an evenly-spaced angle
  on the root content ring (`effectAnchor`). `SpellLayout` lays out only the
  **argument subtrees** (depth ≥ 2), each confined to its effect's angular slice.
- **Algorithm.** Per effect, a two-pass radial Reingold–Tilford: weight(v) = leaf
  count → angular share (top-down split); an internal node's angle = centroid of
  its children (bottom-up).
- **Adaptive radius (option C).** Ring radii are computed *per slice* from
  occupancy (`R_d ≥ k_d · NODE_SPAN / fanWidth`, floored, monotonic) — a heavy
  branch reaches further, overlap is structurally impossible. A path-keyed radius
  jitter breaks perfect rings.
- **Animation.** New nodes grow from their parent; a removed/collapsed subtree
  retracts into its parent while fading (`appear`/`isFading`); subjects ease the
  same way off-mandala.

## 11. Tree panel & collapse (1.7 / 1.9 / 2b / 2c)

A collapsible, width-resizable left `TreePanel` (drawn) driven by `TreeController`
(row flatten, error rollup, selection sync, scroll/resize) lists the spell as
indented rows (effects → argument nodes → subjects; root excluded). Fold
state/width persist in `EditorPrefs`. Row click selects + glides the camera and syncs with canvas
selection (clicking a circle highlights its row); the fold **arrow** (or re-clicking
an already-selected node on the canvas) **collapses** it — the subtree drops out of
`SpellLayout` (mandala shrinks), becomes non-interactive, and shows a rotating dot
badge counting hidden depth. **RMB a row deletes** it (shared `deleteTarget` with
canvas RMB).

## 12. Comments (1.8)

Notes pinned to a **graph element** (a node, an effect, or a subject) — not free
floating — so they ride reflow/zoom/collapse via the layout anchor. One per
element. Owned by `CommentLayer`; per-element errors by `ErrorOverlay`; shared
anchor geometry by `OverlayAnchors`, text/box helpers by `OverlayText`. Every commented element shows a gold note badge; the editable box renders
only for the **selected** element, popped radially outward with a leader line, box
width fits the text up to a max. **Select an element + press C** to create/edit
(no selection → C ignored); Esc/click-away blurs (empty notes discarded); a
"notes: all" toggle shows every shown element's box at once. Persisted in
`EditorDraft` by **structural path** (`e<i>` then `s<i>`/`t` steps), resolved
against the rebuilt tree on load (unresolved → dropped).

---

# Conditions — addendum

Two condition types; do not conflate.

## Type 1 — spell-level gate (FROZEN)

Root-only boolean predicates with no inputs (`if_night`, `if_low_health`, …) in a
dedicated ring, ANDed; they fed the ξ selectivity discount. Metadata: role
`SPELL_CONDITION`, returns `BOOL`, arity 0; model field `root.spellConditions`.
**Frozen as of 2026-06** — they served one game-design feature that is on hold; the
code remains but no new work depends on it, and it may be removed. Narrowing-as-discount
is therefore not currently available via comparators (those are *computation*, see below).

## Type 2 — comparisons + `if_else` (implemented)

Comparison glyphs `lt`/`gt`/`le`/`ge`/`eq`/`neq` (BOOL, two NUMBER operands) and an
**`if_else`** that yields one of two branches. Topology: an `if_else` node has exactly
one child — a **`ConditionNode`** — and the two branch slots (`then`/`otherwise`) hang
off *that*. The ConditionNode is a headless container (like a number circle): a flat
ring of comparison tokens `[A op B]` folded by position to `(op A B)`. It lowers (with
its child + branches) to the IR `(if_else (op A B) then otherwise)`; result type is
inferred from the branches (polymorphic).

**`continue`** — a bottom-typed (⊥) sentinel glyph that fills any value slot. Reaching
it at cast aborts the enclosing effect (mana already spent, not refunded). Feed it to an
`if_else` branch to skip an effect when a condition fails — the only way to "no value" a
position/target slot (e.g. `effect_break_block (if_else cond ray_block continue)`).

---

# Gambit — value reuse (implemented)

Reuse one computed value in several places without duplicating its subtree. Draw a **`gambit`**
glyph into any value slot: it lands *unbound* and enters **wiring** — a live tracer follows the
cursor (coloured by legality), LMB binds it to a legal **source** node (any value-producing node on
the unconditional path — not inside an `if_else` branch), RMB/ESC cancel, double-click a gambit to
re-arm. The **`no_effect`** glyph (an inner-ring anchor with one polymorphic input) forces a value
onto the main path so it can be a source. A gambit reads the source's value at cast (memoized once,
shared across all references, surviving `timer` delays).

Links are shown **only on hover**, as a particle flow source → gambit (hover a source → all its
gambits; hover a gambit → its own); there are no persistent wires. **RMB** on a gambit: linked →
unlink, unlinked → delete. An unbound gambit badges "isn't wired to a source yet"; deleting a bound
source leaves the gambit *dangling* (badged). Full design + internals: `docs/gambit-value-reuse.md`.

---

# Worked examples (fixtures — `/lethe editortest`)

### A — AoE heal for missing health, embedded on use

```
(embed (on_use)
  (spell
    (effect_heal (area (number val_1 val_0))
                 (minus (get_entity_max_health self) (get_entity_health self)))
    (effect_ignite (area (number val_1 val_0)) (number val_5))))
```

Heals every entity within radius 10 by the caster's missing health, plus 5 s
ignite; written to the held focus, fires on use.

### B — directional self-teleport

```
(spell
  (effect_teleport self
    (plus (get_entity_feet self)
          (mul (number val_1 val_0) (get_entity_view_direction self)))))
```

Teleports the caster to `xyz + 10 · view_direction` (vec3 arithmetic).
