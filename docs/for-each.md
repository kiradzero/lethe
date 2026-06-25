# `for_each` — explicit iteration (design doc)

Status: **MID-IMPLEMENTATION (2026-06-24).** Supersedes the implicit per-effect iteration and the
standalone `stagger`. Background + rejected patches: `spell-iteration-redesign` memory.

> ## Mid-implementation checkpoint (2026-06-24) — READ THIS FIRST
> Where the code actually is (uncommitted; build + 355 JUnit green; runtime verified in-game for the
> shapes below):
> - **DONE:** phases 1a/1b/2a + opt-(a). **L1** (compile-time `CompiledEffect.functionalCost` /
>   `Step.Hold.functionalCost`; dead `Report.metrics` removed) + **L2** (per-tick `subsystem()` memo on
>   the core; tablet core-ref cache + lexicon-epoch gate) from `docs/cast-performance.md`.
> - **DONE — `each_pos`:** `each` is **⊤ (ANY)-typed** (one glyph; resolved by the consuming slot), NOT
>   the `EACH_POS`/scope-threading sketch in §6 below. `for_each` source accepts `LIST_VEC3`; runtime
>   adds `ctx.currentPos`, dispatches entity-vs-position by glyph domain, iterates `List<Any>` via
>   `bindElement`/`copyForElement`. (Supersedes §6's "lowering splits to Expr.EachPos".)
> - **DONE — 2b VM is now the SOLE engine.** The flat `runStepsFrom`/`resumeAfterPark`/stagger+foreach
>   tails were DELETED (no flag, no A/B). `Frame.Ring/Loop/Gap/StaggerTail` per §4c.
> - **DONE — damage-pressure interruption CUT** (too punishing): no `Interruption`/`castScale`/
>   `Drift.scaled`. External break KEPT (`SpellScheduler.casterValid` death/dimension + `.cancel`).
>   (Supersedes §4a/§4b/§4c interruption text.)
> - **A2-tail DONE (2026-06-24):** (1) `ForEachBodyTimeSpread` lifted — a body `timer` (→`Step.Delay`) and
>   a nested `for_each` now compile (the VM already ran them). (2) **`period` DELETED entirely** — NOT a
>   batch size; the periodic VM path (`Frame.Gap`) is gone, loops are pure depth-first, and time-spreading
>   is a body `timer` (`effect; timer(p)` reproduces a stagger). `for_each` takes exactly one LIST value-
>   child (NUMBER → TypeMismatch). (3) **`Stagger` DELETED** (glyph, `Step.Stagger`, `compileStagger`,
>   `Frame.StaggerTail`, all tests/dev cmd). Plus: `SpellContext.currentIndex` plumbed (write-only, for a
>   future `index` glyph). **A trailing `delay` now parks** (was a no-op) = the repeating-cast cooldown.
>   346 JUnit green. **The altar core-driven/perf work is now DONE** (R1/A1/A2 + R2 stage-through-core +
>   A3 overdraw budget; see `altar-core-driven-l4` memory + `docs/cast-performance.md`; build + 354 JUnit
>   green). **Next:** a manual halt re-trigger + raise base altar throughput for testing, THEN editor phase 4
>   (the for_each body is not yet an editable effect-ring container; only castable via `/lethe cast`), THEN
>   deferred `index`/`current` glyphs. Docs below
>   (§4a/§4b/§4c/§6/§10) predate this checkpoint — trust this box on conflict.

## 1. Problem

The spell language has **no clean way to reuse a per-element value across multiple effects over one
target list**, and the current model has a latent correctness bug:

- Each effect *implicitly* iterates its own target set (`area` → entities) in
  `SigilRuntime.planEffect`. `each` (`Expr.TargetKind.EACH`) reads `ctx.currentTarget`, re-bound per
  target inside the lazy cost/apply closures — correct on its own.
- But the Gambit value-reuse cache (`SpellContext.cache`) is keyed by `BindingId` **whole-cast**. So a
  gambit whose binding reads `each` **memoizes element 1's value and reuses it for every element** —
  silently wrong, not just awkward.
- Two effects that need the same per-element value (e.g. a barrier reading each entity's velocity
  once, then both gating and reflecting it) can only duplicate the subexpression today.

**Rejected:** keying the gambit cache by `(BindingId, entity.id)` — implicit (which entities are
"already computed" depends on what some *other* effect happened to iterate). Do not resurrect.

## 2. Decisions (locked 2026-06-23)

1. **Full rewrite of the target layer.** Lists are iterable **only** via `for_each`; every effect
   targets a *singular* entity/position. One uniform iteration model, zero latent-bug surface.
2. **Time-spreading is allowed inside a body.** A `delay`/period may sit inside a (possibly nested)
   `for_each` body. This is the load-bearing choice — see §4.
3. **Single-level `each` in v1.** `each` stays one named glyph = the current loop element. The runtime
   keeps a scope **stack** so nested loops are correct-by-construction, but only the innermost element
   is nameable until we add named loop variables. See §3.

## 3. Hex Casting reference (`../HexMod`)

Thoth = `OpForEach` + `FrameForEach` on a **continuation-frame stack VM**. Findings:

- **Nesting is free in Hex** only because the loop variable is *positional*: the current element is
  pushed on the data stack, `FrameForEach` is pushed on the continuation stack; an inner Thoth shadows
  by pushing on top, and you reach the outer element by digging down the stack.
- Lethe's `each` is the opposite — a **named** slot. Nested loops are *executable* (inner shadows
  outer) but the language can't name the outer element, so nesting is half-useless without named loop
  vars or Hex-style stack access. Hence single-level `each` (decision 3) is the honest v1.
