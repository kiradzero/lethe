# Lethe — Altar Structure (the modular core of the base)

Status: design, built stepwise. Pairs with `mana-economy.md` (the Ichor lattice, module
*functions*), `lethe-stability-system-rev2.md` (the μ axis + multiblock machinery this reuses),
and `architecture.md` (as-built `ManaPool`/`ManaProfile`/`ManaCost`). All numbers placeholder.
Design criteria, flagged per section: **[I]** interesting · **[N]** not frustrating · **[C]** consistent.

**Stage 0 (as-built, 2026-06):** the three blocks exist — `altar_core`, `chaos_vessel_t1`,
`structure_heart` (`com.dzero.lethe.block`, see `architecture.md`). No membership/frequency/function
yet. The §3 style/prefab-growth machinery is **cut** (see §5 decisions 8–11): components are pure
structural requirements, connections are frequency-tuned (particle/beam viz), the anchor is the one
generic `structure_heart`. Read §5 first — it supersedes the older §1–§3 framing where they conflict.

This doc covers the *physical structure*: what substructures the altar has, what each one does, what
it is made of, and how it is built. Functions (what mana types exist, conversion, casting) live in
`mana-economy.md`; this is the block-level realization of `mana-economy.md` §3/§6/§7.

The main subject here is the **base altar**: the structure built around a Core and a Frame, used for
rituals and progression. The same functional blocks may also be assembled as **standalone utility
machines** for remote automation (for example farm infrastructure) without participating in the base
altar's membership rules.

## 0. What the altar is (and is not)

The altar scales two execution limits (`mana-economy.md` §0): available mana and mana throughput per
tick. There is **no** spell-complexity ceiling — a typed expression tree of any branchiness is
executable as long as mana volume and throughput allow; complexity is now bounded only indirectly,
through the mana cost and per-tick draw a larger tree incurs. The altar does **not** unlock spells —
glyphs come only from the world loop (§6). Every substructure below maps to exactly one of those two
limits, or to conversion/casting plumbing.

It is a **free-form modular multiblock of separately-placed blocks**, not a fixed-pattern multiblock
(no Coke-oven-style rigid recipe) and not a single grown block-entity. This is forced by the design,
not a preference: "raidable", "size honestly signals power", and "grows by accretion" all require that
the structure be real blocks in the world that can be placed, counted, and stolen. A grown-model
block-entity cannot be raided and cannot signal power by size. **[C]**

The core design split is:

- **Base altar** — the coordinated structure around a Core and a Frame.
- **Standalone utility assembly** — the same functional blocks placed outside the Frame for local or
  remote automation. These do not participate in base-altar membership, but they still obey the same
  component-level construction rules.

Consequence for the base altar: the matcher never validates a *shape*. Because form is arbitrary and
every module is optional, the matcher only asks "what is connected", never "is this the correct
pattern". Altar function is a pure aggregation over the connected component:

```
altar_capacity   = Σ storage modules        (μ)
altar_throughput = Σ throughput modules      (μ/tick)
```

This drops the entire template-comparison machinery a classic multiblock needs; what remains is a
bounded flood-fill plus per-module contribution sums. **[N]**

## 1. Membership — how blocks form one altar

This section applies to the **base altar**. Standalone utility assemblies are not scanned into the
altar component graph.

Modules belong to one altar via **connectivity flood-fill from the core**, walked across a cheap
load-bearing **frame** block (§2.2), not by raw face-adjacency of arbitrary blocks. The frame is the
connective tissue and the visual plinth at once; modules sit on or in it.

Rules:

- Membership is computed when the altar activates and cached as a set; a block update invalidates the
  cache only if it falls inside the component's bounding box, then re-floods. Cap flood size so large
  altars do not re-walk the world on every nearby update.
- A connected base-altar component contains **at most one core**. Placing a second core into an
  existing component is rejected (or the component must be physically split first). This keeps two
  cores from fighting over shared modules.
- Functional modules are real blocks the flood-fill recognizes; **decoration is inert** and never
  affects membership or function. This is what lets the player decorate freely (§3) without the
  matcher policing edits.

> Engineering note: finalize the matcher and local-coordinate rules before locking socket offsets, so
> the layout the model implies is actually detectable by the implementation.

## 2. Substructures

