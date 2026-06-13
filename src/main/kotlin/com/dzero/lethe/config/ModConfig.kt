package com.dzero.lethe.config

/**
 * Runtime-tunable mod settings. Placeholder for a real (file-backed) config — for now these are
 * plain mutable defaults so the call sites are already wired; externalizing later is a one-liner per
 * field.
 */
object ModConfig {
  /** Whether spell explosions break terrain (TNT-style) or only damage/knockback entities. */
  var explosionGriefing: Boolean = true

  /** Debug: print the interruption roll (frac / P / outcome) to the casting player on each resume. */
  var interruptionDebug: Boolean = false
}
