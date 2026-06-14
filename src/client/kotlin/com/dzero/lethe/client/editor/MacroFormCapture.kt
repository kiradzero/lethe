package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.glyph.GlyphForm
import net.minecraft.client.gui.GuiGraphicsExtractor

/**
 * The macro editor's root gesture: drawing the macro's **identity form**. A zoomed-in LMB drag inside
 * the macro circle snaps to grid moves (shared [StrokePad]) and, on release, the built [GlyphForm]
 * replaces the macro's form via [onForm]. Mirrors [CommitGesture]'s shape (`active`/`begin`/`append`/
 * `finish`/`draw`); the host screen wires it through the [EditorShell] root-gesture hooks and gates
 * [begin] to the circle so body-glyph strokes elsewhere fall through to [StrokeCapture].
 *
 * Recognition / collision against the player's other glyphs is a later subtask — here a drawn form is
 * simply accepted as the new identity.
 */
class MacroFormCapture(
    private val camera: Camera,
    private val onForm: (form: GlyphForm, drawnCentre: EditorLayout.P) -> Unit,
) {
  private val pad = StrokePad()

  val active: Boolean
    get() = pad.active

  /** Start drawing the form at the click (the caller has already confirmed it's inside the circle). */
  fun begin(wx: Float, wy: Float) = pad.begin(wx, wy)

  fun append(wx: Float, wy: Float) = pad.append(wx, wy)

  /** Release: a usable stroke becomes the macro's new form (with its drawn centre, for the fly-in). */
  fun finish() {
    pad.finish()?.let { onForm(it.form, it.centroid) }
  }

  fun draw(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, t: Float) =
      pad.drawLive(g, camera, mouseX, mouseY, t)
}
