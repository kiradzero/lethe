# Lethe — architecture (as-built)

Detailed per-package map so a session doesn't have to re-read every file. Read the section
for the area you're touching; `CLAUDE.md` holds only the operational core.

Pipeline: text S-expr → `SigilParser` → `SigilNode` (untyped tree) → `SigilCompiler` →
`CompiledSigil` (typed scopes) → `SpellCaster` → `SigilRuntime` (effect executor).

## spell/glyph — dictionary & drawn forms

`GlyphRegistry` is the v1 dictionary. A `GlyphDef` carries a `ManaCost` (its μ); there is no structural
weight (ξ was excised — see spell/metrics). Editor metadata: `inputs` (typed sprouted slots — an **effect's slot 0 is its
`ENTITY` target**, 1.1), `returns`, `commutative`, `subject`. No `get`/companion and **no TARGET
role** and **no `subject` concept** — an accessor is a head with an `ENTITY` input like any other
glyph: accessors are standalone selector-as-head, named by domain convention
(`get_entity_feet`/`get_entity_health`/`get_entity_view_direction`); ENTITY-valued value glyphs
`self` (caster), `each` (the entity an effect is currently affecting), `area` (radius + center), and
`get_raycast_entity` (origin + direction). An accessor's subject is any ENTITY expr, so
`get_entity_health(get_raycast_entity(…))` reads a ray-hit entity, and `get_entity_velocity(each)`
reads the velocity of the very target an effect is acting on — `each` (`Expr.TargetKind.EACH`) is
bound per-target in `SigilRuntime.planEffect` via `SpellContext.currentTarget` (null outside an
effect's per-target eval), so a per-target value arg can reference the iterated entity (e.g. push each
entity opposite its own velocity: `add_entity_velocity(area(r, …), mul(-2, get_entity_velocity(each)))`).
`get_entity_velocity` reads a **player's** true velocity from `PlayerMotion` (per-tick position delta,
recorded on END_SERVER_TICK) — a player's server `deltaMovement` is ~0 (client-authoritative movement),
so reflecting it would only fling the leftover gravity term upward; mobs/projectiles still use
`deltaMovement`. `make_vec3`/`vec_x`/`vec_y`/`vec_z`/`vec_one` build VEC3s; `get_ray_facing` is the
hit block's face normal. `ValueType` += STRING/NBT/INVENTORY/LIST; `ShapeClass`/
`ValueType.shapeClass()` kept as latent data — data-type now renders on the **edge**
(`client/editor/TypePalette` hue + mana flow), not as a shape.

