# Lethe

*A magic mod about drawing spells — and paying for them.*

Lethe is a Fabric mod for Minecraft 26.1.2 where a spell is a **typed tree of hand-drawn sigils**.
You trace glyphs stroke by stroke, nest them into a structure the game type-checks as you build, and
cast it for a price — mana, and when the mana runs out, the rest comes out of you.

![A spell in the editor](img/editor.png)

## So what can I make?

A spell is an expression tree, not a script: every node is a glyph, every glyph has a type, and the
editor won't let you feed one into a slot that wants another. From that handful of typed pieces you
build whatever you can power — reshape the world and the things in it, read its state back as numbers
and vectors, do arithmetic on what you read, branch on it, delay it, and reuse a computed value across
the tree instead of drawing it twice. There's no node limit; the only ceiling is what you can afford
to cast.

## What does it cost?

A spell isn't billed as a lump sum; it's metered by **throughput** — mana **per tick**. Ask for a
little and it flows. Ask for too much at once and the spell **drifts**: magnitudes wobble, effects
land off-mark, and the harder you overdraw the wider it wanders. Hold a heavy spell too long and it
**withers** you. Drain your reserve to nothing and the shortfall is paid in **blood** — your own
health, drawn down directly; overreach far enough and a cast is simply lethal.

## Where the power comes from

Mana is **Ichor**, and it isn't one flat bar — it's a purity lattice. Raw **Chaos** at the floor; two
schools above it, **Erebus** and **Aether**; six aspects at the crown. Pay an effect in the aspect it
favours and it's cheap; fall back down the ladder — aspect to school to Chaos — and every step toward
the generic costs a premium. So you can specialise and refine for efficiency, or live on cheap
universal Chaos and overpay for the convenience. Either way the spell still fires: the wrong kind of
mana never refuses you, it only charges more. *(The economy is mid-construction — the ladder works;
sources and refining are coming.)*

## How do I make one?

You draw them. In the editor you drop into a radial mandala, zoom in, and trace each glyph as a single
stroke on a 16-direction grid; it's recognised wherever and whichever way round you draw it, then
placed into the slot you drew it on. Types render **on the edges** between nodes, so the shape of the
spell shows what flows where — and every stroke sings a small generated tone as it lands.

Finished spells go into the **Lethe book**, a tome you craft and right-click open: name, store, and
reorder your spells, and page through a **Lexicon** that animates the stroke of every glyph you've
unlocked — which you do per world, so you don't start knowing everything. A **Runic Tablet** records a
sub-spell you can paste into a later one.

![The Lethe book](img/book.png)

*Early-access caveat: for now the editor and the `/cast` text form are bound to debug keys and
commands — dedicated casting items are on the way.*

## The altar *(work in progress)*

Mana wants a home. The altar is a **free-form modular multiblock**: not a fixed recipe but a base you
grow from real, placeable, raidable blocks — storage to hold Ichor, throughput to move it faster,
anchors to tie a structure into a tuned subsystem. For now only the blocks exist; membership, tuning,
and function are next.

## For the programming-minded

The language is a **statically-typed expression tree**, closer to a typed functional core than to a
stack machine. Values are immutable and flow only *up* the tree, parent by parent; branching is real,
an iterable slot maps an effect across a list (every block in a volume, say), and shared
sub-expressions let you reuse a value without redrawing it. There is no `for`/`while` and no recursion
— a spell is finite by construction, bounded in practice by its throughput rather than by a size cap.
Looping is planned, but as a *thing in the world*: an item that re-casts a finite spell on a cycle,
not a glyph that recurses. Casting is server-authoritative — the editor only proposes; the server
recompiles and re-gates whatever it's handed.

## Building

```bash
./gradlew build                              # full build (validates mixins + resources)
./gradlew compileKotlin compileClientKotlin  # fast compile check
./gradlew test                               # headless JUnit proofs (forms, layout, metrics, compiler…)
```

Client-only code — the editor, renderers, and book UI — lives under `src/client` and compiles with
`compileClientKotlin`. The deeper design lives in `docs/`.

## Status

Early and moving. Targets Minecraft 26.1.2 (Kotlin 2.4, Java 25), needs Fabric API. Things will change
out from under you.

## License

MIT — see [LICENSE](LICENSE). © 2026 Kira Yakovenko.
