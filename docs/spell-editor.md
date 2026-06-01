# Spell Editor — Specification

A node-graph spell editor where the graph is an expression tree rendered as
circles. The visual layout is purely cosmetic; all semantics live in the tree
structure and in per-glyph metadata.

---

## 1. Core model

A spell is a **tree** of nodes. There is exactly one **root** node plus a
constellation of child nodes wired to it. Each node corresponds to one
sub-expression; the root's inner circle holds the spell's effect(s).

### Node kinds

- **Root node** — drawn as two concentric circles (see §3). Always present,
  always exactly one. Its inner circle holds an ordered list of *effect* glyphs.
  The root **always** owns a triangle (target slot), because an effect always
  needs a subject.
- **Regular node** — drawn as a single circle. Holds one expression: one *head*
  glyph plus optional *modifier* glyphs and an optional triangle.

### Slots inside a node

A node can contain three kinds of slot:

1. **Glyph area** (the circle interior text region) — holds one or more glyphs.
2. **Triangle** (target slot) — optional; holds exactly one *target* glyph
   (`self`, `area`, …). Present only when the node's glyph needs a subject.
   The root always has it.
3. **Sprouted child circles** — see below. Not authored by the user directly.

### Sprouting (this is the central mechanic)

The user **never places child circles manually**. When a glyph is dropped into a
node, the glyph's metadata declares its required inputs (arity + types). The
editor immediately **sprouts** one empty child circle per unfilled input,
connected by a line. The user fills those children, which may themselves sprout
further children, and so on.

- A node is **closed** when every sprouted input is filled with a
  type-compatible expression.
- The spell is **ready** when every node is closed and no empty sprouts remain.
- Example: dropping `plus` (binary) into a node sprouts two children. Dropping
  `mul` sprouts two. Dropping `teleport` (needs a `vec3`) sprouts one.

### Connection origin

A connection line starts **from the slot that owns the requirement**, not always
from the circle body:

- An effect/operation glyph sitting in the circle's glyph area → line starts at
  the **circle edge**.
- A target glyph in the triangle that itself needs a parameter (e.g. `area`
  needs a radius) → line starts at the **triangle**, not the circle.

So in the heal example, the `10` (radius) node connects to the `area` triangle,
while `minus` connects to the `heal` circle.

---

## 2. Glyph composition and roles

A regular node holds exactly **one** glyph (its head); the root inner circle is
the sole exception — it holds an **ordered list** of effect glyphs. Roles are
determined **entirely by metadata** (already implemented):

- **Accessor glyphs** (`coords`, `view_direction`, `health`, `max_health`, …) —
  a standalone selector that reads one property of its subject. The selector is
  the head and carries the read type; the node's triangle supplies the subject
  (`self`, …). Selector-as-head: there is **no** separate `get` glyph (the
  companion mechanic was dropped as overdesign — one verb against N properties is
  just N glyphs; reintroduce composition only if a real verb×property matrix appears).
  - An accessor in a circle with no subject triangle is a **compile error**.
- **Effect glyphs** — independently applicable actions. Only meaningful in the
  **root inner circle**, where they form an **ordered list** (e.g. `heal` then
  `ignite`). Order is the code application order.

---

## 3. Root geometry — the double circle

```
        ┌─ outer circle (open by default; closing it = finalize/save)
        │   ┌─ gap / "embed slot" — unique to root
        │   │   ┌─ inner circle (closed; holds ordered effect list)
        │   │   │      ┌─ triangle (always present on root) = target
        ▼   ▼   ▼      ▼
     (  (   (  heal   △self  ) ... ) ... )
```

- **Inner circle**: closed. Contains the ordered effect glyph list + the root
  triangle.
- **Gap** between inner and outer: a structural slot that **only the root has**.
  - Empty gap → the spell is a **bare castable** (cast directly).
  - Drop the `embed` meta-glyph + an activation glyph (e.g. `use`) into the gap
    → the spell becomes **write-to-item** (embedded; triggers on item `use`).
  - `embed` is a real placeable glyph; it simply lives in this dedicated slot
    rather than free on the canvas.
