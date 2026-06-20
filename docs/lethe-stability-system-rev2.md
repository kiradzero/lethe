# Lethe: Spell Stability & Support System — Revision 2

> **⚠️ Partly superseded by `docs/lethe-throughput-model.md` (2026-06).** The **θ/ξ/φ stability core**
> here — Change 1 (ξ structural), Change 3 (φ simplified), the φ/drift formula, the tier ladder *as a
> φ concept*, and step 9 (θ progression surfacing) — is **excised**. Drift now rides one
> **throughput-pressure** curve over `MANA_RATE` (see the throughput doc). **Still in force:**
> Change 2 (world impact on μ) — it *became* the whole model; Changes 6–8 (magic resistance, indirect
> bypass, boss phases) and **implementation steps 6–8** (chalk circles + altar multiblock + storage;
> VFX node-id layer; boss-phase resistance) are **unchanged and still planned**, except circles/altar
> now raise **`MANA_RATE`** (the throughput cap) instead of θ. Read this doc for those; ignore its
> θ/ξ/φ mechanics.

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
thunk, so on a stagger element the DRIFT rung is a no-op (DEBUFF/TERMINATE still apply). Proof:
`InterruptionTest` (pure roll/ladder; the accumulate/decay is runtime state, verified in-game).
**Pending: the whole μ/s system (step 3)** — and with it the deferred ladder rungs "forfeit remaining
metered mana" (needs step 3) and "lower own magic resistance" (needs step 4).

1. **ξ_struct evaluator** — IR tree walk, weighted node count. Trivial vs. the old
   two-component version; no interval analysis, no windows. ✅
2. φ formula + continuous drift roll + interruption hook. ✅
3. Mana system: reserve, μ/s cap, runtime metering, blood payment. ✅ (range cost dropped — see below)
4. Magic-resistance attribute on entities/blocks (blocks ← hardness); direct-effect cost
   = base × resist; player ceiling.
5. Stable UUID node IDs (prereq for VFX).
6. Chalk circle UI + altar multiblock + storage connection.
7. VFX annotation layer + budgets + ghost cast + scrubber.
8. Boss phase resistance modulation + immunity feedback.
9. Tier display + progression surfacing.

## Step 3 — μ/s mana system: AS-BUILT (2026-06-13, DONE & green)

Goal achieved: stop charging `mana.nominal()` up front; charge mana **as effects actually fire**, with a
per-second cap that **punishes** (not throttles) overreach. The decisions D1–D3 were *reframed during
design* away from the draft below — record the reframe, not the draft.

**Decisions as settled (override the draft):**
- **D1 — cap is a strain threshold, NOT a throttle.** The effect always fires in full. Each burst's spend
  is converted to a **μ/tick** rate by amortising over its span — an instant burst over 1 tick, a
  **staggered element over its period** (cost C every P ticks ⇒ C/P μ/tick) — and compared to the μ/tick
  cap (`MANA_RATE`). A rate over the cap applies **deterministic** debuffs (`OverdrawDebuff`:
  weakness/slowness/poison, amplifier ∝ overage Δ, no RNG). Self-phasing is a *player choice*: a longer
  `stagger` period lowers the amortised rate → genuinely gentler (less strain), not merely slower — and a
  period-0 stagger is instant (no spreading, no laundering past the cap). No auto-spread, no
  element-dropping; `applyStep` stays synchronous. **Rate is μ/tick throughout** (display + cap), NOT μ/s.
