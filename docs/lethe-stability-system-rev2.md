# Lethe: Spell Stability & Support System — Revision 2

Status: design revised during implementation. Supersedes parts of `lethe-stability-system.md`.
This document records **what changed and why**, so the original is read with these overrides in mind.
Scope: systemic design only. All weights/curves are placeholder, tuned in playtest.

## Why this revision exists

Implementation hit two-component ξ. List generators (loop bodies whose size is only
known at runtime) make ξ_load **statically undecidable** — not a bug in the evaluator,
a halting-style limit. The dry-run "scale instead of a number" fallback worked but
leaked into UX: the tier ladder (bare / circle / altar) assumes the tier is known
**before** cast, and undecidable load broke that assumption.

A simpler proposal (limit mana-per-second) turned out to dissolve the problem rather
than patch it. This revision adopts it.

## Change 1 — ξ is now STRUCTURAL ONLY

**Before:** ξ_eff = ξ_struct + max(ξ_load_peak, k·ξ_load_total), with time-window analysis.
**Now:** ξ = ξ_struct = weighted node count of the IR graph. Nothing else.

- The description is always finite, so ξ is **always statically decidable**, even for
  list generators with runtime-sized effects. The list problem is fully neutralized.
- **Deleted entirely** (the problem they solved no longer exists): ξ_load, time-window
  bucketing, the k·total floor, dry-run prediction, the scale-instead-of-number UX.
  Remove this code, don't keep it as a fallback.

## Change 2 — world impact moves to μ (mana), via mana-rate limit

**Before:** scale of world impact was priced as ξ_load (stability cost).
**Now:** world impact is priced in mana, with a **cap on mana consumed per second**.

- Mana rate-limit reproduces the delay/phasing mechanic for free: a powerful effect
  cannot drain mana faster than the cap, so it self-phases over time. No window math.
- It resolves undecidable lists correctly because it is measured **at runtime by fact**:
  a list of 5 or 5000 targets simply hits the μ/s ceiling and stretches or stalls.
- Interruption (damage during a multi-tick cast adds drift / can break it) is retained
  and now applies naturally to anything stretched by the rate cap.

## Change 3 — φ simplified; the arbitrary constant Λ is gone

**Before:** φ = (θ + Σs·δ) / ξ_eff, mixing glyph-units and load-units via Λ [talents/glyph].
**Now:** **φ = (θ + Σ sᵢ·δᵢ) / ξ_struct**, all terms in the same unit (glyphs / structural capacity).

- θ and support capacities sᵢ are measured in the **same unit as ξ_struct** ("how much
  structural complexity the mage can hold"). φ is a pure ratio of like units.
- The scribe's constant Λ — previously the single most arbitrary coefficient in the
  system, bridging "graph node" to "cubic meter of stone" — **no longer exists**. The
  dimensional awkwardness was a symptom of summing two non-reducible quantities; they
  are now on separate mechanisms.
- Continuous drift as a function of φ, and the musical-interval readout (unison / consonance
  / tritone), are retained from rev 1.

## Change 4 — two resources, two structures

The clean split that falls out of Changes 1–3:

- **Altar scales θ** (structure): more circles → higher ξ_struct ceiling executable
  without drift. The "processor" — how complex a *description* the system handles.
- **Mana storage scales μ** (impact): connected storage → larger mana pool and peak μ/s.
  The "power supply" — how much *work on the world* it pushes.

These are physically independent in the build, giving real depth: a complex-but-weak
spell (clever logic, pinpoint effect) needs many circles, few storages; a simple-but-mighty
spell (short loop, huge volume — the chunk excavator) needs the opposite. Altar build
composition (circles vs. storage ratio) becomes readable intel about the mage's intent.

Hand-cast rules unchanged from rev 1: 0 or 1 chalk circle by hand; complex hand-cast
needs the single circle; chunk excavator needs an altar + storage (mana pool, not ξ).

**New primary balance levers, both on μ, both untuned:** personal mana reserve capacity
and storage capacity now carry the world-impact balance that ξ_load used to. Too large a
reserve → chunk excavator hand-castable, altar/storage devalued. Too small → mid spells
need buildings, mobility lost.

## Change 5 — chunk excavator reclassified

Consistent with the drill insight: the excavator is structurally **simple** (short loop)
→ low ξ → does **not** need many circles, but is mana-hungry → needs storage. The old
intuition "excavating a chunk should be incredibly complex" was about **cost**, not
complexity; cost is now paid in the correct currency (mana + storage infrastructure),
not faked via inflated ξ.

## Change 6 — target cost = magic-resistance attribute (on μ, NOT θ)

**Before (rev 1 intent):** target cost as a flat multiplier table by target type.
**Now:** a **magic-resistance attribute** on entities/blocks, multiplying mana cost of
*direct magical* effects on that target.

- Gradient: self < inanimate (blocks, non-mob entities) < mobs < players. Within mobs,
  resistance varies (rabbit < zombie < wither) — a diegetic continuous gradient, not
  discrete classes.
- Blocks reuse vanilla hardness (dirt cheap, obsidian dear) — zero new data.
- Because resistance is **game state, not a static table**, it can be **temporarily
  lowered by a spell** → "reduce target's magic resistance" becomes a legitimate support
  spell class (self-feeding mechanic, like detection spells).

**Why not θ:** putting target cost on θ couples "structural capacity" with "cost to hit
a zombie" — two axes we deliberately separated. It also makes high-θ mages prefer simple
direct spells and leaves low-θ mages unable to act at all, and collapses the system into
one-stat ("just level θ"). Resistance interacts with **μ**. If a mage-side impact bonus
is ever needed, it must be a **separate attribute on the μ axis** (provisional name:
"conductivity"), never θ. Do not add it until a concrete need appears.

**Players are a separate ceiling, not "another mob."** Resistance as a pure multiplier
reproduces rev 1's multiplier knob but loses the *additive anti-grief surcharge* (the
"player 3.5 not 4" intent — touching a player should cost a categorical threshold
regardless of effect strength). Fix: player resistance ≈ max(mob_resist) + ε, i.e. set
players above any mob by design, optionally plus a small additive surcharge.

