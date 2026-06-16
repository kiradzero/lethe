# Lethe: Spell Stability & Support System — Design Document

> **OBSOLETE (superseded by `docs/lethe-stability-system-rev2.md`).** Kept for history only. Details
> here — including the `/lethe *test` proof references — are stale; the as-built system is rev 2 and
> the pure proofs are now JUnit under `./gradlew test` (see `docs/architecture.md` "Testing").

Status: design finalized, ready for task breakdown.
Scope: systemic design only. Concrete weights/multipliers are placeholder tables to be tuned in playtest.

## 1. Core model

Three orthogonal cost axes, each with its own currency:

| Axis | Pays for | Currency |
|------|----------|----------|
| μ (mana) | Power in the world: effect magnitude, **cast range (exponential in distance)** | Mana pool |
| ξ (complexity) | Structure of the spell description + peak load | Stability (via φ) |
| θ (caster power) + supports | Execution stability | Progression / preparation |

Harmony: **φ = (θ + Σ sᵢ) / ξ_eff**

- sᵢ = capacity of the i-th support (additive, NOT percentage-based — see §3)
- Drift probability is a **continuous** function of φ. No hard gates: low φ casts are allowed but drift becomes near-certain. "Mandatory preparation" is emergent, not a rule.
- Drift outcomes must be spectacular and occasionally useful (Noita philosophy), not purely punitive. Risk-casting should be tempting.

## 2. Complexity metric ξ