**2026-06 additions (intercept/ballistics):** `pow`(base,exp → N) gives `sqrt` as `pow x 0.5`;
`mul(VEC3,VEC3) → NUMBER` is the **dot product** (the only Arith whose operands aren't scalars —
`mul(V,n)`/`div(V,n)` scale, `plus`/`minus`(V,V) combine, so `normalize = v / length(v)` needs no
glyph). `get_entity_velocity` (ENTITY → VEC3, reads `deltaMovement`, per-tick). `break` =
whole-cast abort, the `continue` sibling (both are `Expr.Skip`, `break` sets `abort=true`).
`add_entity_velocity` effect (ENTITY target + VEC3, `deltaMovement +=`, mana = `Power` on `|vel|`).
`summon_entity_arrow_nograv` (VEC3 → ENTITY, `Expr.SummonArrow`): spawns a NoGravity arrow owned by
the caster (kill-feed attribution) and yields it. The runtime **ENTITY domain widened from
`LivingEntity` to `Entity`** so a summoned projectile flows through it; living-only effects
(`heal`/`slow`/`speed`) no-op on a non-living target (mana already charged = caster's mistake),
`damage`/`ignite`/`teleport`/`add_entity_velocity` work on any `Entity`. `area` now resolves **all
entities in range** (arrows/projectiles/items, not just living — so a velocity barrier catches them);
living-only effects pay the per-target cost on a non-living target but no-op. `get_raycast_entity`
still returns living only.

`GlyphForm` = the drawn-shape language: a single-stroke path as a hex string of
16-neighbour moves ordered **radially CCW** (index i = i·22.5°; `0x0`=(+1,0) … `0xf`=(+2,−1);
inverse = i+8; **y-up**), translation/reverse-tolerant exact `match`. A form must be Euler-traceable
(`GlyphForm.isDrawable`: figure connected with ≤2 odd-degree vertices — i.e. don't retrace a segment),
else no single player stroke can match it. **Each form is declared inline on its `GlyphDef`**
(`form = GlyphForm.parse(…)`, colocated; `null` = formless). `GlyphForms` is now a *derived*
recognition index — it builds the by-id map from `GlyphRegistry.all()` and still asserts
collision-freedom **and** drawability for every form at load (`formOf`/`all`/`match` API unchanged).
`GlyphFormTest` proves match.

## spell/compiler — typed Expr IR

`Expr` = typed runtime-evaluated value expr (`Num`/`Arith`/`Read`/`Targets`/`Compare`/`If`/`Skip`/
`Cube`/`SummonArrow`). `Arith.Op` += `POW`; `Read.Property` += `VELOCITY`; `Skip(abort)` (abort ⇒
`break` throws `AbortCast`, caught in the VM driver → `SpellScheduler.cancel(ctx)` drops the continuation). **Lists (stability-system §7):** `ValueType.LIST_ENTITY`/`LIST_VEC3` (one level deep, no
nesting; helpers `isList`/`element`/`asList`), `InputSlot.iterable` slots also accept
`type.asList` and the effect maps over the elements; `area` returns LIST_ENTITY, `cube(a,b)` →
LIST_VEC3 (`Expr.Cube`).
Conditionals: `Compare`(BOOL, two NUMBER operands) + `If`(cond,then,else; polymorphic, branch-inferred)
— **`if_else` is the only conditional** (the old root/per-effect gate glyphs were removed).
**`Skip` = the `continue` glyph** = bottom type (`ValueType.NEVER`): coerces to any expected slot
type (`compileExpr`/`ifElse` absorb it), and at cast its evaluator **throws `SkipEffect`** (caught
in `SigilRuntime.applyStep`) to abandon the enclosing effect — **mana not refunded** (it's the only
way to "no value" a position/target slot, e.g. `if_else(cond, ray_block, continue)`).

IR (1.1): root is a synthetic `lethe:spell` head over an ordered list; `CompiledSigil(steps,
bindings, loopLocal)` where `Step = Effect(CompiledEffect) | Delay(ticks:Expr) | Hold(value) |
Record(value) | ForEach(source, body, needsPerElementCtx)` — the inner-ring order is the cast order, so a
`Delay` (the `timer` glyph) sits exactly between the effects it separates. **`Stagger` is deleted** — the
sole iteration construct is **`for_each`** (`docs/for-each.md`): runs `body` once per `source` element
(`area`→entities, `cube`→positions; `each` is ⊤-typed), time-spreading via a body `timer` (no period
parameter). `CompiledEffect.functionalCost` is precomputed by the compiler (L1). `CompiledSigil.effects`
is a computed getter (effects only, a for_each body's effects included) for metrics/describe;
**delays are uncounted in μ (free, v1)**. `CompiledEffect(glyph, target:Expr, args, id, functionalCost)`
— each effect owns its target (set-valued ENTITY expr: `Expr.Targets` self/area, or `Expr.RayEntity`). `Num`
literals are folded from a `number(val_…)` digit sequence (3.0). Arithmetic polymorphic (vec3
inferred). `SigilRuntime` evals per cast.

## spell/metrics — μ/throughput

**Throughput model** (`docs/lethe-throughput-model.md`): the θ/ξ/φ stability axis is **excised**.
ξ (ξ_struct, the IR tree-walk evaluator), θ (`THETA` attribute), φ=θ/ξ, the `P(drift)=f(φ)` formula
and the `DriftBand`/`bandFor` musical readout are **all deleted**. The single axis is now **mana spent
per tick (throughput)**; the safety margin is **headroom = `MANA_RATE` − tick throughput**, and drift
+ overdraw are one continuous **throughput-pressure** curve (no two penalties for one act). Complexity
is no longer skill-gated — it's bounded by the editor / `SigilLimits` (UI caps), and "I outgrew this
spell" means a bigger `MANA_RATE`, nothing else.

Pure functions over the tree. **μ = `ManaProfile`** `(perCast, perTarget, scope)`: structural/value
glyphs (selectors/accessors/numbers/operators/conditions, baked into exprs) sum once into `perCast`
via `functionalCost`; each effect's own `GlyphDef.mana` (a `ManaCost`: Const/Power/Linear, at its
magnitude estimate) sums once into `perTarget` — **no cardinality multiply**, the real target count is
a runtime fact. Control-flow/value glyphs (`Num`/`Arith`/`Compare`/`If`/`Skip`) now carry a small
`FUNCTIONAL_GLYPH_COST` (~0.1) **idle-drain** so a looping spell bleeds mana even doing nothing
(charged per execution, not per existence; a gambit prices its binding per-reference). `scope` is
`SELF` when every effect targets the caster, else `PER_TARGET`. `nominal() = perCast + perTarget` is
the representative single-target total; `Metrics(mana)` wraps it. Dynamic scalars use nominal estimates
(health 14 / maxHP 20), vec3 destinations deferred (teleport flat).

**Throughput pressure** (replaces φ): `pressure(tickThroughput, cap) = tickThroughput / MANA_RATE`.
`driftChance(pressure)` and `driftSeverity(pressure)` both stay 0 below `DRIFT_ONSET` (headroom) then
saturate toward 1 past it (`PROB_RISE > SEVERITY_RISE`, so drift becomes *likely* before *wild*). The
runtime computes one pressure per tick and rolls drift once for the whole tick (see spell/runtime).
**Cast charge** — there is no up-front charge; all μ (functional once per branch + perTarget per
resolved target, **× the target's magic resistance** — `MagicResist`: entity self 0.2 / mob maxHP÷20 /
player `MAGIC_RESIST` attr; block hardness only on `break_block`) is metered per tick at fire time.
Constants in `Tuning` are first-pass (invariants in `SpellMetricsTest` + `ThroughputPressureTest`).

## spell/runtime

`ManaPool` (transient, lazy tick regen), `Drift` (pure over tree + RandomSource), `Interruption`
(pure over (frac, rng)), `SpellCaster` (orchestration), `SigilRuntime` (executor + `Expr` evaluator),
`SpellContext`, `SpellScheduler`.

**`CastSource` (the caster seam, 2026-06):** the runtime no longer hard-binds to a `LivingEntity`.
`SpellContext.source: CastSource` exposes `level`/`position`/`random`/`alive`/`entity?`/`manaMax`/
`manaRate`/`charge`/`currentMana`/`viewDirection` (`ctx.level` is now `source.level`). `EntityCastSource`
wraps a player/mob (caps from `MANA_MAX`/`MANA_RATE`, mana via `ManaPool`, blood from HP, `viewDirection
= lookAngle`) — behaviour identical to before. Entity-shaped ops degrade when `entity == null`: the SELF
*entity* target → empty (you can't slow a tablet), projectile/explosion/break owner → null,
`MagicResist.entity(caster?)` self-rung off, interruption/WEAKNESS/overdraw-debuff skipped, the ray-*entity*
hit → null. But **self *coordinates* still resolve**: `get_entity_feet/eyes(self)` → `source.position`
and `get_entity_view_direction(self)` → `source.viewDirection` (feet==eyes for a tablet, no eye height),
so a tablet casts self-anchored area/ray spells from its own block (doc §2.8); a non-SELF null read stays
the `Vec3.ZERO` miss sentinel. `TabletCastSource` (in `block/altar/`, so the runtime stays block-free) is
the no-entity caster: `entity == null`, `alive == true`, `viewDirection` = the tablet block's facing,
mana from an altar core's shared `SubsystemReserve` (no blood). Its shortfall is the non-lethal
`ManaPool.Charged.stalled` outcome — `chargeMetered` aborts the cast-tick on `lethal || stalled` (player
path unchanged: it never stalls), so an over-demand tablet just skips that interval.

**Effect-behaviour tables (2026-06 glyph refactor):** `SigilRuntime` dispatches effects through two
typed maps keyed by `GlyphDef` — `entityEffects` (heal/damage/ignite/teleport/slow/speed/add_velocity)
and `blockEffects` (break_block/place_water/remove_liquid/explosion/**bonemeal**) — replacing the old
`when(effect.glyph.id)` string switches; `applyEffect`/`applyBlockEffect` are one-line lookups. Adding
an effect glyph = its `GlyphDef` (glyph layer) + one table entry (no string id; a typo/rename is a
compile error). Behaviour can't live on `GlyphDef` itself — the glyph layer is MC-world-free so the
JUnit suite runs headless. `effect_bonemeal` grows a `BonemealableBlock` at a VEC3 (vanilla
`isBonemealSuccess` roll → `performBonemeal`) and emits `LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH`
(`data` = particle count, 15). `SigilCompiler` likewise uses typed `GlyphRegistry.X.id`, not `nid("…")`
strings (the `val_$d` digit family stays computed). Accessors/control-flow remain in the typed `Expr`
IR by design.

**Execution (continuation-frame VM):** `SigilRuntime.execute`→`executeVm` drives an `ArrayDeque<Frame>`
continuation — the **sole engine** (the old flat `runFrom`/`runStepsFrom` + stagger tails are deleted).
`Frame.Ring` = a cursor into a `List<Step>` (the root cast AND every `for_each` body — one code path);
`Frame.Loop` = the only iteration-aware frame (spawns a body Ring per element, binds `currentTarget`/
`currentPos`/`currentIndex` per element; nested loops + mid-body delay fall out for free). The driver is
**split** (A3): `stageTick(st)` walks one tick and PLANS it (`planTick`) without spending → a `StagedTick`;
`commitStaged` charges/applies it then parks the next segment; `castInline` (entity path + scheduler
auto-resume) calls both back-to-back. A `Delay` (timer) ends the tick and parks the whole continuation —
the `DriveState` **is** the saved continuation, stored directly in `SpellScheduler` (no resume closure).
**Any positive delay parks — including a trailing one** (the inter-cast cooldown for a repeating altar
tablet), a 0-tick trailing delay is a no-op. `break` (`AbortCast`) clears the deque + `SpellScheduler
.cancel`; `continue` (`SkipEffect`) stays local. `SpellScheduler` = transient pending list on
END_SERVER_TICK, aborts a parked segment if the caster died/despawned/changed dimension. **R2:** a
core-driven (tablet) segment (`CastSource.coreDriven`) is **skipped** by the END_SERVER_TICK auto-resume
and instead **pulled + staged by its altar core's tick** (`takeDueStaged`), so its μ enters the A3 budget;
`cancelForOwner(core)` terminates a core's segments by owner identity (no world scan — safe from
`setRemoved`/unload). **Damage-driven interruption was cut** (no `castScale`/`Interruption`); `Drift`
scales magnitudes only.

**Tick model (plan / commit):** `stageTick` builds the tick then calls **`planTick`** = resolve every
target's pre-commit cost (live magnitude + the §5 fallback ladder) and sum the tick's throughput into a
`TickPlan` **without** charging or applying (targets resolved **once** → `listBudget` spent once).
**`commitStaged`→`commitTick`** derives `pressure = throughput/span ÷ cap`, rolls drift **once for the
tick** (cost-neutral magnitude factor; caster pays the *pre*-drift μ), escalates `OverdrawDebuff` (entity
casts only — a tablet has no entity, its overload is the altar A3 budget), then charges + applies each
unit. The stage/commit split is the seam the altar core's per-tick subsystem budget (A3, **implemented**)
plugs into: the core stages every member (`StagedCast.throughput`), decides via `OverdrawBudget`, then
commits all or discards all (`StagedCast.commit`/`discard`).
**Iteration:** `for_each` is the SOLE construct (`Stagger` **deleted**) — its body runs per element; time-
spreading is a body `timer` (depth-first sequential, so `effect; timer(p)` reproduces a stagger). An effect
whose targets resolve to nothing still pays its functional cost (target-less `TickUnit(fc, [])` — charged
per-execution, the abandoned-altar self-bleed). **List budget** `SpellContext.listBudget` (1-elem IntArray,
survives `copy()`/delays) caps total generated list elements per cast at `MAX_LIST_ELEMENTS = 25³` (only `cube`).

**μ metering + blood:** `ManaPool.charge` drains the reserve then pays any shortfall from HP
(`MANA_PER_HP`, via `setHealth` not `hurt`; creative waived; non-finite waived); an unaffordable charge
is **lethal** (caster killed, charge doesn't fire). `chargeMetered` folds each charge into
`SpellContext.meter` (`MeterState`: total/peakRate/**peakPressure**/**blood**/**strains**/**drifts**,
shared across `copy()`/delays like `listBudget`); `commitTick` owns the per-tick rate→pressure→drift+
`OverdrawDebuff` (wither at heavy overage, no instant kill). **Cast-lifecycle hook:** `SpellCaster.cast`
runs on the bindings-context (the copy moved here from `execute`, so completion keys off the scheduling
ctx) and sets `ctx.onComplete`; `SpellScheduler.signalIfIdle(ctx)` fires it **once**, when no parked
segment remains. The cast readout (`CastFeedback`, debug-only) is built there from the *whole-cast*
meter and pushed to the `ctx.feedback` sink (player chat). This hook + per-cast accounting is
**reusable** (VFX `on_cast_end`, single-use circle burn, boss saturation) — see the rev-2 doc.

## spell/attribute, spell/lexicon, spell/sound

- `ModAttributes` — `MANA_MAX`, `MANA_RATE` (μ/tick cap — the throughput ceiling), `MAGIC_RESIST`.
  Attached via `mixin/PlayerAttributesMixin`. (`THETA` removed with the θ/ξ/φ excision.)
- `Lexicon` = 26.x codec `SavedData` in `server.overworld().dataStorage`, per-world unlocked
  glyph-id set; `/cast` gates the parsed `SigilNode` *after* compile (unknown-glyph/arity errors
  first; folded technical glyphs still gated).
- `spell/sound/` — editor per-snap audio. `GlyphTone` (pure, headless `GlyphToneTest`): a glyph
  stroke segment → pentatonic tone — direction spreads over JI major pentatonic, radius buckets a
  capped fifth-register (contained glyphs low, long strokes plateau), `rootShift` key-drift per
  stroke. `ModSounds` registers `ADD_SEGMENT` (baked `add_segment.ogg`); `SpellEditorScreen` plays
  it via `forUI` (local, non-positional) on each snap + start tonic + soft undo tone,
  volume-humanized. Easter egg: `EasterEggMelodies` (pure, `EasterEggMelodiesTest`) — low-probability
  (config) override where the Nth stroke segment plays the Nth note of a fixed melody (direction
  ignored, looped); `melody("A#7, G7, …")` parses note names → MC pitch ratios, centering each melody's
  span on ratio 1.0 (contour preserved, absolute octave not — MC's pitch clamp is one octave).

## config — tweakables (MidnightLib)

`config/LetheTunables` (**pure Kotlin object**, no MidnightLib/MC imports) is the single source of truth
the game logic and the **headless JUnit suite** read — defaults mirror the original `const val`s
(`LetheTunablesTest` guards against drift). `config/LetheConfig` (**Java**, `extends MidnightConfig`) is
the UI/persistence adapter: `public static` `@Entry` fields grouped into **tabs** by `category`
(`client` editable; `limits`/`storage`/`costs` server). Server caps/costs are `@Server`
(server-authoritative, hidden from the client screen by MidnightLib) and surfaced **read-only** in their
tabs via `@Comment` supplier lines (`transient` → not serialized). `@Client` = editor easter egg + sound
volume (editable in the screen). `LetheConfig.register()` (first line of `Lethe.onInitialize`) runs
`MidnightConfig.init` then mirrors fields into `LetheTunables`; the `writeChanges()` override re-mirrors
after every in-game edit; `reload()` re-reads the file for the command below.

**Server-config editing** (no cross-network sync — server enforces its own file): the `config/lethe.json`
file, the op-gated `/midnightconfig lethe <field>` (MidnightLib, **dedicated servers only**), or our
gamemaster `command/ConfigCommands` `/lethe config [reload]` (prints active tunables / re-reads the file
in-world — works in singleplayer too). The menu can't gate edit-by-op/cheats: MidnightLib's `@Condition`
resolves its driver only from registered (visible) entries, so a `@Hidden` runtime flag can't drive a
`visibleButLocked` — hence read-only display + command/file editing rather than bespoke menu widgets.
**Cancelled (not deferred):** the per-file `config/lethe/<name>.jsonc` layout + JSONC comments — MidnightLib
is one-file-per-modid and config lives in the single `config/lethe.json`. `SigilLimits`/`SpellbookContent`/`SpellSubmission`/`EasterEggMelodies`
expose their old constant names as `get()` accessors over `LetheTunables`, so call-sites and tests are
unchanged. Dep: `eu.midnightdust:midnightlib` (maven.midnightdust.eu, `…+<mc-minor>-fabric`); ModMenu is
optional (MidnightLib's `ModMenuInit` provides the screen if ModMenu is present, else `/config`). No
cross-network sync — a dedicated server enforces its own file (matches the host/singleplayer-edit model).

## spell/editor — authoring tree (model, server-safe)

The editor's *pure mutable* authoring tree (`Node`/`GlyphInstance`/`Slot`/`RootNode` + sprouting).
Two **headless containers** (no head glyph, flat ring of inner glyphs): `NumberNode` = ordered digit
glyphs (3.0); `ConditionNode` = comparison tokens `[A op B]` **plus** its own `then`/`else` branch
slots (the `if_else` circle). **Topology:** an `if_else` is a plain `Node` (GlyphDef inputs `[condition:BOOL]`)
whose one child is a `ConditionNode`, and the branches hang off the ConditionNode (two nested
circles). **`Node.slots()`** (open) is the single child-slot source — default `head.inputs`;
`RootNode`→effects' inputs, `NumberNode`→none, `ConditionNode`→`[then,else]`; **all child-traversal
uses it**, so headless containers' branches aren't missed. Root has **no** target (1.1);
`RootNode.setTarget` gone.

Lowering: `toSigilNode()` strict + `toValidationNode()` lenient (`SigilNode.HOLE` per empty slot);
root→`spell(effect…)`, number→`number(val_…)`, an `if_else` node reaches into its ConditionNode
child → `(if_else (op A B) then else)` (compiler/runtime/IR unchanged). **Stable node ids (step 5):**
every `Node`/effect carries a `stableId: Int` (`UNSET_ID = -1`), allocated by the idempotent
`RootNode.assignIds()` from a persisted `nextStableId` counter (decentralised creation → stamp via a
pass, not at creation sites); `clearIds` renumbers a cross-spell paste. Persisted in `EditorDraft`
(nullable DTO fields) and threaded into `SigilNode.id` at each lowering mint site — the VFX-annotation
key (step 7); `SpellEditorScreen` calls `assignIds()` at the save/commit boundaries.
`EditorValidator.validate()`
reuses `SigilCompiler` on the lenient tree for live errors + `ready`; condition token-errors
re-anchor onto the (laid-out) ConditionNode (`redirectConditionOrigin`, since tokens are a compact
ring, not laid-out nodes).

## client/render — zappy geometry

Hex-style **zappy** stroke geometry (per-frame animated double-line; QUADS via the custom seam — see
`docs/mc26-api.md` GUI section), the editor's sole renderer: `Zappy` (`makeZappy` wobble +
`kinkChance` + `drawLineSeq` + `circlePts`/`arcPts`(+`*Into` fill-buffer variants)/`wobblyArcPts` +
`drawSpot` + `screen`/`dodge`), `ZappyMesh` (QUADS accumulator, `tri` = degenerate quad, `clear()`
for reuse), `ZappyElement`, `LetheRenderPipelines.ZAPPY`.

## client/editor — the sigil editor

**`EditorShell<T : RootNode>`** (abstract) is the sigil-editing shell — lifecycle, input routing,
model mutation (`place`/`deleteTarget`/`revalidate`/`select`), the camera/mandala/render compose, and all
the helpers below. `SpellEditorScreen` (**G** keybind, ~130 LoC) is its only subclass; root-specific
behaviour rides ~13 `open` hooks (default no-op): `loadContent`/`persistOnClose`,
`begin/drag/releaseRootGesture` (the `CommitGesture` arc), `drawRootChrome`/`drawMetricsHud`/`drawTopBar`,
`handleKeyPre/Post`/`handleCharPre`/`handleClickPre` (book bar), `deleteRootGlyph`. The spell root =
effect ring + embed/activation + arc-close commit + μ/throughput. (The shell stayed generic over `T` after the
user-glyph editor was removed in the Runic-Tablet rework; see "Runic Tablet" below.) **Canvas selection:** a
single LMB selects the hit element (no canvas highlight before — now an edge-bloom, below); a real
**double-click** toggles collapse (the only canvas collapse path; the tree-panel arrow is the other);
re-clicking a selected element no longer does anything special. **Sticky draw ("hold mode"):** a
hands-free stroke gated by one `stickyDraw` flag. *Normal mode* — a **double-click on an empty drop
target** calls `strokeCapture.begin` and enters hold mode. *Hold mode* — the cursor draws hands-free, and
**exiting in any way** (`Esc` or any click except the middle-button pan) commits via `finishStickyDraw`
→ `strokeCapture.finish` (recognition runs, placing on a match) — so there's no separate place vs.
discard gesture and no double-click ambiguity. A small cursor-following `○` marks hold mode active.
The stroke (hold-mode *and* normal LMB-draw) is fed from `extractRenderState` whenever `stickyDraw ||
mouseHandler.isLeftPressed()`, not from `mouseDragged`: hold mode has no button held, and a mid-stroke
middle-click makes vanilla drop the LMB drag (it resets `activeButton` on the middle release) — the
render-tick feed keeps the draw alive through that. `mouseDragged` routes an active gesture before the
middle pan so middle can't hijack a live stroke. Everything cohesive was
extracted into helpers wired by **suppliers/callbacks** (live `{ layout }`/`{ font }`/`{ diag }`/
`{ width }` + selection `{ selectedTreeTarget }`/`::select`), since `layout` is swapped in `init`
and `font`/size are set by MC after construction:

- **Overlays** — `OverlayText` (pure wrap/box-size/caret/fade + shared box consts incl.
  `FADE_RATE`), `OverlayAnchors` (screen-space anchor geometry shared by both overlays),
  `CommentLayer` (1.8: notes per graph element, badge + on-select box, **C** to edit, "notes: all",
  `EditorDraft` persist), `ErrorOverlay` (#4: per-element typed-error badges/boxes, stacks under a
  comment box via `commentLayer::shownHeight`). Overlay text is bound to the box's *shown* state,
  not alpha (MC's TextRenderer ignores text alpha).
- `TreeController` (1.7/1.9/2b/2c) — left `TreePanel` controller: row flatten, per-element error
  rollup, panel↔canvas selection sync, scroll/resize-drag. Selection stays Screen-owned (read
  supplier + `::select`).
- `StrokeCapture` (T3.2c/3.3) — zoom in → LMB-drag snaps to 16-neighbour moves → `GlyphForm` →
  `GlyphForms.match` → role-gated `place` callback (a digit in a NUMBER slot creates/extends a
  `NumberNode`; a glyph in a BOOL condition slot creates/extends a `ConditionNode` — symmetric);
  owns the live stroke geometry, per-snap `GlyphTone` audio, and recognition feedback. Committed
  codes logged (`LetheGlyphForm`). Companion `drawTracer` = the shared one-segment zappy tracer
  (commit chord, gambit wiring).
- `KeyPan` — WASD pan + Q/E zoom (eased velocity, floor/ceil dead-stop); `CommitGesture` — the
  open-arc confirm chord (grab a gap edge → reach the other → release commits via callback);
  `GambitWiring` — gambit modality (modal aim: LMB bind / RMB·Esc cancel; hover `GambitFlow`;
  tracer; `unlink`), hit-tests via the TreeController's `canvasTarget` callback. A gambit may now
  fill a **condition operand** too (`IfCircle` accepts it, `ConditionNode.addGambitToken` makes a real
  `GambitNode` token — not a plain node — so it binds/serializes/round-trips; `EditorLayout.pos`
  resolves token positions and `gambitNodes()` enumerates condition-token gambits for flow). A third
  **"links: all"** toggle (beside notes/errors) streams every bound link, not just the hovered one
  (`GambitWiring.showAll`). `BookBar` — the S4
  name-field + Save top bar (null `bookContext` → no bar), save itself stays a Screen callback.
- `ArgSwap` — drag-swap a node's **same-typed** argument children (subtask 3): grabs the node under the
  cursor by its **whole body** (`EditorLayout.nodeAt`, like selection — so a number/operator is grabbed
  anywhere in its circle, not only on the tiny glyph/digit) when its owning group (via
  `RootNode.ownerInputsOf`) has ≥2 same-typed slots; dragging onto a same-typed sibling slot exchanges the
  two children live (identity preserved → mandala reflows for free). `ownerInputsOf` also exposes an
  **`if_else` node's `then`/`else` as a swap pair** (drag one branch result onto the other → invert the
  decision). A **number circle** is swappable only when **zoomed out** (`scale < GridRenderer.ZOOM_MIN`);
  zoomed in it is a draw/reorder target instead (mirrors the `Reorder` digit gate) — so `ArgSwap` takes
  the `camera`. Slot anchors snapshotted at `begin`; a swap gated on the previous having **settled**
  (`SETTLE_EPS2`). Empty same-typed slot = valid target. Flat-list reorders (effect ring / number digits /
  condition tokens) stay the Screen's `Reorder` path, digit-reorder zoom-gated to `scale ≥ ZOOM_MIN`.
  Single-glyph node sizing: `SINGLE_NODE_R` 4·CELL, `RHOMBUS_GLYPH_FIT` 0.55, `GLYPH_HIT_R` 14 (roomier so
  a pointy glyph reads centred in its diamond).
- `EditorRenderer` — two-pass (wires *below*, then shapes/glyphs; every primitive a zappy
  double-line). **Shape = structural role (1.6), morphed out of the ghost circle** (`containerSpec`/
  `nodeMorph`): ENTITY value = triangle; accessor (has an ENTITY input) = hexagon; other single-glyph
  operator = rhombus; root + `NumberNode` = circle; every empty slot = ghost circle. Wires centre→centre, **dashed + circumradius-fade**
  (`dashFade`), bowed ∝ angular separation, **hued by value type + mana-flow motes** (`TypePalette`,
  `connectAndRecurse`/`motes`). Collapsed (2b) = rotating badge per hidden depth; `overlayLine` =
  comment/leader; formless glyph = text label; validation tint. **Selection/hover (subtask 2):** `glow`
  draws a soft **edge-bloom** — a gradient band straddling the element's silhouette (shape-conforming:
  circle annulus for nodes, polygon band for selectors), in the element's own stroke colour, brightest
  on the outline and fading inward + outward (so a wobbling outline never gaps), eased per element
  (`glowAnim`; faint=hover, bright=select); root effect glyphs are excluded for now. **Perf:** one reused `frameMesh`
  (cleared per primitive) + `framePose`/`frameClip` captured once per `draw` (pose constant — glyph
  rotation is baked into point math) + scratch buffers (`seg4`/`moteCircle`) for the dash/mote/
  leader emitters → near-zero per-frame allocation.
- `EditorTheme` — **central colour registry**: one named ARGB token per role (state/ink/surfaces/
  panel/type-hues/metric-ramp/feedback + a couple `*_RGB` bases). All editor draw colours reference
  it (theming-ready); coincidental hexes stay independent tokens.
- `SpellLayout` (MAIN set) — pure radial mandala `graph → form` (argument subtrees only, adaptive
  ring radius → no overlap; root+effects fixed); `isCollapsed` predicate (2b); `SpellLayoutTest`.
- `EditorLayout` — **eases** toward `SpellLayout` each `tick` (no dragging; `K=32`, `CELL=6.25`);
  `effectAnchor`/`dropTargetAt`; appear/fade + collapse-retract; `rotation` = only
  manual override.
- `TypePalette` (type→hue), `EditorPrefs` (fold/width persist), `Camera` (scroll=zoom@cursor,
  MMB=pan), `GridRenderer`, `DropTarget` (incl. `NumberCircle`), `shortId` (in `EditorText.kt`).
  **Placement is stroke-drawing only** (`StrokeCapture`); the legacy click-take/click-drop `Pane`
  palette was removed.
- `MetricsPanel` (HUD, bottom-right) — three rows rate/drift/mana tinted by **throughput pressure**
  (single-target nominal vs. the `MANA_RATE` cap; calm→amber→red across `DRIFT_ONSET`→cap). The mana
  row reads the `ManaProfile` — `SELF` a single total vs. the pool (`12 / 100`), `PER_TARGET` a
  per-target rate (`8 +4/t`, since the count is a cast-time fact); a macro shows one `calc` row (its
  functional μ). A real tachometer visual is still TODO. `Ambient` (mood: μ→brightness,
  pressure→warmth, `driftChance`→motion) reads `mana.nominal()` (single-target floor).

## client/book — the Lethe book UI

Player-facing spell authoring/storage. `BookScreen` (shell: geometry, chrome, tab routing);
`BookSprite` (sprite registry — all sprites individually in
`assets/lethe/textures/gui/sprites/book/*.png`, auto-included in MC's GUI atlas via vanilla
`minecraft/atlases/gui.json`; identifier = `lethe:book/<name>`; blit via `blitSprite`); `BookTab`
interface + `Rect`/`BookPages`; `BookTheme` (ARGB/RGB colour registry); `SpellsTab` (search,
drag-reorder list, detail panel, mini-mandala thumb via `SpellThumbnail`); `LexiconTab` (S6: paged
reference of the player's **unlocked** glyphs — two per spread, each name + framed animated
`GlyphPicture` + wrapped `GlyphDef.description` + forward/back nav; unlocked set rides
`LibrarySync`); `GlyphPicture` (Hexcasting-style trace: full stroke faint, an accent pen walks it by
**arc length** then fades back; straight segments so the accent registers on the faint; text
fallback for formless glyphs); `GuidebookTab` (stub).

Layout: **native canvas = 242×158**; uniform scale = `bookW / 242.0`; all positions derived with
`BookPages` extension fns `nr(x, y, w, h)` — the scale anchor is `left.w / 95` (rendered left-page
width vs native). Tabs/bookmarks/buttons all blitted at scaled size (pass `r.w, r.h` to `blit`, not
native sprite dimensions). `PAGE_LEFT`/`PAGE_RIGHT` are NOT separate blits — pages are baked into
`background.png`. Text: always `textRenderer().accept(TextAlignment, x, y, comp.withoutShadow())` —
`.withoutShadow()` on every `Component`; `g.text()` does NOT work in `extractRenderState`.
`client/ui/TextField` — theme-agnostic single-line field, `bare=true` skips bg fill+outline (used
for the search box which overlays the page_overlay sprite).

## block — altar multiblock (Stage 1 in progress)

New top-level package `com.dzero.lethe.block`; design in `docs/altar-structure.md` (free-form,
requirement-based components; **membership = core-anchored radius + channel id, tier-scaled — NOT a
frame/flood-fill**, see decision 12). **Built so far:** the blocks + the storage-component scanner
(subtask 1) + the heart BE with channel + role inference (subtask 2) + core subsystem aggregation
(subtask 3) + the casting tablet (subtask 4: `CastSource` seam + `TabletCastSource` + the
`casting_tablet` block) + **4c core-driven tick (done)**: the core drives its member tablets each tick
(below). **Cast performance** (`docs/cast-performance.md`) L1+L2 (compile-time functional-cost hoist;
per-tablet core-ref + lexicon-epoch caches) + L3 (reused `TabletCastSource`/`SpellContext`) + L4.1 (shared
per-tick entity scan) + R1 (`planTick`/`commitTick`) + **R2** (parked tablet segments pulled + staged
through the core; `coreDriven`/`takeDueStaged`/`cancelForOwner`) + **A3** (per-tick subsystem **overdraw
budget**) are **done**. **A3:** the pure `OverdrawBudget.decide(memberDraws, reserveCurrent, reserveRate,
T_halt)` → `{CLEAN | PENALIZE | HALT, heaviestIndex, proximity}` (8 headless tests). Per core tick:
stage every member (`stageFor`→`StagedCast`), sum the planned μ, decide — total > stored reserve **or**
`draw/rate > T_halt` ⇒ **HALT** (commit nobody, wipe members' in-flight casts via `cancelForOwner`, open a
`haltUntil = now + overdrawHaltDurationTicks` window — self-clears for now, **manual player re-trigger
later**); `1 < pressure ≤ T_halt` ⇒ all cast + the heaviest tablet's transient `overdrawLevel` climbs
(0..`overdrawMaxLevel`, debug/`/lethe altar` only — **VFX deferred**, kept on the tablet so it attaches
later); else all cast clean. Commit is **all-or-none**. Tunables: `overdrawHaltThreshold=1.5`,
`overdrawHaltDurationTicks=40`, `overdrawMaxLevel=5`. **Testing caveat:** base throughput is
`AltarTier.baseThroughput=10` μ/t, so a single normal spell (>15 μ/t) HALTs instantly — raise it (and/or
the threshold) for playtest. **Pending:** manual halt re-trigger, then tier-upgrade ritual, visuals (the
`overdrawLevel`/inactive markers), tuning item. v1 tablet spells forbid `summon` (it side-effects during
target resolution → would fire in the plan phase for halted members; lifts when summon→commit-effect
lands, R3). See the `altar-core-driven-l4` memory.

- `ModBlocks` — vanilla-registry helper mirroring `ModItems`: registers a `Block` + its `BlockItem`
  under one path and appends it to `ModCreativeTab.entries`. Blocks (tier I only for now):
  `altar_core` (`AltarCoreBlock` : `Block`, `EntityBlock` carrying a stateless `AltarCoreBlockEntity`
  — the subsystem anchor, role/aggregation land here later), `chaos_vessel_t1` (storage rod segment,
  Chaos), `structure_heart` (`StructureHeartBlock` : `Block`, `EntityBlock`), `casting_tablet`
  (`CastingTabletBlock` : `Block`, `EntityBlock`). Three BE types are registered in `initialize()`:
  `ALTAR_CORE_BE`, `STRUCTURE_HEART_BE`, `CASTING_TABLET_BE`.
- `block/altar/StorageScan` — **registry-free, JUnit-proven** (`StorageScanTest`, 9 cases) pure scan:
  `scan(heart, (BlockPos)->BlockMark) -> Rod(axis, cells, capacity=length)`. v1 = **straight-only** rods
  (bends/branches → null), crying-obsidian cap required both ends, **lateral surround skipped**.
- `block/altar/AltarWorld` — the world-side bridge keeping `StorageScan` headless: `markAt(level,pos)`
  maps `BlockState` → `BlockMark` (`chaos_vessel_t1`→VESSEL, `CRYING_OBSIDIAN`→CAP, else OTHER);
  `scanStorage(level, heart)` runs the scan over the live world.
- `StructureHeartBlockEntity` — holds `channel: Int` (persisted via `saveAdditional`/`loadAdditional`,
  the tuning target); `storageComponent(level)` infers its role by delegating to `AltarWorld.scanStorage`
  (decision 10). Decor built over the heart stays inert.
- `block/altar/AltarTier` — per-tier caps (`radius`/`maxStructures`/`baseThroughput`); tier-I-only
  placeholder table. Tier is earned via a surrounding-blocks ritual (future), stored on the core.
- `block/altar/AltarAggregate` — **pure, JUnit-proven** (`AltarAggregateTest`, 4 cases): from a core's
  channel + in-range `HeartInfo`s, keeps same-channel members, drops the farthest past `maxStructures`
  (closest-first), sums capacity → `Subsystem(channel, capacity, memberCount, throughput=tier base)`.
- `AltarCoreBlockEntity` — holds `channel`/`tier` (persisted). **One radius walk** (`scanRadius`) yields
  both the heart aggregate AND the same-channel member tablets in range; `subsystem(level)`=`.first`,
  `members()`=the tablet positions. Per-tick memo (`ensureScan`, keyed `gameTime`) caches both (L2).
  Owns the subsystem's live `SubsystemReserve` (transient): `chargeReserve`/`currentReserve`/`reserveCaps`
  feed a tablet's `TabletCastSource`. **`serverTick` (core-driven 4c):** the core (via `AltarCoreBlock`'s
  ticker) gates the interval + `active` + the `haltUntil` window, then **stages** every `members()` tablet
  (`stageFor`→`StagedCast`), runs the **A3 overdraw budget** (`OverdrawBudget.decide` over the planned μ),
  and commits all-or-none — so a core's tablets fire on one synchronized, budgeted tick (and only while the
  CORE's chunk is loaded, decision D1). On HALT it wipes members' in-flight casts (`cancelForOwner`, owner-
  keyed — no world scan) and opens a halt window; in the near-halt band the heaviest tablet's `overdrawLevel`
  climbs.
  **`active`/`refreshActive`:** two same-channel cores in range conflict; the one with the lowest packed
  pos stays active, others go **inactive** (deterministic, reload-stable, self-healing) and drive nothing.
  **`sharedAreaScan(level, box)`:** per-tick `getEntitiesOfClass` memo so co-located AoE tablets share one
  scan (L4.1; routed via `CastSource.sharedAreaScan`).
- `spell/runtime/SubsystemReserve` — **pure, JUnit-proven** (`SubsystemReserveTest`, 5 cases): a
  lazily-regenerating mana pool (seeds full, refills at the throughput rate, clamps to capacity);
  `tryCharge` is all-or-nothing → `ManaPool.Charged.stalled` when it can't cover the cost.
- `CastingTabletBlockEntity` — slots one focus (`slotted: ItemStack`, persisted), a `channel`, a
  `facing` (placer's look, feeds `viewDirection`), a lazily-compiled `CompiledSigil` cache, and the L3
  reuse scaffold (`castSource`/`runCtx`, rebuilt only on core/facing/spell change). **No ticker** — the
  governing core **stages** it via `stageFor(core, level, pos): StagedCast?`: redstone gate + governing-core
  dedup (only the nearest covering same-channel core may stage it, so overlapping cores don't double-cast) +
  lexicon-epoch gate, then either `SigilRuntime.stageFresh` on the reused ctx OR — if a previous time-spread
  cast is still parked (`hasPending`) — `SpellScheduler.takeDueStaged` to stage its due segment (R2); a
  not-yet-due parked cast returns null (still cooling, blocks re-fire; a **trailing `delay` parks** = the
  inter-cast cooldown). The core then calls back `afterCommit`/`afterHalt` (readout) and raises/decays the
  transient `overdrawLevel` (A3). `cancelParked()` — and `setRemoved`/`takeSlotted`/channel-change — drop its
  parked continuation, **in-memory only (no world scan)**. `CastingTabletBlock` handles slot (`useItemOn`) /
  retrieve (`useWithoutItem`) / break-drop. `diagnostics()` backs the `/lethe altar` tablet branch.
- Debug: `/lethe altar` (`DevCommands.altarInspect`) branches — a **core** prints ACTIVE/INACTIVE +
  channel/tier/radius + aggregated capacity/members/throughput + **overdraw ok/HALTED**; a **heart** prints
  its channel + capacity/axis; a **tablet** also prints its **overdraw level**.
- `ModCreativeTab` — the mod's own tab `lethe`. `entries: MutableList<ItemLike>` is auto-collected by
  the `register` helpers in both `ModItems` and `ModBlocks` (declaration order); `displayItems`
  iterates it, so items/blocks are listed **once**, not duplicated.
- **Datagen** (`client/ModModelProvider` : `FabricModelProvider`, wired in `LetheDataGenerator`):
  `createTrivialCube` over a `trivialCubes` list emits blockstate + cube_all model + item-model into
  `src/main/generated` (textures by convention `lethe:block/<name>`, placeholder PNGs in
  `textures/block/`). A new cube block = one list entry + one PNG, no hand-written JSON.

## Commands & networking

`/cast` (player-only), `/inspect` (anywhere), `/lethe …` in `command/SpellCommands` +
`command/LexiconCommands` — both on the **SilkMC `command{}` DSL** (`literalText` output,
self-registering). The pure-logic proofs are now **JUnit5 under `src/test/kotlin`** (`./gradlew test`,
11 classes / ~230 cases — see "Testing" below). Only the proofs that need a live player+world or a
vanilla registry remain as `/lethe *test` harnesses in `command/DevCommands`, attached to the single
`/lethe` root via `DevCommands.attach(this)` inside LexiconCommands' `command("lethe")` block (one
registration — avoids Brigadier root-merge dropping a duplicate root's permission requirement).

`/lethe` subcommands: `unlock <glyph>|all` (suggests short names), `reset`, `lexicon`,
`staggertest`/`gambittest` (runtime memoization/thunk proofs — their compiler checks moved to JUnit),
`resisttest` (the `ModAttributes.MAGIC_RESIST` attribute-default calibration — reads the vanilla
registry, can't run headless); all gamemaster-gated.

### Testing

Pure logic (no MC bootstrap) is JUnit5 in `src/test/kotlin`, run with `./gradlew test`:
`GlyphFormTest`, `GlyphToneTest`, `SpellLayoutTest`, `SpellMetricsTest`, `ThroughputPressureTest`,
`ManaLatticeTest`, `SigilCompilerTest` (`@Nested` Stagger + Gambit), `EditorReconstructorTest`,
`EditorModelTest`, `InterruptionTest`, `ManaMeteringTest`, `MagicResistTest`. Deps:
`junit-jupiter-api` + `junit-jupiter-engine` +
**`junit-platform-launcher`** (Gradle 9.5 won't start `test` without the launcher) and
`tasks.test { useJUnitPlatform() }`. **Rule:** anything that reads a vanilla registry (e.g.
`BuiltInRegistries` via `ModAttributes`) throws `ExceptionInInitializerError` in a no-bootstrap test —
that check stays a dev command (`resisttest`), the surrounding pure math is unit-tested.

Networking base in `net/LethePackets` (silk-network, CBOR `@Serializable`): C2S `submitSpell`
(server re-compiles + re-gates the untrusted client, casts/inscribes via shared `SpellSubmission`),
`saveSpell`, `openBook`; `LibrarySync` rides server→client.

**M7 hardening (server-side, against a hostile/buggy client):** every C2S handler runs inside
`LethePackets.guard` (try/catch on the server thread — a crafted packet is logged + dropped, never
propagated). `submitSpell` runs `SigilLimits.check` *before* the recursive compiler (caps in
`spell/ir/SigilLimits`: depth 48 / 512 nodes / 32 args/node / 64-char glyph; iterative DFS so the
validator can't itself overflow) → `SubmitResult.Rejected`. Storage caps in `SpellbookContent`
(`MAX_NAME_LEN` 64 / `MAX_PAYLOAD_LEN` 16384 / `MAX_SPELLS` 64): the save receiver truncates names
(`clampName`) and rejects an oversized payload or a full book. Proofs: `SigilLimitsTest`,
`SpellbookContentTest`. Out of scope: a malformed *raw CBOR* packet could overflow the deserializer
before `check` runs — bounded by Netty's transport packet-size limit, not solved here.

## Feature notes (as-built decisions)

- **Timer glyph** — delayed execution via `CompiledSigil.steps` (Effect|Delay), the `timer` glyph
  (inner-ring, NUMBER `ticks`), `SpellScheduler`, `SigilRuntime.runFrom`. Delays free in μ (v1).
  In-game verified.
- **Conditionals** — `if_else` + comparisons (`lt`/…) + the `continue` ⊥ sentinel. `if_else`
  node → one `ConditionNode` child (flat `[A op B]` ring) → `then`/`else` branches; `continue` skips
  an effect (no mana refund). Statement-level `if`/`Step.Conditional` **dropped** (use
  `if_else`-of-value + `continue`). `if_else` is the **only** conditional and is pure control flow —
  the old root/per-effect gate glyphs were obliterated (2026-06); with ξ excised there is no
  condition discount to speak of (its nodes just carry functional μ like any other).
- **Gambit value-reuse** — reuse a value across the tree without duplicating its subtree.
  `SigilNode.label` in-tree DAG spine (Option A; the sibling `SigilNode.id` field is the unrelated
  step-5 stable node id). A source node carries label N, a `lethe:gambit`
  leaf reads N → both lower to one shared `Expr.Gambit(id)`, memoized per cast on
  `SpellContext.cache` (rides `SpellScheduler` → survives `timer`). `no_effect` anchor
  (`Step.Hold`, `ValueType.ANY` ⊤ input) puts a source on the unconditional main path; `length`
  glyph (vec3→NUMBER). Compiler guards `GambitUnbound`/`Dangling`/`Cycle`/`SourceInBranch`/
  `Duplicate`, each badged on its element. Editor: a `GambitNode` leaf bound to a source by identity
  (`canBindTo` = produces-value + not-in-branch); link shown **only on hover** as a `GambitFlow`
  particle stream (no persistent wires — polar-A* routing was tried and abandoned). Draft persists
  binding + collapse state. μ per-reference (no count-once abstraction cheat). Proof:
  `SigilCompilerTest.Gambit` (compiler + editor validation) + `/lethe gambittest` (runtime
  memoization, needs a player). Design doc: `docs/gambit-value-reuse.md`.
- **Lethe book** — S0–S6 + spellbook-item pivot + pixel-art textures. Storage = owner-bound
  `SpellbookItem` component (opaque payload), right-click to open; rename by clicking the spell
  name. M5.3.7 casting paper removed; role-personality animations dropped; metrics-driven ambient
  done.
- **Runic Tablet (subtree record/read)** — reuse common logic without a per-player macro store (the
  earlier reference-model "user glyphs" were torn out). The tablet item holds one recorded subtree in a
  network-synced `RECORDED_SUBTREE: SigilNode` data component. **Write:** cast `write_runic_tablet`
  (target-less inner-ring effect, one ANY value child → `Step.Record`); `SpellSubmission.recordSubtree`
  intercepts it at submit (raw `SigilNode` in hand), compiles the subtree standalone (rejecting holes +
  gambits defined outside it = gambit-closure), then charges a severe mana toll
  (`recordBase + recordPerMana × functional μ`) before writing to the held tablet (off-hand→main); a
  shortfall is blood-paid. **Read:** draw `read_runic_tablet` (value role) into a value slot — `EditorShell.place`
  reconstructs the held tablet's subtree via `EditorReconstructor` (the `SigilNode→Node` inverse of
  `EditorSerializer`, two-pass gambit re-bind), `clearIds`, splices it in; the read glyph never enters
  the IR. Baked nodes gate/type normally; comments/layout aren't stored. Proof: `EditorReconstructorTest`
  (lower→reconstruct→lower round-trip). In-game verified. Design doc: `docs/user-glyphs.md`.
