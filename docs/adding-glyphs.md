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
below as it needs. A pure additive glyph touches 3 files; one that introduces a new
*kind* of value or target also touches the compiler.

## Touch points

| File | What you add | Needed when |
|---|---|---|
| `spell/glyph/GlyphRegistry.kt` | a `GlyphDef` (id, type, role, returns, inputs, mana, description) | **always** — this is what makes the glyph exist for the editor, compiler, metrics |
| `spell/glyph/GlyphForms.kt` | the drawn stroke `GlyphForm.parse("…")` (16-neighbour hex, §8a) | to draw it in the editor; **omit → formless** (falls back to a text label, still placeable) |
| `spell/runtime/SigilRuntime.kt` | a branch implementing behaviour (in `applyEffect` for effects, in `evalNumber`/`evalVec3`/`evalEntities` for values) | **always**, unless the glyph is purely structural |
| `spell/compiler/SigilCompiler.kt` (+ `compiler/Expr.kt`) | map the glyph id → an `Expr` (and add an `Expr` variant / `Property` / `TargetKind` / `ValueType`) | **only** if the glyph yields a value shape the IR can't already express |
| in-game `/lethe unlock <name>` | — | new glyphs are **locked per world**; unlock to use in `/cast` and the editor |

### GlyphDef fields (the metadata that drives everything)

- **`id`** = `id("effect_foo")` → `"lethe:effect_foo"`. Naming is a **convention only**
  (`effect_`/`get_`/`block_`/`player_`/`entity_`, `get` before `entity_`) — it does not
  drive behaviour, but keep it consistent.
- **`type`** — `EFFECT` (counts toward ξ base weight), `CONDITION` (selectivity discount),
  `TECHNICAL` (ξ 0: values, accessors, numbers, meta).
- **`role`** — where it may be placed: `EFFECT` (root inner ring), `VALUE` (fills a slot),
  `SPELL_CONDITION` (root gate), `META` (root gap embed/activation).
- **`returns`** — the `ValueType` the node yields (authoritative typing for slots).
- **`inputs`** — ordered `InputSlot(type, label)` list; the editor **auto-sprouts** one
  empty child per slot. **Order is the argument source of truth** (drag never reorders).
  For an `EFFECT`, slot 0 is conventionally the `ENTITY` `target` (see the example caveat).
- **`commutative`** — false + >1 input → the editor shows ordinal pips.
- **`subject`** — true → the node grows its own subject triangle (accessors: the entity read from).
- **`mana`** — `ManaCost.Const/Linear/Power` evaluated at the glyph's magnitude; μ sums it.
- **`xi`** — the ξ parameter (base weight / selectivity); `0.0` for technical glyphs.

### Forms

A form is a single stroke as a hex string of 16-neighbour moves, **radial CCW**, y-up,
translation/reverse-tolerant (`docs/spell-editor.md` §8a). Authoring loop: draw it in the
editor (zoom in, LMB-drag), read the logged code (`LetheGlyphForm` logger), paste into
`GlyphForms`. `GlyphForms` fails loudly at class-load if two forms collide (identical or
reverse), so each must be unique. Prove a code round-trips with `/lethe formtest`.

---

## Worked example: "break the block you're looking at"

Spell: `(spell (effect_break_block (get_look_block)))` — ray-cast the block under the
crosshair, break it. This needs **two new glyphs** and, because the current runtime is
entity-centric, **one genuine extension** (block-as-target). Code is *not* added here —
this is the spec of what each touch point needs.

### Glyph 1 — `get_look_block` (the raycast)

A value glyph that returns the position of the block the caster is looking at.

- **GlyphDef** — `id("get_look_block")`, `type = TECHNICAL`, `role = VALUE`,
  `returns = VEC3` (a position — `VEC3` already covers "position or direction", no new
  `ValueType` needed), no `inputs`, `subject = false` (it ray-casts from the caster, it
  doesn't read a chosen subject — like `self`). `xi = 0.0`.
- **Form** — author a stroke, register in `GlyphForms` (or leave formless to start).
- **Compiler** — add a `nid("get_look_block")` case (near the `self`/`single` selector
  mapping) producing a new `Expr` value. Simplest: add `Expr.Property.LOOK_BLOCK` and a
  *subjectless* read, or a dedicated `Expr.LookBlock` variant typed `VEC3`. (Reusing
  `Expr.Read` requires a subject; a no-subject ray-cast is cleaner as its own variant.)
- **Runtime** — evaluate that `Expr` in `evalVec3`: ray-cast from the caster's eyes along
  look (`ctx.level.clip(ClipContext(eye, eye + look*reach, BLOCK, NONE, caster))`); on a
  block hit return `hit.blockPos` centre as a `Vec3`, else `Vec3.ZERO` (miss → no-op).

`get_look_block` alone is a clean, **purely additive** value glyph — the easy 80% case.

### Glyph 2 — `effect_break_block` (the effect)

An effect that breaks the block at a given position.

- **GlyphDef** — `id("effect_break_block")`, `type = EFFECT`, `role = EFFECT`,
  `returns = NONE`, `returnKind = VOID`, `inputs = listOf(InputSlot(VEC3, "position"))`,
  a `mana` cost, an `xi` base weight.
- **Form** — author + register (or formless).
- **Runtime / compiler — the real extension.** The current model assumes **every effect
  targets entities**: `CompiledEffect` carries `target: Expr` (slot 0, `ENTITY`), and
  `SigilRuntime.execute` does `evalEntities(target)` then `applyEffect` *per entity*. A
  block effect has **no entity target** — its slot 0 is a `VEC3` position. So this glyph
  requires:
  1. **Compiler** — allow an effect whose slot 0 is `VEC3` instead of `ENTITY`: compile it
     to a position-targeted effect (e.g. `CompiledEffect` with a `VEC3` target Expr, or a
     small sibling `CompiledBlockEffect`). Relax the "effect slot 0 must be `ENTITY`"
     assumption for this glyph.
  2. **Runtime** — in `execute`, branch on effects whose target is a position: evaluate the
     `VEC3` once (no entity loop) and call a new `applyBlockEffect`, which breaks the block:
     `ctx.level.destroyBlock(BlockPos.containing(pos), /* dropItems = */ true, ctx.caster)`.

### Why this example is instructive

`get_look_block` shows the **easy path** (declare + draw + one `evalVec3` branch).
`effect_break_block` shows the **one place the model pushes back**: effects are wired to
entity targets in both the compiler (`CompiledEffect.target`) and the runtime
(`execute`'s per-entity loop). Block/position targeting is a real capability to add, not
just metadata — exactly the kind of thing to scope before coding.

---

## Test & unlock

- `./gradlew compileKotlin compileJava` (server/shared) — glyph defs, compiler, runtime live
  in the **main** source set. (Editor rendering of a new form is client: `compileClientKotlin`.)
- `/lethe formtest` — proves a `GlyphForm` code round-trips and matches.
- `/lethe unlock get_look_block` + `/lethe unlock effect_break_block` (or `/lethe unlock all`)
  — glyphs are gated per world by `Lexicon`; unseal before `/cast` or editor use.
- `/cast (spell (effect_break_block (get_look_block)))` to exercise the runtime, or build it
  in the editor (**G**) and submit.
- If you added an `Expr` variant / `ValueType`, the `when` exhaustiveness checks will flag
  every site that must handle it — follow the compiler errors.
