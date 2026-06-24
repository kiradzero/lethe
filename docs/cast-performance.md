# Per-tick cast performance (design)

Status: **design only, no code** (2026-06-24). The binding constraint for casting tablets (and the
future centralized altar tick, subtask 4c) is **many spells cast every tick must be cheap** — low CPU
and low allocation per fire. This doc inventories the current hot path (grounded in the code) and lays
out the optimization layers in priority order. It is the perf lens for the `for_each` work
(`docs/for-each.md`): the iteration "holes" (each_pos, the 2b VM) are designed to fit these layers.

The throughput/economy model itself (μ/tick, drift, overdraw) is `docs/lethe-throughput-model.md` /
`docs/mana-economy.md` — unchanged here; this is purely about *executing* it cheaply.

## 1. The hot path today (per tablet, per fire interval)

`CastingTabletBlockEntity.serverTick` → `SpellCaster.cast` → `SigilRuntime.execute`. What each fire
pays right now:

### A. Static work recomputed every fire (pure waste — the cheapest wins)
- **`SpellMetrics.compute(sigil)`** every cast (`SpellCaster.kt:32`): a full IR walk for the mana
  profile + uncertainty count. Static per compiled sigil. For a tablet the resulting `Metrics` only
  feeds the `lastOutcome` debug string.
- **`SpellMetrics.effectFunctionalCost(effect, bindings)`** *inside the runtime, per effect, per tick*
  (`SigilRuntime.planEffect` :234; also `Hold` :127, `Stagger` :185): re-walks each effect's
  target+arg expr trees on every fire. This one is in the inner loop — worst of the static set.
- **`Lexicon.firstLocked(root)`** every fire (`CastingTabletBlockEntity.kt:102`): walks the whole spell
  tree to re-gate against unlocked glyphs.
- **`governingCore(level, pos)`** every fire (`CastingTabletBlockEntity.kt:117`): a brute-force
  `(2r+1)³` `getBlockEntity` sweep (r = `AltarTier.maxRadius`). O(r³) per tablet per fire — the single
  worst offender; the code already flags "a cache lands in 4c".

### B. Allocation per fire
- `TabletCastSource` (`:107`) — wraps stable fields (level/pos/facing/core).
- `SpellContext(src)` (`:108`) — its defaults allocate a `cache` HashMap, a `loopCache` HashMap, a
  `listBudget` IntArray, an `InterruptState`, a `MeterState` (`SpellContext.kt:19,26,29,33,38`).
- `ctx.copy(...)` when the sigil has bindings (`SpellCaster.kt:41`) — another `SpellContext`.
- the `onComplete` lambda (`SpellCaster.kt:48`) and a `Report.Done` (`SpellCaster.kt:68`) every cast,
  even though a tablet only reads `manaSpent` for a debug string.
- per resolved target: a `TargetFire` holding **two closures** (`SigilRuntime.kt:245-253`) capturing
  `e`/`resist`/`ctx`/`effect`; per effect a `TickUnit` + an `ArrayList`.

### C. Inherent CPU (shareable, not removable)
- `getEntitiesOfClass` AABB scan for an `area` source (`SigilRuntime.kt:620`) — dominant for an AoE/
  barrier. Shareable across same-channel tablets querying overlapping volumes.
- per target: `SourceResolver.resolve`, `MagicResist.entity`, the charge.

**Takeaway:** the VM (a `Frame`/element, a deque) is small beside A+B+C. Optimize A (compile-time
hoist) and the `governingCore`/scan costs first; design the VM and each_pos so they add no *new* waste.

## 2. Optimization layers (priority order = impact × ease)

### L1 — Hoist static work to compile time (biggest, easiest, no semantics change)
The "everything spell-invariant moves to compile time" rule, generalized from the `for_each`
`needsPerElementCtx` tag.
- **Precompute per-`CompiledEffect`** its functional (perCast) μ — add a field
  `functionalCost: Double` set once by the compiler (= `SpellMetrics.effectFunctionalCost`). The
  runtime reads the field instead of re-walking exprs every tick. Removes the inner-loop offender.
  (Likewise precompute a `Hold`/`Stagger.period` functional cost where the runtime recomputes it.)
- **Cache `SpellMetrics.Metrics` on `CompiledSigil`** (a `val metrics by lazy { … }` or compute-at-
  compile). Submission/commands/the tablet all reuse it; `SpellCaster.cast` stops recomputing.
- These are pure memoization of already-pure functions — low risk, JUnit-coverable (assert the cached
  value equals the live compute).

### L2 — Per-tablet resolution caches (kills the O(r³) sweep + the gate walk)
- **Cache the governing core** on the BE: resolve `governingCore` once, store a `BlockPos` (or a weak
  ref) + revalidate cheaply (core still present, same channel, in range). Invalidate on a neighbor/
  block-update callback and on channel change. Turns O(r³)/fire into O(1) amortized. (This is the
  tablet half of 4c.)
- **Cache the lexicon gate**: keep a `lexiconEpoch` counter on the per-world `Lexicon` (bumped on any
  unlock); the tablet stores the epoch it last gated at + the result, and re-walks `firstLocked` only
  when the epoch moved or the slot recompiles.