- **We do not need Hex's NBT-serializable frames.** `SpellScheduler` is transient by design (in-memory,
  dropped on restart), so our continuation frames can be plain in-memory objects/closures — much
  simpler than `FrameForEach.serializeToNBT`.

## 4. Execution model — a (transient) continuation-frame VM

Today `runStepsFrom(sigil, start, ctx)` walks a **flat** step list and parks the *tail by index*
(`resumeAfterPark(sigil, next, ctx)`). With time-spreading inside a nested body (decision 2) that model
breaks: a `delay` at body-step *j* of element *i* must resume → finish the body → advance to element
*i+1* → after the loop continue the outer steps. "What to do next" is a **stack of frames**, not one
index.

Proposed frame stack (in-memory, captured by the existing closure-based `SpellScheduler`) — one ring
executor shared by the root and every loop body (see §4a for the full spec):

- `Frame.Ring(steps, index, ctx)` — run a step list from `index` in `ctx` (replaces today's
  `(sigil, start)` pair; the root cast *and* every loop-body instance are `Frame.Ring`s).
- `Frame.Loop(elements, cursor, body, parentCtx)` — for element `elements[cursor]`, build the
  per-element ctx (§5), push a `Frame.Ring(body, 0, elementCtx)`, advance `cursor`; when exhausted,
  pop and resume the parent.