## Change 7 — indirect damage legally bypasses resistance (feature)

Dropping a block on a target deals fall/physical damage; the target's **magic** resistance
does not apply. With a resistance attribute (vs. rev 1's flat multiplier) the bypass scales
with how resistant the target is — indirect spells get **much** cheaper against tough
targets, negligibly cheaper against weak ones.

Decided as a **feature**, consistent with the whole design's reward for engineering:
- Magic resistance is effectively a **tax on direct magic**, pushing players toward clever
  indirect spells against tough targets.
- High-resistance bosses are therefore *designed* to be fought with physics/environment,
  not magic to the face.
- Tuning caveat: resist + indirect-bypass together create a strong "tougher target →
  cleverness pays more" gradient; tune resists knowing this, or bosses become accidentally
  immune to direct magic rather than by design.

Example contrast (both valid strategies):
- Direct: "instant-damage the entity I look at" — low ξ, high μ (scales with target resist).
- Indirect: raycast + predict velocity → spawn 3×3×1 stone platform with pointed dripstone
  under it → break stone so dripstone falls — high ξ (needs circle/θ), low μ (cheap "stone"
  target class, magic resist bypassed).

## Change 8 — boss phases modulate resistance

Resistance becomes a function of boss phase: `resist(boss) = f(phase)`. No new entities;
the already-mutable attribute is now also driven by the boss. This is the design tool that
turns the "resist + indirect = tough bosses immune to direct magic" hole into intent: a
phase **forces a strategy switch** instead of letting one optimal spam win.

Design guidance:
- **Phase 1 fractional w (0 < w < 1):** direct magic is *cheaper* than normal. Attracts
  direct casting. To still force thought, pair it with something direct damage can't solve
  (high physical resist, or boss out of reach requiring indirect). Aim for complementarity
  (cheap magic but physically unreachable ↔ physically open but magic-expensive), not mere
  discount.
- **Phase 2 "+100,000":** numerically this is a **ban**, not a price. Call it immunity and
  give explicit feedback (effect deflects/fizzles with a diegetic VFX + dissonant sound —
  brightness philosophy used functionally), OR make it large-but-finite so a mage with a
  full storage battery *can* brute-force through at the cost of the whole reserve.
  Recommended: large-but-finite (rewards the prepared/stored mage, preserves agency).
  Readability is critical: a player pouring mana into an invisible wall with no feedback
  is a catastrophe.
- **Phase trigger — design decision to make now.** By HP: readable but burst-skippable.
  By time: telegraphable but ignores performance. **By accumulated damage type
  ("magical saturation" → defensive resist spike):** phases become emergent from playstyle
  (over-magic him and he closes up; let it cool and he reopens) — richest, most in-keeping
  with the mod's "emergence from state, not rules" ethos; costlier to implement (track
  accumulation + decay). HP-threshold with explicit telegraph is the working default.
