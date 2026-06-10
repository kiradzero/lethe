# Ideas — making Lethe more interesting

Game-design idea pool (mechanics, items, world, balance). Technical/refactor backlog lives in
`docs/ideas-2026-06.md`. Nothing here is committed; ideas that touch a documented non-goal are
marked **[non-goal tension]** rather than silently contradicting `ROADMAP.md`.

What Hexcasting does well that we can answer *differently*: items that cast, spells living in the
world (not just in a GUI), mishaps with personality, rare "great spells" worth a pilgrimage. Lethe's
own identity to lean on: **the world forgets** (per-world lexicon), **constraints are mastery**
(ξ-discount inversion), and **spells are drawn, not clicked**.

## Mechanics

- **Hollow mages (spell-casting mobs).** The runtime is data-driven, so a mob that casts a real
  `CompiledSigil` is cheap: give each variant 2–3 authored sigils and let `SigilRuntime` execute
  them. The payoff is pedagogical — `/inspect`-ing a hollow mage's cast (or its dropped *sigil
  fragment*) shows real spell structure, so enemies double as textbook pages. Drops feed the M6
  deciphering loop.
- **Structural drift (tier 3).** Today drift scales magnitudes. The memorable version mutates
  *structure*: swap two effects' cast order, negate one digit, re-aim one selector at the nearest
  other entity. "The spell that fired is not the spell you drew" — terrifying, but each outcome is
  readable in the post-cast `/inspect`, so failure teaches the IR instead of feeling like noise.
- **Ritual circles (the redstone moment, physically).** A chalk/block multiblock that mirrors a
  mandala in-world: build the circle, cast *from* it, and the circle acts as extra conditions —
  earning the ξ discount through infrastructure instead of tree depth. Big area/duration spells
  become base-building projects; the circle is destructible, so it's also a raidable asset.
- **Regional mana ecology.** Chunks carry a slowly-regenerating mana density (leylines/aquifers):
  casting in rich regions discounts μ, draining a region temporarily sours it (small drift bonus).
  Directly serves design pillar 1 — exploration keeps paying off, because *where* you cast matters,
  and mage bases gravitate to geography.
- **Resonance (the world remembers, you must not repeat yourself).** Recasting an identical sigil
  in quick succession raises its *effective* ξ for a while (decaying). Anti-spam pressure that fits
  the lore inverted (Lethe forgets; the immediate echo hasn't faded yet), and it nudges players to
  author variants instead of machine-gunning one spell. Needs care: don't punish utility spells —
  maybe only effects with magnitude above a floor resonate.
- **Wards.** A `ward` effect glyph: a zone that raises the effective ξ of *hostile* spells resolved
  inside it (drift skyrockets for intruders). Gives defense an answer to offense within the same
  metric system — counterplay is out-constraining the ward owner, not bigger numbers. (PvP claims
  are deferred, but hollow mages can carry wards first.)
- **Sympathy targeting.** A selector that resolves "entities matching the token in my off-hand"
  (a name tag, a mob drop, a player head). Makes LIST/filter glyphs concrete and creates an item
  economy around *tokens of acquaintance*; classic sympathetic-magic flavour.

## World & progression (feeds M6)

- **Palimpsest vaults.** Dungeon rooms whose walls carry a *partial* sigil mural; the door opens
  only when a player authors the completed spell in the editor and casts it at the altar. The
  editor itself becomes the dungeon key — no other mod can do this, lean into it.
- **Glyph rubbings.** Carved sigils generate in ruins; paper + charcoal yields a *rubbing* item that
  shows the **form** but not the name or semantics. Tracing the rubbing in the editor unlocks the
  glyph, but learning *what it does* still takes experimentation (or a friend who knows — knowledge
  trade between players, since the lexicon is server-shared).
- **Murmurs.** Rare ambient events (a falling star, a whispering spring at night) play a glyph's
  stroke animation *once* in the world (the `GlyphPicture` tracer, but in 3D as particles). The
  player must reproduce it from memory in the editor to unlock. No item, no GUI — pure observation,
  and it reuses the existing trace renderer.
- **Witnessed great glyphs.** Hexcasting's great spells analog without per-world shuffling (a
  non-goal): a boss *casts* its signature glyph during the fight; surviving the cast unlocks the
  deciphering attempt. The form is global and wiki-able, but the unlock is the experience.
