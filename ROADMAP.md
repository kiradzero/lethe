# Lethe — Design & Development Roadmap

## Vision

Lethe is a magic mod for Minecraft in which spells are not chosen from a
prebuilt list, but are _constructed_ by the player as sigils: nested magical
circles with glyphs. The geometry of the sigil is the grammar of the language
itself — relationships between elements are defined not by wires the player
manually routes, but by rules of nesting and ordering. The goal is a system
with a generative core: a small set of primitives whose combinations create
depth, instead of a linearly growing list of prebuilt abilities.

Two mechanics around which everything else is built, and which should provide
the greatest reward:

1. Exploring the world remains interesting even on repeated playthroughs.
2. Spell experimentation is an endless sandbox with no “correct answer”.

## Core design principles

**Sigil = typed expression.** Each circle contains one head glyph and its
arguments (nested circles). A glyph has a type and a signature: what it
accepts in child circles and what it returns. Compiling a sigil is type
checking and lowering into an executable representation, not merely traversing
a graph.

**Geometry carries meaning.** Circle inside circle nesting = “argument”
relationship. Clockwise order = order of application within scope. A satellite
circle (touching the outer one) = a condition attached to a specific branch,
not to the spell as a whole. The player has few degrees of freedom compared to
wires, so the structure is read unambiguously and does not degenerate into
spaghetti.

**Scope model.** A spell is an ordered list of **effects**; each effect takes its
**target** as an argument — a selector that resolves to a set of entities or
positions — plus its value arguments, so one spell can apply different effects to
different targets (reworked from the original target-as-outer-wrapper model). A
**spell-level condition** gates the whole cast; numeric/mathematical nodes are the
deepest leaves. The tree mirrors the data-dependency graph; evaluation proceeds
from root to leaves.

**Inversion of “fancier = cheaper.”** A condition narrows the request to reality,
so it reduces structural complexity ξ. Consequence: a tightly constrained spell
looks like a large, complex mandala, but is cheap and stable; a crude
unconditional spell is a small circle, but expensive and unstable. Masters draw
complex sigils not for beauty, but because constraints earn a discount. This is
the system’s redstone moment: depth lies in the skill of _constraining_ a spell,
not piling on complexity.

**Separation of axes: structure is gated by skill, magnitude by mana.**
Structural complexity ξ depends only on form (number and type of effects,
target width, depth of effect composition, discount from conditions) and does
not depend on numeric parameters. Stability φ = θ/ξ catches the player on
shape complexity, not on raw power. Therefore a weak mage can cast a powerful
but _simple_ spell (if they have enough mana), but cannot assemble a tricky
multi-effect conditional sigil — that one will drift apart.

## Key quantities

**ξ (structural complexity).** The sum of the base contributions of effects,
adjusted for the width of their target and the depth of effect composition,
divided by the product of discounts from conditions. Technical nodes (numbers,
math) do not contribute to ξ. Depth for ξ is measured by effects nested inside
other effects, not by target/condition wrappers. There is no floor: no spell
means no ξ. At the start, low ξ is naturally compensated by low θ.

**μ (mana).** Two-part. The structural part grows superlinearly with ξ (so
conditions reduce it as well — that is exactly how a “condition makes a spell
cheaper” works). The magnitude part depends on numeric parameters (power,
duration, range) and does not depend on conditions — you always pay it.
Consequence: you can stack conditions, suppress drift, and make a structurally
complex spell stable, but you will still hit mana limits in power and duration.
This closes the exploit “free mega-spell via stacked conditions” without
artificial thresholds.

**θ (mage mastery).** Implemented as a vanilla Minecraft Attribute. Lethe
modifies it in three ways: console command, status effect, equipment. The
attribute’s leveling itself is not Lethe’s concern: other mods in the modpack
(RPG trees, etc.) handle that. There is no growth “from casting.”

**φ (harmony) and drift.** φ = θ/ξ. The probability of drift falls sharply when
harmony is low. The drift effect is discrete in tiers: low φ causes magnitude
shift; very low φ adds a misfire chance; extremely low φ adds negative status
effects. This keeps the system from collapsing into either total chaos or total
determinism; the “interesting” corridor is a narrow band of medium φ.

