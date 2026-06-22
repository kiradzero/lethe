# Adding a glyph / function

How to add a new glyph to the Lethe language. A glyph is one node in the spell
tree; "adding a function" = adding a glyph plus the runtime behaviour it triggers.

## Pipeline recap

```
drawn stroke → GlyphForm → GlyphForms.match → GlyphDef        (editor: recognize + place)
RootNode (authoring tree) → SigilNode → SigilCompiler → Expr / CompiledEffect   (typing)
CompiledSigil → SigilRuntime.execute                          (behaviour at cast)
```

A glyph is declared **once** (`GlyphDef`) and then wired into as many of the stages
below as it needs. A pure additive **effect** glyph now touches **2 files** (its def+form
in `GlyphRegistry`, one behaviour entry in `SigilRuntime`); a glyph that introduces a new
*kind* of value or target also touches the compiler.

## Touch points

| File | What you add | Needed when |
|---|---|---|
| `spell/glyph/GlyphRegistry.kt` | a `GlyphDef` — id, type, role, returns, inputs, mana, `preferredAspect`, **and its `form` inline** (`form = GlyphForm.parse("…")`, 16-neighbour hex §8a; omit → formless, a text label, still placeable) | **always** — makes the glyph exist for editor/compiler/metrics, and (with the form) drawable. `GlyphForms` is a *derived* index now; don't edit it |
| `spell/runtime/SigilRuntime.kt` | for an **effect**: one entry in the `entityEffects` or `blockEffects` table, keyed by the typed `GlyphRegistry.X` (no `when(id)`). For a **value**: a branch in `evalNumber`/`evalVec3`/`evalEntities` | **always**, unless the glyph is purely structural |
| `spell/compiler/SigilCompiler.kt` (+ `compiler/Expr.kt`) | map the glyph → an `Expr` using the typed `GlyphRegistry.X.id` (and add an `Expr` variant / `Property` / `TargetKind` / `ValueType`) | **only** if the glyph yields a value shape the IR can't already express |
| in-game `/lethe unlock <name>` | — | new glyphs are **locked per world**; unlock to use in `/cast` and the editor |

> The form lives **on the `GlyphDef`** (colocated), not in `GlyphForms` — adding/changing a form is a
> one-line edit to the same def. Effect behaviour is a **typed table entry** keyed by `GlyphRegistry.X`,
> not a string `when` branch — a typo or rename is now a compile error. Accessors and control-flow glyphs
> stay in the typed `Expr` IR (lowering + eval) by design; they aren't single-`execute` colocatable.

### GlyphDef fields (the metadata that drives everything)

- **`id`** = `id("effect_foo")` → `"lethe:effect_foo"`. Naming is a **convention only**
  (`effect_`/`get_`/`block_`/`player_`/`entity_`, `get` before `entity_`) — it does not
  drive behaviour, but keep it consistent.
- **`type`** — `EFFECT` (root inner ring action) or `TECHNICAL` (values, accessors, numbers, meta).
  (There is no `CONDITION` type — `if_else` is `TECHNICAL`/`VALUE`.)
- **`role`** — where it may be placed: `EFFECT` (root inner ring), `VALUE` (fills a slot),
  `META` (root gap embed/activation).
- **`returns`** — the `ValueType` the node yields (authoritative typing for slots).
- **`inputs`** — ordered `InputSlot(type, label)` list; the editor **auto-sprouts** one
  empty child per slot. **Order is the argument source of truth** (drag never reorders).
  For an `EFFECT`, slot 0 is conventionally the `ENTITY` `target` (see the example caveat).
  An accessor declares a normal `ENTITY` input (the entity it reads) — there is no `subject` concept.
- **`commutative`** — false + >1 input → the editor shows ordinal pips.
- **`mana`** — `ManaCost.Const/Linear/Power` evaluated at the glyph's magnitude; μ sums it.

ξ is purely structural (node count + depth), so a glyph carries **no** per-glyph weight field.

### Forms

