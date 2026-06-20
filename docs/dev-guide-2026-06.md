# Lethe — development guide (2026-06)

A pick-up map for evolving the mod solo over the next few days. Aligns the current as-built state
(`docs/architecture.md`, `docs/lethe-stability-system-rev2.md`, `ROADMAP.md`) with the next design
front: a **multi-subtype mana system**. Read `architecture.md` for the package map first; this is
the *forward* view, not a re-derivation.

> **Update (2026-06): two designs landed after this guide was written, and they reshape §0–§2.**
> (1) The **throughput model** (`docs/lethe-throughput-model.md`) excised θ/ξ/φ — the "axis separation"
> framing below is now a *single* axis (mana spent per tick); there is no θ/ξ. (2) The mana economy
> design is now **`docs/mana-economy.md`** (the Ichor purity lattice + fallback ladder), which
> **supersedes §2's functional-type + cross-type-penalty sketch**. Stage 0 plumbing (the `Faction`
> lattice + `ManaLattice`) is built. Treat §2 below as historical; build to `mana-economy.md`.

---

## 0. Orientation — the grain of the design

Two load-bearing principles that should gate every new feature:

1. **Deep, not wide.** The language hosts intermediate values on effects and in the depth of their
   argument trees (a mandala growing inward). Computation-centric DAGs (many shared scalars, one
   final effect) force flat `no_effect` anchor sequences = "wide" spells that fight the aesthetic and
   blow up storage size. The intercept/PVO spell hit this wall; it's the boundary, not the target.
   **Do not add features that reward breadth** (subroutines/functions were deliberately cut). If a
   feature spreads the root ring thin, reconsider it.
2. **Axis separation (rev2).** Structure (ξ) is gated by skill (θ); magnitude/impact is gated by
   mana (μ). Never couple them. New mechanics declare which axis they touch and stay there.

The two axes, as built:

| Axis | Unit | Governs | Scaled by |
|------|------|---------|-----------|
| ξ_struct | glyphs (`b·w + a·Σdepth`) | "altar needed?" | fixed (graph size) |
| θ + Σsupport | glyphs | drift numerator (φ=θ/ξ) | attribute, altar circles (future) |
| μ | mana | world impact, target cost | reserve, μ/tick cap, resistance |
| φ | — | drift probability | (θ+Σs)/ξ |
| resistance | μ-multiplier | direct-magic target cost | entity/block attr, phase |

---

## 1. The mana subsystem today (what you're extending)

Everything mana lives in `spell/runtime` + `spell/metrics` + `spell/attribute`:

- **`ManaPool`** (transient, per-UUID `Entry(mana, lastTick)`): lazy tick-regen from `MANA_MAX`;
  `charge(entity, amount, max, tick) → Charged(manaPaid, bloodPaid, lethal)` drains reserve, then
  pays the shortfall from HP at `MANA_PER_HP` (5), lethal if unaffordable. **One scalar pool.**
- **`ManaCost`** (`Const(k)` / `Power(c,q)` / `Linear(c,b)`): a glyph's own cost as `eval(magnitude)`.
  Magnitude = the glyph's scalar parameter (or `|vec|` for `add_entity_velocity`, special-cased in
  `manaPerTarget`).
- **`SpellMetrics.ManaProfile(perCast, perTarget, scope)`**: structural glyphs sum into `perCast`;
  each effect's `GlyphDef.mana` sums into `perTarget`; `scope ∈ {SELF, PER_TARGET}`.
- **`ModAttributes`**: `MANA_MAX`, `MANA_RATE` (μ/tick cap), `MAGIC_RESIST`, `THETA` — all vanilla
  attributes on the player via `PlayerAttributesMixin`.
- **Runtime metering** (`SigilRuntime`): `manaPerTarget` (live cost × `MagicResist`), `chargeMetered`
  folds into `SpellContext.meter: MeterState(spend, total, peakRate, blood, strains)`; `flushMeter`
  converts a burst's spend to μ/tick and compares to `MANA_RATE` → `OverdrawDebuff` on overage.
- **`MagicResist`**: per-target μ multiplier (self 0.2 / mob maxHP÷20 / player attr; block hardness
  on `break_block` only).

The ROADMAP already earmarks the extension: *"the mana type is immediately an extensible key — a
second pool can be added in code without rewriting."* The rev2 μ-row unit is literally
*"drops/vials/amphorae"* — typed storage was always imagined.

---

## 2. The multi-mana system (primary design front)

**Goal:** several mana **subtypes**, each harvested from different resources, inter-convertible (with
loss), where **each glyph consumes mana with a coefficient depending on its type**. A glyph is cheap
in its affine type, dear (or impossible) in others — so spell-building becomes a resource-matching
puzzle, and altar/storage composition reads as intent (rev2 Change 4).