- **Outer circle**: **open (a visible arc gap) while editing**. The user
  **closes the arc** to finalize the spell. Closing the outer circle is the
  "save"/commit interaction — there is no separate save button. An open outer
  circle = work in progress.

---

## 4. Argument order (correctness-critical)

### Source of truth

Order is the **slot index assigned at sprout time** — i.e. which sprouted child
the user filled. It is **drag-invariant**: moving a circle for readability must
never change meaning. Do **not** derive argument order from spatial position
(angle, left/right half), because:

- Both operands of `minus` are `number`; a live type check cannot catch a swap.
  `minus(current, max)` is type-valid but silently heals negative. Spatial-as-truth
  produces exactly this silent logic bug.
- Layout angles are arbitrary (chosen for legibility), so semantics must not
  depend on them.

### Display of order

- Show an **always-visible ordinal marker** at the point where each child's
  connection enters its parent: pips (1 dot = arg0/lhs, 2 dots = arg1/rhs) or a
  small digit.
- Show this marker **only for glyphs flagged non-commutative** in metadata
  (`minus`, `div`, the `teleport` vector input, …). Commutative glyphs (`plus`,
  `mul`) render no marker. This keeps the canvas almost marker-free — in the heal
  example only `minus` is annotated.
- **Hover** on a connection reveals the full role name (e.g. `lhs`/`rhs`,
  `minuend`/`subtrahend`). Hover is a secondary layer, never the only signal.
- Sprout stubs **may** appear in canonical clock positions as a hint (arg0 at
  top, then clockwise) with a faint "home" ghost, but home position is purely
  cosmetic and carries no meaning.

### Effect order in the root

The same ordinal mechanism applies recursively to the ordered effect list in the
root inner circle (`heal` before `ignite`). With no timer/await system yet, all
effects apply simultaneously from the player's view, so order is currently
cosmetic — but it is stored, and the same ordinal display/source-of-truth should
be reused once timers land. One ordering mechanism for both arguments and effects.

---

## 5. Validation — live

Type checking runs **live** as the user edits, not deferred to commit.

- Each sprouted input has a declared type (`teleport` wants `vec3`, `mul` wants
  `number`, `heal` magnitude wants `number`, `area` wants a radius `number`, …).
  A node's input is satisfied only when the child expression returns a
  compatible type.
- Required-companion rules (§2) are checked live: a modifier without its
  mandatory partners is flagged immediately.
- Closing the outer circle should be blocked (or warn) while any node is open,
  any sprout empty, or any type mismatch exists.

---

## 6. Worked examples (use as fixtures / acceptance tests)

### Example A — AoE heal for missing health

"Heal every entity within radius 10 by (max_health − current_health)."

- Root: inner circle effect = `heal`; root triangle = `area`; `area` triangle
  connects to a `10` node (radius).
- `heal` magnitude input connects to a `minus` node (non-commutative → ordinal
  markers shown).
  - `minus` arg0 (lhs/minuend) = a node with `max_health` + triangle `self`.
  - `minus` arg1 (rhs/subtrahend) = a node with `health` + triangle `self`.
- Second effect added later: `ignite` for 5 seconds → `ignite` is a second entry
  in the root's ordered effect list, with a `5` node as its duration input.
- Gap contains `embed` + `use` → write-to-item.

### Example B — directional self-teleport

"Teleport self 10 blocks along view direction."

Authoring trace (illustrates sprouting order):

1. Editor opens: outer arc (open) + inner circle + central triangle only.
2. Put `self` in the triangle (teleport acts on me).
3. Drop `teleport` into the inner circle → it sprouts **one** empty child (needs
   a `vec3`).
4. Into that child drop `plus` → sprouts two children, a and b.
5. Child a: drop `coords` + triangle `self` → "self's coords". Closed.
6. Child b: drop `mul` → sprouts b1, b2.
   - b1: `10`.
   - b2: `view_direction` + triangle `self`.
7. All nodes closed, no empty sprouts → spell ready.
8. To reuse it: drop `embed` + `use` into the gap, then close the outer circle.

---

## 7. Implementation checklist

- [ ] Tree data model: node = { glyphs[], triangle?, inputs[] }; inputs carry a
      fixed index (sprout order) = argument source of truth.
