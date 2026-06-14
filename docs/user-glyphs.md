# Lethe — user glyphs (macros) — design

Status (2026-06-14): **in progress.** Done & in-game verified: subtask 1 (per-player `MacroStore` +
`UserGlyph` codec), subtask 2a (Runic Tablet item + grid screen), and 2b-step-1 (extracted the shared
`EditorShell` base from `SpellEditorScreen`). 2b-step-2 **code-complete (compiles, not yet runnable —
no `MacroEditorScreen` until step 4)**: `MacroRoot` model + the `is MacroRoot` layout/render branches.
2b is **DONE** through step 5: `MacroEditorScreen` (form draw, name, ξ-only HUD, validation with form
collision/empty errors via the normal pipeline), and save/new/edit wired to the server. A macro stores
both its lowered `SigilNode` (cast form) and an `EditorDraft` JSON payload (editable source); edit
round-trips through `EditorDraft` (no SigilNode→Node parser). Server-authoritative, no local drafts.
Remaining (top-level): per-caster recognition + own-macro collision, cast-time inlining, main-editor
integration. User-defined glyphs =
per-player macros: a
reusable, drawn, typed **function** over the sigil language. Authored in a separate **Runic Tablet**
item/editor; stored server-side per player; **inlined** into a spell's IR at cast (no new runtime
concept).

## Concept

A user glyph is a named function the player draws once and reuses like a native glyph. Example:
`get_raycast_block` = "the block my look-ray hits" built from native vector math, then reused across
spells. It returns a **value or list** — never an effect or a `Step` (no `timer`/`stagger`/effect
bodies; macros are pure expressions).

A macro = three things:
- a user-drawn **`GlyphForm`** (its in-world identity, collision-checked),
- a **body** — an editor expression tree that lowers to a value/list `SigilNode`,
- a derived **signature** — the ordered list of parameter types + the return type, both *inferred from
  the body* (see below). No manual type declaration.

## Parameters = "input glyphs" (types are free)

In the tablet editor, every node sprouts **typed child slots** exactly like the main editor. The user
fills each slot either with a concrete sub-expression **or** with a special **input glyph**. An input
glyph means "this value is supplied by the caller at call time." Its type is **already known — it is the
slot's declared `ValueType`** (the parent node's input type). So:
- No type declaration, no inference ambiguity: `get_raycast_block`'s two VEC3 slots, filled with input
  glyphs, yield a `(VEC3, VEC3) -> BLOCK` signature for free.
- An input glyph is structurally the **gambit leaf** (`GambitNode` / `lethe:gambit`): a polymorphic
  value-leaf that fills any slot, typed by context. The body needs an analogous `ParamNode` →
  `param(index, type)` IR leaf; reuse the gambit *UX* patterns, distinct leaf semantics.
- **Parameter order** = a canonical traversal of the body (DFS, slot order) — the same order the call
  site's sprouted child slots appear in. Each input glyph is one **positional** parameter (v1: no
  "one parameter, many uses"; that's a later gambit-on-param nicety).

A **nullary** macro has zero input glyphs (every slot concrete or context-captured, e.g. `self`,
raycast-from-caster). **Phase 1 ships nullary; Phase 2 adds input glyphs** — a 0-param function is a
strict subset, so all plumbing is shared.

## Invocation & recognition (per-caster namespace)

Macros are invoked by their **drawn form**, like native glyphs (the chosen aesthetic). Consequences:
- Recognition becomes **per-caster**: a drawn form resolves against `(global mod glyphs) ∪ (this
  player's macros)`. `GlyphForms.match` / `GlyphRegistry` are global singletons today — they need a
  per-player recognition overlay, both server-side (cast) and client-side (drawing a macro into a spell
  in the editor). The player's macro set (form + signature + intrinsic metrics, and the body for the
  tablet) syncs to the owning client like the lexicon does.
- **Collision check at macro save** must reuse the **exact recognizer** (figure-based,
  orientation-strict, self-symmetric auto-collapse — see [[glyph-recognition-policy]]), against mod
  glyphs **then** the player's other macros. A looser check would let a form pass that actually collides
  at cast. Live "nearest existing glyph" feedback in the tablet (reuse the GlyphPicture trace) helps the
  user find a free form in a crowded space.