## Formulas

All constants below are tuning placeholders, to be calibrated in playtest;
only the _shapes_ are load-bearing. Decimals use a dot.

### Structural complexity ξ

    ξ = ( Σ_e  base_e · breadth(target_e) · (1 + λ·(depth_e − 1)) ) / Π_c (1 + sel_c)

- `base_e` — per-effect base weight (heal cheaper than teleport, etc.).
- `breadth(target)` — width of the effect’s scope: self = 1.0, single = 1.5,
  area ∝ volume, all-in-area = large. Wider scope, higher ξ.
- `depth_e` — nesting depth of effects inside effects (rare in v1); λ ≈ 0.3
  means each extra composition level adds ~30% to that effect’s weight.
  target/condition wrappers do NOT count toward depth.
- `sel_c` — selectivity of a condition, the discount lever: each condition
  divides ξ. night ≈ 0.5 (halves uptime → ×0.67 on ξ), hp<20% ≈ 0.8.
- No floor: with no spell, ξ = 0. Technical (number/math) subtrees contribute
  nothing to ξ.

### Mana μ (two-part)

    μ = κ · ξ^α  +  Σ_e  mag_cost(power_e, duration_e, range_e, …)

- Structural part `κ · ξ^α`, α ≈ 1.4 — superlinear, so stacking structure bites
  and conditions (which lower ξ) also lower this part. κ is the global mana dial.
- Magnitude part `Σ mag_cost(...)` — depends only on numeric parameters, never
  on conditions; always paid. This is what blocks the “free mega-spell via
  stacked conditions” exploit.
- OPEN: the exact form of `mag_cost` is the one undecided number, fixed at M2.
  Working assumption: each numeric parameter contributes superlinearly on its
  own value, e.g. `c · value^q` with q ≈ 1.2, summed per effect.

### Harmony φ and drift

    φ = θ / ξ
    P(drift) = exp(−(φ / 0.25)^4)

- φ depends only on structure (θ vs ξ), never on magnitude — this is the
  skill-vs-mana axis split. Reference points: φ = 0.5 → P ≈ 1.1e-7 (effectively
  deterministic), φ = 0.25 → P ≈ 0.368, φ = 0.15 → P ≈ 0.878 (near-certain
  drift). The interesting corridor is roughly φ ∈ (0.2, 0.45); the quartic makes
  the cliff steep, so lowering the exponent or the 0.25 scale widens the
  experimentation band.

Drift severity is tiered by φ band (thresholds tunable); P(drift) above is the
chance any drift occurs, the band selects what kind:

    φ ≥ ~0.30   no drift in practice
    ~0.20–0.30  tier 1 — magnitude shift (e.g. power 10 → 7)
    ~0.12–0.20  tier 2 — magnitude shift + misfire chance
    < ~0.12     tier 3 — the above + negative status effects on caster/target

## Glyph types (4)

These are not execution phases, but expression types; “order” exists only so
the compiler can assemble IR into real effects unambiguously.

- **target** — the spell’s scope and also its delivery method:
  self, look target, nearest/all in radius, by coordinates, etc.
- **effect** — what happens to the target: healing, damage, speed impulse,
  burning, teleportation, etc.
- **condition** (optional) — a gate: night, low/full health, sneaking, etc.
- **technical** — utility nodes. Split into two sublayers: _values_ (Greek-type
  numbers 1/5/10…, summed into a quantity, and math +−×÷, sin, exp — they
  return a scalar) and _meta_ (the sigil-embedding glyph). They affect only the
  magnitude part μ; they do not contribute to ξ.

## Activation and items

There are no TRIGGER and TERMINATION phases — they turned out to be unnecessary.
Each effect has a duration parameter; instant ones end immediately. The default
behavior is to cast immediately from the editor. If a sigil contains the meta
glyph for embedding, then instead of casting the sigil is written onto the item
in hand; _when_ such an item activates (use, attack, …) is determined by the
item itself and its slots, not by the glyph. Different items will have different
numbers of sigil slots — that is for the future.