- [ ] Glyph metadata drives: arity + input types, commutative flag, role kind
      (effect | head | target | meta).
- [ ] Auto-sprout empty child circles on glyph drop; auto-prune on glyph removal.
- [ ] Connection origin = owning slot (circle edge vs triangle).
- [ ] Root double-circle with: inner effect list, gap/embed slot, open outer arc;
      closing the arc = finalize, gated on full validation.
- [ ] Live type checker + companion-completeness checker; inline error markers.
- [ ] Ordinal markers on connections, rendered only for non-commutative parents;
      hover tooltips with role names.
- [ ] Drag = layout only; never mutates semantics.
- [ ] Example A and Example B reproducible as the two test fixtures.

---

## 8. Glyph drawing and in-circle placement

Two **independent** coordinate systems. Do not conflate them.

### 8a. Drawing grid (shape authoring)

- Glyphs are drawn freehand on a **square snap grid**. A stroke from any node may
  only connect to the **nearest 8 nodes** around it (king-move neighbours: 4
  orthogonal + 4 diagonal). Connections that skip a node — e.g. centre → (+2x,
  +1y), a knight's move — are forbidden, so every segment lands on an adjacent
  node. This gives 8 stroke directions for distinguishing glyphs (a true
  octagonal lattice is impossible in Cartesian coordinates; the 8-neighbour lock
  approximates it on a square grid).
- The grid is **hidden by default** when the editor opens. As the user zooms in
  (scroll wheel), the grid vertices fade in progressively — the closer the zoom,
  the sharper the snap points. Zoom is required because the grid is finer than
  the circles; without it glyphs would render too large inside a circle.
- The user draws inside a **working sub-region** of a node: the circle interior
  (glyph-ring area), a triangle, or the root gap. Strokes drawn **outside** any
  working sub-region are ignored (not committed to any glyph).
- The grid is purely a drawing canvas for the *shape* of one glyph. It has
  nothing to do with where the finished glyph is placed. Do NOT place glyphs at
  grid nodes.

### 8b. Placement ring (where committed glyphs sit in a circle)

Once a drawn glyph is validated, it is placed as a single unit on a **placement
ring** inside the circle (radius > triangle bounding box, so glyphs never overlap
the central triangle).

- Glyphs in one circle are distributed **evenly** around the ring: for N glyphs,
  angular step = 360°/N.
- The **first** glyph anchors at **45°** (upper-right). Subsequent glyphs go
  **clockwise**.
- Adding a glyph **rebalances** all existing glyphs to the new even spacing,
  with an **animated transition** to the new angles (consistent with idle
  wobble). Sequence:
  - 1 glyph → 45°
  - 2 glyphs → 45°, 225°
  - 3 glyphs → 120° apart
  - 4 glyphs → 90° apart, etc.
- **Insertion order is the source of truth** and is stored in the model. The
  visual angle is derived from order, not the reverse. (Reordering by drag is a
  future feature — not now.)
- The placement ring now applies to the root inner circle's ordered **effect
  list** (e.g. `heal`, `ignite`); their order is the application order (§4) and
  the visual placement follows the model's insertion sequence above. Regular nodes
  hold a single glyph, so they use only the 45° anchor.

### 8c. Triangle target glyph — special case

- The target glyph inside a triangle (`self`, `area`, …) is **always centered**
  in the triangle, drawn there, and **never moves**. It does not join the
  placement ring. Exactly one target glyph per triangle.

### Working sub-regions summary

| Region | Holds | Placement |
|--------|-------|-----------|
| Circle (glyph-ring) | one or more glyphs | even ring, 45° anchor, clockwise, animated rebalance |
| Triangle | exactly one target glyph | centered, fixed |
| Root gap | embed + activation glyphs | dedicated structural slot |

---

## 9. UI rendering fixes (current build)

Issues observed in the current render; all are layout/draw bugs, not model
changes.

### 9a. Triangle glyph overflow

The target glyph inside a triangle currently overflows the triangle outline. The
glyph must be fit within the triangle bounds — scaled and centered so its
bounding box sits inside the triangle edges, never crossing them.

### 9b. Adaptive node size by content

Node circle radius is continuous, not binary:

