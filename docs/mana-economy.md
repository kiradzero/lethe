# Lethe — Mana Economy (Ichor & the faction lattice)

Status: design, built stepwise. Pairs with `lethe-stability-system-rev2.md` (the μ axis) and
`architecture.md` (as-built `ManaPool`/`ManaProfile`/`ManaCost`/`MagicResist`). All numbers placeholder.
Design criteria, flagged per section: **[I]** interesting · **[N]** not frustrating · **[C]** consistent.

## 0. Thesis (vs Hex Casting)

Hex Casting uses a single fungible pool (media) and puts all depth into overcast *risk* — the mana
itself is inert, just a number. Lethe puts depth into the **structure** of mana: a lattice of factions
you source, refine, convert, and spend. Risk stays a separate axis (drift, rev2). The system is kept
from becoming old-school typed-mana-with-hard-gates by one rule: **there is always a legal way to pay,
at a premium — never a wall, only an efficiency gradient.** **[N]**.
The altar does not unlock new spells. It scales three execution limits: available mana, mana throughput per tick, and maximum spell structural complexity (θ).

## 1. Substance & lattice

The substance is **Ichor** (ἰχώρ — the incorruptible blood of the gods). It is a liquid → it uses the
existing volume units (drops / vials / amphorae).

Three tiers, by **purity ν** (ν = spend efficiency: pure ichor spends 1:1, dilute ichor spends poorly):

| Tier | ν | Name | Nature |
|------|------|------|--------|
| Universal | 0.125 | **Chaos** (Χάος) | undifferentiated primordial ichor; dilute, so weak on spend |
| Unifying (2) | 0.5 | **Erebus** / **Aether** | the first duality — darkness and light, drawn out of Chaos |
| Specialized (6) | 1.0 | six **aspects** | pure principles, hence 1:1 |

**The six aspects** (3 per school):

| School | Aspect | Greek | Domain (its spell + craft family) |
|--------|--------|-------|-----------------------------------|
| Erebus | **Phthora** | φθορά (decay) | destruction: blasts, block-break, decomposition |
| Erebus | **Pharmakon** | φάρμακον (drug/poison) | effects: buffs & debuffs (the word is *both* cure and venom) |
| Erebus | **Daimon** | δαίμων (spirit) | summoning (its own subsystem) |
| Aether | **Physis** | φύσις (nature) | growth: fertilizer, breeding, acceleration |
| Aether | **Techne** | τέχνη (craft) | mechanism: redstone interaction |
| Aether | **Kosmos** | κόσμος (order/adornment) | placement: block-set, decoration (the word is *both* order and ornament) |

