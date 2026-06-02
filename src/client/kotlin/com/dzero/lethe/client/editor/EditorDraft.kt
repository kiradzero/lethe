package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.GlyphInstance
import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.NumberNode
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.Slot
import com.google.gson.GsonBuilder
import net.fabricmc.loader.api.FabricLoader
import java.nio.file.Files

/**
 * Client-side draft persistence (item 5). Serialises the editor *authoring* tree (not the lowered IR
 * — that is strict + reshaped and could not round-trip an incomplete draft), every node's absolute
 * world position, the free-comment strokes, and the camera view to a single JSON file. Saved on
 * close-without-commit, deleted on commit, reloaded on G. [Slot]s are not stored — they regenerate
 * from glyph metadata; only filled children (by slot index) are persisted. Reusable by the future
 * spellbook.
 */
object EditorDraft {

  // ── wire DTOs (Gson) ───────────────────────────────────────────────────────
  private class CameraDto(val panX: Float, val panY: Float, val scale: Float)
  private class GlyphDto(val glyph: String, val inputs: List<NodeDto?>)
  private class NodeDto(
      val x: Float, val y: Float, val glyph: String,
      val inputs: List<NodeDto?>, val subject: GlyphDto?,
      val digits: List<String>? = null, // non-null → a number circle (3.0); other fields unused
  )
  private class RootDto(
      val x: Float, val y: Float, val effects: List<GlyphDto>, val target: GlyphDto?,
      val embed: String?, val activation: String?, val conditions: List<String>,
  )
  private class DraftDto(val camera: CameraDto, val root: RootDto, val comments: List<List<IntArray>>)

  private val gson = GsonBuilder().setPrettyPrinting().create()
  private val path get() = FabricLoader.getInstance().configDir.resolve("lethe_editor_draft.json")

  // ── capture (current state → file) ──────────────────────────────────────────
  fun capture(root: RootNode, layout: EditorLayout, comments: List<List<Pair<Int, Int>>>, camera: Camera) {
    val dto = DraftDto(
        CameraDto(camera.panX, camera.panY, camera.scale),
        serializeRoot(root, layout),
        comments.map { stroke -> stroke.map { intArrayOf(it.first, it.second) } },
    )
    Files.writeString(path, gson.toJson(dto))
  }

  private fun serializeRoot(root: RootNode, layout: EditorLayout): RootDto {
    val p = layout.pos(root)
    return RootDto(
        p.x, p.y,
        root.glyphs.map { serializeGlyph(it, layout) },
        root.triangle?.let { serializeGlyph(it, layout) },
        root.embed?.id, root.activation, root.spellConditions.toList(),
    )
  }

  private fun serializeGlyph(gi: GlyphInstance, layout: EditorLayout): GlyphDto =
      GlyphDto(gi.id, gi.inputs.map { it.child?.let { c -> serializeNode(c, layout) } })

  private fun serializeNode(node: Node, layout: EditorLayout): NodeDto {
    val p = layout.pos(node)
    if (node is NumberNode) // 3.0: store the ordered digit ids; no head/inputs/subject
        return NodeDto(p.x, p.y, "lethe:number", emptyList(), null, node.glyphs.map { it.id })
    val head = node.head!!   // regular nodes always carry exactly one head glyph
    return NodeDto(
        p.x, p.y, head.id,
        head.inputs.map { it.child?.let { c -> serializeNode(c, layout) } },
        node.triangle?.let { serializeGlyph(it, layout) },
    )
  }

  // ── load (file → tree/layout/camera) ─────────────────────────────────────────
  /**
   * Rebuild the draft into [root]/[layout]/[camera]; returns the comment strokes, or null when there
   * is no draft or it failed to parse. The given [root] must be empty.
   */
  fun load(root: RootNode, layout: EditorLayout, camera: Camera): List<List<Pair<Int, Int>>>? {
    val p = path
    if (!Files.exists(p)) return null
    val dto = try {
      gson.fromJson(Files.readString(p), DraftDto::class.java)
    } catch (e: Exception) {
      return null
    } ?: return null
    applyRoot(dto.root, root, layout)
    camera.restore(dto.camera.panX, dto.camera.panY, dto.camera.scale)
    return dto.comments.map { stroke -> stroke.map { it[0] to it[1] } }
  }

  private fun applyRoot(dto: RootDto, root: RootNode, layout: EditorLayout) {
    layout.seedAt(root, dto.x, dto.y)
    dto.effects.forEach { fillInputs(root.addEffect(it.glyph), it.inputs, layout) }
    // 1.1: the root no longer has a target; any legacy dto.target is ignored.
    dto.embed?.let { root.embed = GlyphInstance(it) }
    dto.activation?.let { root.activation = it }
    dto.conditions.forEach { root.addSpellCondition(it) }
  }

  private fun fillInputs(gi: GlyphInstance, inputs: List<NodeDto?>, layout: EditorLayout) {
    inputs.forEachIndexed { i, childDto ->
      if (childDto != null && i < gi.inputs.size) restoreNode(gi.input(i), childDto, layout)
    }
  }

  private fun restoreNode(slot: Slot, dto: NodeDto, layout: EditorLayout) {
    if (dto.digits != null) { // 3.0: a number circle
      val num = slot.dropNumber(*dto.digits.toTypedArray())
      layout.seedAt(num, dto.x, dto.y)
      return
    }
    val node = slot.drop(dto.glyph)
    node.head?.let { fillInputs(it, dto.inputs, layout) }
    dto.subject?.let { node.setSubject(it.glyph); node.triangle?.let { tri -> fillInputs(tri, it.inputs, layout) } }
    layout.seedAt(node, dto.x, dto.y)
  }

  fun clear() {
    Files.deleteIfExists(path)
  }
}