### 2.1 Decisions to make *before* code (each changes the implementation)

1. **What is a type?** Recommend a **small** set (3–5) tied to glyph *families* so the coefficient is
   learnable and the small-set rule (§0.1) holds. Two framings:
   - *Elemental* (fire/water/earth/air/…): intuitive, maps to sources naturally.
   - *Functional* (vital/kinetic/mineral/astral…): maps to glyph roles (heal=vital, velocity=kinetic,
     break_block=mineral). **Recommended** — the coefficient then means something mechanical, not
     flavour, and it ties to the existing `effect_`/`get_`/`block_` naming convention.
2. **Per-glyph coefficient shape:**
   - (a) **Primary type + global cross-type penalty `k`** — glyph pays ×1 in its type, ×k in another.
     One field, one constant. **Recommended MVP.**
   - (b) **Affinity map** (a coefficient per type per glyph) — the literal "coefficient depending on
     type" reading; richer, heavier to author/tune. Generalize *to* this only if (a) proves too flat.
3. **Cost→type resolution at cast** (layered ladder, extends today's reserve→blood):
   `primary-type reserve → convert from other types (at loss) → cross-type penalty pay → blood`.
4. **Conversion topology:** **hub-and-spoke** (one neutral/raw mana ↔ each type) not full mesh —
   N constants not N². **Recommended.** Conversion happens at a **converter block** (rides the altar
   infra, rev2 step 6) and/or a slow passive baseline.
5. **Sources:** tie each type to actions the player already does (burn fuel→fire/kinetic,
   mine ore→mineral, night-sky→astral, kill→vital). MVP: a handful of block/action→type yields.
6. **Storage & reserve:** player reserve and storage blocks become a **per-type vector**. `MANA_MAX`
   → per-type (separate attributes, tunable) or a single pool split (simpler MVP).
7. **Rate cap & strain:** keep the rev2 `MANA_RATE` μ/tick cap **global** for MVP (sum of all types);
   per-type strain only if it proves fun (it multiplies the strain model).
8. **Orthogonality:** the type coefficient is *source-side*; `MagicResist` is *target-side* — keep
   both, they multiply independently. Blood payment stays the universal last resort.

### 2.2 Code touch-points (where each piece lands)

- **`spell/glyph/ManaType.kt`** (new): the subtype key — an `enum` (or a registry if you want
  data-driven extensibility later). Start with `NEUTRAL` only.
- **`GlyphDef`** += `manaType: ManaType = ManaType.NEUTRAL` (primary), optionally an affinity map.
  Default neutral = **no behaviour change** until families are tagged.
- **`ManaCost`** stays scalar (the *amount*); the *type* comes from the glyph. (Or introduce
  `TypedCost(type, amount)` if a single glyph must split across types — unlikely in MVP.)
- **`ManaPool`**: `Entry.mana: Double` → `EnumMap<ManaType, Double>`; `charge(entity, type, amount,
  max, tick)`; per-type regen; `convert(entity, from, to, amount)` (applies the loss rate). `MANA_MAX`
  read per type.
- **`ModAttributes`**: per-type `MANA_MAX_*` (and optionally `MANA_RATE_*`), or a base + per-type
  fraction. Per-type attributes are more tunable; a single split is the faster MVP.
- **`SpellMetrics.ManaProfile`**: add a per-type breakdown (`Map<ManaType, Double>`) so the HUD can
  show "12 vital + 4 mineral". `nominal()` stays the scalar total for back-compat.
- **`SigilRuntime`** (`manaPerTarget`/`chargeMetered`/`flushMeter`/`MeterState`): thread the effect's
  glyph type into the charge; `MeterState` tracks per-type spend/peak. The cap compare stays global
  (sum) for MVP.
- **`MetricsPanel` HUD**: break the mana row down by type, hued via `TypePalette`/`EditorTheme`.
- **Conversion block + sources + typed storage**: new content, lands with the altar multiblock
  (rev2 step 6) — defer until the plumbing above is proven.

### 2.3 Staging (de-risked, warn-overdesign discipline)

- **Stage 0 — invisible plumbing.** Add `ManaType { NEUTRAL }`, route every `ManaPool`/`charge`/
  metering call through a `type` param defaulting `NEUTRAL`, glyphs all `NEUTRAL`. **Behaviour
  identical, all tests green.** This is a pure refactor that de-risks the big surface change before
  any gameplay shift. Ship it alone.
- **Stage 1 — two types + per-glyph primary + per-type reserves + HUD breakdown + cross-type
  penalty** (no conversion yet — you must *have* the right type). Tag a few glyph families.
  **Playtest the core question: is type-matching fun or just annoying?** Tune `k` and the family map.
- **Stage 2 — conversion** (hub-and-spoke, with loss; converter block or glyph).
- **Stage 3 — sources + typed storage** (harvest mechanics + per-type storage blocks on the altar
  infra). Per-type rate caps / affinity vectors / elemental interactions **only if Stage 1–2 land**.

### 2.4 Tests
Pure math is JUnit (`src/test`, no MC bootstrap): `ManaPool` per-type charge/convert/loss ladder, the
`ManaProfile` per-type breakdown, conversion-rate invariants. Anything touching entity HP/attributes
(blood split, regen from attribute) stays an in-game `/lethe …test` (registry reads throw headless —
see CLAUDE.md). Mirror the existing `ManaMeteringTest`/`MagicResistTest` split.

---

## 3. Other open fronts (smaller pick-ups, from ROADMAP + rev2)

Ordered roughly by independence (do any standalone):

- **The two formless glyphs** — author Euler-traceable `GlyphForm`s for `get_entity_health` /
  `get_entity_max_health` so they're placeable (checklist: `docs/adding-glyphs.md`). Quickest win.
- **S7 Guidebook tab** + **craft recipe + real textures** — the book is S0–S6; guidebook + recipe
  are the remaining content polish (`client/book/`, `ROADMAP.md` book notes).
- **rev2 step 6 — chalk circles + altar multiblock + storage** — the physical θ/μ infrastructure
  (circles scale θ, storage scales μ/reserve). The natural home for typed mana storage (§2.2) and
  the conversion block. Biggest systemic feature after multi-mana.
- **rev2 step 7 — VFX annotation layer** — stable node ids (`SigilNode.id`) are already laid down
  (step 5 done) but **nothing reads them yet**; VFX is their first consumer. The cast-lifecycle hook
  (`onComplete`/`signalIfIdle`, `architecture.md` runtime) is the `on_cast_end` seam.
- **rev2 step 8 — boss phase resistance** — `resist(boss)=f(phase)`; the already-mutable attribute
  driven by phase. HP-threshold + telegraph is the working default; large-but-finite immunity.
- **rev2 step 9 — tier display + θ progression surfacing** — calibrate the bare/circle/altar ξ
  thresholds against θ; surface "this spell needs a circle".
- **M6 — unlock sources** — deciphering mini-game / dungeon drops, all funnel into the M3 unlock
  command. Design-now, implement-later.
- **`and`/`or`/`not` + `lparen`/`rparen` in the condition circle** — the deferred boolean grammar
  (forms already designed). Heaviest editor change (a real precedence parser vs. today's flat
  `(op A B)`); only worth it if nested `if_else` proves too clumsy in play.
- **`cross` glyph** (V×V→V) — trivial additive (a new `Expr.Op.CROSS` or a dedicated node + form,
  already designed), if vector spells need it.

### Watch items (rev2 §Open)
- **ξ may cluster** (~13–16 for combat spells) — checked 2026-06, the depth term spreads it 5–30, so
  the tier ladder is viable; recheck against real editor spells before deep altar work.
- All reserve/storage/μ-per-second/resistance values are **untuned placeholders** — they now carry
  the world-impact balance. Multi-mana adds more knobs; tune conservatively.

---

## 4. Working rules (don't re-learn the hard way)

- Verify MC 26.x APIs with `javap` (see CLAUDE.md classpath recipe) — they renamed a lot
  (`Arrow` → `…projectile.arrow.Arrow`, `hasImpulse` → `hurtMarked`, etc.). Don't guess.
- A new Expr subtype touches **every exhaustive `when (expr)`** (eval{Number,Vec3,Entities,Vec3List,
  Boolean}, `constValue`, `describe`, `SpellMetrics` walkXi/walk/mana-sum/estimate). Prefer a **flag
  on an existing node** (like `Skip(abort)`) when it's a variant, not a new shape.
- Client-only code (`client/`) isn't in `compileKotlin` — use `compileClientKotlin`; full validation
  is `./gradlew build`. Add `--rerun-tasks` (plain task names false-report UP-TO-DATE).
- New glyph = the `docs/adding-glyphs.md` checklist (GlyphRegistry → GlyphForms → SigilRuntime →
  SigilCompiler → `/lethe unlock`), and forms must be Euler-traceable or `GlyphForms.init` rejects
  them at load.
- Keep `docs/architecture.md` LoC/structure notes in the same commit as structural changes.
- Pure logic → JUnit (`src/test`); anything reading a vanilla registry → dev command (headless
  bootstrap throws).