- **Do not exceed 2–3 resistance oscillations per fight.** Strategy switching costs the
  player cognitive + inventory reconfiguration (different prepared circles, different mana
  strategy). Slow large phases read as tactics; frequent flips read as interference. Same
  rhythm principle as drift frequency: give time to rebuild the loadout for the new state.

## Final axis summary

| Axis | Unit | Governs | Scaled by | Balance levers |
|------|------|---------|-----------|----------------|
| ξ_struct | glyphs | structural complexity → "altar needed?" | (fixed: graph size) | node-type weights, nonlinearity |
| θ + Σs | glyphs | execution stability (numerator of φ) | progression, altar circles | support tier capacities |
| μ | drops/vials/amphorae | world impact, range (exp), target cost | mana reserve, storage | reserve cap, storage cap, μ/s cap, resistance values |
| φ | dimensionless | drift probability (continuous) | (θ+Σs)/ξ_struct | drift curve shape |
| resistance | (glyph-cost-multiplier on μ) | direct-magic target cost | entity/block attribute, phase, debuffs | per-target values, player ceiling |

## Carried over unchanged from rev 1

Hand-cast 0/1 circle rule; circles single-use, persistent, scrubbable; binary draw
validation with generous tolerance; altar multiblock (activation-time match, block-update
cache, contraption-local coords); θ progression moves spells down tiers (surface it);
VFX as annotation layer on stable UUID node IDs with cosmetic/effect firewall; ghost-cast
preview; VFX zero load / small ξ_struct; FPS-bomb mitigation; the brightness economic loop
(pay-for-pauses → fill with VFX → spectacle as Nash equilibrium); rejected-designs list.

## Open / untuned (next honest frontier)

1. **ξ_struct distribution may collapse.** With load gone, most combat spells may cluster
   in a narrow glyph range (~8–20), squashing the bare/circle/altar ladder into one or two
   tiers. Check on real editor spells before deep implementation. Fix is *shape* not weights:
   nonlinear node weights (nesting/branching dearer than linear chains — restores structural
   depth), or accept altar as a rare exotic structure (90% of play = bare + single circle).
2. Mana reserve / storage / μ-per-second caps — all untuned, now carry world-impact balance.
3. Per-target resistance values + player ceiling form; resist+indirect interaction curve.
4. Boss phase trigger choice (HP / time / magical-saturation) per boss.

## Implementation order (revised)

Status (2026-06-13): **step 1 DONE** — see `SpellMetrics.kt` (ξ=ξ_struct only; the ξ_load / window /
cardinality / cube-Δ-fold / headroom / `resolveListCardinality` / `computeAt` machinery is deleted).
μ reshaped to `ManaProfile(perCast, perTarget, scope)` (no cardinality multiply); φ/drift roll already
matched rev 2 (θ/ξ, no Λ in code). Interim: the cast charges `mana.nominal()` (one iteration) until
step 3's μ/s metering lands.

**Step 2 DONE** — interruption hook. A **disruption-pressure accumulator** (rev 2 §2) lives on
`SpellContext.interrupt` (shared across copy()/delays like `cache`/`listBudget`): at each parked sample,
damage taken since the previous sample adds `damage ÷ maxHealth`, an undamaged span decays the pressure
toward 0 (`PRESSURE_DECAY_PER_TICK`, placeholder). **Healing and absolute HP are irrelevant** — only
damage taken and time-without-damage move it; a smaller max-HP pool ⇒ the same hit hurts more. The
pressure is used **directly** as the fire-probability (no convex curve — accumulation already makes light
damage cheap) and as the severity selector. `Interruption.roll(pressure, rng)` → drift/debuff/terminate
ladder. Wired at every parked sample in `SigilRuntime`: the timer `Delay` tail + the stagger post-drain
continuation (`resumeAfterPark`, elapsed = waited ticks) **and before each staggered element**
(`scheduleStaggerTail`, elapsed = period). DRIFT/DEBUFF reuse `Drift.scaled` (magnitude only, no
φ-misfire), TERMINATE drops the rest. v1 limitation: DRIFT can't rescale an already-snapshotted stagger
thunk, so on a stagger element the DRIFT rung is a no-op (DEBUFF/TERMINATE still apply). Proof: `/lethe
interruptiontest` (pure roll/ladder; the accumulate/decay is runtime state, verified in-game).
**Pending: the whole μ/s system (step 3)** — and with it the deferred ladder rungs "forfeit remaining
metered mana" (needs step 3) and "lower own magic resistance" (needs step 4).