## Progression and unlocking

Knowledge of the language (which combination does what) lives in the player’s
head and is not mechanically transferred — nothing transfers between worlds. In
each new world, the set of unlocked glyphs resets; the set of unlocked glyphs
is stored in per-world save data, server-authoritatively and shared by all
players on the server — cooperative deciphering comes for free. You cannot cast
an unopened glyph (analogous to redstone: you may know all the mechanics, but
without blocks you cannot build anything — knowledge only speeds up writing).
There is no shuffling of glyph forms between worlds — relearning symbols is
exhausting.

In the core, all glyphs are unlocked only via console command. Rich unlock
sources (deciphering mini-game as a core mechanic, drops from dungeon bosses,
advancements, etc.) are designed later and in any case invoke the same unlock
mechanism as the command — therefore the core does not depend on them.

## Architectural principle: backend first, UI last

The entire core is tested with console commands before a single circle is drawn.
This matches the principle “in the core, everything goes through the command”
and means the visual editor is a pure frontend on top of a proven IR, with no
risk to the logic. The pipeline is: sigil frontend → IR (typed tree) → runtime.
Casting is server-authoritative from the start.

---

## Modules

### M0 — Takedown and typed IR

Remove the old wire editor and its model entirely (keep owo-lib for ordinary
menus, but not for the canvas). Define glyph types and kinds of return values.
Describe a glyph declaration: identifier, type, what it returns, the schema of
expected arguments, base contribution to ξ. Create a glyph registry. Rewrite the
spell representation as a recursive tree “head + arguments” with serialization.
Register the initial v1 dictionary (declarations without execution logic).
Done when the project builds, the registry returns the full dictionary, and the
spell tree serializes and deserializes without loss.

### M1 — Compiler, runtime, console casting

The compiler translates an untyped tree into a tree of scopes with checks: all
glyphs are known; arity and argument value kinds match the schema; technical
nodes appear only as arguments; the embedding meta-glyph is top-level; there is
at least one effect; for v1, exactly one target. The scalar evaluator reduces
technical subtrees to numbers (protection against division by zero and
overflow). The runtime executes: it checks conditions, resolves the target,
applies effects in clockwise order; server-authoritatively. A text S-expression
parser and the `cast` / `inspect` commands provide a full gameplay testbed
without UI or items. Done when a spell with a target really affects the server,
and an invalid one produces a clear compilation error.

### M2 — Metrics and stability

Implement ξ and μ calculations according to the formulas above as pure
functions over the tree. Add reading of θ from the attribute. On cast: compute
ξ → μ, deduct mana, roll drift from φ, and apply the discrete drift effect on
top of the result. `inspect` shows ξ/μ/φ and the drift chance. This is also
where the shape of the magnitude cost is fixed (the single open numerical
solution — approved before implementation).

### M3 — Lexicon and unlock gate

Per-world set of unlocked glyphs in server save data, shared by the server.
Casting an unopened glyph is forbidden with a clear message. Commands for
unlocking, unlocking everything, and resetting. This is the entire progression
for v1.

### M4 — Focus and storing a sigil on an item

A focus item stores spell IR in a data component. Item activation reads the
component and executes it through the runtime; immediate casting versus writing
to an item is determined by the presence of the embedding meta-glyph. The type
of activation is defined by the item.

### M5 — Sigil editor (the largest module)

Full editor spec: `docs/spell-editor.md`. The editor is a node-graph where the
graph is an expression tree drawn as circles; layout is purely cosmetic and all
semantics live in the tree plus per-glyph metadata. The central mechanic is
**sprouting**: the user drops a glyph, its metadata's arity+input-types
auto-sprout exactly the empty child circles it needs, recursively, until every
node is closed (all inputs filled with type-compatible expressions). Argument
order is the **slot index assigned at sprout time**, never spatial position —
dragging is layout-only and must not change meaning; ordinal pips are shown only
for non-commutative parents. Each node may carry a **triangle** target slot
(`self`/`area`/…); the root always has one. The root is a **double circle**:
inner = ordered effect list + triangle, the gap between inner and outer = the
embed slot (`embed` + activation → write-to-item), and the outer arc is **open
while editing — closing it is the commit**, gated on full live type validation.
Live ξ/μ/φ/drift readout throughout. Glyphs drawn with line primitives (bespoke art later).