Each subsection: **function** (which limit it scales), **made of**, **how it works** (Create-idiom:
minimal GUI, interaction happens in the world via items / redstone / right-click; state is read from
glow, particles, and goggle-style tooltips, not menus).

### 2.1 Core — altar anchor

- **Function:** flood-fill origin for the base altar; personal Chaos interface; the point where
  rituals are performed. Holds no capacity itself.
- **Made of:** player-built from one of several **templates**. The chosen template sets the **style**
  (§3). Styles are data-driven so add-ons can add new styles later. The first version implements one
  built-in style: **ancient shrine**.
- **How:** no large GUI. Rituals start by dropping items or right-clicking with a tuning item;
  progress reads from particles and glow.

### 2.2 Frame / plaza — connective substrate

- **Function:** carries the flood-fill (§1); provides the flat horizontal plane the inscribed circle
  is inscribed on; is the visual foundation that makes an arbitrary footprint read as one deliberate
  platform rather than a pile.
- **Made of:** a cheap "altar stone" block with connected-texture (CTM) tiling, so any floor outline
  reads as a single inlaid plaza.
- **How:** placed first for the base altar; modules attach on or into it. Standalone utility assemblies
  do not need the Frame.

### 2.3 Storage columns — available mana (μ)

- **Function:** total mana capacity only (see §4 — capacity is **decoupled** from throughput).
- **Made of:** columns. An expensive storage-block spine sets capacity; cheap decorative blocks fill
  the rest. Loading plain stone lets it auto-weather (mossy / cracked / vine-grown) over time, so the
  column ages into the ruin aesthetic without hand-placing variants. Each column is **type-tinted**
  from that mana type's palette (`mana-economy.md` §2); premium Chaos storage uses a distinct
  universal look (nether-star / heart-of-sea / nautilus core).
- **Layout:** up to **nine columns, hard cap** — one per mana type: 6 aspects + 2 schools + 1 Chaos.
  Arrange them by lattice geometry: 6 aspects in a hex ring whose three diameters are the hidden axes
  (`mana-economy.md` §1) — Phthora–Physis (time), Daimon–Techne (will), Pharmakon–Morphe (form) —
  with Chaos at the core. Column height = investment in that type, so the silhouette reads the build.
- **How:** a storage column can exist physically on its own, but in the base altar it becomes part of
  the active structure when the matching catalyst pedestal exists for that type (§2.5). Raiding a
  storage column should **transfer** its contents (drop a filled portable-store item the raider can
  loot), not merely destroy them — otherwise raids have no economic incentive, only griefing.

### 2.4 Throughput crystals — mana per tick (μ/tick)

- **Function:** peak mana throughput per tick only. This is the axis split out of storage (§4).
- **Made of:** floating crystals around the altar; count/tier sets peak μ/tick. They brighten with
  actual flow (a visual flow-meter), and double as a top-tier "the altar warps space" signal, like the
  floating debris in the reference shots.
- **How:** each crystal is anchored to the frame by a tether block (so the flood-fill reaches it via
  §1); the floating crystal is a block-entity renderer offset, not a free entity. Animate the orbit.
  Throughput crystals may also be used in standalone utility assemblies when a local machine needs a
  mana-speed limit.

### 2.5 Catalyst pedestals — type authorization and refinement plumbing

This section defines how a mana type becomes **available for use** on the altar.

- **Function:** a pedestal holds a catalyst item for one specific mana type. The presence of that
  catalyst opens the corresponding type for altar operations. In other words, the pedestal is not
  just a socket; it is the authorization point for that type.
- **Made of:** a pedestal block plus its inserted catalyst. One pedestal corresponds to one type.
- **How:** the altar may contain any subset of type pedestals. A minimal altar can therefore be built
  around a single supported type. Additional types are added by adding the matching pedestal/catalyst
  pair. This is separate from storage capacity and separate from throughput.

Two distinct operations from `mana-economy.md` remain separate and should not be conflated:

- **Ingest (item → ichor):** the target aspect is determined by the item group, so this needs no
  per-aspect selector — a hopper-fed intake ("maw") near the core suffices.
- **Refine / convert:** when a spell or altar operation needs to work with a specific mana type, the
  catalyst pedestal for that type must be present.

### 2.6 Inscribed circle — state indicator

The circle is no longer a functional limit on its own. Instead it becomes the altar's **visual status
surface**.