### L3 — Reuse the cast scaffolding across fires (kills per-fire allocation)
A tablet casts the *same* sigil from the *same* source repeatedly. For a **synchronous** cast (nothing
parks) the whole scaffold can be reused:
- keep a **long-lived `TabletCastSource`** field on the BE; rebuild only when core/facing/channel
  changes (it wraps stable data).
- keep a **reusable `SpellContext`** for the tablet and *reset* it per fire (clear `cache`/`loopCache`,
  reset `listBudget[0]`, `meter`/`interrupt` fields, `currentTarget = null`) instead of allocating.
  Safe **only** when no segment is parked for it — see §3. A parked (time-spread) cast owns its ctx
  until it drains, so the reuse path is gated on "previous cast fully drained"
  (`SpellScheduler.pending.none { it.ctx === ctx }`); a still-parked tablet skips this fire.
- a tablet doesn't need the `Report`/`onComplete` machinery — give it a lightweight completion path
  (read `meter.total` directly) so no lambda/`Report.Done` is allocated on the common path.

### L4 — Centralized core tick + shared scan + subsystem cache (4c; biggest CPU for *many* tablets)
Move the per-tablet `serverTick` loop onto the `AltarCoreBlockEntity`: the core ticks once, iterates
its registered same-channel tablets, and:
- **shares one entity scan** per (channel, query-volume) across tablets whose `area` covers the same
  region — a per-core, per-tick memo keyed by the AABB (rounded) so N barrier tablets do **one**
  `getEntitiesOfClass`, not N. This is the dominant CPU win when many tablets co-locate.
- **caches the `subsystem()` aggregate** with neighbor-change invalidation (already noted as the 4c
  deliverable in `AltarCoreBlockEntity`), so reserve caps aren't re-aggregated per access.
- gives a **fair shared per-tick budget**: the core meters total μ/tick across its tablets against the
  subsystem rate, instead of each tablet racing the reserve independently.
Registration (tablet ↔ core) replaces the O(r³) sweep entirely (L2 becomes "ask the core you're
registered with").

### L5 — VM / for_each micro-allocation (defer behind profiling — §4b(4))
Only after L1–L4, and only if a profile says the interpreter shows up:
- replace `TargetFire`'s two closures with a small **value struct** (`effect`, `target`/`pos`,
  `resist`) dispatched by one shared apply function — removes 2 lambda allocs per target.
- pool the `ArrayDeque<Frame>` / `Frame.Ring`s per cast (the synchronous flat fast-lane already avoids
  frames entirely — keep it for the common no-time-spread loop).
- closure-compile `Expr` (the deferred opt (b)/(c)).

## 3. Correctness constraints the optimizations must respect
- **Parked casts can't share/reset a ctx.** Any reuse (L3) or per-tick re-fire is gated on the cast
  having fully drained (`SpellScheduler.pending`). The natural rule: per-tick tablets run *synchronous*
  spells; a time-spread (delay/period/parking `for_each`) tablet re-fires only after its prior cast
  drains. Stated in `for-each.md` §4b "Re-cast-while-parked".
- **Shared scans must respect per-tablet filters.** The `area` scan excludes `ctx.source.entity` — for
  tablets that's null, so the exclusion is a no-op and the result set is genuinely shareable. If a
  future source-relative filter appears, the shared memo key must include it (or fall back to a private
  scan).
- **L1 memoization must stay pure.** Functional cost / metrics depend only on the IR + bindings, so
  caching on `CompiledSigil`/`CompiledEffect` is sound. `× resist` and runtime magnitude stay live
  (they are the genuinely runtime-unknown parts — `SpellMetrics.uncertainties` already names them).

## 4. How the iteration holes fit
- **`for_each` (2b VM, `for-each.md` §4c):** the `needsPerElementCtx` tag already gates the per-element
  `copy()` + `loopCache` map; the in-place branch is alloc-free per element. The deque/Frames are the
  only VM allocation and rank L5. The body's per-effect functional cost reads the **L1 precomputed**
  field, so a loop body costs no expr re-walk per element.
- **each_pos / position loops (`for-each.md` §6):** position loops are *cheaper* than entity loops — no
  AABB scan, no `MagicResist` except `break_block`, `currentPos` is a `Vec3` value. Unifying `cube`
  iteration into `for_each` (deleting `Step.Stagger`) removes a parallel code path with no perf cost.
- Net: the perf budget for many per-tick tablets is set by L1+L2+L4, not by the iteration model.

## 5. Suggested sequencing
1. **L1** (precompute functional cost on `CompiledEffect`; cache `Metrics` on `CompiledSigil`) — small,
   high-value, unblocks cheap loop bodies. Land before/with the 2b VM.
2. **L2** (core ref cache + lexicon epoch) — removes the O(r³) sweep; independent of the VM.
3. **each_pos** + **2b VM** (the iteration holes) on top of L1.
4. **L4** (4c centralized tick + shared scan) — the big multi-tablet CPU win; larger, altar-domain.
5. **L5** only if profiling demands it.