**Hidden 2×3 structure** (justifies "six", not arbitrary — it's 3 axes × 2 poles, dark/light):

| Axis | Erebus (dark) | Aether (light) |
|------|---------------|----------------|
| **Time** | Phthora (decay) | Physis (growth) |
| **Will** | Daimon (souled agent) | Techne (mechanical agent) |
| **Form** | Pharmakon (changes state) | Kosmos (changes shape) |

Phthora↔Physis is the Aristotelian φθορά/γένεσις pair; Daimon↔Techne are the two kinds of agency;
Pharmakon↔Kosmos are the two no-new-matter modifications (invisible state vs visible form). Not surfaced
in UI; it is the organizing principle that makes the set feel designed. **[I]**

**Cosmogonic = thermodynamic framing (justifies the conversion asymmetry, §4).** The lattice is Hesiod
read mechanically: the mage *separates* principles out of undifferentiated ichor. Aggregating aspects
back up toward Chaos is **collapse / entropy → free**; refining Chaos or a school down into a pure
aspect is **imposing order → costs yield**. ν is literally concentration: Chaos is dilute primordial
matter, an aspect is the concentrated principle. **[C]**

## 2. Sources

Sources exist at **all three tiers**; mana value is set by the **inverse of farmability**
(`mana_value(item) ∝ 1/farm_rate`) — a renewable / AFK-farmable item gives little mana per unit, a rare
non-renewable item is mana-dense. **[N][C]**

| Tier | Source |
|------|--------|
| Chaos | amethyst (bulk, hand-mined), + rare non-renewables (mana-dense) |
| Erebus (school) | sculk (semi-automatic farm, silk-touch dependent) |
| Aether (school) | nautilus shells (drowned semi-auto farm ~3% drop, or fishing) |
| 6 aspects | the **themed item groups** — each aspect ingests its family (see below) |

Aspect ↔ item-group mapping (from the grouped item list):

| Aspect | Ingested items |
|--------|----------------|
| Phthora | explosives (gunpowder, tnt, fire charge, creeper head, end crystal) |
| Pharmakon | potion essences (dragon breath, ghast tear, blaze rod/powder, magma cream, nether wart, spider eye, **fermented spider eye = inversion**, rabbit's foot, glistering melon, pufferfish, ominous bottle, breeze rod/wind charge) |
| Daimon | mob skulls (dragon/piglin/skeleton/zombie/wither), totem of undying, sculk catalyst (death→soul) |
| Physis | organics (coral, chorus, sea pickle, honey bottle, poisonous potato), bonemeal-likes |
| Techne | redstone, nether quartz, slime ball |
| Kosmos | glow ink sac, prismarine (all), glow dust, resin clump/brick (building/light palette) |

**Two paths to an aspect** (re-creates the efficiency↔logistics choice at the *source* level): ingest
the specific items (gather 6 families), **or** refine a school down (simpler logistics, pays §4 loss).
Leftover aspects can aggregate up losslessly into school/Chaos for storage. **[I]**

**All source/conversion operations happen at the altar (§3)** — so the aspect economy is gated behind
building the first altar. Before that, the player lives on Chaos alone. This is the progression gate
that keeps the lattice opt-in and time-released. **[N]**

## 3. Personal pool, storage, the modular altar

**Personal pool = Chaos only**, with a slow Chaos-only passive regen (the as-built `ManaPool` lazy
regen, now Chaos-typed). This is the frictionless floor: utility-on-the-run always works, no prep. The
regen rate is negligible at industrial scale, so it never undercuts the crafting sink (§6). Aspects and
schools are **never** in the personal pool — only in items. **[N]**

**The altar is the modular core of the base** — one core block + attachable modules; the base grows by
adding modules, not by rebuilding. Module types:

- **Ingestor / Refiner** — items → aspect ichor; school ↔ aspect ↔ Chaos conversion (§4).
- **Storage** — holds typed ichor. Absorbs rev2's "storage scales μ": more/bigger storage modules =
  larger usable mana + peak μ/s. Cheap storage holds one aspect (forces commitment); premium storage
  (nether-star / heart-of-sea / nautilus cores) holds Chaos (universal, capital-intensive). **[I]**
- **Cast-focus** — absorbs rev2's "circles scale θ": the altar's reusable inscribed circles raise the
  ξ_struct ceiling. The cast-focus module raises the ceiling for executing high-tier spells; the same spell may require the altar early on and become hand-castable later as limits grow. **[C]**

Altar size honestly signals the mage's power and is raidable (rev2 PvP). **Portable storage** items
(filled at the altar) carry factions into the field for casting away from base.

### Storage capacities by container × tier

Capacity (μ) per container kind and tier. Each tier is **×4** the previous. A 1-school container holds
**2×** a 1-aspect of the same tier; a Chaos container holds **2×** a school container. A 3-aspect
container holds the *same total* as a 1-aspect container but split evenly across its school's 3 aspects
(so per-aspect headroom is ⅓ — generalist within a school, at a granularity cost). Creative is ∞.

| Stores / Tier        | I        | II       | III       | IV        | Creative |
| -------------------- | -------- | -------- | --------- | --------- | -------- |
| 1 aspect             | 512      | 2048     | 8192      | 32768     | ∞        |
| 3 aspects (1 school) | 512/3 ea | 2048/3   | 8192/3    | 32768/3   | ∞        |
| 1 school             | 1024     | 4096     | 16384     | 65536     | ∞        |
| Chaos                | 2048     | 8192     | 32768     | 131072    | ∞        |

## 4. Conversion

**Synthesis UP is lossless (1.0). Decomposition DOWN is lossy (< 1.0).**

- aspect → school → Chaos: coefficient **1.0**. Aggregation models transport/storage convenience — no
  loss to carry mana in a more general form.
- Chaos → school → aspect: coefficient **< 1.0**. Refining order out of dilute matter wastes yield.

**Why this exact shape (anti-exploit):** a > 1.0 up-coefficient plus untyped spells = infinite mana
(farm cheap → synthesize up at profit → cast untyped 1:1 → net gain). Lossless-up + lossy-down makes
every round-trip ≤ 1. **[C]**

**The refinement loop must stay worth it:** spending school mana directly on an aspect-need = 0.5
efficiency; refining first = (1 − L) × 1.0. Refining wins iff **L < 0.5**. L is the master lever
deciding whether the specialist playstyle lives. With aspects also directly ingestible (§2), refining
is the *convenience* path, direct ingestion the *efficient* path — both viable.

**Emergent, no rule needed:** the lattice self-segregates playstyles — a specialist ingests aspects and
never aggregates (would lose on the eventual typed spend); a generalist lives on Chaos. **[I]**

## 5. Sink — casting (the fallback ladder)

Hooks into as-built `ManaProfile(perCast, perTarget, scope)` + `ManaCost` + fire-time
`× MagicResist`. Each effect glyph gains a **preferred aspect tag** (one of 6, or `GENERAL`).

At charge time the resolver walks the **fallback ladder**, best available first:

1. carried portable storage of the exact **aspect** → 1:1
2. carried storage of its **school** → ×0.5 (implicit decomposition)
3. personal **Chaos** pool → ×0.125 (premium, the always-available floor)

**Never blocks.** Lacking the right faction only makes a cast costlier, never impossible — the core
anti-frustration guarantee, and the structural difference from old typed-mana. Same "graceful
degradation, never a wall" principle as the ξ tier ladder (bare/circle/altar). **[N][C]**
This ladder only chooses the payment source. Whether the spell can be executed at all is controlled separately by mana capacity, mana throughput per tick, and θ.

`MANA_RATE` cap, `OverdrawDebuff`, and `MANA_PER_HP` blood payment are unchanged — they now apply
per-faction after the resolver picks the source. The HUD prices nominal at resist=1 (target is a runtime
fact), as today.

## 6. Sink — crafting / progression

Mana is consumed in **large quantities** for in-mod crafting that drives progression; all such crafting
happens **at the altar** (ingestor/refiner + crafting module). The thermodynamic rule applies:
**mana = energy, vanilla item = matter** — recipes are `mana (+ vanilla input) → output`, never mana →
output from nothing, so the vanilla economy isn't trivialized (the Create-not-IC2 line). **[C]**

### Two loops, split by verb — no overlap

Progression is **two-dimensional and orthogonal**, the same orthogonality as the ξ/μ/θ axes:

- **World loop → glyphs + raw materials.** Exploration (structures, loot, biome/dimension scouting,
  mining) is the **only** source of glyphs (the per-world `Lexicon` unlocked-set) and of the source
  materials (§2 item groups + rare non-renewables).
- **Altar loop → infrastructure + power.** Mana-crafting builds infrastructure and raises θ. It unlocks
  **no glyphs, ever.**

Neither loop can be skipped by grinding the other: the altar can't grant a glyph, the world can't grant
a storage module. They feed each other (exploration → materials → mana → base) but neither subsumes the
other. **[N][I]**

Symmetry that falls out: **glyph (what you can do) ⟂ infrastructure (how powerfully you execute it).** A strong glyph found early may be known before it is fully executable. As θ, mana capacity, and throughput grow, the same spell moves from altar-only execution to hand casting. Progression is about moving existing spells from “needs altar” to “can be cast on the fly”. **[I]**

### Altar spine (infrastructure tiers)

Glyphs and θ flow *through* infrastructure, not beside it — one system, not parallel grinds.

- **Tier 0 — bootstrap (pre-economy).** Altar core crafts from vanilla mats + amethyst (Chaos is
  hand-mined). Core can refine Chaos and basic-ingest a couple of aspects. This is the gate that opens
  the lattice; reachable with no mana.
- **Tier 1 — throughput first (hard priority).** First mana-crafts are storage modules (μ capacity) and
  refiner upgrades (lower L, higher throughput). Everything downstream needs mana volume, so a player
  who reaches for abilities before throughput simply runs dry — the system self-enforces the order.
  **[N]**
- **Tier 2 — branch by playstyle (mana-competing, non-linear).**
  - *Abilities* — aspect-specific modules: a **Daimon** module boots the summoning subsystem, a
    **Techne** module the redstone/automation bridge, a **Lexicon/library** module... (see border case).
  - *Power* — **θ infusions** (large mana sink → permanent base-θ boost) and **cast-focus circles**
    (situational altar θ, rev2).

Priority in one line: **throughput → (abilities ∥ power) by choice.** No linearity after tier 1; a
builder pushes Kosmos/Physis + storage, a fighter pushes Phthora/Pharmakon + θ. Same efficiency↔playstyle
fork as everywhere else in the mod. **[I]**

### θ growth = altar craft, not use-grind

θ is raised by **permanent altar infusions** (a pure mana sink, infra-gated), **not** by a
"cast-for-xp" grind — use-based leveling is repetitive/frustrating and breaks "everything through
infrastructure." θ ends up two-layered: permanent base (craft) + situational altar bonus (rev2 circles).
**[N][C]**

### Border case — aspect modules vs the no-glyph rule

Aspect modules (Daimon→summoning, Techne→automation) are crafted at the altar (so: infrastructure), but
functionally expand *what* you can do (so: ability-like). The boundary that keeps "glyphs only from the
world" from leaking: a **module unlocks the subsystem engine** (the summoning runtime, the redstone
bridge); the **concrete glyphs of that subsystem (`summon_X`, `emit_redstone`) are still world-found.** A
summoning module with no found summon-glyphs is an empty engine. This preserves the invariant *and*
double-gates the most powerful subsystems (need **both** module **and** glyphs) — fitting for Daimon,
flagged as a heavy standalone subsystem. **[C]**

## 7. Sink — automation (production-spells)

The freshest take vs Create: not machine-blocks, but **standing production-spells run from the altar**,
pointed at the world. Six vanilla industrial domains, each drawing its matching aspect — this is the
third justification for six types (alongside spend §5 and craft §6):

| Aspect | Domain | Vanilla industrial output |
|--------|--------|---------------------------|
| Phthora | mining / excavation / demolition | ore, stone, cleared terrain (the chunk-excavator) |
| Pharmakon | brewing / effect-infusion at scale | potions, tipped arrows, infused food |
| Daimon | summoned labor / mob processing | golems as factory workers, soul/XP farming |
| Physis | agriculture / breeding | crops, food, animal products |
| Techne | redstone logic / coordination | wireless redstone, powered crafter, item logistics |
| Kosmos | construction / placement | mass building, landscaping, decorative blocks |

**Energy + matter rule** keeps it vanilla: production scales with both mana *and* input matter, so
industrial scale needs both farms and mana — no creation from nothing. **Techne is the glue** that turns
isolated production-spells into a coordinated factory (the integration aspect). **No machine-block may
duplicate a production-spell** — all automation flows through the spell language, or Lethe becomes a
Create clone. **[I][C]**

## 8. Integration / refactor of as-built code
- Modules do not grant new glyphs; they enable a subsystem runtime and increase the limits under which its spells can run.
- `ManaPool` (single transient pool) → **Chaos pool** (regen Chaos only); a **`SourceResolver`** runs
  *before* the pool in `ManaPool.charge`, walking the §5 ladder over carried portable storage, then the
  Chaos pool. `MANA_PER_HP` blood, `MANA_RATE`/`OverdrawDebuff`, `chargeMetered`/`flushMeter`/`MeterState`
  unchanged downstream of the resolver.
- `ManaProfile`/`ManaCost`/`MagicResist` unchanged; add a `preferredAspect` field on effect glyphs
  (default `GENERAL`).
- Altar = new multiblock (modules: ingestor/refiner, storage, cast-focus) reusing the rev2
  activation-time match + block-update cache + contraption-local coords. The cast-focus module is where
  rev2's θ-circles live; storage modules carry the μ capacity.
- Reuse the **cast-lifecycle hook** (`ctx.onComplete` + whole-cast `meter`) for altar-side metering of
  refinement/crafting/automation runs.
- New tunables into `LetheTunables` (pure object, headless-test-readable): ν per tier, L
  (decomposition loss), per-item mana values, Chaos regen rate, conversion coefficients.

## 9. HUD & accessibility

- Default HUD = **one Chaos bar** (the `MetricsPanel` mana row). A player can ignore the lattice
  entirely and play on Chaos. **[N]**
- Faction bars surface **contextually** — near an altar, or when a carried portable store / a spell's
  preferred aspect is held. Depth is opt-in; the floor is one bar.
- Reuse the musical readout convention (rev2 §6 drift bands) for faction/ν feedback if useful.

## 10. Open / untuned

1. **L (decomposition loss)** — must be < 0.5 or the specialist playstyle dies (§4).
2. **Per-item mana values** — tune by *effort-per-mana*, not mana-per-item, to keep aspects balanced
   (the self-equalizing invariant, §2).
3. **Chaos regen rate** — the accessibility master knob (floor for cast-on-the-run).
4. **Storage module capacities** — cheap-typed vs premium-general balance.
5. **ν spend coefficients** (0.125 / 0.5 / 1.0) — first-pass; verify no tier dominates.
6. **World↔altar loop balance (§6)** — the rate at which exploration feeds materials vs the rate the
   altar consumes them. If the altar out-paces exploration, players are stranded at base waiting for
   mats; if exploration out-paces the altar, base-building feels trivial. The pacing knob between the
   two loops.
7. **6-vs-4 aspects** — shipped as 6 (2×3 lattice); collapse a school to 2 only if two aspects feel
   identical in play.

## 11. Failure modes to watch

- **Type meta** — one aspect easiest to source → everything converted to it. Guarded by
  `mana_value ∝ 1/farmability` (§2); verify the invariant holds across all six farms.
- **Squeezed middle** — the school tier ignored (not max-efficient, not max-convenient). Needs convex
  conversion loss + strong school identity (Erebus/Aether duality carries it).
- **Generalist roach-motel** — if down-conversion is too lossy, Chaos becomes a place mana enters and
  never usefully leaves. Keep L moderate; verify over-aggregated mana isn't stranded.
- **HUD overload** — six bars frustrate. Guarded by Chaos-only default + contextual reveal (§9).
- **Regen undercuts crafting** — if Chaos regen is too high, industrial crafting is just waiting. Keep
  regen a utility floor only (§3).
- **Base-bound stagnation** — the §6 invariant (altar grants no glyphs) is the guard: a player can't
  progress vocabulary by sitting at the altar, so the world loop stays mandatory. Verify no altar craft
  ever leaks a glyph, or the exploration loop collapses.
```