- **Function:** none mechanical by itself; it is the main no-UI state indicator for the base altar.
- **Made of:** a **procedural** inscribed circle generated by the radial renderer, inscribed on the
  frame plane (§2.2). Because it is algorithmically symmetric, the most visually distinctive element
  is pretty by construction and cannot be placed crooked.
- **State it can show:** wrong assembly, missing parts, damage, rebuilding, ritual in progress, number
  of active spells, mana occupied vs. available, throughput occupied vs. available, and other altar
  status flags.
- **How:** the circle changes emission, pattern, intensity, and motion to encode state without a UI.
  The same circle can therefore be used as a compact information display for both the base altar and
  any nearby ritual state.

### 2.7 Rune tablets — standing production-spells (§7 casting)

- **Function:** slots for inscribed standing production-spells pointed at the world (`mana-economy.md`
  §7).
- **Made of:** tablets, one inscribed spell each.
- **How:** easy to toggle on/off and cycle — lever / redstone / right-click; a comparator exposes
  active/inactive. **No fixed slot cap**: how many spells run at once is self-limited by total μ/tick —
  overrun the throughput and something stalls (overdraw, rev2). The limit emerges, it is not a
  hardcoded N. **[N][C]**

### 2.8 Rune tablet targeting and inspect mode

Rune tablets are the casters. No separate target projector block is required.

- **Function:** the spell can use coordinates relative to the tablet or absolute world coordinates,
  depending on the spell definition.
- **How:** in normal play the tablet simply casts. In inspect mode, the system may render a beam or
  projection from the tablet toward the area the spell will affect, so the player can read the target
  region more easily.
- **Result:** world-spells remain fully spatial, but the targeting lives in spell data and caster
  coordinates rather than in a dedicated world block.

### 2.9 Matter buffer — input/output storage (deferred)

- **Function:** production-spells consume vanilla items and may also output items, so they need a
  storage layer for input/output.
- **Made of:** not yet specified. This is a later design item and should be defined alongside the
  autonomous-machine / remote-farm loop.
- **How:** the altar or standalone utility machine will draw from this buffer as needed.

## 3. Building & aesthetics — the shrine, and procedural growth

The three player criteria are: (1) arbitrary form, not a fixed multiblock; (2) almost any such form
should look at least not-ugly, ideally beautiful; (3) fully modular, the player decides what they need.
(1)+(3) tension with (2): arbitrary free form trends toward looking like a junk pile. The whole design
move is to **shrink the ugly subset** of the placement space so almost any combination lands in the
pretty region, rather than trying to make every placement beautiful.

### 3.1 Genre: style-driven shrine

The first shipped style is **ancient shrine**: broken columns, weathered trim, moss, cracks, chipped
tops, vines, and aged stone. That is the initial style preset, not a permanent limitation.

Styles are data-driven. The built-in system is intended to accept new styles from add-ons later, so in
future the same altar framework can support anything from a clean heavenly style to Create-like
steampunk, cyberpunk, or Japanese aesthetics. The style chosen for the core sets the visual language
of the entire altar. **[I]**

### 3.2 Coherence stack

1. **CTM substrate** (§2.2) — the plaza tiles into one inlaid surface.
2. **Self-contained, palette-matched modules** — each module is pretty alone, has no raw connector
   faces, and draws from a single coherent palette (`mana-economy.md` §2 per-type). This is the
   Botania model: freely-placed magic blocks look intentional because each is good, the palette is
   unified, and glow/runes sell the atmosphere.
3. **Procedural inscribed circle** (§2.6) — the most prominent element is guaranteed-symmetric.
4. **Auto-trim on open faces** — module/plaza faces not touching a neighbor get a finishing variant by
   neighbor state, so any silhouette gets a clean edge (Create-style: model assembled from neighbor
   state). Prefer **runtime quad emission** over thousands of hand-authored connected-model JSONs —
   more code, far less art, and it scales to any form for free.
5. **Atmospheric overlay** — emissive glow, particles, fog, hanging chains/runes scaling with power.
   Cheap, and forgives geometric sins: enough glowing runes read as "ancient mighty altar" over a
   mediocre layout.
6. **Standalone utility mode** — the same components can also be assembled outside the Frame as small
   mechanisms for remote farms and other automation. In that mode the components obey local structural
   rules, not altar membership rules. The base altar needs the Core; standalone utility machines do
   not.

