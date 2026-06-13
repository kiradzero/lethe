# Gambit — value reuse across branches

**Status: implemented & verified** (`/lethe gambittest`). This file keeps the original design
rationale below; the **As built** section at the top is authoritative for the current code.

## As built

Reuse a computed value across the tree without duplicating its subtree.

- **IR / runtime** — Option A in-tree DAG spine: `SigilNode.label: Int?`. A *source* node carries
  label N; a `lethe:gambit` leaf carries the N it reads. Both lower to one shared `Expr.Gambit(id,
  type)`; `CompiledSigil.bindings: Map<BindingId, Expr>` holds the shared sub-exprs. Runtime memoizes
  per cast: `SpellContext.cache.getOrPut(id){ eval(binding) }` — the cache rides `ctx` through
  `SpellScheduler`, so a gambit survives `timer` delays (returns the pre-delay snapshot). ξ/μ count
  **per-reference** (inline each use; no count-once, else abstraction could cheat drift).
- **Glyphs** — `no_effect` (TECHNICAL EFFECT, one `ValueType.ANY` ⊤ input → `Step.Hold(value)`):
  evaluates a value on the unconditional main path and does nothing, the canonical source anchor.
  `length` (vec3→NUMBER, `Expr.Length`). `gambit` (returns ANY = editor metadata; real type from the
  bound source).
- **Compiler** — `collectGambits` pre-pass indexes sources + flags in-branch (`if_else` arg0=cond is
  *not* a branch, args 1/2 are). `assignExecOrder` then stamps a **pre-order execution index** per node
  (step order; within a step target before args — design point 4) into `Diag.execOrder`. `resolveLabel`
  compiles each binding once (memoized), `inProgress` flag = cycle detection. Six guards, each badged on
  its element: **`GambitUnbound`** (no source) + `GambitDangling` (label with no source) +
  **`GambitForwardReference`** (leaf reached at/before its source in exec order — would compute early,
  breaking snapshot timing) on the gambit leaf; `GambitSourceInBranch` + `GambitDuplicate` on the source.
  **Source-not-in-branch** makes every source unconditionally evaluated (no untaken-branch sentinels);
  **source-before-reference** (the forward-ref guard) makes the source's tree position the snapshot
  moment — the deferred "snapshot-intent" rule from the original design, now enforced. NOTE: the editor
  does **not** restrict binding (`canBindTo` is order-agnostic) — live effect drag-reorder means a link's
  legality changes per reorder, so it's bind-freely + compiler-flags-in-overlay, not a bind-time gate.
- **Editor model** — `GambitNode : Node("gambit")` leaf with `var source: Node?` (bound by `===`).
  `RootNode.canBindTo(gambit, candidate)` = `producesValue` + not-self + `reachableUnconditionally`
  (never crosses an `if_else` branch slot). Serializer (`EditorSerializer`) assigns stable labels via a
  `collectGambitSources` pre-walk, stamps the source's `SigilNode.label`, emits the gambit leaf; an
  **unbound** gambit emits a label-less `gambit` leaf → `GambitUnbound` (NOT a HOLE — the ErrorOverlay
  filters `MissingValue`, and a filled slot has no ghost, so the badge would be invisible).
- **Delete/detach = mark dangling** (not cascade): a deleted source is just no longer reachable, so the
  compiler's `GambitDangling` surfaces on the gambit; reversible.
- **Editor UX** — modal **wiring**: draw a `gambit` into a value slot → it lands unbound and aims a live
  tracer at the cursor (coloured by `canBindTo`); LMB binds a legal source, RMB/ESC cancel, double-click
  re-arms. **Link display = hover only**, as a **particle flow** (`GambitFlow`) source→gambit: hover a
  source streams to all its gambits, hover a gambit streams its own; glowing nested-hex particles with
  per-particle jitter, spacing ∝ link length so density is uniform; on blur, in-flight particles drain.
  RMB on a gambit glyph: linked → unlink, unlinked → delete. Draft persists the binding (structural
  path) + collapse state.