This is **not** a pure frontend on the current IR: the spec needs a richer glyph
metadata model than M0 shipped, so M5 extends the backend first, keeping the
"backend before UI" discipline by proving the richer IR through the console
before any pixel is drawn. Sub-steps:

- **M5.0** ✅ — glyph metadata model: typed value inputs (`number`, `vec3`) beyond
  the coarse glyph type, return types, a commutative flag, a role kind, and a
  `subject` flag. Extends `GlyphDef`/`GlyphRegistry`. (The `modifier` role and
  required-companion sets shipped here were removed mid-M5.3 — see below.)
- **M5.1** ✅ — new glyphs and a `vec3` value type: the accessor family
  (`coords`, `view_direction`, `health`, `max_health` — selector-as-head, no
  `get`), `minus`/`div`, and a vec3-typed `teleport`. Replaced compile-time scalar
  folding with a typed, runtime-evaluated `Expr` IR (polymorphic arithmetic).
  Examples A and B compile and run from `/cast`.
- **M5.2** ✅ — editor Screen scaffold + render spike. Opened by **G**. *(The original rotated-`fill`-quad
  line primitive was later replaced by the zappy renderer — see the render-overhaul note below.)*
- **M5.3** — the full editor, in sub-steps:
  - **.1** ✅ editor authoring tree (`spell/editor/`, separate from `SigilNode`) + sprouting +
    `toSigilNode()`; proven headless via `EditorModelTest` (`./gradlew test`).
  - **.2** ✅ model-driven rendering (connection-origin rule, pips on non-commutative).
  - **.3** ✅ layout: positions in a client view layer, decaying-drag (neighbours trail by graph
    distance), Shift-drag = rigid subtree.
  - **.4** ✅ throwaway click-take/click-drop palette (`Pane`) + placement into working sub-regions
    (`DropTarget` + `dropTargetAt`) with live sprouting + empty-slot ghosts; centred triangles (§8c).
    Mid-step: **removed the `get`/companion mechanic** (overdesign — accessors are standalone
    selector-as-head; regular nodes hold one glyph). Added editor §8 (square drawing grid + placement
    ring) to docs; freehand grid deferred.
  - **.5** ✅ live type validation + inline markers: lenient lowering emits a `HOLE` sentinel per empty
    slot so the **reused** `SigilCompiler` reports structural *and* type errors in one pass
    (`EditorValidator`); red missing-subject triangle, green ready arc, bottom-left error list.
  - **.6** ✅ commit: click the open outer arc (gated on `ready`) → strict `toSigilNode()` → SilkMC C2S
    `submitSpell` packet (CBOR, `@Serializable SigilNode`) → server re-compiles + re-gates (untrusted client)
    + casts/inscribes via shared `SpellSubmission`. Networking base in `net/LethePackets`.
  - **.7** **casting paper** (on-use editor that casts, consumed only on success); then the
    **spellbook** (full editor, many named spells, no casting). Spellbook→item copy is later.
  - **render overhaul (ST5–ST8)** ✅ — glyph drawing/recognition (T3.1–T3.4), then a full move to
    Hex-style **zappy** double-line geometry (`client/render/`, custom QUADS `GuiElementRenderState`):
    grid standardized (`K=32`, `CELL=6.25`, centres snap on drag-release); glyphs grid-scaled + ring
    glyphs face centre; circles/triangles zappy (triangles own colour, smooth radial wobble); wires a
    single zappy line wobbling only during drag; `CanvasRenderer` deleted. See docs/spell-editor.md §9.
    `Pane` palette kept for debugging.
  - **redesign (branch `editor-redesign-targets-numbers`)** — **1.1** effects take their target as an
    argument (root has no target; synthetic `lethe:spell` head; `TARGET` role + `CompiledTarget`
    removed; `Expr.Targets`); **1.2** triangles render outside as ghost triangles (ENTITY = triangle),
    wires run glyph-centre→centre dashed with circumradius fade; **3.0** per-digit numbers (`val_0..9`
    /`val_neg`/`val_dot` drawn into a `number` circle, folded to one literal). Accessors renamed
    `get_entity_*`; GlyphForm encoding moved to radial-CCW. ✅ all done (1.1/1.2/3.0, 1.6 shape render,
    1.7/1.9/2.0 left tree panel + errors-in-tree, 1.8 comment glyph). **`Pane` removed (S6)** — editor
    placement is now stroke-drawing only (`StrokeCapture`).