### 3.3 Procedural ritual-driven growth (proposed)

Player builds the core from a template (template = style). Then they perform rituals at the altar that
consume mana + materials, and the altar **grows procedurally** by assembling **authored prefabs** in
the chosen style; afterward the player may lightly edit (swap a few blocks, add decor).

Key properties and constraints:

- **It makes the power signal forge-proof.** Without it, "size signals power" is on the honor system —
  a player could hand-build a huge fake altar around two real modules. Ritual-gated growth makes a big
  altar *provably* expensive: every piece passed through a mana sink. This fixes the signal economy,
  not just the looks. **[I][C]**
- **Authorship split.** The player owns *function* and *coarse direction* ("I want another storage",
  "grow toward there"); the algorithm owns *fine aesthetics* (how to lay out the colonnade so it looks
  good). Functional modularity is preserved (criterion 3 in spirit); spatial authorship is delegated
  (criterion 2 guaranteed).
- **Prefab assembly, not block-by-block generation.** Use vanilla jigsaw / structure templates: a
  "style" = a pool of authored pieces (column variants, arches, stairs, floor tiles) + connection
  rules, composed by the algorithm. This is how villages/bastions avoid looking generated. **Never**
  free block-by-block generation — it self-repeats or looks subtly wrong.
- **Do not enforce "light editing only".** Locking blocks fights the engine. Make it soft: generation
  *seeds* a pretty structure, the player then owns it and edits freely, and function = flood-fill over
  functional modules independent of decor (§1). No edit police needed.
- **Reclaim / restyle.** Irreversible growth punishes mistakes. Need a "collapse a section" ritual
  (partial mana/material refund) and a style-change ritual, or the first bad style choice means a
  hand-demolition.
- **Reverse spell for disassembly.** When the player wants to restyle or tear down a section, the
  reverse spell should do exactly what a careful manual disassembly would do: remove the decorative and
  structural blocks under the same component rules that apply when building the same component as a
  standalone machine.
- **Collision rule.** Generation must not destroy player-placed blocks or terrain (rigid/terrain flags
  like vanilla jigsaw). Otherwise a ritual eats the base.
- **Animate growth.** Blocks rise/assemble over time with particles, not instantly. Cheap, sells a
  "living altar", and opens a "raid mid-growth" window.
- Generation **places real blocks** in the world (decor inert, functional modules are real blocks the
  flood-fill matches), preserving raidability; "procedural as part of a block-entity model" would
  regress to the grown-BE that §0 rejects.
- **Component-level requirements are shared.** If a component is being rebuilt as decoration on the base
  altar or built as a standalone machine, it must satisfy the same structural recipe. For example, a
  mana-storage module may require a central rod of storage blocks surrounded by full blocks; the same
  rule applies whether that module sits inside the altar or stands alone in a remote farm.

### 3.4 Two-layer authorship summary

| Layer | Owner | Examples |
|-------|-------|----------|
| Magic + readability | Mod (guaranteed) | procedural focus circle, beams, glow, floating crystals/debris, scaling with power |
| Architecture | Player or ritual-growth | colonnade, stairs, retaining walls, mound — vanilla or cheap mod "shrine" blocks in the shared palette |

The mod guarantees the magic and the palette; the player (or the growth ritual) guarantees the
architecture. Both reference screenshots become reachable "a bit simpler", and criterion 2 holds not
because the mod draws beauty but because it makes beauty hard to spoil (palette + shrine genre +
guaranteed-pretty algorithmic pieces).

## 4. Capacity ↔ throughput decoupling (changes `mana-economy.md` §3)

`mana-economy.md` §3 currently has storage carry **both** μ capacity and peak μ/s. This doc splits
them: **storage columns = μ capacity only; throughput crystals = μ/tick only.** Rationale: capacity
and flow are orthogonal (tank volume vs pipe width); decoupling gives a real strategic gap (a full
tank behind a thin pipe drains slowly) and a separate tuning knob.

If ratified, this requires a §3 rewrite and an as-built change: the storage-derived throughput in
`ManaPool`/storage logic must become two independent quantities.

## 5. Confirmed decisions

1. **Capacity/throughput split** — yes: storage columns hold capacity, throughput crystals hold flow.
2. **Hardcoded connected models vs procedural runtime geometry** — procedural runtime geometry.
3. **Growth direction** — player-directed coarse shape + authored detail.
4. **Target projector** — removed as a separate block; Rune Tablets are the casters and targeting
   lives in spell data plus optional inspect-mode visuals.