- **Routing was tried and abandoned.** Persistent wires through the dense radial field never read clean
  (arc-on-ring loops → single outer arc → polar-grid A* + string-pull). The fix was to stop drawing
  persistent wires at all and show links only on hover (particles, above everything). Don't resurrect
  the router (`GambitRouter` deleted).

---

# Original design (rationale)

(The sections below are the pre-implementation design; kept for the *why*. Where they describe wires/
routing/animations, the **As built** section above supersedes them — links are hover-gated particles.)

## Problem

The tree editor has no native way to reuse a computed value across multiple branches.
Duplicating subtrees (e.g. `get_ray_block`) is unacceptable — it recomputes, can diverge,
and bloats the mandala.

## Spec: the Gambit node (as proposed)

A **Gambit** is a reference to the result of a specific value node, computed earlier in
execution order. The source is bound explicitly (the user connects the gambit to the
target node).

- **Execution model:** the cast context carries a memo cache. The bound value is computed
  once per cast and reused by every gambit referencing it — no re-evaluation of the subtree.
- **Ordering:** execution order = branch order in the tree (first branch runs first). A
  gambit's source must live in an **earlier-executed branch** than the gambit. The UI must
  highlight the "first" branch so the order is legible.
- **Visualisation:** gambit connections route through ring gaps, never crossing ring bodies.
  - same nesting level → an arc along the ring.
  - different levels → arc to nearest gap → radial segment between rings → arc to target.
  - gaps are "gates" where tree edges already pass through; multiple gambits at one level
    share a single radial corridor, diverging only on the final arc (anti-tangle).
- **Named subroutines** (extract repeated subtrees into reusable named functions) = a
  separate, later system. This is the cross-spell / Spellbook layer, out of scope here.

## What the current code forces (grounded findings)

Read `SigilRuntime`, `Expr`, `CompiledSigil`, `SpellContext`, `EditorModel`.

1. **Evaluation is fully lazy; `Expr` has no node identity.** `evalNumber/evalVec3/
   evalEntities` recurse on demand; `Expr` is a structural tree of `data class`es with no
   id. A node is evaluated only if demanded. So "the source, on first evaluation, stores
   its result" has a hole: if a node's value is consumed **only** by gambits (not used in
   its own branch), it is never demanded and the cache stays empty.

2. **Reframe that closes the hole — Gambit = shared sub-expression (tree → DAG) +
   per-cast memoization.** Both the "home" use and every gambit lower to the *same*
   reference, so there is no privileged source location; it is one shared subtree with
   multiple parents. Sketch:

   ```kotlin
   data class CompiledSigil(
       val steps: List<Step>, val conditions: List<CompiledCondition>,
       val bindings: Map<BindingId, Expr>,   // the shared subtrees
   )
   data class Expr.Gambit(val id: BindingId, override val type: ValueType) : Expr()
   // runtime: ctx.cache.getOrPut(id) { eval(bindings[id]) }
   ```

   With memoization, **correctness no longer depends on evaluation order** — whoever
   touches the binding first computes it; the rest reuse. The "earlier branch" rule stops
   being a correctness requirement and becomes a **snapshot-intent** guarantee (capture the
   value *when branch 1 runs*, e.g. the block you were looking at then). Still worth
   enforcing in the validator; still gives acyclicity for free.

3. **The memo cache survives delays for free.** `SpellScheduler.schedule(ctx, …){ runFrom(
   sigil, next, ctx) }` captures `ctx`. Put the cache on `SpellContext` (today an immutable
   2-field record — add `val cache: MutableMap<BindingId, Any> = mutableMapOf()`) and
   gambits work across `timer` glyphs, returning the pre-delay snapshot. Almost certainly
   desired, and zero extra work.

4. **A total execution order already exists, implicitly.** Effects run in `steps` order;
   within an effect, `applyStep` evaluates `target` before `args`. Walk steps →
   target → args depth-first to assign each value node an execution index at compile time;
   the earlier-branch check is an index comparison. It lives in the executor today, not
   declared — the compiler will need to materialise it.