1. **ξ_struct evaluator** — IR tree walk, weighted node count. Trivial vs. the old
   two-component version; no interval analysis, no windows. ✅
2. φ formula + continuous drift roll + interruption hook. ✅
3. Mana system: reserve, μ/s cap, exponential range cost, runtime metering.
4. Magic-resistance attribute on entities/blocks (blocks ← hardness); direct-effect cost
   = base × resist; player ceiling.
5. Stable UUID node IDs (prereq for VFX).
6. Chalk circle UI + altar multiblock + storage connection.
7. VFX annotation layer + budgets + ghost cast + scrubber.
8. Boss phase resistance modulation + immunity feedback.
9. Tier display + progression surfacing.

## Step 3 — μ/s mana system: draft breakdown (next session, NOT yet approved)

Goal: stop charging `mana.nominal()` (one iteration) up front; charge mana **as effects actually fire**,
throttled by a per-second cap so powerful/wide spells self-phase over time. Closes the undercharge and
lights the interruption "forfeit remaining metered mana" rung.

**Current state:** `ManaPool` (transient, lazy regen, `MANA_MAX` attribute) + `ManaProfile(perCast,
perTarget, scope)`. `SpellCaster.cast` spends `nominal() = perCast + perTarget` once, then runs. Multi-
target/cube/stagger undercharged.

**Key decisions to settle FIRST (before any 3a code):**
- **D1 — auto-phasing.** When an *instant* effect (e.g. a 1000-block `cube`, no `stagger`) would exceed
  the μ/s cap, does it (a) **auto-spread** across ticks against the cap (the rev2 "self-phases for free"
  intent — but makes every position/area effect potentially time-spread, a real runtime change), or
  (b) **hard-cap**: act on as many elements as this tick's budget allows, drop the rest? (a) is the
  design's spirit; (b) is far simpler. *Recommend deciding (a) but prototyping (b) first.*
- **D2 — dry reserve mid-cast.** A long auto-phased cast that drains the reserve: **stall** and resume as
  regen drips in (channel), or **abort** the remainder? (Stall fits self-phasing; abort is simpler/safer.)
- **D3 — range cost basis.** Exponential range cost priced on **runtime** distance (raycast/target dist)
  vs a static estimate in `SpellMetrics`. Runtime is honest but the editor HUD then shows only an
  estimate. Curve + base are untuned placeholders.
- **D4 — defaults.** Starting `MANA_MAX` (reserve) and the new μ/s cap value — untuned, just need
  non-zero starting numbers to feel it.

**Proposed subtasks (each its own approval gate):**
- **3a — runtime metering core.** Charge `perCast` once at cast; charge `perTarget` per resolved
  entity/block **at fire time** in `applyStep`/`applyBlockEffect`/stagger thunks. Add per-tick spent
  tracking + μ/s cap to `ManaPool`. Implements the D1 throttle. This is the meat.
- **3b — μ/s cap attribute + reserve.** `ModAttributes.MANA_RATE` alongside `MANA_MAX`; `ManaPool`
  enforces it. Defaults from D4.
- **3c — exponential range cost.** Range term in μ (per D3); add to runtime metering and a static
  estimate for the HUD.
- **3d — interruption "forfeit metered mana".** On TERMINATE, drop the remaining metered budget. Tiny;
  depends on 3a.
- **3e — feedback.** `MetricsPanel`/`CastFeedback` show a μ/s rate + total estimate instead of a single
  `nominal()` number. Depends on 3a's shape.
- **DEFERRED (step 6):** physical **storage** blocks (extend reserve + peak μ/s) — needs the altar
  multiblock; out of scope here. The μ/s cap is built reserve-only for now, storage as a future adder.

**Open risk (doc §"Open" #1):** with ξ_load gone, combat spells may cluster in a narrow ξ band — check
the editor battery before deep tier-ladder work; orthogonal to step 3 but worth a glance while here.
