package com.dzero.lethe.spell.sound

/**
 * Geometry → tone mapping for the spell editor's per-snap audio (sound system, pre-1.6).
 *
 * Pure and deterministic given the key: a stroke's *shape* fully determines its melody, so identical
 * glyphs in the same key always sound identical. No MC or client deps — proved headless by
 * `/lethe soundtest`.
 *
 * Mapping (agreed design):
 *  - **degree** ← the 16-neighbour move direction spread proportionally over the 5 pentatonic degrees
 *    (`dir*5/16`), so a CCW sweep of directions climbs the scale and curves arpeggiate.
 *  - **register** ← stroke radius from the origin, bucketed by [RING] and capped at [REGISTERS].
 *    Contained glyphs stay low; a stroke running far in one direction rises — but each register steps
 *    up only a **perfect fifth** ([REGISTER_STEP]), not a full octave, and caps after [REGISTERS], so
 *    long directional strokes plateau at a gentle ceiling instead of climbing too high. (Fifths keep
 *    it consonant — pentatonic is built on stacked fifths.)
 *  - **key-drift** ← [rootShift] rotates the scale, so the same gesture maps to a different note
 *    across strokes/sessions. Stays in-scale and in MC's pitch clamp.
 *  - **pitch** is a raw frequency ratio (MC's `pitch` param is a ratio, not a semitone index), so the
 *    just-intonation ratios below are exact.
 *
 * All pitches stay well inside MC's ~[0.5, 2.0] clamp (lowest 0.5, ceiling [BASE]·[REGISTER_STEP] · 5/3).
 */
object GlyphTone {
  /** Just-intonation major pentatonic, one octave: 1/1, 9/8, 5/4, 3/2, 5/3. */
  val PENTATONIC = doubleArrayOf(1.0, 9.0 / 8.0, 5.0 / 4.0, 3.0 / 2.0, 5.0 / 3.0)

  /** Lowest register's root multiplier (contained glyphs sit at 0.5..0.833). */
  const val BASE = 0.5

  /** Pitch multiplier per register step: a perfect fifth (gentler than an octave). */
  const val REGISTER_STEP = 1.5

  /** Distinct registers (radius buckets). 2 ⇒ contained + one capped rise. */
  const val REGISTERS = 2

  /** Grid-cell radius spanned by one register. */
  const val RING = 4.0

  /** A note to play: which baked sample, and at what pitch ratio (already in MC's clamp range). */
  data class Note(val sampleIndex: Int, val pitch: Float)

  /** Direction (0..15) → pentatonic degree (0..4), proportional CCW spread. */
  private fun degree(dir: Int) = dir.coerceIn(0, 15) * PENTATONIC.size / 16

  /**
   * The note for a committed stroke segment.
   *
   * @param dir 16-neighbour move index (0..15), as from [GlyphForm.moveIndex].
   * @param radius distance of the new cell from the stroke origin, in grid cells.
   * @param rootShift key-drift rotation of the scale (any int; reduced mod 5).
   */
  fun note(dir: Int, radius: Double, rootShift: Int = 0): Note {
    val d = (degree(dir) + rootShift).mod(PENTATONIC.size)
    val register = (radius / RING).toInt().coerceIn(0, REGISTERS - 1)
    val pitch = BASE * Math.pow(REGISTER_STEP, register.toDouble()) * PENTATONIC[d]
    return Note(0, pitch.toFloat())
  }

  /** Opening tonic for a stroke's start dot: the current key's root in the lowest register. */
  fun start(rootShift: Int = 0): Note {
    val d = rootShift.mod(PENTATONIC.size)
    return Note(0, (BASE * PENTATONIC[d]).toFloat())
  }
}