5. **Source must be a value node.** Effects produce no value — only `Read` / `RayBlock` /
   `Targets` / arith / number can be sources. UI restricts bind targets to those. Bonus: an
   `area` `Targets` source, memoized, is the **same entity set** reused across effects and
   across timers even as they move or die — a strong feature.

## Resolved decisions (2026-06-06)

- **Skipped-source-branch → eliminated by restriction, not by sentinels.** A gambit source
  may **not** live inside any conditional branch. The precise invariant: walking parents from
  the source to the root, you never cross a `then`/`else` branch slot (transitive — a source
  nested inside an `if_else` that is itself inside another branch is also rejected). The
  `if_else` node's own *result* is a legal source only when that `if_else` sits on the
  unconditional path. Consequence: **every gambit source is unconditionally evaluated**, so the
  untaken-branch case ceases to exist and old option (b) is dropped. Runtime is plain per-cast
  memoization (`ctx.cache.getOrPut(id){ eval(binding) }`) — no live-binding set, no sentinels.
  - Tradeoff accepted: **same-branch** reuse (source and gambit both inside one `then`) is also
    forbidden, even though it is safe, to keep the rule a single ancestor-chain predicate
    instead of a dominator analysis. Revisit later if needed.
  - **"no effect" glyph** = the canonical source anchor: an EFFECT (inner-ring `Step`) that
    takes one value input, evaluates it, and does nothing. It forces a value onto the
    unconditional main path (satisfying the rule + giving a definite snapshot point) when no
    real main-path effect would otherwise host it. Its own arg value node is the gambit source.
- **ξ accounting → per-reference.** Each gambit reference contributes to `Σdepth` as if the
  subtree were inlined; no DAG special-casing in `SpellMetrics`. Rationale: count-once would let
  abstraction *lower* drift (wrap any expensive subtree in a gambit to cheat the drift gate) —
  exploitable. Per-reference keeps balance honest and matches the existing tree-walk untouched.

Related glyph (independent of Gambit, queued alongside): **`length`** — vec3 → NUMBER, for
distance comparisons (already pending in ROADMAP).

## Other constraints

- **Identity bridge.** Editor `Node` uses reference identity (`===`, see `detach`); no id
  field. The binding needs a stable id surviving editor → serializer → `Expr`. Reuse/extend
  the per-node-error identity bridge; the serializer assigns `BindingId`s to shared nodes.
- **Validation (EditorValidator, existing per-element error overlay).** primary check =
  **source-not-in-a-branch** (walk the source's ancestor chain; reject if any link is a
  `ConditionNode` `then`/`else` slot); dangling gambit (source deleted); type mismatch vs
  consumer slot; cycle (gambit referencing its own subtree).
- **`detach`/delete semantics.** Deleting a source that has live gambits → cascade-delete
  the gambits, or mark them dangling (validator error). Pick one.
- **Layout vs "gaps in the model."** `EditorLayout` eases toward `SpellLayout` every tick
  (adaptive radii, manual rotation) — geometry is live, not static. Define a gap as the
  *angular slot a child occupies* (model order = stable topology) resolved to a live angle
  per frame. Route topology (which gap, which shared corridor) is deterministic and
  model-derived; coordinates recompute per frame. The route is more zappy `arcPts` /
  `drawLineSeq` in `EditorRenderer`'s wire pass; hue by the source's return type
  (`TypePalette`), distinct dash so it reads as a reference, not a structural child.

## Proposed subtask breakdown (build 1–2 first, prove headlessly)

1. **IR + runtime core** — `Expr.Gambit`, `CompiledSigil.bindings`, memo cache on
   `SpellContext`, memoized eval. Prove via a `/lethe …test` console proof before any UI.
2. **Compiler** — assign `BindingId`s, build the binding table, compute execution-order
   indices, enforce earlier-branch + acyclicity, type-check refs.
3. **Editor model** — a `GambitRef` fillable into a `Slot`, bound to a source `Node`;
   delete/detach semantics.
4. **Validation** — the four checks above via the existing error overlay.
5. **Rendering** — gambit routes (arc–radial–arc through model gaps, shared corridor),
   type-hued, distinct from structural wires.
</content>
</invoke>
