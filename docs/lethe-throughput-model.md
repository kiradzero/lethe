# Lethe — Throughput Model (excises θ / ξ / φ)

Status: design decision. **Supersedes the θ/ξ/φ stability model** in `architecture.md` and
`lethe-stability-system-rev2.md`. Pairs with `mana-economy.md` (unchanged in substance; a few hooks
re-point, see §9). All numbers placeholder.

## 0. Why this is a simplification, not a loss

θ/ξ/φ and the mana economy were already converging: ξ_load had moved to μ (throughput), and the altar
already scaled θ (circles) and μ (storage) on one structure. This step pushes the last piece —
ξ_struct → mana — so the whole system reorganizes around **one quantity: mana spent per tick
(throughput)**. The parallel "stability engine" (θ/ξ/φ) and "economy engine" (μ) collapse into one.
Less душно not because a stat was deleted, but because there are no longer two systems to understand
separately.

Two prior worries are explicitly **withdrawn** (resolved by the design's actual intent, §4 and §7):
- "complex-but-cheap-to-spam archetype dies" — false; functional glyphs cost ~0.1, spam of
  intricate-but-weak spells stays cheap. The 0.1 is idle-drain, not a complexity tax (§4).
- "φ carries real range" — false; ~90% of spells cluster far from any ξ bound, and the upper-complexity
  tail is served by chaining (§7), not by stability. φ measured an empty interval (§5).

## 1. Removed

- **θ** (`THETA` attribute), **ξ** (ξ_struct, ξ_load, the two-component complexity), **φ** (= θ/ξ),
  and the **drift = f(φ)** formula.
- **The ξ evaluator** — the IR tree-walk / interval analysis. This was flagged as "the only nontrivial
  piece" of the implementation plan; it is now deleted, not built.
- The **musical-interval φ readout** (unison/consonance/tritone). May be repurposed for throughput
  feedback if useful, but no longer maps to φ.
- Hard or soft **tier gates** derived from φ.

## 2. The single axis — throughput

**throughput = mana drawn per tick by an executing spell.** One number governs everything the three
old axes governed.

- A spell's instantaneous throughput = Σ mana cost of the nodes executing this tick (functional glyphs
  included, §4).
- **`MANA_RATE`** (already as-built, the per-tick cap → `OverdrawDebuff`) is the ceiling. It is the new
  "how much power can I push through the channel."
- Headroom = `MANA_RATE` − current throughput. This replaces φ as the safety margin.

The fantasy shifts from *"the spell is too structurally complex, I can't hold it"* to *"I'm pushing too
much power through the channel, it overheats."* Overload reads more viscerally than abstract harmony; a
tachometer redline is clearer than a musical interval.

## 3. Remap (old → new)

| Old (θ/ξ/φ) | New (throughput) | Notes |
|-------------|------------------|-------|
| ξ_struct | Σ glyph mana costs | computed for free; no evaluator |
| ξ_load | μ throughput | already moved in mana-economy |
| θ | `MANA_RATE` cap | grows via infrastructure / attribute |
| φ = θ/ξ | headroom = cap − throughput | the safety margin |
| drift = f(φ) | throughput pressure (→ `OverdrawDebuff`) | one merged curve, §5 |
| supports (circles/altar) raise θ | **raise `MANA_RATE`** | "supports carry load" → "channel amplifiers" |
| rev2 delays (peak-window) | **throttle execution under the cap** | now the central tool |
| multi-phase telegraph / interruption | unchanged | natural throughput management, §6 |
| VFX-in-pauses economic loop | unchanged | survives intact, §6 |

## 4. Functional glyphs = idle drain (not a complexity tax)

Functional glyphs (`plus`, `get_entity_eyes`, `if_else`, …) cost mana. **For Chaos the rate is 1:1** so
they never eat a specialized aspect reserve. Cost is **small, ~0.1 per glyph**.

**Purpose is infrastructure drain, not balancing complexity.** A cyclic farm-spell running at a remote
altar should bleed a little mana even while idle-looping, so it occasionally needs refueling or an
auto-refill logistics chain. The 0.1 is too small to differentiate spell archetypes — spam of
intricate-but-weak spells stays cheap by design.

**Charged per-execution, not per-existence.** The 0.1 is paid when a node *executes*, so:
- a running loop bleeds (intended — drives the refuel/logistics gameplay);
- a **dormant spell waiting on a trigger must NOT bleed** 0.1/tick into the void, or waiting-spells
  become economically impossible. Execution pays; existence does not.

Free emergent benefit: abandoned farm-altars **self-disable** when their mana runs out (no orphan
contraption left running), cleaning up the world without a dedicated mechanism.

## 5. Drift = throughput pressure (merged with OverdrawDebuff)

Drift no longer comes from φ. It is a **gradient of throughput pressure**:
- low / average reuse of the per-tick budget → fine;
- approaching the `MANA_RATE` cap → drift rises continuously;
- at the redline → hard overdraw.