- **D2 — blood payment, not abort.** Mana and HP are one resource at **1 HP = `MANA_PER_HP` (5) μ**
  (placeholder). A charge drains the reserve, then pays any shortfall from HP via **direct `setHealth`**
  (NOT `hurt` — so multiple charges in one tick aren't eaten by invulnerability frames). A charge needing
  more HP than the caster has is **lethal**: the caster is killed and that charge does NOT fire (death
  before the effect), and the remainder fizzles. There is no `NotEnoughMana` refusal anymore — death is
  the only refusal.
- **D3 — no separate range term.** Distance is just a magnitude fed to each glyph's own
  `ManaCost.eval(magnitude)`. **Subtask 3c dropped entirely.**
- **D4 — defaults (placeholder):** `MANA_MAX` 100, `MANA_RATE` 10 μ/tick.

**As-built code:**
- `ModAttributes.MANA_RATE` (μ/tick cap) alongside `MANA_MAX`; both on the player via `PlayerAttributesMixin`.
- `ManaPool.charge(entity, amount, max, tick): Charged(manaPaid, bloodPaid, lethal)` — reserve→blood,
  death on lethal. `spend()` deleted.
- `OverdrawDebuff.apply(caster, overflowPerTick)` — deterministic strain ladder (own file).
- `SpellContext.meter: MeterState(spend, total, peakRate)` — per-cast, shared across `copy()`/delays like
  `interrupt`. `spend` = current burst (reset on flush), `total` = cumulative (→ `manaSpent`),
  `peakRate` = max μ/tick rate (→ feedback).
- `SigilRuntime`: `chargeMetered` (charge + fold into meter, false on lethal) at every fire site —
  entity loop, block loop, and each stagger element (`meteredFire`); `flushMeter(ctx, spanTicks)` at every
  burst end converts spend→μ/tick (instant span 1; staggered element span = period) and compares to cap →
  `OverdrawDebuff`. The stagger step flushes the instant burst at span 1, then meters its elements at the
  period. Death propagation reads `caster.isDeadOrDying`; loops `break`, stagger tail stops scheduling.
- `SpellCaster`: charges `perCast` once (folded into the tick meter), lethal → `Suppressed("blood cost
  exceeded life")`; `Report.NotEnoughMana` removed; `Report.Done` gains `peakRate`/`manaCap` (μ/tick).
- Feedback (3e): `CastFeedback` shows a `rate: N/t / cap` line (`> cap (strained)` when a debuff fired);
  `MetricsPanel` tints the mana value BAD on a *statically-certain* instant (1-tick) overdraw (SELF total,
  or one PER_TARGET charge, over the μ/tick cap) — a stagger amortises (gentler) and multi-target totals
  stay a cast-time fact it can't know.

**3d (interruption "forfeit metered mana") — DISSOLVED, no code.** It presupposed a pre-reserved budget.
Under fire-time metering nothing is reserved: `TERMINATE` already stops firing → the remainder is never
charged. Nothing to forfeit. (A *punitive* mana/HP forfeit on interruption would be a new mechanic, not 3d.)

**DEFERRED (step 6):** physical **storage** blocks (extend reserve + peak μ/tick) — needs the altar
multiblock. The cap is reserve-only for now.

**Stagger period 0 = instant (not 1-tick).** A `stagger` whose period evaluates to ≤ 0 now fires every
element in the same tick (was `coerceAtLeast(1L)` → a free 1-tick trickle that also laundered an instant
AoE past the cap). A positive period spreads one element per period AND amortises each element's cost over
that period (C/P μ/tick), so a longer period reads as a lower rate / less strain — the self-phase tradeoff
(it pays in wall-clock time, and in reserve/blood as the reserve drains between firings). NOTE on the
metric: the rate is amortised per-burst, not a sliding window — uniform elements all read C/P, so
`peakRate` is accurate even though the `Report` snapshots only the synchronous portion.

**Block magic-resistance not yet priced** (step 4): per-block μ is the flat glyph cost; vanilla hardness
(dirt cheap / obsidian dear) is not folded in yet.

**Whole-cast deferred feedback (2026-06-13, supersedes the synchronous-snapshot limitation).** The cast
readout used to be built the instant the cast *returned* — which for a delayed/staggered spell is when it
*parks*, so a post-delay overdraw (e.g. an `explosion` firing after a `timer`) applied max strain while the
feedback still showed only the pre-delay rate (the "2/t lie"). Now the readout is **deferred to true
whole-cast completion**: `SpellContext` carries a `feedback` sink + `onComplete`; `SpellScheduler.
signalIfIdle(ctx)` fires `onComplete` once, when no parked segment remains for that ctx (immediately for a
synchronous cast, from the scheduler tick otherwise). `MeterState` gained `blood` (HP-paid μ) and `strains`
(over-cap burst count); the readout now shows whole-cast `μ spent · blood · left`, the honest **peak μ/tick
(per-burst, so an instant effect after a delay is still its own 1-tick spike — no delay-laundering)** with
the strain count, and ξ/φ+band/drift. Plumbing: `SpellCaster.cast` runs on the bindings-context `rc` and
sets `rc.onComplete`; `execute` no longer re-copies (completion must key off the scheduling ctx); the focus
item / `/cast` / editor-commit set the sink to player chat and emit no synchronous Cast message. Still
debug-only. Per-burst metering model unchanged (confirmed correct: a delay refills the reserve, it does not
amortise an instant effect's rate).
- Two simultaneous casts by one entity share the reserve (correct) but have separate `meter`s (correct) —
  no cross-cast rate mixing, since the meter lives on `SpellContext`.
- `ManaMeteringTest` proves the **pure** metering: rate amortisation (spend ÷ span μ/tick) + the
  `OverdrawDebuff.levelFor` ladder. The `ManaPool.charge` blood split mutates entity HP → verified
  in-game (like the interruption accumulator), not headless.

**Open risk (doc §"Open" #1) — CHECKED 2026-06-13, ξ does NOT collapse.** Hand-calc of the metrics
battery (ξ = `w + 0.5·Σdepth`): trivial self-heal ≈ 5.5, area/targeted combat ≈ 13–16, raycast-damage
≈ 16.5, 10³ cube ≈ 26.5, staggered cube ≈ 29.5. The depth term already does the "nesting dearer" job the
doc proposed as the fix, spreading spells across the `xiColor` tiers (blue<6 / ink<15 / amber<30 / red≥30).
Entity-combat spells bunch ~13–16, but geometry/raycast widen the range to ~5–30, so the bare/circle/altar
ladder is viable. Thresholds still need calibration against θ progression (step 9), but **no structural ξ
fix is needed** before step 4.

## Step 4 — magic resistance: AS-BUILT (2026-06-13, DONE & green)

Per-target multiplier on the **μ** cost of *direct magical* effects (Change 6). `perTargetCost =
glyph.mana.eval(magnitude) × resist(target)`. Reframed from the draft "new attribute on every entity":
mobs derive resistance from **max health** (already game-state, already MAX_HEALTH-modifier-driven), so
no per-mob attribute or all-entity mixin. Only **players** carry the resistance as a real attribute (it's
progression — buffable by gear/leveling/debuffs).

**Decisions as settled:**
- **Entity resist (`MagicResist.entity`)**: `target === caster` ⇒ `SELF_RESIST` (0.2, self is its own
  cheap rung — a self-buff must not pay the player ceiling); `target is Player` ⇒ the `MAGIC_RESIST`
  attribute; else ⇒ `maxHealth / REF_HP` (REF 20 ⇒ zombie 1.0, iron golem 5.0, rabbit 0.15).
- **Player ceiling** = the `MAGIC_RESIST` attribute, **default 5.0** = iron-golem-equiv (100 HP / 20).
  Newbie calibration is the golem, **not the wither** (a boss, excluded). Being an attribute, it rises
  with progression and a debuff can lower it — the "reduce the target's resistance" support spell is
  free once that glyph exists (it modifies the attribute / max-HP).
- **Block resist (`MagicResist.block`)** = `max(BLOCK_FLOOR, hardness × BLOCK_K)` over vanilla
  `getDestroySpeed`; **K = 1.0 is the unit anchor** — a hardness-1 block costs 1.0, the same nominal as
  a 20-HP mob ("1 talant = break one hardness-1 block / hit one baseline mob"). Floor 0.05 (free blocks
  aren't free). Dirt 0.5, stone 1.5, obsidian 50. Unbreakable (hardness −1) clamps to the floor.
  - **Applies to `break_block` ONLY** (the one effect whose target *is* the block — you overcome its
    hardness). Special-cased by glyph identity in `SigilRuntime.blockResist`, not a `GlyphDef` flag
    (only one effect needs it; opt-in machinery was overdesign). AoE/placement effects anchored on a
    position — `explosion`, `place_water`, `remove_liquid` — stay **flat** (resist 1.0). *Why this
    matters:* they're priced on the anchor block they happen to sit on, not a target they overcome; an
    `explosion(ray_block, power)` resting on stone/obsidian would otherwise be taxed ×hardness, and
    `remove_liquid` ×(water `getDestroySpeed` 100) — both blew a caster's reserve to a lethal blood
    cost in testing (the bug that surfaced this). The HUD prices flat, so a `break_block` on a hard
    block still costs more at cast than the estimate — accepted (blood-magic surprise is in-genre).
- **Indirect damage bypasses** (Change 7) falls out for free — fall/physical damage never routes through
  `MagicResist`, so dropping a block on a tough mob is unscaled.
- **FUTURE — split the self rung.** Today every caster-targeted effect shares `SELF_RESIST` (0.2). Self
  *status effects* (buffs) and self *movement* (dash/teleport) should later be separated into distinct
  cost rungs — movement likely dearer than a passive buff. Not built; the single self multiplier is v1.
- **FUTURE — `place_water` shouldn't replace solid blocks.** It currently sets the target position
  regardless of what's there; it should only fill air/replaceable. Noted, deferred.

**As-built code:**
- `ModAttributes.MAGIC_RESIST` (default 5.0, syncable) added to players only in `PlayerAttributesMixin`.
- `spell/runtime/MagicResist.kt` — pure seams `fromMaxHealth`/`fromHardness` + the `entity`/`block`
  game-state adapters.
- `SigilRuntime`: the per-target `cost` moved **inside** each loop — entity loop multiplies by
  `MagicResist.entity(entity, caster)`, block loop by `blockResist(effect, ctx, pos)` (break_block →
  `MagicResist.block`, else 1.0), and the stagger thunk snapshots its element's resist at build time
  (`meteredFire(effect, ctx, resist)`).
- Proof `MagicResistTest` (pure math): mob gradient, self<mob, block hardness floor + monotonicity,
  unbreakable = floor. The player-default = golem calibration reads the attribute registry, so it
  can't run headless — it stays as `/lethe resisttest`.

**Metrics/editor HUD stays nominal (resist = 1).** Static analysis can't know the runtime target, same
pessimism pattern as cube cardinality — the cast charges the real resist; the HUD shows the base μ.

**Placeholder tension (note for tuning):** only blocks with hardness < 0.2 (grass, snow layer) read
cheaper than a self-effect (`SELF_RESIST` 0.2), a trivial bottom-end inversion of the spec's "self <
blocks" rung. Harmless; raise `BLOCK_FLOOR` to ≥ `SELF_RESIST` if the strict ordering is wanted.

## Step 5 — stable node ids: AS-BUILT (2026-06-14, DONE & green)

VFX prereq: every node carries a **stable per-spell id** that survives editing, draft save/reload, and
the commit→compile→store→share pipeline, so a later VFX/annotation layer (step 7) can key cosmetics off
a specific node and the runtime can resolve them when an effect fires.

**Decisions as settled (override the "UUID" wording in the implementation list):**
- **Per-spell sequential `Int`, not a UUID.** Reuses the gambit `label: Int` precedent and codec style,
  stays one compact optional Int per node (a 16-byte UUID on every node of every stored spell is the
  per-node bloat the "VFX zero-load" note warns against), and compares are free. "Shareable" is still
  satisfied: annotations co-locate in the spell payload, so ids only need uniqueness *within* a spell —
  sharing a whole spell carries its own id space, and pasting a subtree across spells renumbers via
  `clearIds` + the destination's `assignIds`.
- **Granularity = every `Node`** (regular / number / condition / gambit / the root itself) **+ each
  effect/embed `GlyphInstance`** (the only lowered nodes without a backing `Node`). Number *digits* and
  a node's *head* glyph stay unassigned — they aren't independently annotatable. Condition **tokens are
  `Node`s, so they get ids** (forward-compat for the backlog "gambit refs inside condition circles").
- **Allocation via an idempotent pass, not at creation sites.** Node creation is decentralised
  (`Slot.drop*`, `nodeFor`, `addEffect`) with no handle to the root, so `RootNode.assignIds()` walks the
  tree and stamps only `UNSET_ID (-1)` units from a persisted `nextStableId` counter. Idempotent →
  stable across edits (sprouting a child allocates only the new node) and sessions (counter + ids
  persist). `clearIds(subtree)` resets a paste for renumber.

**As-built code:**
- `EditorModel.kt` — `var stableId: Int = UNSET_ID` on `Node` + `GlyphInstance`; `RootNode.nextStableId`
  + `assignIds()`; top-level `clearIds` + internal `stableIds()` (test seam). Traversal `childNodesOf`
  excludes a `ConditionNode`'s `operandSlots()` (reached by recursing its `tokens`) to visit each node
  once.
- `EditorDraft.kt` — ids persist in both the draft and library-spell forms (shared
  `serializeRoot`/`applyRoot`). DTO id fields are **nullable `Int?`** (Gson ignores Kotlin defaults and
  would write `0` for a missing non-null Int, colliding with real id 0; null = absent = unassigned).
  `applyRoot` restores ids + counter then calls `assignIds()` → load always yields a fully-id'd tree: a
  post-id draft round-trips losslessly, a **pre-id draft** (all null) fills fresh — no migration. The
  `RootNode`'s own id is `RootDto.rootId` (walkNodes stamps the root; it must be persisted or reload
  reassigns it).
- `SigilNode` — `val id: Int? = null` (after `label`); DFU `CODEC` `optionalFieldOf("id")` + kotlinx
  auto. `EditorSerializer` stamps each mint site from its source's stableId (effect, spell-container =
  `root.stableId`, embed wrapper, regular head / if_else / number-wrapper, gambit leaf, condition
  comparator); synthetic nodes (spell conditions, activation, holes, number digits, folded operands)
  stay null. Stamped **explicitly per-site**, not derived from `EditorOrigin` — `OfRoot` is a shared
  object (can't distinguish spellNode/embed/activation) and number digits share their parent's `OfNode`
  origin (would mis-inherit its id). The `ConditionNode` container mints no SigilNode (it lowers to its
  comparator's `(op A B)`), so its id is intentionally absent from the lowered tree.
- `SpellEditorScreen` calls `tree.assignIds()` at the three boundaries where the tree leaves the editor
  (draft `capture`, library `serializeSpell`, commit `toSigilNode`), so a node created mid-session is
  id'd before it persists/commits. `toSigilNode`/`toValidationNode` stay pure (no per-frame mutation).

**Proof** `EditorModelTest` (id block): `assignIds` total/unique/idempotent + one-fresh-id on insert +
condition tokens stamped; lowered SigilNode ids ⊆ editor ids, distinct, spell-node == root id, effect ==
effect id; DFU + kotlinx round-trip preserve ids. (Draft round-trip is client-only, proven headlessly
via `serializeSpell`→`loadSpell`.)

**Not yet load-bearing:** nothing *reads* `SigilNode.id` at runtime yet — step 7 (VFX) is the first
consumer. The id is laid down now so it is stable before annotations exist.