5. **Inscribed circle** — keep it as a no-UI state indicator for the altar.
6. **Reclaim/restyle economics** — reverse spell should mirror careful manual disassembly.
7. **Single core per connected base altar** — yes; standalone utility assemblies may exist without a
   core.
8. **Drop the data-driven styles / ritual prefab growth (§3.1–3.3)** — cut for now. Components are
   pure **structural requirements**; the player hand-builds and decorates freely. Power stays honest
   via the cost/height/count of the *functional* blocks (decor inert), not ritual-gated growth.
9. **Connections = frequency tuning, not a link-tool/conduits.** RMB-tune a component (the anchor) to
   a frequency; same-frequency components form a subsystem, so multiple subsystems coexist in one
   place without spaghetti. Channel-ID minimum only — the "loaded frequency" ideas (beat-frequency
   soft-cap, phase-stagger) are **explicitly dropped**. Connections are shown as a particle stream /
   beam. Frequency is scoped to the altar's area (not global), to preserve spatiality + raidability.
   Visual language stays consistent with the editor's throughput oscilloscope.
10. **Anchor = one generic `structure_heart`**, not per-type anchor blocks. Its component role is
    inferred from the **adjacent structure** (rod of storage blocks → storage, …). The anchor is also
    the frequency-tuning target. Functional blocks stay per-type (`chaos_vessel_t1`, throughput
    crystals, executors); only the anchor is unified. Heart may be built over with decor (inert).
11. **Storage component recipe** — a rod of storage blocks (vertical *or* horizontal), both ends
    capped with **crying obsidian** (vanilla), the rod laterally surrounded by full blocks (for now
    just `!= air`), with a `structure_heart` attached to any block adjacent to the rod. Capacity =
    rod length. Tiers/types exist in design but **tier I + Chaos only** is built (`chaos_vessel_t1`).
    *As-built v1 (`StorageScan`, JUnit-proven):* **straight-only** rods (bends/branches rejected),
    caps required both ends; the **lateral surround is skipped for now** — re-add when full blocks are
    a meaningful constraint.
12. **Membership = core-anchored radius + channel, tier-scaled (supersedes §1 flood-fill & §2.2
    frame).** There is **no frame block and no flood-fill** — those were the older framing decision 9
    replaces. A subsystem = the `structure_heart`s tuned to the **same channel id** that lie within the
    **core's radius**. Core **tier scales three things**: the radius, the **max number of member
    structures**, and base throughput. There is **no separate connection/capacity budget** — the only
    membership limit is the tier's max-structure count (a capacity budget was rejected as a third axis;
    it was only ever needed for transmission lines, which are cut). The two functional axes stay:
    `capacity = Σ storage`, `throughput = Σ throughput enhancers + core tier`.
13. **No remote transmission lines.** BEs don't tick in unloaded chunks, so a line to a remote farm
    can't run unattended without force-loading a corridor (server cost; contradicts the locality/raid
    stance). Remote power is instead a future **portable mana store** item (charge at the main altar,
    carry/hopper to a small local altar) — chunk-safe and lootable in transit.
14. **Channel tuning = item + RMB on the heart.** A tuning item carries a frequency (set by writing
    `freq N` on it, reusing the spell-on-item infra); held in the off-hand, RMB the `structure_heart`
    to assign that channel. (Item infra is a later subtask; the heart BE stores the channel now.)

## 6. Remaining follow-up

1. **Input/output buffer design** — define the storage and routing for items consumed and produced by
   world-spells and remote utility machines.

## 7. Build order (suggested)

1. Frame/plaza block + CTM + flood-fill membership (§1, §2.2) — the spine everything attaches to.
2. Core + template-driven styles (§2.1).
3. Storage columns (§2.3) + catalyst pedestals (§2.5) + the §4 split → capacity only.
4. Throughput crystals (§2.4).
5. Ingest maw (§2.5) + deferred input/output buffer groundwork (§2.9).
6. Procedural inscribed circle as a state indicator (§2.6).
7. Rune tablets (§2.7) + targeting inspect mode (§2.8) → §7 production-spells become functional.
8. Procedural growth + reclaim/restyle (§3.3) — layered on last, over real placed blocks.