```
radius = base + has_triangle * Δt + glyph_count * Δg
```

`has_triangle`: boolean — adds a fixed amount to give the triangle room to scale
up so its centered glyph is legible without overflowing (see 9a). `glyph_count`:
number of glyphs currently on the placement ring (§8b) — adds a per-glyph
increment so 4+ glyphs don't crowd. Tune Δt and Δg as constants; exact values are
visual calibration.

Effect: root and target-bearing nodes read as substantial; plain value/operator
nodes stay compact. A circle with many ring glyphs but no triangle still grows to
fit them.

### 9c. Open-arc position

The WIP gap in the root outer circle is currently at the top. Move it to the
lower-left (≈ 7–8 o'clock). Keeps the top clear for the embed/condition
annotations and reads better with the downward-growing tree.

### 9d. Stroke quality

Glyph/line strokes are currently too thick and hard-clipped at the ends. Reduce
stroke weight and render committed glyph forms with a thin **disc-stamp brush** —
overlapping filled discs stamped along the form's grid polyline. Round caps and
joints come for free and there are no rotated-quad rasterisation artifacts at
arbitrary angles, so the stroke stays clean and gap-free while keeping the form's
true (octagonal) shape. Stamp radius is the tuning knob.

> No spline smoothing: Catmull-Rom was tried and rejected — the rotated-quad line
> primitive can't draw thin curves cleanly (hair/gaps), and smoothing a cusped
> self-crossing form (e.g. `heal`) loops and distorts it. Keep strokes straight
> between vertices; the disc brush supplies the rounding at joints/ends only.

## 10. Hex-style stroke rendering — zappy triangle geometry (design note)

Supersedes §9d, the M5.2 low-frequency-wobble decision, and the dashed
perpendicular-bow wires: **all editor strokes move onto per-frame triangle
geometry**, ported from Hex Casting's `RenderLib` (`makeZappy` / `drawLineSeq` /
`drawSpot`). Rebuilt and re-submitted every frame (no texture baking) so the
wobble animates.

### Why the old approach fails

`GuiGraphicsExtractor` exposes only axis-aligned `fill`/`blit` + a 2D pose. Every
curve/diagonal was a rotated 1px `fill` quad, which rasterises as broken slivers
at arbitrary angles (hair/gaps) and can't animate cheaply. Real connected
triangle geometry fixes all of it.

### The 26.x rendering seam (verified via javap)

- `GuiElementRenderState.buildVertices(VertexConsumer)` is the modern "emit your
  own vertices" hook; `pipeline()`, `textureSetup()`, `scissorArea()`, and
  `ScreenArea.bounds()` round out the contract.
- Our extractor exposes `public final GuiRenderState guiRenderState`, which has
  `addGuiElement(GuiElementRenderState)`. Submit one element per frame.
- Vertices: `vc.addVertexWith2DPose(Matrix3x2fc, x, y).setColor(argb)` (exactly
  how `ColoredRectangleRenderState` builds) — `POSITION_COLOR`, 2D GUI pose.
- Pipeline: built-in GUI pipelines are QUADS, so register a custom
  `RenderPipeline` (`POSITION_COLOR`, `Mode.TRIANGLES`, `GUI_SNIPPET`, blend on,
  depth/cull off). This is the one piece that needs a live run to confirm.
- Camera: projection is already baked into `g.pose()` in `extractRenderState`
  (`translate(pan); scale(scale)`), so geometry stays **world-space** and the
  captured `Matrix3x2fc` snapshot carries pan/zoom. Time base = the existing
  per-frame `t` (wall-clock seconds) → `zSeed`.

### Unifying model

Every stroke is a world-space polyline → `makeZappy` → `drawLineSeq`
(double-line) → triangles, with optional `drawSpot` hexagons at real corners. All
triangles for the frame accumulate into one buffer submitted as a single element;
painter's-order layering is the append order (depth test off).

| Primitive | Polyline |
|---|---|
| node/root circle | closed N-gon (N≈40) |
| root outer arc | open arc |
| subject triangle | closed 3-pt + corner spots |
| wire | bezier sampled to ~12 pts (solid, **no dashes**) |
| glyph | form vertices (open/closed) + corner spots |
| pip / dot | `drawSpot` |

