# Lethe

A Fabric mod for Minecraft 26.1.2 (Kotlin / Java 25) that turns spellcasting into a small
visual programming language: spells are **nested sigil trees** you draw by hand, and how
complex a spell is determines how much mana it costs and how likely it is to *drift* (misfire).

## What's in it

- **Sigil language.** Spells compile from a tree of glyphs: effects (heal, damage, ignite,
  teleport, explosion, place/remove water, break block…), entity selectors (self / looked-at /
  area), numbers written digit-by-digit, arithmetic and vector operators, entity accessors
  (position, eyes, view direction, health), comparisons + `if_else` branching, a `timer` for
  delayed execution, and **Gambit** value-reuse (share one computed value across the tree).
- **Glyph drawing.** Each glyph is a single-stroke figure on a 16-neighbour grid. In the editor
  you zoom in and trace the stroke; it's recognized translation/direction-invariantly and placed
  into the slot you drew it in.
- **Metrics.** Pure functions score every spell — ξ (tree complexity), μ (mana), and a drift
  probability calibrated so that "spell power = complexity" lands at a 50% misfire chance.
- **Spell editor.** A retained-mode radial-mandala GUI (open with **G**) with a live tree panel,
  per-element error badges, node comments, collapsing, and generative per-stroke audio.
- **The Lethe book.** A player-facing spellbook item: author, name, store, and reorder spells,
  with a **Lexicon** tab that animates each unlocked glyph's stroke (Hexcasting-style trace).
- **Progression.** Glyphs are unlocked per-world; `/cast` gates on the world's lexicon.

## Commands

- `/cast <sigil>` — cast a spell from an S-expression (player only).
- `/inspect <sigil>` — show a spell's metrics without casting.
- `/lethe unlock <glyph>|all`, `/lethe reset`, `/lethe lexicon`, `/lethe book` — progression + UI.
- `/lethe formtest` / `layouttest` / `soundtest` / `metricstest` — headless proofs of the pure
  subsystems (glyph forms, layout, audio, metrics).

## Building

```bash
./gradlew build          # full build (validates mixins/resources)
./gradlew compileKotlin compileClientKotlin   # fast compile check
```

Client-only code (the editor and renderers) lives under `src/client` and compiles with
`compileClientKotlin`. See `CLAUDE.md` for architecture notes and `ROADMAP.md` for the design.

## License

MIT — see [LICENSE](LICENSE). © 2026 Kira Yakovenko.
