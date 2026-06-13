# §6.2 plan — φ supports + cast interruption (draft 2026-06-13, uncommitted)

Next milestone after the headroom rework. Spec roots: `lethe-stability-system.md` §2 (Interruption),
§3 (Supports), §6 (impl order items 2+4). Two independent halves — **do interruption first** (small,
self-contained, hooks the existing scheduler), then supports (needs world objects + a draw UI).

Workflow: each subtask gets approach proposed + approved before code; pause after each unit.

## Part A — Cast interruption (smaller, first)

Goal: damage to the caster *during a multi-phase cast* (anything parked by `SpellScheduler` — a
`timer` delay or a `stagger` tail) disturbs the remaining phases. Makes the delay/peak-window discount
honestly risky (§2: "the telegraph is an empty threat" without this).

Open decisions (resolve before code):
- **Trigger**: any damage, or above a threshold? Lean: any incoming damage during a parked cast, with
  disturbance ∝ damage amount (so chip damage nags, a big hit likely breaks).
- **Effect**: (a) raise P(drift) for the remaining phases, (b) roll a break-chance that drops the
  rest of the cast, or (c) both. Lean: accumulate a per-cast **disturbance** that adds to P(drift) at
  each subsequent phase *and* rolls a break above a cap. Reuses `Drift` — no new severity axis.
- **Scope of "a cast"**: the parked continuation chain for one `SpellCaster.cast`. Need a per-caster
  registry of in-progress casts (the scheduler currently parks anonymous closures).

Subtasks:
1. **In-progress cast handle.** Give `SpellScheduler` a per-caster registry: a cast that parks
   segments registers a token (its `SpellContext` + a mutable `disturbance` field); cleared when the
   last segment runs or the cast breaks. (Today the scheduler holds bare closures — add the token.)
2. **Damage hook.** Mixin/event on `LivingEntity.hurt` (server) → if the entity has live cast
   token(s), add `f(damage)` to each token's disturbance. Verify the 26.x damage entrypoint via javap
   (`docs/mc26-api.md`); keep it server-side.
3. **Apply at resume.** When a parked segment resumes (`runFrom`), consult disturbance: roll an extra
   drift (via `Drift`, scaled by disturbance) and/or break the remainder. Breaking = stop scheduling
   the tail, report a "cast interrupted" feedback (`CastFeedback`).
4. **Proof.** Headless is hard (needs ticks + damage); add a `/lethe` proof that drives the scheduler
   with a synthetic disturbance and asserts break/drift behaviour, plus in-game verify.

Note: stagger and timer both park via `SpellScheduler`, so one hook covers both. The whole-cast drift
roll already happens once at start; interruption *adds* per-phase rolls only when disturbed.

## Part B — Supports: chalk circles v1 (θ additive)

Goal (§3): a support adds a flat **sᵢ to θ** (never a % off ξ) → φ gain = s/ξ, which helps a simple
spell a lot and a cathedral-spell barely (scaling falls out of the formula). v1 = **hand-cast chalk
circles only** (0 or 1, the structural anti-exploit); altars (multiblock, N circles) deferred.

Open decisions (resolve before code — these are real MC-content choices):
- **World representation** of a circle: block-entity vs a dedicated entity vs persistent data. Needs
  to be: drawn on the ground, persistent until used, single-use (burns out on cast), scrubbable by
  enemies. Lean: a lightweight **block-entity** (or marker entity) carrying `tier`. javap the 26.x
  block-entity/entity API first.
- **Draw mechanic**: §3 wants the pattern derived from the spell's outer ring, binary validation,
  draw-time growing super-linearly with tier. That's a sizable in-world stroke UI. **v1 simplification
  to propose**: a "chalk" item that, held + used on the ground, charges over a tier-scaled draw-time
  and places a tier-1 circle (pattern cosmetic, not validated yet) — defer ring-derivation + higher
  tiers. Confirm whether to ship the simplified v1 or build the full drawn pattern now.
- **Detection at cast**: proximity check (caster standing in/near a circle) → read its tier → add s to
  θ. Radius + "0 or 1" enforcement (nearest circle only).

Subtasks (assuming simplified v1):
1. **θ-additive in φ.** `SpellCaster.cast` sums an active support's `s` into `theta` before `harmony`
   (and the editor HUD can preview "+s θ" if a circle is detected). Pure, smallest, isolate first.
2. **Support source.** A `Support` lookup: given the caster + level, find the active circle (block-
   entity/entity within R) and its `s`. Stub returns 0 until the world object exists.
3. **Circle world object.** The block-entity/entity (tier field, persistence, single-use burnout on a
   successful cast that consumed it).
4. **Placement interaction.** The chalk item + tier-scaled draw-time (cosmetic pattern v1).
5. **Proof + in-game.** `/lethe` proof for the φ math (θ+s shifts the bands as predicted); in-game for
   placement/burnout.

## Sequencing & deferrals

1. Part A (interruption) — completes the risk side of the delay discount; self-contained.
2. Part B subtask 1 (θ-additive math) — trivial, unlocks HUD preview.
3. Part B 2–5 (the world object + draw UI) — the bulk; confirm the v1 simplification first.
- **Deferred**: altars (multiblock, N circles, contraption-local coords); ring-derived pattern +
  binary validation + tiers 2+; θ recalibration (separate pass after supports change the φ economy).