A `delay` no longer returns-and-parks-the-tail; it parks **the current frame stack** (the continuation)
and `SpellScheduler.schedule` resumes by re-driving that stack. Only `break` (`Expr.Skip(abort=true)` →
`AbortCast`) is stack-level: it clears the whole deque (today's behaviour, generalised). `continue` stays
*local* (abandons just the current effect) and never touches the frame stack — see §4b.

This subsumes `Step.Stagger`: **stagger = `for_each` with a per-element period** (`period > 0` parks
`period` ticks between elements; `period == 0`/absent fires the whole loop in one tick — the instant
AoE). The per-tick throughput/drift/overdraw metering in `fireTick` is unchanged: a no-period loop dumps
all elements into one `TickUnit` burst (can't dodge the μ/tick cap); a periodic loop fires each element
as its own separately-metered tick over the period (genuinely gentler), exactly as stagger does now.

## 4a. Continuation-VM spec (phase 2b, concrete)

> **§4c below is the resolved, implement-against spec.** §4a/§4b are the original sketch; where §4c
> differs (accumulator/span ownership, the interruption mechanism, nesting `currentTarget`, `Stagger`),
> §4c wins.

Phase 2a already does the *periodic* case (one body per `period`) by reusing the `scheduleStaggerTail`
parking pattern — no general VM needed. Phase 2b is only for a `delay`/`timer` sitting **between body
steps** (and nested loops), which genuinely needs the frame stack. Spec:

**Design principle — one ring executor.** A `CompiledSigil.steps` (root ring) and a `Step.ForEach.body`
are the same type (`List<Step>`); the root is that ring run *once* in the cast ctx, a loop body is the
*same* ring run *once per element* in a per-element ctx. So the VM has a **single routine that executes
a `List<Step>`** — and `for_each` is just the frame that re-invokes it per element. This deletes the
current triplication (`runStepsFrom` for the root, the synchronous for_each branch, and 2a's
`fireForEachElement` all walk a step list) and makes **nested loops fall out for free** (a body ring may
contain a `Step.ForEach` → another loop → another body ring, no depth handling). The split:
- **shared (the ring executor):** the step walk + tick accumulation + delay-parking.
- **loop-specific (the `Frame.Loop`):** per-element ctx (`currentTarget` + fresh `loopCache`), the
  iteration count, the `period` parking, and the `break`/`continue` unwind target.
- **whole-cast (stays on the shared ctx):** `bindings`, `loopLocal`, `meter`, `listBudget`,
  `interrupt` — every ring's ctx is a `copy()` sharing those holders; only `currentTarget`/`loopCache`
  differ per body-ring.

**State.** Replace `runFrom(sigil, start, ctx)` with a driver over an explicit `ArrayDeque<Frame>`
(the continuation) plus a single `tick: MutableList<TickUnit>` accumulator threaded through:
- `Frame.Ring(steps, index, ctx)` — a cursor into a step list. The root *and* every loop-body instance
  are `Frame.Ring`s — one code path.
- `Frame.Loop(elements, cursor, body, parentCtx, period)` — the only frame that knows about iteration;
  it spawns a `Frame.Ring(body, 0, elemCtx)` per element.

**Driver loop.** Pop/peek the top frame and advance it:
- `Ring`: handle `steps[index]`, `index++`. `Effect`/`Hold` → append to `tick` (unchanged). `Delay` →
  `fireTick(tick); tick.clear()`; `schedule(period){ drive() }`; **return** (the deque *is* the saved
  continuation). `ForEach` → push a `Frame.Loop`. `Stagger` → either keep the legacy path or lower
  to a `Frame.Loop` with a period.
- `Loop`: if `cursor < elements.size`, build the per-element ctx (§5), push `Frame.Ring(body, 0,
  elemCtx)`, `cursor++`, and if `period > 0` after the *first* element `fireTick; tick.clear();
  schedule(period)` then return (periodic parking — the 2a behaviour, now expressed as a frame). If
  exhausted, pop.
- Empty deque → `fireTick(tick)`; signal completion.

**Tick boundary.** A tick is the run of appended units between two parks (a `Delay`, or a periodic
`ForEach` step). `fireTick` fires at every park and at the end — identical metering to today.

**`break`/`continue`.** Only `break` is stack-level — see §4b for why `continue` must stay local.

**Interruption.** Each park-resume is a sample point — call `rollInterruption` in the resumed `drive()`
exactly where `resumeAfterPark`/`scheduleStaggerTail` do now.

**Migration & risk.** This *replaces* `runStepsFrom`/`resumeAfterPark`/`scheduleStaggerTail`/the 2a
`scheduleForEachTail` with one driver. The proofs it must preserve (stagger timing, timer windowing,
interruption ladder) are **in-game only** — so land the driver behind the flat path (feature-flag or a
parallel entry) and re-run `/lethe staggertest|gambittest|foreachtest` + a manual timer/interruption
cast before deleting the flat path. Lift `ForEachBodyTimeSpread` (allow `timer` in a body) only once the
driver is in.

## 4b. Refinements: control-flow scope + per-tick performance

**`continue` stays local — it does not unwind frames.** `continue` (`Expr.Skip(abort=false)`) keeps its
current meaning: *abandon the current effect*, not "skip the iteration." It is caught exactly where it
is today — in `planEffect` (a `continue` while resolving a target → the effect contributes no targets)
and inside `fireTick` per target (a `continue` in a magnitude drops that one target). The ring just
proceeds to the next step; the deque is untouched. This preserves existing semantics (a root-level
`effectB(if(c, m, continue))` must still let `effectC` run, so "skip the rest of the ring" would be
wrong) and is correct in a loop body (one element's gated effect is dropped, siblings unaffected) —
including the barrier, whose one-effect body makes "drop the effect" ≡ "skip the entity". Only `break`
(`AbortCast`) is stack-level: it propagates to the driver's single top-level catch → clear the deque +
`SpellScheduler.cancel` (one catch point, replacing `runFrom`'s and both `scheduleTail`s').

**Per-element allocation only when there is per-element state.** The per-element
`ctx.copy(currentTarget, loopCache)` from 1a/1b is *not* needed for `currentTarget`: `planEffect` already
captures each resolved target `e` and re-binds `ctx.currentTarget = e` inside its own fire closure, so a
deferred magnitude reads the right element with a shared ctx. The *only* reason to copy is to isolate
the per-element `loopCache` (loop-local reuse). So the driver branches on `loopLocal`:
- `loopLocal.isEmpty()` — the common case (plain AoE; a gated barrier with no shared `let`): set
  `ctx.currentTarget = el` **in place** while planning each element. **No copy, no map** — zero
  per-element allocation.
- `loopLocal.isNotEmpty()` — per-element `copy()` with a fresh `loopCache`; or, as a further win, key
  *one* shared loop cache by `(BindingId, element)` (sound for single-level `each`, since inside a loop
  the element *is* `currentTarget`; revisit if nesting lands). Avoids the N copies + N maps.

So a 50-entity AoE every tick costs ≈ the entity query + the effect closures, with no loop bookkeeping
garbage.

**Span travels with the open tick.** The accumulator is `(units, span)`, `span` defaulting to 1. A
normal `Delay` flushes the prior units at span 1, then waits. A *periodic* `Frame.Loop` opens each
element's body ring with `span = period` and parks after it, so that element's body fires as one tick at
`cost/period` μ/tick — identical metering to today's stagger. Parks delimit elements, so a periodic
element's units are the only ones in their tick and the span is unambiguous.

**The real per-tick cost is the world query, not the VM.** For "many tablets casting every tick," an
`area`/barrier spell's dominant cost is the `getEntitiesOfClass` AABB scan plus the per-target effect
application — both inherent to the spell. VM overhead (an `ArrayDeque` + a couple of `Frame`s per cast)
is small beside that, and the stackless `SkipEffect`/`AbortCast` (`RuntimeException(null,null,false,
false)`) keep gating cheap. Levers, in priority order: (1) the altar's **centralized core tick +
`subsystem()` cache** (pending 4c) should batch/share entity scans across the tablets on a channel
rather than each scanning independently; (2) the `loopLocal`-gated allocation above; (3) only then
consider pooling the deque or replacing the two-lambda `TargetFire` with a small struct. Profile before
(3).

**Re-cast-while-parked.** A *synchronous* spell (no delay/period) parks nothing, so a tablet can
re-cast every tick safely. A spell that parks holds a continuation per cast; a tablet re-firing every
tick would pile up overlapping continuations. The tablet/altar layer (4c) should gate re-fire on
"previous cast fully drained" (or restrict per-tick tablets to synchronous spells) — a scheduling-layer
call, but the VM already exposes the predicate (`SpellScheduler.pending.any { it.ctx === ctx }`, as in
`signalIfIdle`).

## 4c. Phase 2b — resolved implementation spec

This section resolves the points §4a/§4b left open and is the spec to build against. Grounded in the
real signatures: `fireTick(units, span, ctx)`, `planEffect`, `SpellScheduler.schedule(ctx, ticks){…}`,
`SpellContext.copy(currentTarget=, loopCache=)`, `rollInterruption(ctx, elapsed)`.

### Frames

```kotlin
private sealed interface Frame {
  // A cursor into a step list. The root cast AND every loop-body instance are Rings — one code path.
  // [element] (loop bodies only) is re-asserted as ctx.currentTarget on every visit, so the innermost
  // `each` is correct after a park OR after a nested inner loop clobbered the shared ctx (null = root).
  class Ring(val steps: List<Step>, var index: Int, val ctx: SpellContext, val element: Entity?) : Frame
  // The only iteration-aware frame: spawns one body Ring per element; restores currentTarget on exit.
  class Loop(
      val elements: List<Entity>, var cursor: Int, val body: List<Step>,
      val ctx: SpellContext, val period: Long, val needsPerElementCtx: Boolean,
      val savedTarget: Entity?,  // ctx.currentTarget before the loop — restored when the Loop pops
  ) : Frame
  // A periodic element boundary: flush the open tick at span=period, then optionally park `period` ticks.
  class Gap(val period: Long, val park: Boolean) : Frame
}
```

The continuation is an `ArrayDeque<Frame>` (top = next to run). It is the **only** state captured across
a park (see below).

### Accumulator & span (resolved)

The open tick (`ArrayList<TickUnit>`) is **local to one `drive()` call**, not threaded across parks:
every park boundary flushes it (`fireTick(…); clear()`) before `schedule`, so each resumed `drive()`
starts with an empty tick. Hence the captured continuation is the **deque alone** — no `(units, span)`
travels with it (sharpens §4a/§4b). `span` is therefore not carried state; it is decided at the flush
site: a `Delay` park and the final empty-deque flush use `span = 1`; a `Gap` uses `span = period`. A
periodic element's body units are the only units open when its `Gap` flushes (the previous `Gap` / the
loop-entry flush cleared the tick), so the span is unambiguous.

### Driver

```
fun drive(cont: ArrayDeque<Frame>, ctx) {
  val tick = ArrayList<TickUnit>()
  try {
    while (cont.isNotEmpty()) when (val f = cont.last()) {
      is Ring -> { f.element?.let { f.ctx.currentTarget = it }; stepRing(f, cont, tick) }   // may RETURN on Delay
      is Loop -> stepLoop(f, cont, tick)
      is Gap  -> { fireTick(tick, f.period, ctx); tick.clear(); cont.removeLast()
                   if (f.park) { schedule(ctx, f.period) { resumeDrive(cont, ctx, f.period) }; return } }
    }
    fireTick(tick, 1, ctx)                       // deque drained → final burst
  } catch (_: AbortCast) { cont.clear(); SpellScheduler.cancel(ctx) }   // `break`: drop the continuation
}
```

`stepRing(f)` handles `f.steps[f.index]` then `f.index++` (mirrors today's `runStepsFrom` body):
- `Effect` → `tick += planEffect(effect, f.ctx)`; `Hold` → functional-cost unit + `forceValue`.
- `Delay` (with a step still after it) → `fireTick(tick,1,ctx); tick.clear();
  schedule(ctx, ticks){ resumeDrive(cont,ctx,ticks) }; return` (the deque *is* the saved tail). A
  trailing delay is a no-op, as today.
- `ForEach` → resolve `elements`/`period` (catch `SkipEffect` → empty/0). If `period>0 &&
  elements.size>1`: **flush the open tick at span 1** (close the prior instant steps, as 2a does) then
  push `Loop(period=…)`; else push `Loop(period=0)`. `f.index` is already advanced, so the suspended
  Ring resumes after the loop when the `Loop` pops.
- `Stagger` → see the Stagger note.
- past the last step → `cont.removeLast()` (pop; control returns to the parent Loop, or drains the deque).

`stepLoop(f)`:
- `cursor == elements.size` → `f.ctx.currentTarget = f.savedTarget`; `cont.removeLast()`.
- else `el = elements[cursor]`, `last = cursor == size-1`, `cursor++`:
  - body ctx: `needsPerElementCtx ? f.ctx.copy(currentTarget=el, loopCache=mutableMapOf())` (then
    `Ring.element = null` — the copy already carries it) `: f.ctx` (then `Ring.element = el`, re-asserted
    per visit). The `copy()` (with a fresh `loopCache`) happens **once per element**, not per visit.
  - `if (period>0)` push `Gap(period, park = !last)` first, then `Ring(body,0,bodyCtx,element)` on top
    (so the Ring runs, then its trailing `Gap` flushes/parks). Else (sync) push only the `Ring`.

`resumeDrive(cont, ctx, gap)` = sample interruption (below), then `drive(cont, ctx)`.

### Mid-body delay & nesting (fall out)

A body `delay` parks its own body `Ring` mid-list; on resume the **same** `Ring` (same `bodyCtx`, so the
per-element `loopCache` survives the gap — §5) continues. Elements run **sequentially** (the `Loop`
advances only after a body `Ring` pops), but tick boundaries are time-based: element *i*'s post-delay
steps and element *i+1*'s pre-delay steps that land on the same server tick share one metered burst
(can't dodge the μ/tick cap — correct). Nested loops need no depth handling: a body step that is itself
a `Step.ForEach` pushes another `Loop`. `each` names the **innermost** element (decision 3): the in-place
`Ring.element` re-assert restores the right `currentTarget` after an inner loop clobbers the shared ctx,
and each `Loop` restores `savedTarget` on pop, so an outer-body `each` after an inner loop is correct.
(Per-element `loopLocal` reuse + nesting uses `copy()` ctxs, which never alias — naturally correct.)

### Allocation

One `Frame.Ring` per element (vs. opt-(a)'s zero-alloc in-place loop), plus the deque. The expensive
part — the `copy()` + `loopCache` map — is still gated by `needsPerElementCtx` (in-place otherwise). The
body's per-effect functional cost reads the **compile-time precomputed field** (`docs/cast-performance.md`
§L1), so a loop body costs no expr re-walk per element. Per §4b(4) / the perf doc the
`getEntitiesOfClass` AABB scan dominates the per-tick budget, not the interpreter; pool the deque /
`Ring`s (L5) only if profiling says so. The flat synchronous path may stay as a fast lane during
transition, but the §4a goal is one driver.

### break / continue

- `continue` (`SkipEffect`): unchanged, stays **local** — caught in `planEffect` (target resolution)
  and in `fireTick` (per-target magnitude); it never reaches the driver. §4b's correction holds.
- `break` (`AbortCast`): the single `catch` in `drive()` clears the deque + `SpellScheduler.cancel(ctx)`.
  Because `drive()` runs both the initial cast and every resumed segment, that one catch replaces
  `runFrom`'s and both `scheduleTail`s'.

### Interruption (resolved — replaces `Drift.scaled` + sigil swap)

The flat path swaps in `Drift.scaled(sigil, factor)` for the remaining steps; a deque of frames over
different step lists can't swap one sigil. Replace it with a **cumulative whole-cast magnitude scale**:
- add `var castScale: Double = 1.0` to `SpellContext` (a whole-cast value; `copy()` carries it, like
  `cache`/`listBudget`).
- `resumeDrive` samples `rollInterruption(ctx, gap)` (exactly where `resumeAfterPark`/`scheduleStaggerTail`
  do now): `NONE` → continue; `DRIFT` → `ctx.castScale *= r.magnitudeFactor`; `DEBUFF` → same `*=` +
  `applyInterruptDebuff(ctx)`; `TERMINATE` → `cont.clear(); return` (drop the rest, fire nothing).
- fold `castScale` into **both** cost and magnitude (so a fizzled cast is cheaper *and* weaker, exactly
  as `Drift.scaled` did — it wrapped the NUMBER arg, which `manaPerTarget` reads):
  - cost: `glyph.mana.eval(magnitude * ctx.castScale)` on the NUMBER-magnitude path (the
    `add_entity_velocity` VEC3-length path stays unscaled, mirroring `scaleEffect`'s NUMBER-only rule).
  - apply: `Drift.scaleEffect(effect, perTickFactor * ctx.castScale)`.
- Multiplicative across successive interrupted parks — same compounding the flat path gets by re-scaling
  an already-scaled sigil through successive `resumeAfterPark`s. `Drift.scaled` then has no caller and is
  deleted with the flat path. (Asymmetry to keep in mind: per-tick φ-drift is **cost-neutral** — apply
  only; the interruption `castScale` touches cost too. That is the existing behaviour, preserved.)

### Stagger

Phase 2b keeps `Step.Stagger` on a thin `Frame.Stagger(elements: List<TargetFire>, cursor, period)` — a
`Gap`-parked periodic frame over a *pre-resolved* `TargetFire` list, whose tail re-enters `drive(cont)`
instead of `resumeAfterPark(sigil, idx)`. It is **not** lowered to `Frame.Loop` yet: `Stagger` also
covers `LIST_VEC3` (cube), which the entity-only `Loop` can't iterate until `each_pos` (§6) lands. Phase
3 deletes `Frame.Stagger` once `Stagger`→`for_each` lowering + position loops exist.

### Engagement, migration & proofs

- `execute` seeds the deque: `drive(ArrayDeque(listOf(Ring(sigil.steps, 0, ctx, null))), ctx)`.
- Land **behind the flat path**: a `LetheTunables` flag (or a parallel `executeVm`) routes to the VM;
  default flat until the proofs re-green. Then lift `CompileError.ForEachBodyTimeSpread` (allow `delay` /
  nested `for_each` in a body) and delete `runStepsFrom`, `resumeAfterPark`, `scheduleStaggerTail`,
  `scheduleForEachTail`, `fireForEachElement`, and `Drift.scaled`.
- Proofs are in-game (no MC in JUnit): re-run `/lethe staggertest|gambittest|foreachtest`, then manual
  casts of (i) a `timer` between two root effects, (ii) a `delay` **inside** a `for_each` body, (iii) a
  nested `for_each`, (iv) the interruption ladder under sustained damage (DRIFT/DEBUFF/TERMINATE).
  A headless `/lethe vmtest` (drive the deque over a stub `fireTick` asserting tick/span/order) is worth
  adding — the driver's step-walk is MC-free if `fireTick` is injectable.

## 5. Per-element value reuse (the core fix)

The trap: cost/apply closures run *later* in `fireTick`, so a per-element local can't live in a shared
mutable map that's cleared each iteration — by fire time it holds the *last* element's values (the same
trap `currentTarget` only escapes by re-setting itself inside each closure).

Fix that falls out of the existing `copy()` design: **each iteration gets its own `SpellContext`** —
`parentCtx.copy(currentTarget = el, loopCache = freshMap())`. `copy()` already shares the holders we
*want* shared (`cache`, `listBudget`, `meter`, `interrupt`, `onComplete`), so throughput, list budget
and metering stay coherent across the whole loop/cast; only `currentTarget` and a fresh `loopCache` are
private to the element. The body's effects plan against that ctx, the closures capture it, and
loop-local `let`s memoize in *that element's* `loopCache` — **computed once per element by
construction**, no entity-keying. (This is the *correctness* model; for the per-tick **performance**
optimization — skip the copy entirely when `loopLocal` is empty, since `currentTarget` is already
re-bound by each fire closure — see §4b.)

IR/compiler:

- `Step.ForEach(source: Expr /* LIST_ENTITY | LIST_VEC3 */, period: Expr? , body: List<Step>)`.
- Loop-local bindings (`let`) compile like gambits but into a **loop-local** binding namespace; the
  `gambit()` helper picks `loopCache` vs whole-cast `cache` by the binding's scope. The compiler
  **partitions** bindings: any binding whose subtree (transitively) reads `each` is loop-local; the
  rest stay whole-cast.
- Compile rule that closes the bug regardless: **a whole-cast gambit may not reference `each`** —
  `each`-dependent reuse is expressible *only* as a `for_each` loop-local. (Within a single body effect,
  `each` used directly is still fine; it's the memoised-sharing path we forbid outside a loop.)
- The per-element ctx (with its `loopCache`) is captured by the parked continuation, so it survives a
  `delay` inside the body for free.

Barrier example becomes one loop:
`for_each(area(r)) { let v = get_entity_velocity(each); if (incoming(v)) add_entity_velocity(each, mul(M, v)) }`
— `v` computed once per entity, shared by the gate and the reflection.

## 6. Scope & nesting semantics (v1)

- `each` = innermost loop element. **RESOLVED (2026-06-24): one surface `each` glyph, typed by the
  enclosing loop's source** — `LIST_ENTITY` source ⇒ `each : ENTITY`, `LIST_VEC3` source ⇒ `each :
  VEC3`. The editor shows one `each` leaf; the compiler infers its type from the (single) source and
  errors if it lands in a slot of the wrong type. Lowering splits by inferred type: entity-each stays
  `Expr.Targets(EACH)` (reads `ctx.currentTarget`); pos-each lowers to a new `Expr.EachPos` (VEC3,
  reads a new `ctx.currentPos: Vec3?`). The IR has two each-forms regardless (typed `Expr` is the
  pattern); "one glyph" is the surface/editor convenience. Runtime: `Frame.Loop` carries a sealed
  `LoopSource { Entities(List<Entity>) | Positions(List<Vec3>) }`; the body Ring binds `currentTarget`
  (entities) or `currentPos` (positions). `loopLocal`/`needsPerElementCtx` work unchanged for both.
  This lets `for_each(cube(a,b)) { effect_break_block(each); effect_bonemeal(each) }` iterate positions
  and **deletes `Step.Stagger` + `Frame.Stagger` entirely** (phase 3) — position loops are also the
  *cheaper* iteration (no AABB scan, no `MagicResist` except `break_block`; `currentPos` is a value).
  See `docs/cast-performance.md` §4.
- A `for_each` inside a `for_each` is *allowed by the runtime* (frame stack handles it) but inner `each`
  shadows outer with no way to name the outer element. v1: **allow but document the shadowing**; revisit
  named loop vars before encouraging nested loops.
- `source` list cardinality is still bounded by `ctx.listBudget` (the whole-cast element ceiling).

## 7. Metrics

`SpellMetrics` stays a pure throughput model. `for_each` cost = body cost × element count; element count
is runtime-unknown (like `area` today), so the editor HUD prices the **body once** and annotates
"× targets at runtime". Runtime cost is naturally body×elements because every iteration's effects flow
into the tick(s).

## 8. Editor

A `for_each` node is a new node form with two regions: a **source slot** (a `LIST_ENTITY`/`LIST_VEC3`
expr — `area`, `cube`, …) and a **body region** holding an ordered sub-tree of effects (structurally
like the root inner ring, but loop-scoped), plus an optional **period** slot. `each` is a placeable
leaf valid only inside a body. This is the largest UI lift; spec it in `docs/spell-editor.md` once the
IR/runtime land. Lower via `EditorSerializer`/`EditorReconstructor` to `Step.ForEach`.

## 9. Migration (full rewrite)

- Existing spells/tests that use `effect(area(...))` lower to `for_each(area(...)) { effect(each) }` —
  provide a compiler shim or migrate fixtures (`EditorFixtures`, `SigilCompilerTest`,
  `SpellMetrics`/stagger tests).
- `Step.Stagger` folds into `Step.ForEach` with a period; keep `Stagger` as a parse alias during
  transition or rewrite the staggertest proof against `for_each`.
- `ctx.currentTarget` stays (now set by `Frame.ForEach` per element instead of `planEffect`).

## 10. Phasing

- **1a — foundation (DONE 2026-06-23).** `Step.ForEach(source, body)`, the `for_each` glyph
  (`GlyphRegistry.FOR_EACH`, form `026ae`), `compileForEach` (special-cased in `compileSpell` like
  `stagger`), and a **synchronous** runtime branch in `SigilRuntime.runStepsFrom` — resolve the
  `LIST_ENTITY` source once, plan the body for each element into the current tick via a per-element
  `ctx.copy(currentTarget = el)`. Forbids `each` inside a whole-cast gambit (`GambitReferencesEach`,
  via `containsEach`), closing the latent bug. Body is **effects only** for now: `timer`/`stagger`/
  nested `for_each` in a body badge `ForEachBodyTimeSpread`. `Drift.scaled`, `CompiledSigil.effects`/
  `describe`, and `SpellMetrics` (via `.effects`) all handle the new step. JUnit: `SigilCompilerTest
  .ForEach` (8 cases). Runtime correctness is in-game (needs a live world), like `staggertest`.
  *Not yet:* loop-local `let` reuse (1b) and time-spreading inside the body (phase 2).
- **1b — loop-local reuse (DONE 2026-06-23).** `CompiledSigil.loopLocal: Set<BindingId>` +
  `SpellContext.loopCache`/`loopLocal`. The compiler classifies a binding **loop-local** if it reads
  `each` directly or transitively via another loop-local binding (`loopLocalBindings`/`exprReadsEach`,
  a memoized DFS over the binding graph — cycles already rejected). The blanket `each`-in-gambit ban is
  replaced by an **outside-reference** check: `outsideExprs` collects every expr that runs outside
  per-element context (all step exprs *except* a for_each body — a for_each's `source` counts as
  outside, evaluated at loop entry), and a loop-local binding referenced from there still badges
  `GambitReferencesEach`. Runtime: `gambit()` resolves a loop-local id on `loopCache` (else the
  whole-cast `cache`); the for_each branch gives each element `ctx.copy(currentTarget = el, loopCache =
  fresh)`, so an `each`-dependent value is computed **once per element** and shared by the body's
  effects (their fire closures capture that element's ctx). `no_effect` is now a valid body step
  (`Step.Hold`) — the clean home for a `let` anchor. `SpellCaster` threads `loopLocal` onto the run
  context. JUnit: `loopLocalReuseInsideBodyAllowed`, `loopLocalIsTransitive`,
  `eachInGambitOutsideLoopRejected`.
- **2a — periodic for_each / body-level stagger (DONE 2026-06-23).** `Step.ForEach.period: Expr?`
  (optional NUMBER). Surface form `(for_each <list> [<period>] <effect>…)` — `compileForEach`
  classifies the value children by type (the `LIST_ENTITY` is the list, a `NUMBER` is the period;
  order-free, ≤1 period). Runtime: `period > 0` and `>1` element fires one element's **whole body** per
  `period` ticks and parks the rest — `fireForEachElement` + `scheduleForEachTail`, the exact shape of
  `staggerElements`/`scheduleStaggerTail` but for a multi-effect body (each element its own metered
  tick over the period; each period an interruption sample; blocks later steps until drained). `period
  ≤ 0`/single element keeps the synchronous expansion. This subsumes `Stagger`'s use case for **entity**
  lists; `period` is added to `outsideExprs` (evaluated at loop entry). JUnit: `periodLifts`,
  `noPeriodIsNull`, `twoPeriodsErrors`. Runtime tail verified in-game via `/lethe foreachtest` (the
  loop-local-per-element proof) — full periodic timing rides on `SpellScheduler` (live ticks).
- **(a) static tagging (DONE 2026-06-23).** `Step.ForEach.needsPerElementCtx` (default conservatively
  `true`) — a compile-time tag set by `SigilCompiler.tagForEach` (does the body reference a binding in
  `loopLocal`?). The runtime branches on it: `false` (plain AoE — the common case) iterates **in place**
  (`currentTarget` set per element, restored after) with **no per-element ctx copy or map**; `true`
  copies per element as before. `planForEachBody` is the shared body planner for the synchronous and
  periodic paths. This is the §4b "everything spell-invariant moves to compile time" increment, landed
  ahead of the VM (the `Frame.Loop` consumes the same tag). JUnit: `plainLoopNeedsNoPerElementCtx`,
  `loopLocalBodyNeedsPerElementCtx`.
- **2b — continuation VM (TODO, the hard half).** A `delay`/`timer` *between* body steps (arbitrary
  mid-body time-spreading) + nested for_each still need the frame-stack continuation. **Resolved spec:
  §4c** (Frame.Ring/Loop/Gap, deque-only continuation, span-at-flush, `ctx.castScale` replacing
  `Drift.scaled`, thin `Frame.Stagger`). Land it behind the flat path; re-green stagger/timer/
  interruption proofs in-game.
- **3 — unify/migrate**: lists iterable *only* via `for_each`; migrate fixtures/tests (§9).
- **4 — editor**: `for_each` node form (source region + body region) + `each` leaf; serializer/
  reconstructor; HUD pricing.

**Risk:** phase 2 is a runtime rearchitecture (scheduler, metrics interaction, every existing
spell/test). Land it behind the existing flat path before deleting it; keep each phase build+JUnit
green.
