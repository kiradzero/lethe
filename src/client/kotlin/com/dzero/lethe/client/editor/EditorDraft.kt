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
  // 1.8: a note anchored to a graph element, addressed by a structural [path] (effect index then
  // slot-index / subject steps) so it round-trips object identity through the rebuild.
  private class CommentDto(val path: List<String>, val text: String)
  private class DraftDto(val camera: CameraDto, val root: RootDto, val comments: List<CommentDto>)

  private val gson = GsonBuilder().setPrettyPrinting().create()
  private val path get() = FabricLoader.getInstance().configDir.resolve("lethe_editor_draft.json")

  // ── capture (current state → file) ──────────────────────────────────────────
  /** [comments] maps each anchor element (effect/node/subject) to its note text; anchors whose path
   *  can't be found are dropped. */
  fun capture(root: RootNode, layout: EditorLayout, comments: Map<Any, String>, camera: Camera) {
    val dto = DraftDto(
        CameraDto(camera.panX, camera.panY, camera.scale),
        serializeRoot(root, layout),
        comments.mapNotNull { (target, text) -> pathOf(root, target)?.let { CommentDto(it, text) } },
    )
    Files.writeString(path, gson.toJson(dto))
  }

  // ── comment anchor paths (mirror the serialize traversal) ────────────────────
  /** Structural path to [target] (a node / effect / subject [GlyphInstance]) from [root], or null. */
  private fun pathOf(root: RootNode, target: Any): List<String>? {
    root.glyphs.forEachIndexed { e, eff -> inGlyph(eff, listOf("e$e"), target)?.let { return it } }
    return null
  }

  private fun inGlyph(gi: GlyphInstance, path: List<String>, target: Any): List<String>? {
    if (gi === target) return path
    gi.inputs.forEachIndexed { s, slot -> slot.child?.let { inNode(it, path + "s$s", target)?.let { r -> return r } } }
    return null
  }

  private fun inNode(node: Node, path: List<String>, target: Any): List<String>? {
    if (node === target) return path
    if (node is NumberNode) return null
    node.head?.inputs?.forEachIndexed { s, slot -> slot.child?.let { inNode(it, path + "s$s", target)?.let { r -> return r } } }
    node.triangle?.let { inGlyph(it, path + "t", target)?.let { r -> return r } }
    return null
  }

  /** Resolve a stored [path] back to its live element in [root], or null if the tree no longer has it. */
  private fun resolve(root: RootNode, path: List<String>): Any? {
    val first = path.firstOrNull() ?: return null
    if (!first.startsWith("e")) return null
    var cur: Any = root.glyphs.getOrNull(first.drop(1).toIntOrNull() ?: return null) ?: return null
    for (step in path.drop(1)) {
      cur = when {
        step == "t" -> (cur as? Node)?.triangle ?: return null
        step.startsWith("s") -> {
          val i = step.drop(1).toIntOrNull() ?: return null
          val slots = when (cur) { is GlyphInstance -> cur.inputs; is Node -> cur.head?.inputs ?: return null; else -> return null }
          slots.getOrNull(i)?.child ?: return null
        }
        else -> return null
      }
    }
    return cur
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
   * Rebuild the draft into [root]/[layout]/[camera]; returns each note as (anchor element → text),
   * resolved against the rebuilt tree (unresolved anchors dropped), or null when there is no draft or
   * it failed to parse. The given [root] must be empty.
   */
  fun load(root: RootNode, layout: EditorLayout, camera: Camera): List<Pair<Any, String>>? {
    val p = path
    if (!Files.exists(p)) return null
    val dto = try {
      gson.fromJson(Files.readString(p), DraftDto::class.java)
    } catch (e: Exception) {
      return null
    } ?: return null
    applyRoot(dto.root, root, layout)
    camera.restore(dto.camera.panX, dto.camera.panY, dto.camera.scale)
    return dto.comments.orEmpty().mapNotNull { cd -> resolve(root, cd.path)?.let { it to cd.text } }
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
