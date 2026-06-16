package com.dzero.lethe.spell.sound

import com.dzero.lethe.config.LetheTunables
import kotlin.random.Random

/**
 * Editor easter egg (sound system): a low-probability override of the per-snap generative tones
 * with a fixed, recognizable melody. When armed, the Nth line drawn plays the Nth melody note
 * regardless of its direction (see [StrokePad]) — so the tune is keyed to *which* stroke segment,
 * not where it points.
 *
 * Pure and headless (covered by `GlyphToneTest`). Pitches are MC frequency *ratios* in the engine's
 * ~[0.5, 2.0] clamp, so a melody's absolute octave can't be reproduced — only its
 * **contour/intervals**. [parse] keeps the relative shape and centers each melody's span on ratio
 * 1.0 to sit mid-range.
 */
object EasterEggMelodies {
  /** Per-stroke chance the easter egg arms on [StrokePad.begin] (config-backed, [LetheTunables]). */
  val PROBABILITY get() = LetheTunables.easterEggProbability

  /** Letter → semitone within an octave (C = 0). Accidentals applied in [semitone]. */
  private val LETTER = mapOf('C' to 0, 'D' to 2, 'E' to 4, 'F' to 5, 'G' to 7, 'A' to 9, 'B' to 11)

  /** Absolute semitone of a note name like `A#7`, `Db4`, `G7` (sharp `#`, flat `b`). */
  private fun semitone(raw: String): Int {
    val name =
        raw.filterNot { it == ',' || it.isWhitespace() } // tolerate stray separators in a token
    val letter = LETTER[name[0].uppercaseChar()] ?: error("bad note: $raw")
    var i = 1
    var accidental = 0
    while (i < name.length && (name[i] == '#' || name[i] == 'b')) {
      accidental += if (name[i] == '#') 1 else -1
      i++
    }
    val octave = name.substring(i).toInt()
    return letter + accidental + 12 * octave
  }

  /**
   * Convenience: parse a whole melody from one string, notes separated by commas and/or whitespace
   * — paste it exactly as written, e.g. `melody("A#7, G7, G7, F7, D#7")`. Delegates to [parse].
   */
  fun melody(notes: String): FloatArray =
      parse(*notes.split(',', ' ', '\n', '\t').filter { it.isNotBlank() }.toTypedArray())

  /**
   * Note names → MC pitch ratios. The melody is normalized to its own span and centered on ratio
   * 1.0 (`2^((s - span/2)/12)`), then clamped to MC's range as a safety net for unusually wide
   * melodies.
   */
  fun parse(vararg names: String): FloatArray {
    val semis = names.map { semitone(it) }
    val lo = semis.min()
    val hi = semis.max()
    val center = (lo + hi) / 2.0
    return FloatArray(semis.size) {
      val ratio = Math.pow(2.0, (semis[it] - center) / 12.0)
      ratio.toFloat().coerceIn(0.5f, 2.0f)
    }
  }

  /** Famous-melody pool. Direction-independent; looped when a stroke outruns the note count. */
  val MELODIES: List<FloatArray> =
      listOf(
          // First test melody. Paste new melodies as plain note-name strings.
          melody(
              "A#7, G7, G7, F7, D#7, A#7, G7, G7, F7, F#7, G7, A#7, G7, G7, F7, D#7, C7, D#7, F7, A#7, D#7, F7, D#7"
          ),
          melody(
              "B3 B3 A#3 B3 F#4 A#3 B3 B3 A#3 G#3 F#3 A#3 B3 A#3 B3 F#4 F#4 G#4 F#4 F4 D#4 B3 C#4 G#3 C#4 D#4 F4 D#4 C#4"
          ),
          melody(
              "E6 B5 C6 D6 C6 B5 A5 A5 C6 E6 D6 C6 B5 C6 D6 E6 C6 A5 A5 D6 F6 A6 G6 F6 E6 C6 E6 D6 C6 B5 C6 D6 E6 C6 A5 A5"
          ),
      )

  /** Roll [PROBABILITY] (when enabled); on a hit return a random melody to arm, else null. */
  fun pick(rng: Random): FloatArray? =
      if (LetheTunables.easterEggEnabled && MELODIES.isNotEmpty() && rng.nextDouble() < PROBABILITY)
          MELODIES.random(rng)
      else null
}
