# Gambit — value reuse across branches (design)

**Status:** design, not implemented. **Blocked on:** `if` branching (Type-2 conditional
nodes / `if_*` forms) — see ROADMAP "Pending". Revisit Gambit once branching lands; the
two interact (a gambit whose source sits in an untaken branch is the central semantic
question, below).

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

## Open decisions (must resolve before coding)

- **Skipped-source-branch (interacts with `if`).** If the source's home branch is
  condition-gated and *not taken*, but a gambit still demands the binding, memoization
  computes it *at gambit time*, silently breaking "snapshot at source time".
  - (a) compute on demand — simple, but the snapshot guarantee leaks.
  - (b) only pre-evaluate bindings whose home branch actually ran; a gambit to an un-run
    binding reads the type sentinel (`Vec3.ZERO` / `0` / empty set). More honest.
  - **Leaning (b).** This is exactly why Gambit waits on `if` — branching makes "untaken
    branch" a real, common state instead of an edge case.
- **ξ accounting.** Current ξ tree-walks `Σdepth`; a DAG node gets double-counted.
  - count-once → abstraction literally lowers complexity/drift (great mechanic, exploitable).
  - per-reference → safer balance, less interesting.
  - Gambit forces the choice because the walk must decide. Undecided.

## Other constraints

- **Identity bridge.** Editor `Node` uses reference identity (`===`, see `detach`); no id
  field. The binding needs a stable id surviving editor → serializer → `Expr`. Reuse/extend
  the per-node-error identity bridge; the serializer assigns `BindingId`s to shared nodes.
- **Validation (EditorValidator, existing per-element error overlay).** dangling gambit
  (source deleted); forward / same-branch reference; type mismatch vs consumer slot; cycles
  (only if ordering is relaxed).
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
