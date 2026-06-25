package com.dzero.lethe.config

/**
 * Live, mutable tuning values — the single source of truth read by game logic and the headless JUnit
 * proofs. **Pure**: no MidnightLib/MC imports, so tests read it directly and nothing has to register a
 * config to exercise the defaults.
 *
 * The config UI layer ([com.dzero.lethe.config.LetheConfig], MidnightLib) is an *adapter*: on load and
 * on every save it copies its fields into here. Defaults below mirror the original `const val`s, so a
 * fresh install (or a test) behaves exactly as before the config existed.
 */
object LetheTunables {
  // ── Server: submitted-tree structural caps ([com.dzero.lethe.spell.ir.SigilLimits]) ──
  var maxDepth = 48
  var maxNodes = 512
  var maxArgs = 32
  var maxGlyphLen = 64

  // ── Server: spellbook storage caps ([com.dzero.lethe.spell.library.SpellbookContent]) ──
  var maxNameLen = 64
  var maxPayloadLen = 16384
  var maxSpells = 64

  // ── Server: write_runic_tablet recording cost (μ) ([com.dzero.lethe.spell.runtime.SpellSubmission]) ──
  // cost = recordBase + recordPerMana × the subtree's functional (perCast) mana — a flat toll plus a
  // surcharge that scales with how much the recorded tree computes.
  var recordBase = 40.0
  var recordPerMana = 8.0

  // ── Server: casting tablet ([com.dzero.lethe.block.CastingTabletBlockEntity], subtask 4b) ──
  // Ticks between auto-cast attempts while a tablet has a redstone signal. 1 = every tick (a
  // continuous barrier/field). Throughput (the reserve's refill rate) is the real balance lever — it
  // caps sustained spend, so a too-hungry every-tick spell stalls until the reserve recovers.
  var tabletCastInterval = 1
  // μ of reserve capacity per storage block (rod length → μ). Raw block count is far below the 100 μ
  // player MANA_MAX baseline, so a short rod could never afford a normal spell; this scales the buffer
  // (a length-4 rod → 100 μ at the default). Capacity caps a single synchronous cast's spend.
  var storageCapacityPerBlock = 25.0

  // ── Server: altar subsystem overdraw budget ([com.dzero.lethe.spell.runtime.OverdrawBudget], 4c/A3) ──
  // Each core tick the core sums its tablets' planned μ for this tick. If that draw exceeds the rated
  // throughput by more than overdrawHaltThreshold× (or exceeds the stored reserve), the subsystem HALTs:
  // nothing casts and in-flight (time-spread) casts are wiped, for overdrawHaltDurationTicks ticks. Between
  // 1× and the threshold, all still cast but the heaviest tablet's overdrawLevel climbs (0..overdrawMaxLevel)
  // as a near-halt warning (debug/readout now; VFX later). The halt currently self-clears after the
  // duration; a manual player re-trigger replaces the auto-clear later.
  var overdrawHaltThreshold = 1.5
  var overdrawHaltDurationTicks = 40L
  var overdrawMaxLevel = 5

  // ── Server: mana lattice efficiency ([com.dzero.lethe.spell.mana.ManaLattice]) ──
  // Effect-glyph (perTarget) spend efficiency by purity tier (ν): drained = nominal / efficiency, so a
  // higher value spends further. Aspect is 1:1; Chaos is the premium floor (docs/mana-economy.md §5).
  var effEffChaos = 0.125
  var effEffSchool = 0.5
  var effEffAspect = 1.0
  // Functional/structural-glyph (perCast) spend efficiency by tier: Chaos is the 1:1 baseline (no
  // premium) so idle/overhead glyphs always cost a little; purer ichor is cheaper but conserved — the
  // resolver spends Chaos *first* for functional cost (opposite of effect cost).
  var funcEffChaos = 1.0
  var funcEffSchool = 1.5
  var funcEffAspect = 2.0
  // Decomposition loss per down-step (Chaos→school→aspect). Synthesis up is lossless. Must stay < 0.5
  // or refining-down never beats spending school directly (docs/mana-economy.md §4).
  var manaDecompLoss = 0.1

  // ── Client: editor easter egg + audio ([com.dzero.lethe.spell.sound.EasterEggMelodies], StrokePad) ──
  var easterEggEnabled = true
  var easterEggProbability = 0.025
  var editorSoundVolume = 1.0f
}
