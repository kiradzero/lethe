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
  var recordBase = 40.0
  var recordPerXi = 8.0

  // ── Client: editor easter egg + audio ([com.dzero.lethe.spell.sound.EasterEggMelodies], StrokePad) ──
  var easterEggEnabled = true
  var easterEggProbability = 0.025
  var editorSoundVolume = 1.0f
}