May be postponed indefinitely without blocking gameplay.

### M6 — Unlock sources (design now, implementation later)

Deciphering as a core mechanic plus secondary channels (dungeons, advancements,
etc.). All lead into the same unlock mechanism as the command from M3.

### M7 — Network hardening

Casting and drift rolls on the server (determinism and anti-cheat) ✅ — `SpellSubmission`
re-compiles + re-gates every C2S `submitSpell`. Unlocked-glyph set synced to the client ✅
(`LibrarySync.unlocked`, drives Lexicon highlighting). Hostile-client hardening ✅ (2026-06):
`SigilLimits` tree caps before compile, `SpellbookContent` storage caps, `LethePackets.guard`
exception isolation on every receiver — see `docs/architecture.md` "Commands & networking". PvP
and claim logic remain a deliberate later/non-goal.

---

## Extensibility

- Mana: one pool in v1, but the mana type is immediately an extensible key — a
  second pool can be added in code without rewriting.
- Multiple targets per spell — v2 (the scope model is already ready: multiple
  top-level target wrappers, each with its own effects).
- Recursion and self-referential subtrees — v2/v3 (in v1 the tree has finite
  depth, otherwise drift × recursion creates an uncontrollable ξ explosion).

## Non-goals (for now)

- Shuffling glyph forms between worlds.
- Transferring any progress between worlds.
- An active “forgetting” mechanic in the game (Lethe is the initial state, not
  a process). A possible future amnesia effect that forbids casting when a
  specific glyph is present is a documented non-goal.
- PvP balance and claim-aware damage filtering.
- Overchannel and other ways to spend mana to temporarily raise θ.

---

## Library adoption notes (owo-lib 0.13.0+26.1, SilkMC 1.11.6)

Audited 2026-05-31; recorded so we don't re-audit. Deps: silk-{core,commands,game,igui,network,
persistence,nbt}, owo-lib (+ endec). **owo-ui is intentionally unused** — the editor stays bespoke canvas.

Adopted:
- **silk-commands + silk-core `literalText`** — `SpellCommands`/`LexiconCommands` migrated off raw Brigadier
  to the `command{}` DSL (`literal`/`argument<T>`/`runs`/`suggestList`/`requiresPermissionLevel`); colored
  output via `literalText("…"){ color();text() }`. silk's `command()` self-registers.

Deferred / decided (do NOT re-investigate):
- **silk-persistence** — adopt when we make `ManaPool` persist across restarts (currently transient by
  design). `player.persistentCompound` + kotlinx-serialization replaces SavedData boilerplate. `Lexicon`
  stays on vanilla `SavedData` (works, world-level).
- **owo auto-registration** (`FieldRegistrationHandler`/`AutoRegistryContainer`) — **skip**. Our
  `ModItems`/`ModDataComponents`/`ModAttributes` special-case Holder+`setSyncable`, component builders and
  creative tabs; the generic path doesn't streamline them (~45 lines total).
- **silk-core `math/geometry`** (`Circle`/`Sphere`) — **skip for editor** (world-space block iteration, not
  2D GUI). Real fit for the `area` target's runtime block selection later.
- **owo networking** — **skip**, we standardized on silk-network (`net/LethePackets`).

Earmarked for M6 Polishing:
- **owo client particle helpers** (compose multi-particle effects, side-agnostic parametrized particle
  events) → cast/drift juice.
- **owo-config** (synced config + auto-UI) → if `Tuning` ever becomes user-facing.
- **silk-igui** → a spellbook/menu screen later (not the canvas editor).

