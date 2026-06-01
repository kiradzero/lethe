package com.dzero.lethe.client.render

import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.render.TextureSetup
import net.minecraft.client.renderer.state.gui.GuiElementRenderState
import org.joml.Matrix3x2fc

/**
 * A custom GUI element (docs/spell-editor.md §10) that emits POSITION_COLOR triangle soup through the
 * [LetheRenderPipelines.ZAPPY] pipeline. [verts] holds interleaved x,y in **world space**; [cols] is one
 * packed ARGB per vertex (so verts.size == cols.size * 2). The captured 2D [pose] carries the editor
 * camera (pan/zoom) baked in `extractRenderState`, so vertices stay world-space and project for free.
 *
 * Submitted via `extractor.guiRenderState.addGuiElement(...)`. Triangles are taken three vertices at a
 * time; painter's-order layering is just the append order (the GUI overlay has no depth test).
 */
class ZappyElement(
    private val verts: FloatArray,
    private val cols: IntArray,
    private val pose: Matrix3x2fc,
    private val bounds: ScreenRectangle,
    private val scissor: ScreenRectangle?,
) : GuiElementRenderState {

    override fun buildVertices(vc: VertexConsumer) {
        for (i in cols.indices) {
            vc.addVertexWith2DPose(pose, verts[i * 2], verts[i * 2 + 1]).setColor(cols[i])
        }
    }

    override fun pipeline(): RenderPipeline = LetheRenderPipelines.ZAPPY
    override fun textureSetup(): TextureSetup = TextureSetup.noTexture()
    override fun scissorArea(): ScreenRectangle? = scissor
    override fun bounds(): ScreenRectangle = bounds
}