ξ has two components. Counting raw action repetitions is wrong (a 3×3×3 drill = loop node + body, cheap by construction; that's correct).

### ξ_struct — description length
- Size of the typed expression tree (IR graph): node count with per-node-type weights.
- This is effectively Kolmogorov complexity of the spell. Loops are cheap; expressiveness costs.

### ξ_load — world impact, computed over time windows
- Static analysis over the IR: interval analysis of loop bounds × target-type weights.
- Target weights: self-effects (buffs, movement, light) low; entity-selector effects on others high; damage **superlinear when stacked on a single target**. No explicit "combat" tag — weights by target type only (tags get gamed via utility wrappers).
- Indirect damage (break block under enemy, teleport into lava) is intentionally NOT priced. It is emergent depth; leave it.

### Temporal windows (delay discount)
- ξ_load is **not** the sum over the whole spell; it is the **maximum over time windows** (window ≈ 1 s, tunable). Stability is limited by peak power, not total energy.
- Instant 1000-block excavation = one window, full load. Same in 4 phases with delays = peak 250 per window → ξ_eff ≈ 4× lower.
- Floor: **ξ_eff ≥ k · ξ_total**, k ≈ 0.3 — prevents slicing an apocalypse into tier-0 phases; keeps altars relevant.
- Why the discount is honest: delays telegraph the spell. Counterplay is the price.

### Interruption
- Damage to the caster during a multi-phase sequence adds drift (or rolls a chance to break the cast). Without this, the telegraph is an empty threat and the delay discount becomes free. This is the "interrupt the ritual" mechanic.

## 3. Supports (подпорки)

Bridge metaphor taken literally: supports carry fixed load. Tier = load capacity sᵢ.

- **Additive in θ**, never percentage in ξ. φ gain from one support = s/ξ, so a tier-1 circle helps a simple spell a lot and a cathedral-spell almost not at all — the scaling property falls out of the formula for free.
- Readable as currency: "tier-2 circle adds 40 θ" is mental arithmetic; percentage discounts are opaque bookkeeping.

### Chalk circles (hand-cast supports)
- **Hand cast allows 0 or 1 circle.** This single rule kills the "20 small circles instead of one big one" exploit structurally.
- Drawn on the ground through the UI; the pattern is derived from the actual spell structure (outer ring of the glyph continues onto the ground — reuses the existing radial circle renderer).
- Drawing time grows **superlinearly with tier**: tier 1 = seconds (combat-viable), tier 2–3 = tens of seconds (calm conditions), tier 4+ does not fit in a single drawing and exists only as an altar component.
- Validation is **binary with generous tolerance** (combat-usable). Sloppiness is cosmetic only: a crooked circle looks crooked but works at 100%. Skill expression = speed + not botching a stroke under pressure.
- Circles are **single-use** (burn out on cast) → resource sink, and the reason altars amortize.
- Circles are persistent physical world objects until used → pre-drawn battle arenas are **legitimate tactics** (vanilla-trap philosophy), and circles can be scrubbed/blown up/trampled by enemies (counterplay).
- Macro/automation policing is a server-admin concern (xray precedent), not a mod concern.

### Altars
- Reusable multiblock container for N circles; cost paid in blocks, space, build time. Physical size honestly signals the mage's power.
- Validation: pattern-match on activation, cached, invalidated by block updates. No per-tick scanning.
- Cast range is μ's responsibility (exponential cost in distance), NOT a ξ/altar rule. A basement chunk-excavator aimed across the map dies of mana economics. An altar built next to your base undetected = your scouting failure; detection spells are intended counterplay and create demand for a utility-spell class.
- Altars must work in contraption-local coordinates (block entity on a moving structure, cast position transformed to world space) → free compatibility with Create Aeronautics-style mods (note: Aeronautics is currently NeoForge + Sable; Lethe is Fabric — no hard dependency, just coordinate-space correctness).

### Decision ladder (player-facing)
1. Simple spell → cast bare, risk drift if pushing limits.
2. Structurally complex, one-shot → draw a personal circle (tier chosen by need vs. drawing time).
3. Complex but can't draw / wants gradual effect → add delays between phases (peak-window discount), accept telegraph + interruptibility.
4. Extreme complexity → altar (multiple circles, infrastructure cost).

θ progression moves spells **down** the ladder over time. Surface this explicitly in UI ("Stone Spike: Tier 2 → Tier 0") — it's the progression feel.

## 4. VFX system ("we should be brighter")

### Architecture: annotation layer, not graph nodes
- VFX lives in a **post-spell editor layer** in the same window, hidden while editing logic. Decorations attach to node IDs ("when this node executes, play this effect").
- This makes the cosmetic/effect firewall structural: an annotation physically cannot feed a condition input. No validation rules needed.
- **Requires stable node IDs (UUIDs) that survive refactoring** — if IDs are currently positional, migrate now.
- Event hooks: on_commit, on_phase_start, on_travel, on_impact, on_drift, etc.
- VFX primitives: emitter shapes (ring, sphere, helix, cone), beam/ribbon, color gradients, timing curves.

### Cost & balance
- VFX costs a small amount of ξ_struct (it is part of the description), **zero ξ_load**. Cosmetics must not compete with mechanics for budget, or min-maxing kills the brightness philosophy.
- Bluffing with VFX (dressing a weak spell as a tier-4 cast) is legitimate psychology — keep it.
- FPS-bombing mitigation is mandatory: server-side VFX complexity budget per spell + client-side particle cap with distance LOD + client setting to dampen others' effects (also accessibility: photosensitivity).

### Rendering tech
- **Veil** as the base rendering library (post-processing, custom pipelines, volumetric domes — "domain expansion" = spherical dome with custom skybox shader + fog + lighting override). Verify current Fabric target before committing.
- Lodestone-style particle systems on top for emitters.

### Networking
- VFX spec is data: serialized annotation subgraph sent to clients once on first sight of the spell; afterwards only trigger packets with position/seed. All particle simulation is deterministic client-side. Never stream particles individually.

### Preview
- In-editor: timeline scrubber with wireframe primitives (emitter cages, trajectory dots, timing marks). Cheap — Screen with a 3D viewport, same mechanism as inventory entity rendering.
- Full fidelity: **ghost cast** — execute only the VFX layer in the world, no logic, zero mana. 100% accurate preview reusing the production render path. (Creative-world testing also works; ghost cast is the in-survival option.)
- Do NOT attempt real particles or post-FX inside the GUI viewport — Veil's pipeline hangs off the world renderer; not worth the heroics.

### The economic loop (do not break this)
Delay discount pays the player for pauses → pauses are empty without visuals → player fills them with VFX → spectacular spells are the **Nash equilibrium**, not a mandate. The aesthetic goal is achieved by economics. Any future balance change must preserve this loop.

## 5. Explicitly rejected designs (do not resurrect)

- **Condition gates (if_night etc.) as ξ discounts** — caster-known conditions carry zero commitment risk; probability-weighted accounting (ξ·P(fire)) is invisible bookkeeping that reads as arbitrary. Conditions remain ordinary control flow, paid like any node.
- **Percentage-based support math** (ξ/(n+1), −% per circle) — opaque, stacks degenerately.
- **Hard tier requirements** ("tier 2 must draw") — replaced by continuous drift.
- **Combat tags on effects** — gameable; use target-type weights.
- **Empirical fire-rate tracking** — primeable by spam.
- **Analog drawing-accuracy scaling** — replaced by binary validation + cosmetic quality.

## 6. Implementation order

1. **ξ evaluator** (the only nontrivial piece; everything else is known patterns):
   - IR tree walk; ξ_struct = weighted node count.
   - ξ_load: interval analysis of loop bounds × target-weight table (stub values), bucketed into time windows via delay-node analysis; ξ_eff = max window, floored at k·ξ_total.
   - Needed first: without it, real spells from the editor can't be mapped onto tiers for testing.
2. φ formula + continuous drift roll + interruption hook (damage event during multi-phase cast).
3. Stable UUID node IDs (prerequisite for VFX annotations).
4. Chalk circle: drawing UI (pattern derived from spell's outer ring), binary validation with generous tolerance, single-use world object, tier→draw-time table.
5. Altar multiblock: pattern match on activation, block-update cache invalidation, contraption-local coordinates.
6. VFX annotation layer + serialization + trigger packets + budgets.
7. Editor scrubber preview + ghost cast.
8. Tier display + progression surfacing ("Tier 2 → Tier 0").

Workflow note: each item above gets broken into tasks and approved before implementation, per project convention.

>Кстати ещё идея для ui - единицы измерения. xi, theta и s_i измеряются в "талантах" (отсылка на греческую единицу, и каламбур от магического таланта) 1 талант = xi_load простейшего заклинания на слом 1 блока по координатам. xi_struct - "константа писца" Lambd Мана mu измеряется в амфорах phi безразмерна, но пишется а интерфейсе не числами, а словами: унисон, консонанс, терция, тритон, диссонанс

## 7. Iteration model — lists, not loops (converged 2026-06)

Replaces §6.1's "loop bounds" with implicit iteration over list-typed values. There are **no
for/while loops**; instead a glyph slot can carry a `LIST<T>` and the glyph maps over it. The "loops
are cheap" thesis still holds (§2): a list *generator* is one structural node; cost scales with the
list's static cardinality, not with repeated nodes.

### Type rules
- `LIST<T>` is a real `ValueType`, **one level deep** — no `LIST<LIST<T>>`. Represented as **concrete
  enum members** (`LIST_ENTITY`, `LIST_VEC3`, …; ≲10 ever needed), not a parameterized type. No-nesting
  falls out because list types have no further list form. Helpers: `ValueType.isList` / `.element` /
  `.asList` (the single place enumerating which element types are listable).
- `vec3` stays an **atomic** primitive — it is NOT `LIST<scalar>`. (Otherwise `LIST<vec3>`, the
  coord-list, would be nested, and "a list slot means iterate" would clash with "iterate over a vec3's
  x/y/z".) `LIST<vec3>` is the coordinate-list type.
- **One list-consuming slot per glyph**, opt-in via `InputSlot.iterable = true`. An iterable slot of
  type `T` also accepts `T.asList`; the glyph then maps over the elements. This slot is the **map-and-
  consume point**. (Forward-compatible with future value-glyph functorial lifting, which is a separate
  mechanism — value glyphs *lift* `LIST<A>→LIST<R>`; an iterable effect slot *consumes* → `NONE`.)
- **Max list length cap** (like vanilla command limits) so `ξ_load` stays bounded; raising the cap
  should cost μ/ξ.

### Generators (where lists come from)
- `area` is promoted from `ENTITY` (set-valued special case) to a true **`LIST_ENTITY`** — formalizes
  what it already did; consistent with the entity-expression-unification decision.
- `self` stays a single **`ENTITY`** (a length-1 target at the effect boundary via the iterable-slot
  coercion); it must remain single so it can also feed accessor subjects.
- v1 adds **one** coord generator: `cube(cornerA, cornerB)` → `LIST_VEC3` (every block position in the
  box). Wider generator family (sphere/line/…) is later. New glyphs need authored forms (editor is
  stroke-only → unplaceable until forms exist).

### stagger (time-spreading)
- `stagger` is a **Step-level wrapper** over an effect + period (`Step.Stagger(body, period)`) in the
  IR — there is **no `STREAM` type** (rejected as needless abstraction: no value carries timing in
  the type system). It emits the effect's list elements one per `period`, feeding the `ξ_load`
  time-window discount (§2). Manual multi-effect split (N effects, N sublists) is the zero-code DIY
  alternative.
- **Surface form (revised in G, 2026-06-12):** the player-facing form is **value-position** —
  `stagger(values, period)` drawn into an effect's *iterable* slot (`break_block(stagger(cube(a,b),
  20))`, "the effect takes a list and a delay"); the compiler **lifts** it to `Step.Stagger`. Pure
  syntax: IR/runtime/metrics unchanged, no STREAM type introduced (`stagger` returns NONE and errors
  outside an iterable effect slot — `StaggerBadSlot`). Editor wins: stagger is an ordinary VALUE
  node (no novel container UI) and `StaggerNeedsEffect`/`TooManyEffects` are structurally impossible
  to draw. The `(stagger period (effect …))` text form remains valid; the nested form is canonical.

### ξ mapping
- `ξ_struct` counts a generator + its body **once** (loops stay cheap).
- `ξ_load` = body-load × the list's **static cardinality interval** (cube = exact `a·b·c`; `area` =
  nominal from radius, capped), then windowed; `stagger` spreads elements across windows for the
  discount.

### Execution semantics
- **Sequential.** Effects in the main circle run in listed order. **Parallel/simultaneous casting was
  explored and cut as overdesign** — deferred to a future, separate feature (a container that launches
  several spells at once). Do NOT reintroduce concurrency (fibers/interleaving/join-barriers) into the
  list primitive.

### Deferred as one bundled milestone — value-lists + reductions
- A list may arise in a **value** branch (`health(area)` → `LIST_NUMBER`). Such a value is consumable
  **only** by a **reduction** (`max` / `length` / `sum`: `LIST_NUMBER → NUMBER`) before any scalar
  slot. It is **never broadcast** as "N magnitudes onto one target" (that case is degenerate — max
  wins — and explicitly rejected).
- Value-list propagation and reductions are **inseparable**: a value-list with no reduction is a type
  you can produce but can't consume, so they ship in **one** milestone or not at all. Until then,
  `health(area)` is an honest not-yet-supported type error.
- **Per-target accessor binding** (so `damage(area, max_health − health)` reads *each* mob's own
  health) is also future. Today `subject(s, ctx) = evalEntities(s, ctx).firstOrNull()` reads the first
  entity of an accessor's **explicit** subject against the shared ctx — the `applyStep` loop entity is
  never bound in — so per-target reads do **not** work yet. The "own health" spell depends on this.

### Implementation order (revises §6.1; lists land before ξ_load, which now reads cube cardinality)
- **A. `LIST<T>` typing foundation — DONE (working tree, uncommitted).** `ValueType` gained
  `LIST_ENTITY`/`LIST_VEC3` + `isList`/`element`/`asList`; `InputSlot.iterable`; `SigilCompiler.
  compileExpr(iterable)` accepts `expected` or `expected.asList`; `ShapeClass`/`TypePalette` map both
  list types to the existing list shape/hue (edge polish deferred to G). Inert: nothing sets
  `iterable = true` yet, so behavior is unchanged.
- **B. `area` → `LIST_ENTITY` — DONE (working tree, uncommitted).** Exact edits: (1) `Expr.Targets.type` → `AREA: LIST_ENTITY`,
  `SELF: ENTITY`; (2) `GlyphRegistry.AREA.returns = LIST_ENTITY`; (3) mark the six entity-effect target
  slots (`heal/damage/ignite/slow/speed/teleport`, `InputSlot(ENTITY,"target")`) `iterable = true`;
  (4) `SigilRuntime.applyStep` dispatch the entity path on `ENTITY || LIST_ENTITY`; (5) `forceValue`
  add a `LIST_ENTITY → evalEntities` branch. Consequence: `health(area)` (accessor over a list) becomes
  a type error until the value-lists+reductions milestone — accessor subjects are not iterable. Editor
  validation reuses `SigilCompiler`, so no parallel type-check to touch.
- **C. `cube` generator — DONE (working tree, uncommitted).** `Expr.Cube(a,b)`→`LIST_VEC3` (lights up
  the exhaustive `Expr` whens: Expr.kt `constValue`/`describe`, runtime evaluators, `SpellMetrics`);
  `cube` GlyphDef (formless → unplaceable until **G**); compiler `cube()` mirrors `rayBlock`; the VEC3
  position slots of `break_block`/`place_water`/`remove_liquid` are `iterable`; runtime `evalVec3List`
  + `cubePositions` (uncapped — cap is **D**) and `applyStep` maps the block effect over the list.
- **D. max-length cap.** Runtime clamp DONE: a **whole-cast** budget `MAX_LIST_ELEMENTS = 25³ = 15_625`
  (shared `SpellContext.listBudget`, an IntArray holder surviving `copy()`/delays like `cache`) bounds
  *total* generated list elements across every effect, not per-list — so N cubes can't each spend the
  cap. A safety bound on the server-trusted IR, not a balance lever (mana/budget keep real casts well
  under it). Only `cube` consumes it (the sole unbounded generator; `area` is radius-bounded).
  ξ-estimation half lands with **F**.
- **E. `stagger` — DONE (working tree, uncommitted).** `Step.Stagger(body: CompiledEffect, period:
  Expr)` in `CompiledSigil` (+ `describe`); `stagger` GlyphDef (TECHNICAL, role EFFECT, formless → unplaceable until **G**;
  one `NUMBER period` slot). Compiler `compileStagger` special-cased like `timer`/`no_effect`:
  partitions the one EFFECT child (via `compileEffect`) from the `period` value, rejects CONDITION
  children, errors `StaggerNeedsEffect`/`StaggerTooManyEffects`; the spell "no effect" guard counts a
  stagger. Runtime: `staggerThunks` **snapshots** the body's resolved targets + conditions at cast
  order (one thunk/element; magnitudes stay live); `runFrom` fires element 0 inline and parks the rest
  one-per-`period` via `SpellScheduler`, resuming the spell after the last element — **blocking**
  (steps after the stagger wait). Shared `resolvePositions` extracted from `applyStep`. Proof
  `/lethe staggertest` (compiler partition + 4 reject cases; runtime thunk cardinality).
- **F. ξ evaluator (§6.1 proper) — DONE (working tree, uncommitted).** `ξ_struct` + `ξ_load`
  (cardinality × target-weight, time-window max, `k·ξ_total` floor). Decisions (2026-06-12): per-effect base load = the dormant `GlyphDef.xi`
  on EFFECT glyphs (conditions keep reading it as selectivity); non-const cube corners assume the
  **pessimistic cap** (`MAX_LIST_ELEMENTS`) — cast-time cardinality refinement is a noted future
  option, not v1; superlinear single-target damage stacking **deferred** to a tuning pass
  (windowing already prices burst). ξ = ξ_struct + max(peak window load, k·total load).
  - **F1 — stagger μ/ξ/drift visibility: DONE (working tree).** `CompiledSigil.effects` includes
    stagger bodies (μ + ξ_struct price them); ξ_struct counts the wrapper node + period expr, μ
    walks the period; `Drift.scaleMagnitudes` scales the body's NUMBER args like any effect
    (period untouched — drift bends magnitudes, not timing).
  - **F2 — per-effect load: DONE (working tree).** `SpellMetrics.effectLoad(effect, bindings)` =
    `glyph.xi × targetWeight × cardinality`. Weights in `Tuning` (SELF 0.2 / entity 1.0 / block
    0.3); `area` cardinality = radius × nominal density (1/block), capped at 32; `cube` exact
    `a·b·c` via componentwise `make_vec3` const-fold (floored, matching `BlockPos.containing`),
    else the pessimistic `MAX_LIST_ELEMENTS` cap; `If` targets take the worse branch, gambits
    resolve through bindings, `Skip` (⊥) is 0.
  - **F3 — time-window bucketing: DONE (working tree).** `SpellMetrics.loadProfile(sigil)` →
    `LoadProfile(peak, total)`: a virtual clock walks the straight-line step list (window =
    `Tuning.WINDOW_TICKS` 20); `Delay` advances by `estimate(ticks)` (unknown → 0, no unearned
    discount), `Effect` lands its full load on the current window, `Stagger` lands one per-element
    load every `period` (unknown period → 0) and advances the clock past its last element
    (blocking, matching the runtime), `Hold` is free.
  - **F4 — combine: DONE (working tree).** `Metrics(xiStruct, xiLoad, mana)`; `xiLoad =
    max(peak, k·total)` with `Tuning.XI_LOAD_FLOOR_K = 0.3`; `xi` is now a computed property
    `xiStruct + xiLoad` — φ/drift/HUD keep reading the one number, no client changes.
  - **μ × cardinality (2026-06-12, confirmed): DONE (working tree).** A list-targeted effect pays
    its own glyph cost once per element (same static cardinality + pessimism as ξ_load), **never**
    time-discounted — stagger/delays spread the peak (ξ), not the energy (μ). The energy/power
    split: μ = kWh (sum, pool-limited), ξ_load = kW (windowed peak, support-limited). Supersedes
    the A–D-era "generators priced by ξ_load only" note in `GlyphRegistry`.
  - **F5 — proof: DONE (working tree).** `/lethe metricstest`: battery rows (1-block / cube 10³
    instant / staggered p20) + 8 relational assertions phrased against `Tuning` constants
    (1000× single, stagger→k-floor, delay halves peak, entity/self weight ratio, μ×27 for 3³,
    μ stagger-invariant, runtime-sized cube = cap, ξ composition).
- **G. editor — code DONE; verified in-game 2026-06-12** (formtest + staggertest green; cube+stagger
  spell drawn in the editor, HUD metrics live — full cast pending the cube-pricing retune below). Scope shrank to nearly
  zero by design: placement is role-gated only (type errors come live from `SigilCompiler`, which
  already knows the iterable coercion), so `cube` needed **only a form**; `stagger` became an
  ordinary VALUE node via the G2 lift (GlyphDef: role VALUE, slots `[values: ANY, period: NUMBER]`)
  — no container UI, no editor-model change. LIST edges keep the shared magenta (decided; revisit
  if LIST types multiply). Forms authored (`GlyphForms`): `cube` = isometric wireframe box, hexagon + the two top-face
  spokes (`971fcc9744` — the full 3-spoke cube has 4 odd vertices, no Eulerian path, and capture
  forbids retracing an edge); `stagger` = three-step descending staircase (`0c0c0c`);
  figure-collision checked against all 55 forms, both strokes retrace-free. Verify: `/lethe formtest` + `staggertest` (now also proves the
  lift + 4 nested reject cases), then draw cube+stagger into `break_block` and cast.

### Cube pricing → headroom-metrics rework (DONE 2026-06-13)

The G-check case (`cube(feet(self), feet(self)+vec_one·9)` priced at the 25³ cap because static
analysis couldn't fold runtime-anchored corners) drove a reframe: **ξ_load is a function of the
iteration count, not a scalar** — so don't collapse a runtime-sized generator to one pessimistic
point; carry cardinality symbolically and show *headroom*.

- **Symbolic cardinality** (`SpellMetrics.Cardinality.Fixed|Variable`): a non-folding `cube` is
  `Variable`; the `…At(sigil, n)` family (`loadProfileAt`/`manaAt`/`harmonyAt`/`computeAt`) prices it
  at a trial `n` — `compute()` passes the 25³ cap (so old numbers are byte-identical).
- **Editor headroom** (`headroom(sigil, θ)`): per `DriftBand` (unison/consonance/third/tritone, cut at
  P(drift) 5/25/50/75%), binary-search the largest `n` still in that band. The HUD shows this ladder
  (display labels unison/consonance/**tension**/**dissonance**, 4 rows — the open-topped worst band is
  implied) for runtime-sized spells; a fixed-size spell shows the single ξ/φ. `Ambient` reads the base
  (n=1) metrics, not the cap.
- **Cast resolution** (`SpellCaster` + `SigilRuntime.resolveListCardinality`): a read-only value-layer
  dry-run on a discarded clone resolves the real element count; the cast charges `computeAt` at it —
  overcharge gone. Static analysis only drives the editor display; the cast is always exact.
- **Δ-fold** (`SpellMetrics.affine`/`cubeExtent`): `cube(P±d)` with a shared runtime anchor — or a
  reused gambit, identified by id (`cube(G+a, G+b)`, and chains `G2=G1+a`/`G3=G1+b`, since
  memoization gives one value) — folds to its constant extent → reads as a *fixed* spell. Only
  genuinely span-variable cubes (independent runtime corners, distinct gambits) stay `Variable`.
  `constVec3` now folds vec arithmetic (`vec±vec`/`vec×num`/`vec÷num`); per-axis `|Δ|+1` for integer
  offsets (exact), conservative `floor+2` for fractional.
- **Retune** `LOAD_WEIGHT_BLOCK` 0.3 → 0.05.
- Proofs in `/lethe metricstest` (headroom ladder, third|tritone seam on θ=ξ, stagger widens,
  cast-resolution = folded-equal, anchored cube folds).

**Deferred** (overdesign-flagged; cast resolution makes it non-urgent): a value-numbering pre-compiler
that folds *distinct* deterministically-related gambits (two separate `feet+const` captures). Tracked
in `docs/ideas-2026-06.md`.

Then §6.2 (φ supports term + interruption) is the next milestone.
