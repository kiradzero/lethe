# Lethe — Runic Tablet (subtree record/read) — design (as-built)

Reuse common sigil logic **without** a per-player macro system. The Runic Tablet is an in-world item
that stores **one recorded subtree**; you record onto it by casting, and read it back into a new spell
in the editor. Shipped & in-game verified.

## How it works

- **Tablet item** (`RunicTabletItem`) holds the subtree in a network-synced `RECORDED_SUBTREE: SigilNode`
  data component (absent = blank). No UI on the item.
- **Write** — `write_runic_tablet` is a target-less inner-ring effect glyph (one `ANY` value child = the
  subtree). It compiles to `Step.Record` (so a record-only spell is valid and the subtree's μ shows in
  the HUD), but the actual write is a **submit-time directive**: `SpellSubmission.recordSubtree` has the
  raw `SigilNode`, compiles the subtree standalone (a hole or a gambit defined *outside* the subtree →
  reject; this is gambit-closure for free), then charges a **severe mana toll**
  (`recordBase + recordPerMana × functional μ`) before writing to the held tablet (off-hand first, then
  main). There is no affordability gate or slip roll: a shortfall is blood-paid (reserve→HP) like any
  other charge, and only a toll that outruns reserve + blood is refused — `LethalRecord`, the caster
  dies paying it and nothing is written.
- **Read** — `read_runic_tablet` (value role) drawn into any value slot is replaced **in place** by the
  held tablet's recorded subtree: `EditorShell.place` reconstructs it (`EditorReconstructor`), clears ids
  (the host renumbers on commit), and splices it in. The read glyph never enters the IR — it's an
  editor paste. Baked nodes gate against the lexicon and type-check normally, so a tablet handed to a
  novice lets them *use* structure they couldn't author (and still can't cast until they unlock the
  glyphs).

## Reconstruction (`EditorReconstructor`)

The `SigilNode → Node` inverse of `EditorSerializer`'s lowering — also the basis for a future
paste-from-S-expr. Per branch: regular node = head glyph + args into its sprouted slots; `(number d…)`
= a `NumberNode`; `(if_else cond then else)` = an `if_else` node whose condition slot holds a
`ConditionNode` (token ring folded back from `(op A B)` + the two branch slots); a `(gambit)` leaf =
a `GambitNode` bound, in a **second pass**, to the node carrying the same `label` (subtrees are
gambit-closed). Comments/layout aren't stored (only the lowered `SigilNode`); formless glyphs
reconstruct but render as text labels. Proof: `EditorReconstructorTest` (lower→reconstruct→lower
round-trips to an identical `SigilNode`, since both lowerings share the id/label scheme).

## Why this shape (vs. the cut reference model)

An earlier design stored per-player **macros** invoked by a per-caster drawn form, carried as a
`lethe:u/<id>` reference inlined only at cast. It was torn out (~1100 LoC): off-roadmap, partly
redundant with planned copy-as-S-expr / spell-letters, **private** (the one island in a server-shared
knowledge economy), ξ/μ-neutral (didn't serve "constraints are mastery"), and it needed a
client-mutated static overlay + a runtime-illegal IR node. The tablet fixes all of that: write is an
earned, φ-gated cast (serves the stability economy); the tablet is a tradeable artifact (joins the
knowledge economy); read bakes real nodes (normal ξ/μ/gating, no precompute, no expansion machinery).

## Scope & non-goals

- **Snippets, not functions.** No parameters/typed inputs — a read is a paste, not a call. This design
  does not extend to parameterized reuse; that would need a different mechanism (deliberately deferred,
  likely permanently — revisit only if play proves you reach for it).
- **One subtree per tablet** (no named library/browsing); manage many by carrying many tablets.
- A recorded subtree is a **value/list** expression (write's child is a value); effects can't be
  recorded. Edit-time bake = a **snapshot** (re-record to update; spells stay self-contained).
- v1: presence of `write_runic_tablet` makes the whole submission a record op (no mixing with a cast).

## Tuning / open

- Record cost `RECORD_BASE`/`RECORD_PER_XI` and the φ-gate are first-pass constants — playtest the feel.
- Right-clicking a written tablet shows nothing yet (a recorded-form preview is a possible polish).
- Condition-circle gambit *operands* aren't reconstructed (the editor doesn't support them yet either).
