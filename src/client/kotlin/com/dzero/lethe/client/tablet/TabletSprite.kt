package com.dzero.lethe.client.tablet

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier

/**
 * Runic Tablet chrome. Two full-canvas (121×170) layers: [WORKING_AREA] (the slate, drawn behind the
 * scrolling macro grid) and [FRAME] (the bezel, drawn **on top** so grid rows scrolling past the edges
 * are masked by it — no clipping artefacts). The grid lives in the slate's content sub-rect
 * [WORK_X]/[WORK_Y]/[WORK_W]/[WORK_H] (native px).
 */
object TabletSprite {
  private fun id(name: String) = Identifier.fromNamespaceAndPath("lethe", "tablet/$name")

  data class Sprite(val id: Identifier, val w: Int, val h: Int)

  val WORKING_AREA = Sprite(id("working_area"), 121, 170)
  val FRAME = Sprite(id("frame"), 121, 170)

  const val WORK_X = 13
  const val WORK_Y = 16
  const val WORK_W = 95
  const val WORK_H = 138

  /** Blit scaled to [dw]×[dh]. */
  fun blit(g: GuiGraphicsExtractor, x: Int, y: Int, dw: Int, dh: Int, spr: Sprite) =
      g.blitSprite(RenderPipelines.GUI_TEXTURED, spr.id, x, y, dw, dh)
}