`CanvasRenderer` is fully superseded and deleted; `GridRenderer` stays (plain
`fill` scaffolding).

### Locked decisions

1. **Screen-constant width:** world width = `screenPx / camera.scale` (outer ≈ 5,
   inner ≈ 2 screen px) so strokes don't balloon/vanish with zoom. Wobble variance
   stays world-proportional.
2. **Per-shape variance:** glyphs/wires shimmer (variance ≈ 2.5, scaled for editor
   size); structural circles/triangles use variance ≈ 0 → crisp double-lined
   polygons, still triangle geometry.
3. **Single color per stroke** (`tail == head`; no stroke-order gradient). Inner
   core = `screen(base) = (c+255)/2`; spots = `dodge(base) = 0.9·c`. Keep the
   existing palette.
4. **Spots** at glyph/triangle corners and wire endpoints only — not at every
   circle-polygon sample.
5. **Per-glyph seed** = `identityHashCode(node)` so neighbours wobble out of phase.
6. **`dupIndices` = null** — drop the daisy-chain / `readabilityOffset` /
   `lastSegmentLenProportion`. Our forms are cell-based, so every revisited vertex
   is a segment endpoint, and `makeZappy` appends the exact endpoint (zero
   displacement) — self-touching/closed forms join perfectly without the nudge.
   (Only an immediate A→B→A edge backtrack would lens apart; no authored form does.)
7. **Layer order in the buffer:** ghosts → wires → circles/triangles → glyphs →
   spots; thick-dark before thin-light per shape.

### Subtasks

1. Register `LetheGuiPipelines.ZAPPY` (the custom TRIANGLES POSITION_COLOR
   pipeline). **Gate:** a hardcoded test triangle renders. *(live-risk; do first.)*
2. `ZappyElement : GuiElementRenderState` + `ZappyMesh` buffer; `buildVertices`
   emit loop; `bounds()` = screen-space AABB; `scissorArea()` = canvas scissor.
3. `Zappy` geometry — simplified `makeZappy(points, hops, variance, speed, seed)`
   with the `taper = min(1, 8·(0.5−|0.5−p|))` endpoint anchor; `drawLineSeq`
   (segment hexagon + interior join fans + end caps, seam treated as interior for
   closed loops); `drawSpot`; `screen`/`dodge`. Shared `SimplexNoise`.
4. Glyphs onto `Zappy`; remove the disc-brush.
5. Wires: sample bezier → `Zappy` (solid, geometry-clamped so they don't enter
   circles).
6. Circles/triangles/ghosts/pips onto `Zappy` (variance ≈ 0 for structural);
   delete `CanvasRenderer`.

### Risks

Custom TRIANGLES pipeline compiling under the GUI shader (fallback: emit
quad-pairs through the stock QUADS pipeline); closed-loop seam join; a few
thousand triangles/frame (fine); confirm `RandomSource.create(seed)` and
`ScreenArea.bounds()` signatures when building.

---

# Conditions — Addendum

Two distinct condition types. Do not conflate them.

## Type 1 — Spell-level gate (cost modifier)

Attached to the **root node only**, in a dedicated slot separate from the gap
(embed slot) and the inner circle.

**Semantics**: a boolean predicate that gates the entire spell. If the condition
is false at cast time, the spell does not fire. Because the spell is less
universal, each condition attached reduces its mana/resource cost — this feeds
the ξ selectivity term in M2 cost calculation. Multiple conditions stack
(all must be true; each one further reduces cost).

**Glyphs**: built-in contextual predicates with no inputs. Examples: `if_night`,
`if_low_health`, `if_raining`. They return nothing to the graph — they are pure
gates. Metadata role = `SPELL_CONDITION`, returns = `BOOL`, arity = 0 (no
sprouted children).

**Visual**: a dedicated attachment ring or tab on the root outer circle, visually
distinct from the gap. The user drops one or more `SPELL_CONDITION` glyphs there.
Order among them is irrelevant (all are ANDed). The cost reduction indicator
should update live as conditions are added/removed.

**Model field**: `root.spell_conditions: GlyphId[]`