**Do not run two penalties.** Fold drift and the existing binary `OverdrawDebuff` into **one continuous
pressure curve** (soft drift ramping into hard overdraw at the cap), or the player eats two overlapping
punishments for one act.

**Mastery must buy safety (acceptance condition).** Under φ, over-leveling made a big spell reliable
(φ ≥ 1, drift → 0). Under throughput, a big spell is risky *until the cap outgrows it*. Therefore
**`MANA_RATE` growth must be generous** — a late player should run an early "big" spell as a small
fraction of the channel → drift ≈ 0 again. If the cap grows stingily, complex spells stay
perpetually risky and the "I outgrew this" feel is lost.

## 6. What survives from rev2 (intact)

- **Delays / multi-phase** — now the primary throttle: spread execution to stay under the cap.
- **Telegraph + interruption** — multi-tick casts are visible and breakable; unchanged.
- **VFX economic loop** — pay-for-pauses → fill with VFX → spectacle as Nash equilibrium; unchanged.
- **The altar** — still the modular core. Only re-point: the **cast-focus module now raises
  `MANA_RATE`** instead of θ (§9).
- **Anchors/circles** — "supports carry load" reinterpreted as "channel amplifiers" raising the cap.

## 7. Chaining — inheritor of upper-complexity

The editor is excellent for **deep narrow trees** (values A,B,C → 10 sequential ops with if_else
branches). It is poor for **wide trees** (few inputs, many reused intermediates — a DAG, not a tree).
**Chaining solves the wide-DAG case** and inherits the upper-complexity ceiling that φ used to hold.

Mechanism:
- Chaining happens **inside an item** into which spells are inserted in sequence via a **`compute`
  glyph**.
- The `compute` glyph carries a **multiplicative tax**: it **multiplies the accumulated price of the
  computational chain** by a constant **k**.
- **k is a constant, not a function of width.** Transferring multiple values = inserting **multiple
  `compute` glyphs**, one per value. So width is encoded as glyph *count*.
- Therefore chain cost ≈ **base · k^N**, where **N = total `compute` glyphs**. Both width (values) and
  depth (links) raise N → both raise the exponent through one mechanism.

Why multiplicative (not additive): an additive tax stays linear — 20 links is just "pay and bypass,"
no ceiling. Multiplicative makes chain depth/width **exponentially expensive**; the ceiling emerges from
economics (N eventually outruns the mana reserve), not from a hard cap. Consistent with mana-economy §0
"no walls, only a gradient."

What it taxes: precisely the **wide DAGs the editor can't express**. Deep narrow trees (the editor's
strength) need no chaining and pay no tax — the tool is paid for only by whoever needs the topology it
unlocks. This is the same seam running through UI (what the editor can draw), economics (k^N), and
architecture (single-spell Gambit/DAG reuse stays free; cross-spell reuse via `compute` is taxed).

## 8. Acceptance conditions / invariants

1. **Glyph cost is per-execution** (so loops bleed, idle-but-not-ticking does not — §4).
2. **Dormant/waiting spells do not idle-drain** (execution pays, existence does not — §4).
3. **Drift and overdraw are one curve**, not two penalties (§5).
4. **`MANA_RATE` growth outpaces spell ambition** so mastery buys safety (§5).
5. **Chaining ceiling is multiplicative** (k^N), k constant, one `compute` glyph per transferred value
   (§7).
6. **No machine-block / no stat resurrects θ/ξ/φ** — throughput is the only axis.

## 9. Downstream edits (for Claude Code)

- **architecture.md**: remove `THETA` from `ModAttributes`; delete the ξ evaluator and φ/drift formula;
  redefine drift as the throughput-pressure curve over `MANA_RATE`; keep `MANA_RATE`, `OverdrawDebuff`,
  `MANA_PER_HP`, `ManaProfile`/`ManaCost`/`MagicResist`, the cast-lifecycle hook. Add per-execution
  metering of functional-glyph cost. Add the `compute` glyph + chaining-item.
- **mana-economy.md**: §3 cast-focus module "raises θ" → "raises `MANA_RATE`"; §6 "θ infusions" →
  "cap infusions" (permanent `MANA_RATE` boost); the rest (Ichor lattice, sources, conversion, fallback
  ladder, two-loop progression) is unaffected — it was always on the μ/throughput side.
- **rev2**: the ξ-tier ladder (bare/circle/altar) re-reads as a `MANA_RATE` ladder; supports raise the
  cap; everything else (chalk, altar multiblock, interruption, VFX) stands.

## 10. Open / untuned

1. **k** (chaining multiplier) — sets where the wide-DAG ceiling lands.
2. **Functional glyph cost** (~0.1) — the idle-drain rate; sets refuel cadence for farm-altars.
3. **`MANA_RATE` base + growth curve** — the master knob; must outpace spell ambition (§5).
4. **Drift-pressure curve shape** — where soft drift starts ramping below the cap.
5. **Chaining transfer latency** — optional: if `compute` transfers have latency, chains gain a natural
   telegraph/interruption point (consistent with rev2 "power pays in counterplay"); decide whether to
   add it or let k^N be the sole limiter.
