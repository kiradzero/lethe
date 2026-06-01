package com.dzero.lethe.client.render

import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.VertexFormat
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier

/**
 * Custom GUI render pipelines for the editor's Hex-style stroke geometry (docs/spell-editor.md §10).
 *
 * [ZAPPY] mirrors the stock `RenderPipelines.GUI` pipeline (built from `GUI_SNIPPET`: `core/gui`
 * shaders, alpha blend, GUI color target, no depth) drawing **POSITION_COLOR quads**. The GUI renderer
 * (`GuiRenderer.draw`) hardwires the QUADS sequential index buffer for *every* element regardless of the
 * pipeline's mode, so geometry MUST be quads (4 verts → indices 0,1,2,2,3,0); a `Mode.TRIANGLES` pipeline
 * gets reinterpreted through that quad index buffer and shreds into garbage. We express our line bodies as
 * real quads and our fan slices (discs, hex spots) as degenerate quads (4th vertex = 3rd).
 */
object LetheRenderPipelines {

    val ZAPPY: RenderPipeline = RenderPipelines.register(
        RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("lethe", "pipeline/zappy"))
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
            .withCull(false) // mixed winding across quads/degenerate fan slices — never cull
            .build()
    )

    /** Touch the object so its pipelines register during client init (before the first frame). */
    fun init() {}
}