- The IR node for a call carries the macro's **id**, not its form: glyph = e.g. `lethe:u/<macroId>`,
  a per-player handle. Recognition maps form → macroId for that caster; the server resolves
  (player, macroId) → body. Two players' identical forms are different macroIds — no clash.

## Expansion = inline substitution at cast

A macro adds **no runtime concept**. A pre-compile pass on the submitted `SigilNode` tree:
1. finds nodes whose glyph is a `lethe:u/*` macro id,
2. fetches the casting player's macro body + signature; checks **arity** (node arg count == param count),
3. **substitutes**: clones the body, replaces each `param(i)` leaf with the i-th argument subtree (the
   child the caster dropped into that slot),
4. **re-ids** the spliced subtree (step-5 `clearIds` + renumber from the host's counter — the
   cross-spell-paste path we already built),
5. type-checks args against the params (editor already gates the slots; cast re-checks),
6. then compiles + **re-gates the expanded body against the lexicon** — a macro gets no privilege
   escalation; its body may only use glyphs the player has unlocked, enforced at **cast** (save-time
   pre-check is courtesy only).

No recursion: **macros may not use other macros (by design, permanently)** — single-level expansion, no
cycle detection ever.

## Metrics — precomputable & honest

The macro glyph's **intrinsic** ξ_struct = its body's structural weight with `param` leaves weighted 0
(they're replaced by the caller's argument subtrees, which the spell already counts as ordinary
children). So expanded ξ = intrinsic body ξ + argument ξ = exactly the pre-expansion tree's count — **no
double-count, no discount.** A macro is *authoring* sugar (less drawing), not *cost* compression: you
pay for what computes, consistent with the stability economy. Because the body is fixed, the macro's
full signature + intrinsic ξ + μ-profile are known **at save time** and stored on the synthesized glyph,
so the main editor treats a macro as a native glyph (no expansion needed for the HUD).

## Storage & the Runic Tablet

- **Per-player server `SavedData`** keyed by player UUID (persists regardless of the item; the tablet is
  just the editor UI, as the book is for spells). Each macro stores: macroId, `GlyphForm`, body
  `SigilNode`, derived signature, intrinsic metrics.
- **Runic Tablet** item → opens the tablet UI: a **grid list** of the player's macros (delete, edit),
  and a macro editor that is *almost* the main editor but rooted on a **single drawn-glyph circle with
  one body child** (no effect ring). Commit synthesizes the glyph: strict-lower the body (input glyphs
  are the only legal "holes," treated as typed params, not errors) → must yield a complete value/list
  expression; collision-check the form; store + sync.
- Per CLAUDE.md's anti-regrowth rule, the tablet editor is its **own** screen/model composition reusing
  the extracted editor helpers — not bolted onto `SpellEditorScreen`.

## Invariants / non-goals

- Value/list expression bodies only — no effect or `Step` macros. Concretely, **the body root may
  not be an effect glyph** (it must produce a value/list); any non-effect glyph is allowed. Enforced at
  macro commit (validation), alongside "strict-lowers to a complete value expression."
- No nested macros (no macro-in-macro) — by design.
- Macros are the owner's own; "unlocking" gates the **body's** native glyphs, not the macro itself.
- Inlining ⇒ full cost; macros never reduce ξ/μ.

## Open questions (settle before/within the relevant phase)

- Macro id scheme + per-player glyph-registry overlay shape (server + client sync packet).
- Exact parameter canonical-order rule (DFS slot order) and its UI surfacing in the call site.
- Tablet grid UI: edit-in-place vs reopen-editor; rename; form re-draw on existing macro.
- Whether a future "one param, many slots" reuse is worth reserving syntax for now.

## Phased plan

**Phase 1 — nullary macros, end to end.** Proves the whole pipeline on the simplest case:
1. Per-player macro `SavedData` + macroId + codec (body `SigilNode`, form, metrics).
2. Runic Tablet item + tablet editor shell (single circle + one body child; commit = validate + store).
3. Per-caster recognition overlay (server cast + client editor) + save-time form collision check.
4. Cast-time expansion pass (inline body, re-id, re-gate) before compile.
5. Main-editor integration: macro glyphs appear as placeable native-like glyphs with stored metrics.

**Phase 2 — parameters.** `ParamNode`/`input` glyph (form + polymorphic leaf), signature inference from
slot types, call-site slot sprouting, substitution of `param(i)` with argument subtrees, arity checks.