- **The river of Lethe.** A rare deep structure: still, pale water. Bottling it gives the universal
  *eraser* — wipe a focus, dissolve an embedded spell back to a blank item, clear a ritual circle.
  Lore anchor for the mod's name with a purely subtractive, safe mechanic (it removes, never locks
  player knowledge — stays clear of the forgetting non-goal).

## Items

- **Activation family for foci (M4 extension).** `on_use` exists; add `on_hit` (weapon inlay),
  `on_struck` (shield/armor, with a cooldown), `on_fall` (boots), `on_kill`, `on_tick` (amulet with
  brutal μ upkeep). Each is just an activation id on the item — the glyph stays `embed`.
- **Scrolls.** Single-use embedded spells on paper, castable by *anyone* (no θ check — drift was
  rolled at inscription time and frozen into the scroll). Creates a tradeable spell economy and a
  consumable budget for big effects; inscribing costs the mana up front.
- **Catalysts.** A consumed-on-cast reagent slot in the book: a gold-dust catalyst suppresses one
  drift roll; an echo-crystal halves μ once; a binding-thread makes one `timer` segment survive
  server restart. Turns farming/exploration loot into casting decisions without touching θ.
- **Prism focus.** A focus variant that re-anchors the spell context at the ray hit instead of the
  caster — `self` inside the spell means "the prism's anchor". One item that recontextualizes every
  existing selector; cheap to build (it's a different `SpellContext` origin), huge expressive gain.
- **Mnemonic beads.** A worn trinket that carries one gambit value *between* casts (write with one
  spell, read with another). Effectively a 1-register persistent memory — opens multi-spell
  programs while staying far from full persistence.
- **Inks.** Cosmetic editor inks (TypePalette/EditorTheme variants) as loot — `EditorTheme` is
  already a central registry, so themes are nearly free, and cosmetic loot rewards exploration
  without power creep.

## Balance levers

- **Migrate the ξ discount to Type-2** (the big one, already flagged in `docs/ideas-2026-06.md`):
  an `if_else` whose else-branch is `continue` is provably a gate → it should earn sel_c. Without
  this, removing the frozen Type-1 gates deletes the "constraints make it cheaper" pillar.
- **Distance-priced teleport.** μ for `effect_teleport` is flat; with vec3 metrics estimable, price
  it on expected displacement (`length` of the destination expr where static). Closes the "teleport
  across the world for the price of a hop" hole.
- **Drift corridor playtest battery.** φ=1 ⇒ 50% is a first pass; extend `/lethe metricstest` with
  target personas (fresh mage θ=2, mid θ=8, geared θ=20) and assert each persona has a *usable but
  drifty* tier — tune `Tuning` against the battery, not against anecdotes.
- **Mana regen pacing.** `ManaPool` regen is flat per tick; consider linking regen *rate* to food
  saturation (mage logistics = food) and a large "rested" burst on sleeping. Cheap to do, makes
  mana feel embodied rather than abstract.
- **Area soft cap via ecology.** If regional mana lands, the local pool caps effective AoE radius —
  big nukes need rich land, not just a big number, which geographically distributes conflict on
  servers.
- **[non-goal tension] Deficit casting.** Casting with insufficient mana could convert the deficit
  into added drift probability instead of refusing. Adjacent to the "overchannel" non-goal (it
  spends a resource for power-now); listed only because refusal-on-insufficient-mana is the most
  common frustration point in mana systems — decide deliberately, don't drift into it.
- **[non-goal tension] Practice familiarity.** A tiny, capped drift reduction for a sigil cast many
  times. Brushes against "no growth from casting"; if the tenet stands (it should — θ belongs to
  the modpack), resonance above already provides the *negative* version of cast-count feedback.

## Editor & book delight

- **Stroke mastery rendering.** Glyphs the player has drawn many times render with lower zappy
  variance (steadier hand). Pure cosmetics, zero balance impact, and it makes a veteran's mandala
  *look* like a veteran's mandala — the kind of implicit mastery display Hexcasting players brag
  with.
- **Drift autopsy page.** After a drifted cast, the book's spell page shows what mutated (old vs
  new magnitude, swapped steps) in the mandala view. Failure becomes a reading exercise; pairs with
  structural drift.
- **Guidebook (S7) as a recovered journal.** Teach the ξ-inversion in fiction: a predecessor's
  notes, each chapter ending with a palimpsest-style exercise the reader completes in the editor.
  The mechanic *is* the tutorial.
- **Spell letters.** Written-book export/import of sigils (S-expr in book pages). Multiplayer
  knowledge trade becomes physical mail; also a free backup format.