## Type 2 — Programmatic condition node (bool expression)

A regular single-circle node in the tree, like any other node. Returns `BOOL`.
Can be used anywhere a `BOOL` value is accepted — e.g. as input to an effect
that conditionally applies, or composed into larger boolean expressions.

**Arity**: exactly 3 children, sprouted in this order:

| Index | Role | Type | Notes |
|-------|------|------|-------|
| 0 | lhs (a) | any comparable type | left operand |
| 1 | operator | `COMPARE_OP` | a literal operator glyph: `>`, `<`, `=`, `>=`, `<=`, `in` |
| 2 | rhs (b) | same type as lhs | right operand |

**Operator child**: `COMPARE_OP` glyphs are literals — they have no further
inputs (arity = 0). They are non-numeric so ordinal markers are not needed on
their connection, but the parent `condition` node IS non-commutative (lhs ≠ rhs
for `>`, `<`, `in`), so ordinal markers on the lhs and rhs connections are
**required**. The operator slot (index 1) should be visually distinct (e.g.
smaller circle, or diamond) to signal it holds an operator, not a value.

**Metadata**: role = `HEAD`, returns = `BOOL`, arity = 3, non-commutative = true.

**Composability**: because it returns `BOOL`, it can be:
- An input to another `condition` node (boolean logic via `and`/`or` glyphs if
  those exist, or nested comparisons).
- An input to any effect glyph that accepts a `BOOL` guard parameter.
- NOT usable as a `SPELL_CONDITION` (Type 1) — those are root-only
  zero-arity gates, not graph nodes.

## M2 / ξ impact

Type 1 conditions are the **only** ones that affect ξ selectivity. Type 2
conditions are ordinary value nodes; they affect cost only through normal
complexity pricing (node count, depth), not through selectivity.

When computing ξ: count the number of `SPELL_CONDITION` glyphs in
`root.spell_conditions`. Each one contributes a selectivity factor. Type 2
`condition` nodes in the tree do not contribute to ξ.

## Validation rules (live)

- `SPELL_CONDITION` glyphs may only be placed in `root.spell_conditions`. Placing
  them in a regular circle is a type error.
- `COMPARE_OP` glyphs may only be placed in the operator slot (index 1) of a
  `condition` node. Placing them elsewhere is a type error.
- lhs and rhs of a `condition` node must have compatible comparable types (live
  check). `in` operator additionally requires rhs to be a collection/range type.
- A `condition` node is closed only when all three child slots are filled and
  type-compatible.

---

# M5.1 — console fixtures (S-expr encoding)

Before the UI exists, the richer IR is proven through `/cast` as text S-exprs.
The textual IR is `SigilNode = glyph + args` (one head glyph per node), so the
editor's multi-glyph-per-circle model is linearised for the console:

- **Accessor = selector-as-head, `get` dropped.** `(max_health self)`, not
  `(get max_health self)`. The selector glyph is the head; its single arg is the
  subject target glyph (`self` → caster, `single` → look target). The selector
  carries the return type (`coords`/`view_direction` → `vec3`, `health`/
  `max_health` → `number`). There is no `get` glyph — each accessor is standalone.
- **Arithmetic is polymorphic.** `plus`/`minus` need two same-typed operands;
  `mul`/`div` scale a `vec3` by a `number`. Result type is inferred from operands
  (so `mul 10 view_direction → vec3`), not from the glyph's number slot metadata.
- **Effects require their inputs** (arity is driven by glyph metadata `inputs`).
  Bare `teleport` is now an arity error — it needs a `vec3` destination.

## Example A — AoE heal for missing health, embedded on use

```
(embed (on_use)
  (area (val_10)
    (heal (minus (max_health self) (health self)))
    (ignite (val_5))))
```

Heals every entity within radius 10 by the *caster's* missing health
(`max_health − health`, read live), plus 5 s ignite; written to the held focus,
fires on use. (Magnitude is dynamic, so it contributes 0 to μ for now.)

## Example B — directional self-teleport

```
(self
  (teleport
    (plus (coords self)
          (mul val_10 (view_direction self)))))
```

Teleports the caster to `coords + 10 · view_direction` (vec3 arithmetic).