A form is a single stroke as a hex string of 16-neighbour moves, **radial CCW**, y-up,
translation/reverse-tolerant (`docs/spell-editor.md` §8a). Authoring loop: draw it in the
editor (zoom in, LMB-drag), read the logged code (`LetheGlyphForm` logger), paste into the glyph's
`form =` field in `GlyphRegistry`. `GlyphForms` (the derived index) fails loudly at class-load if two forms collide (identical or
reverse) **or if a form isn't single-stroke drawable** — its figure must be Euler-traceable
(connected, ≤2 odd-degree vertices: don't retrace a segment), else no player stroke can match it
(`GlyphForm.isDrawable`). Hand-writing a code is error-prone on both counts — draw it instead.
Prove a code round-trips with `GlyphFormTest` (`./gradlew test`).

---

## Worked example: bone meal at a position (the clean 2-file effect)

`effect_bonemeal` grows whatever sits at a `VEC3` position exactly as the vanilla item would — the
**common case** the refactor optimises: a position-targeted effect with no new IR.

- **GlyphRegistry** — `GlyphDef(id("effect_bonemeal"), form = GlyphForm.parse("…"), EFFECT/EFFECT,
  returns = NONE, returnKind = VOID, inputs = [InputSlot(VEC3,"position", iterable = true)],
  mana = Const(2.0), preferredAspect = PHYSIS)`. The `iterable` slot maps it over a list of positions
  (e.g. a `cube` area). Growth ⇒ Physis (mana-economy §2).
- **SigilRuntime** — one `blockEffects` entry keyed by `GlyphRegistry.EFFECT_BONEMEAL`: if the block
  is `BonemealableBlock` and a valid target, roll `isBonemealSuccess` → `performBonemeal`, then
  `level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 15)` for the green particles +
  sound (data = particle **count**; `0` = silent — see `mc26-api.md`).
- **Compiler — no change.** Slot 0 is a `VEC3` position; `compileInputs` is generic over `def.inputs`.

Two files, both typed. Contrast the next example, where a new value shape pushes back on the IR.

## Worked example: "break the block you're looking at"

Spell: `(spell (effect_break_block (get_ray_block (get_entity_eyes (self)) (get_entity_view_direction (self)))))`
— ray-cast from the caster's eyes along their look direction and break the first block hit.
This **shipped**: it took **three glyphs** (`get_entity_eyes`, `get_ray_block`,
`effect_break_block`), one new typed-IR variant (`Expr.RayBlock`), and one runtime extension
(position-targeted effects). It exercises the easy additive path *and* the one place the
model pushes back.

### Glyph 1 — `get_entity_eyes` (eye-position accessor)

A plain subject accessor, shaped exactly like `get_entity_feet` but reading eye height — so the
ray starts at the crosshair, not the feet.

- **GlyphDef** — `id("get_entity_eyes")`, `TECHNICAL`/`VALUE`, `returns = VEC3`,
  `subject = true`, `xi = 0.0`.
- **Compiler** — one line in `accessor()`: `GlyphRegistry.GET_ENTITY_EYES.id -> Expr.Property.EYES`
  (new `Expr.Property` enum case; use the typed id, not a `nid("…")` string).
- **Runtime** — `evalVec3`'s `Read` branch: `Expr.Property.EYES -> e?.eyePosition ?: Vec3.ZERO`.
- **Metrics** — `accessorGlyph()` maps `EYES -> GlyphRegistry.GET_ENTITY_EYES`.

This is the trivial 80% case: a new accessor is one enum value threaded through the
exhaustive `when`s.

### Glyph 2 — `get_ray_block` (the raycast)

A value glyph that ray-casts from `origin` along `direction` and returns the centre of the
first block hit. **Not** a subject accessor — both args are free `VEC3` value sub-expressions,
so it composes with `get_entity_eyes` / `get_entity_view_direction` (or any vec3 arithmetic).

- **GlyphDef** — `id("get_ray_block")`, `TECHNICAL`/`VALUE`, `returns = VEC3`,
  `subject = false`, `inputs = [InputSlot(VEC3,"origin"), InputSlot(VEC3,"direction")]`,
  `xi = 0.0`.
- **IR** — a dedicated `Expr.RayBlock(origin, direction)` typed `VEC3` (cleaner than reusing
  `Expr.Read`, which requires a subject). Adding the variant lights up every exhaustive `Expr`
  `when`: `constValue`/`describe` (Expr.kt), `evalVec3`/`evalNumber` (runtime), and **all four**
  whens in `SpellMetrics` (depth recurses both children; μ = its `Const(0)` mana; `estimate`
  → null, it's a vec3). Follow the compiler errors.
- **Compiler** — `GlyphRegistry.GET_RAY_BLOCK.id -> rayBlock(node, diag)` in `inferExpr`; `rayBlock`
  compiles both args as `VEC3`, *both* before bailing so two empty slots badge independently.
- **Runtime** — `evalVec3`: `level.clip(ClipContext(origin, origin + dir.normalize()*64,
  OUTLINE, NONE, caster))`; a `BLOCK` hit → `hit.blockPos.center`, a miss → `Vec3.ZERO`.

### Glyph 3 — `effect_break_block` (position-targeted effect)

An effect whose slot 0 is a `VEC3` **position**, not the usual `ENTITY` target.

- **GlyphDef** — `id("effect_break_block")`, `EFFECT`/`EFFECT`, `returns = NONE`,
  `returnKind = VOID`, `inputs = [InputSlot(VEC3,"position")]`, flat `mana = Const(...)`
  (no scalar magnitude to price on — same reason teleport is flat).
- **Compiler — no change needed.** `compileInputs` is generic over `def.inputs`, so slot 0
  already compiles to a `VEC3` `CompiledEffect.target`. The old "effect slot 0 is `ENTITY`"
  assumption lived **only** in the runtime, not the compiler.
- **Runtime — the one real extension.** `execute` branches on `effect.target.type`: `ENTITY`
  → the existing per-entity loop; otherwise → evaluate the `VEC3` once (no loop), with a
  `Vec3.ZERO` ray-miss guard, per-effect conditions resolved against the caster, then
  `applyBlockEffect` → `level.destroyBlock(BlockPos.containing(pos), /* drop = */ true,
  caster, /* recursion = */ 512)`. (The 3-arg `destroyBlock` is gone in 26.x.)

### Why this example is instructive

`get_entity_eyes` is the purely additive case. `get_ray_block` shows a new typed-IR **value**
variant and how Kotlin's exhaustive `when` marches you through every site that must handle it.
`effect_break_block` shows the one place the model pushed back — effects were wired to entity
targets in the runtime's per-entity loop — yet note it needed **no compiler change**, only a
runtime branch on the target's type.

---

## Test & unlock

- `./gradlew compileKotlin compileJava` (server/shared) — glyph defs, compiler, runtime live
  in the **main** source set. (Editor rendering of a new form is client: `compileClientKotlin`.)
- `./gradlew test` (`GlyphFormTest`) — proves every `GlyphForm` code round-trips, matches, and is drawable.
- `/lethe unlock get_entity_eyes get_ray_block effect_break_block` (or `/lethe unlock all`)
  — glyphs are gated per world by `Lexicon`; unseal before `/cast` or editor use.
- `/cast (spell (effect_break_block (get_ray_block (get_entity_eyes (self)) (get_entity_view_direction (self)))))`
  to exercise the runtime, or build it in the editor (**G**) and submit.
- If you added an `Expr` variant / `ValueType`, the `when` exhaustiveness checks will flag
  every site that must handle it — follow the compiler errors.

---

## Aside: inner-ring glyphs that aren't effects (the `timer` pattern)

The root inner ring is `CompiledSigil.steps: List<Step>` where `Step = Effect(CompiledEffect)
| Delay(ticks)`. Most inner-ring glyphs are effects, but `timer` is a structural step — it has
no entity target and applies no behaviour, it only spaces the surrounding steps in time. Such a
glyph is wired differently from the §"worked example" effects:

- **GlyphDef** — `role = EFFECT` (so the editor's inner-ring drop target accepts it and
  drag-reorder positions it), but `type = TECHNICAL` / `xi = 0` / free `mana`. One NUMBER input
  slot; **no** ENTITY slot. The editor renders it as an ordinary node (its NUMBER slot becomes a
  `NumberNode` child) because the triangle is keyed on `slot.type == ENTITY`, not on the role.
- **Compiler** — special-case it by id in `compileSpell` *before* the `when(cd.type)` dispatch
  (it would otherwise be rejected as a `TECHNICAL` child), emitting its own `Step` subtype.
- **Runtime** — handled in `runFrom`, not `applyStep`. A `Delay` parks the remaining steps via
  `SpellScheduler.schedule { runFrom(next) }`; see the `spell/runtime` notes in `CLAUDE.md` for
  the scheduling/abort/transience rules.
- **Metrics** — nothing to do: the computed `CompiledSigil.effects` getter excludes non-effect
  steps, so they stay uncounted in ξ/μ unless you deliberately price them.

## Aside: a glyph that fits any slot (the `continue` / bottom-type pattern)

`continue` yields no value — it aborts the enclosing effect — yet must be placeable in *any* value
slot (it's fed to an `if_else` branch whose type is unknown up front). That's modelled as a **bottom
type**, `ValueType.NEVER`, carried by the leaf `Expr.Skip`:

- **GlyphDef** — `role = VALUE` (fills any value slot), `type = TECHNICAL`, `xi = 0`, free `mana`,
  `returns = ValueType.NEVER`, arity 0.
- **Compiler** — `inferExpr` maps it to `Expr.Skip`; coercion is two small rules: `compileExpr` skips
  the `expr.type == expected` check when the type is `NEVER`, and `ifElse` treats a `NEVER` branch as
  absorbed (result type = the other branch). No per-slot wiring needed — ⊥ fits everywhere by rule.
- **Runtime** — evaluating `Expr.Skip` **throws** a private control-flow exception caught at the effect
  boundary (`SigilRuntime.applyStep`), abandoning the effect. **Mana is not refunded** (it's spent
  up-front from static μ — "pay for the drawn shape").
- **Exhaustiveness** — adding `Expr.Skip` lights up every `when(Expr)` (Expr.kt `constValue`/`describe`,
  metrics `visit`/`walk`/`exprGlyphMana`/`estimate`, the four runtime evaluators); the compiler flags
  each. A new `ValueType` likewise flags `ShapeClass.shapeClass()` and `TypePalette.hue()`.

## Aside: headless container nodes (`NumberNode` / `ConditionNode`)

A container node holds a flat ring of inner glyphs and has **no head**. It is created by a dedicated
`Slot.drop*` helper (not `nodeFor`), and — crucially — it must override **`Node.slots()`** to expose
its real child slots (`ConditionNode` → `then`/`else`; `NumberNode` → none). All child traversal in the
editor/layout/render/validator goes through `slots()`, so a container that forgets to override it will
have its branches silently dropped from layout, wiring, hit-testing, and the tree.
