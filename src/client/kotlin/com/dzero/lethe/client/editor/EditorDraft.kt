package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.ConditionNode
import com.dzero.lethe.spell.editor.GambitNode
import com.dzero.lethe.spell.editor.GlyphInstance
import com.dzero.lethe.spell.editor.MacroRoot
import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.NumberNode
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.Slot
import com.dzero.lethe.spell.editor.UNSET_ID
import com.google.gson.GsonBuilder
import net.fabricmc.loader.api.FabricLoader
import java.nio.file.Files

/**
 * Client-side draft persistence (item 5). Serialises the editor *authoring* tree (not the lowered IR
 * — that is strict + reshaped and could not round-trip an incomplete draft), the free-comment strokes,
 * and the camera view to a single JSON file. Saved on close-without-commit, deleted on commit,
 * reloaded on G. Node **positions are not stored** — they are derived every frame by [EditorLayout]
 * easing toward the pure [com.dzero.lethe.spell.editor.SpellLayout], so a draft simply animates in.
 * [Slot]s aren't stored either — they regenerate from glyph metadata; only filled children (by slot
 * index) are persisted. Reusable by the future spellbook.
 */
object EditorDraft {

  // ── wire DTOs (Gson) ───────────────────────────────────────────────────────
  private class CameraDto(val panX: Float, val panY: Float, val scale: Float)
  // [id] = stable node id (step 5); nullable so a missing field (pre-id draft) reads as unassigned —
  // Gson ignores Kotlin defaults and would write 0 for a non-null Int, colliding with a real id.
  private class GlyphDto(val glyph: String, val inputs: List<NodeDto?>, val id: Int? = null)
  private class NodeDto(
      val glyph: String,
      val inputs: List<NodeDto?>,
      val digits: List<String>? = null, // non-null → a number circle (3.0); other fields unused
      val tokens: List<NodeDto>? = null, // non-null → a ConditionNode (Type-2); inputs = [then, else]
      val id: Int? = null, // stable node id (step 5); null = unassigned (see GlyphDto)
  )
  private class RootDto(
      val effects: List<GlyphDto>,
      val embed: String?, val activation: String?, val conditions: List<String>,
      val nextStableId: Int? = null, // the spell's stable-id counter (step 5); null on pre-id drafts
      val embedId: Int? = null, // the embed glyph's stable id
      val rootId: Int? = null, // the RootNode's own stable id (whole-spell anchor)
  )
  // 1.8: a note anchored to a graph element, addressed by a structural [path] (effect index then
  // slot-index / subject steps) so it round-trips object identity through the rebuild.
  private class CommentDto(val path: List<String>, val text: String)
  // Gambit: structural [path] to the gambit leaf + the [source] it reuses (null = unbound). Both are
  // resolved after the tree rebuilds, so a forward reference (source lowered later) round-trips.
  private class GambitDto(val path: List<String>, val source: List<String>?)
  private class DraftDto(
      val camera: CameraDto,
      val root: RootDto,
      val comments: List<CommentDto>,
      val gambits: List<GambitDto>? = null, // null on drafts written before gambits existed
      val collapsed: List<List<String>>? = null, // paths of folded effects/nodes (2b)
  )

  // A saved library spell: the authoring tree + comments + gambit bindings only — NO camera/collapsed
  // (those are editor view-state, not part of the spell). Reuses the same tree DTOs as the draft.
  private class SpellDto(
      val root: RootDto,
      val comments: List<CommentDto>,
      val gambits: List<GambitDto>?,
  )

  // A saved macro's authoring tree: just the single body child (+ ids) plus comments/gambits — the
  // [MacroRoot] counterpart of [SpellDto]. Reuses the same NodeDto/restore path.
  private class MacroDto(
      val body: NodeDto?,
      val nextStableId: Int? = null,
      val rootId: Int? = null,
      val gambits: List<GambitDto>? = null,
      val comments: List<CommentDto>? = null,
  )

  private val gson = GsonBuilder().setPrettyPrinting().create()
  private val path get() = FabricLoader.getInstance().configDir.resolve("lethe_editor_draft.json")

  // ── spell payload (tree → opaque string, for the book's server-side library) ──
  /** Serialise [root] + [comments] to the opaque JSON the [SpellLibrary] stores (S4). */
  fun serializeSpell(root: RootNode, comments: Map<Any, String>): String {
    val dto =
        SpellDto(
            serializeRoot(root),
            comments.mapNotNull { (target, text) -> pathOf(root, target)?.let { CommentDto(it, text) } },
            collectGambits(root).mapNotNull { g ->
              pathOf(root, g)?.let { gp -> GambitDto(gp, g.source?.let { pathOf(root, it) }) }
            },
        )
    return gson.toJson(dto)
  }

  /** Serialise a macro's authoring tree ([root].body + comments + gambits) to the opaque payload
   *  [UserGlyph][com.dzero.lethe.spell.macro.UserGlyph] stores for re-editing. */
  fun serializeMacro(root: MacroRoot, comments: Map<Any, String>): String {
    val dto =
        MacroDto(
            root.body.child?.let { serializeNode(it) },
            root.nextStableId,
            root.stableId.idOrNull(),
            collectGambits(root).mapNotNull { g ->
              pathOf(root, g)?.let { gp -> GambitDto(gp, g.source?.let { pathOf(root, it) }) }
            },
            comments.mapNotNull { (target, text) -> pathOf(root, target)?.let { CommentDto(it, text) } },
        )
    return gson.toJson(dto)
  }

  /** Rebuild a macro payload into [root] (must be empty); returns notes as (anchor → text). */
  fun loadMacro(root: MacroRoot, json: String): List<Pair<Any, String>> {
    val dto = try {
      gson.fromJson(json, MacroDto::class.java)
    } catch (e: Exception) {
      return emptyList()
    } ?: return emptyList()
    dto.body?.let { restoreNode(root.body, it) }
    root.nextStableId = dto.nextStableId ?: 0
    root.stableId = dto.rootId ?: UNSET_ID
    root.assignIds()
    dto.gambits.orEmpty().forEach { gd ->
      (resolve(root, gd.path) as? GambitNode)?.source = gd.source?.let { resolve(root, it) as? Node }
    }
    return dto.comments.orEmpty().mapNotNull { cd -> resolve(root, cd.path)?.let { it to cd.text } }
  }

  /** Rebuild a spell payload into [root] (must be empty); returns notes as (anchor → text). */
  fun loadSpell(root: RootNode, json: String): List<Pair<Any, String>> {
    val dto = try {
      gson.fromJson(json, SpellDto::class.java)
    } catch (e: Exception) {
      return emptyList()
    } ?: return emptyList()
    applyRoot(dto.root, root)
    dto.gambits.orEmpty().forEach { gd ->
      (resolve(root, gd.path) as? GambitNode)?.source = gd.source?.let { resolve(root, it) as? Node }
    }
    return dto.comments.orEmpty().mapNotNull { cd -> resolve(root, cd.path)?.let { it to cd.text } }
  }

  // ── capture (current state → file) ──────────────────────────────────────────
  /** [comments] maps each anchor element (effect/node/subject) to its note text; anchors whose path
   *  can't be found are dropped. */
  fun capture(root: RootNode, comments: Map<Any, String>, camera: Camera, collapsed: List<Any>) {
    val dto = DraftDto(
        CameraDto(camera.panX, camera.panY, camera.scale),
        serializeRoot(root),
        comments.mapNotNull { (target, text) -> pathOf(root, target)?.let { CommentDto(it, text) } },
        collectGambits(root).mapNotNull { g ->
          pathOf(root, g)?.let { gp -> GambitDto(gp, g.source?.let { pathOf(root, it) }) }
        },
        collapsed.mapNotNull { pathOf(root, it) },
    )
    Files.writeString(path, gson.toJson(dto))
  }

  /** Every [GambitNode] in the tree (leaves, depth-first) — for persisting their source bindings. */
  private fun collectGambits(root: RootNode): List<GambitNode> {
    val out = mutableListOf<GambitNode>()
    fun visit(node: Node) {
      if (node is GambitNode) { out += node; return }
      node.slots().forEach { it.child?.let(::visit) }
      if (node is ConditionNode) node.tokens.forEach(::visit)
    }
    visit(root)
    return out
  }

  // ── comment anchor paths (mirror the serialize traversal) ────────────────────
  /** Structural path to [target] (a node / effect / subject [GlyphInstance]) from [root], or null. */
  private fun pathOf(root: RootNode, target: Any): List<String>? {
    if (root is MacroRoot) return root.body.child?.let { inNode(it, listOf("b"), target) }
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
    // Traverse the node's own child slots (a ConditionNode's then/else; a NumberNode has none — its
    // digits aren't addressable anchors).
    node.slots().forEachIndexed { s, slot -> slot.child?.let { inNode(it, path + "s$s", target)?.let { r -> return r } } }
    // A ConditionNode's compound-operand tokens (length/plus) sprout addressable children inside them;
    // descend into each token under a "k<index>" step so their subtrees (incl. gambits) round-trip.
    if (node is ConditionNode)
        node.tokens.forEachIndexed { k, tok -> inNode(tok, path + "k$k", target)?.let { r -> return r } }
    return null
  }

  /** Resolve a stored [path] back to its live element in [root], or null if the tree no longer has it. */
  private fun resolve(root: RootNode, path: List<String>): Any? {
    val first = path.firstOrNull() ?: return null
    var cur: Any =
        if (first == "b") (root as? MacroRoot)?.body?.child ?: return null // macro body root
        else {
          if (!first.startsWith("e")) return null
          root.glyphs.getOrNull(first.drop(1).toIntOrNull() ?: return null) ?: return null
        }
    for (step in path.drop(1)) {
      cur = when {
        step.startsWith("k") -> { // into a ConditionNode's compound-operand token
          val i = step.drop(1).toIntOrNull() ?: return null
          (cur as? ConditionNode)?.tokens?.getOrNull(i) ?: return null
        }
        step.startsWith("s") -> {
          val i = step.drop(1).toIntOrNull() ?: return null
          val slots = when (cur) { is GlyphInstance -> cur.inputs; is Node -> cur.slots(); else -> return null }
          slots.getOrNull(i)?.child ?: return null
        }
        else -> return null
      }
    }
    return cur
  }

  /** A stable id for the wire form: null when still [UNSET_ID] so it serialises as an absent field. */
  private fun Int.idOrNull(): Int? = takeIf { it != UNSET_ID }

  private fun serializeRoot(root: RootNode): RootDto =
      RootDto(
          root.glyphs.map { serializeGlyph(it) },
          root.embed?.id, root.activation, root.spellConditions.toList(),
          nextStableId = root.nextStableId,
          embedId = root.embed?.stableId?.idOrNull(),
          rootId = root.stableId.idOrNull(),
      )

  private fun serializeGlyph(gi: GlyphInstance): GlyphDto =
      GlyphDto(gi.id, gi.inputs.map { it.child?.let { c -> serializeNode(c) } }, gi.stableId.idOrNull())

  private fun serializeNode(node: Node): NodeDto = when (node) {
    is NumberNode -> // 3.0: store the ordered digit ids; no head/inputs
        NodeDto("lethe:number", emptyList(), digits = node.glyphs.map { it.id }, id = node.stableId.idOrNull())
    is ConditionNode -> // Type-2: store the comparison tokens + the two branch slots (inputs)
        NodeDto(
            "lethe:condition",
            listOf(node.thenSlot, node.elseSlot).map { it.child?.let { c -> serializeNode(c) } },
            tokens = node.tokens.map { serializeNode(it) },
            id = node.stableId.idOrNull(),
        )
    else -> {
      val head = node.head!! // a regular node always carries exactly one head glyph
      NodeDto(head.id, head.inputs.map { it.child?.let { c -> serializeNode(c) } }, id = node.stableId.idOrNull())
    }
  }

  // ── load (file → tree/camera) ────────────────────────────────────────────────
  /**
   * Rebuild the draft into [root]/[camera]; returns each note as (anchor element → text), resolved
   * against the rebuilt tree (unresolved anchors dropped), or null when there is no draft or it failed
   * to parse. The given [root] must be empty. Node positions are not restored — the layout eases them in.
   */
  fun load(root: RootNode, camera: Camera, layout: EditorLayout): List<Pair<Any, String>>? {
    val p = path
    if (!Files.exists(p)) return null
    val dto = try {
      gson.fromJson(Files.readString(p), DraftDto::class.java)
    } catch (e: Exception) {
      return null
    } ?: return null
    applyRoot(dto.root, root)
    // Bind gambits now that every node exists (forward references resolve); unresolved → unbound.
    dto.gambits.orEmpty().forEach { gd ->
      (resolve(root, gd.path) as? GambitNode)?.source = gd.source?.let { resolve(root, it) as? Node }
    }
    // Restore the folded subtrees (2b) by structural path.
    dto.collapsed.orEmpty().forEach { cp -> resolve(root, cp)?.let { layout.collapse(it) } }
    camera.restore(dto.camera.panX, dto.camera.panY, dto.camera.scale)
    return dto.comments.orEmpty().mapNotNull { cd -> resolve(root, cd.path)?.let { it to cd.text } }
  }

  private fun applyRoot(dto: RootDto, root: RootNode) {
    dto.effects.forEach { gd ->
      val eff = root.addEffect(gd.glyph).apply { stableId = gd.id ?: UNSET_ID }
      fillInputs(eff, gd.inputs)
    }
    dto.embed?.let { root.embed = GlyphInstance(it).apply { stableId = dto.embedId ?: UNSET_ID } }
    dto.activation?.let { root.activation = it }
    dto.conditions.forEach { root.addSpellCondition(it) }
    root.stableId = dto.rootId ?: UNSET_ID
    // Restore the id counter, then fill any UNSET unit (a pre-id draft has none stored) so load always
    // yields a fully-id'd, consistent tree. Idempotent: a post-id draft restored its ids exactly above,
    // so this is a no-op there and the round-trip is lossless.
    root.nextStableId = dto.nextStableId ?: 0
    root.assignIds()
  }

  private fun fillInputs(gi: GlyphInstance, inputs: List<NodeDto?>) {
    inputs.forEachIndexed { i, childDto ->
      if (childDto != null && i < gi.inputs.size) restoreNode(gi.input(i), childDto)
    }
  }

  private fun restoreNode(slot: Slot, dto: NodeDto) {
    val id = dto.id ?: UNSET_ID
    if (dto.glyph == "lethe:gambit") { // a gambit reference — rebuilt unbound; source bound after load
      slot.dropGambit().stableId = id
      return
    }
    if (dto.digits != null) { // 3.0: a number circle
      slot.dropNumber(*dto.digits.toTypedArray()).stableId = id
      return
    }
    if (dto.tokens != null) { // Type-2: a ConditionNode — tokens + the two branch slots (inputs)
      val cond = slot.dropCondition().apply { stableId = id }
      dto.inputs.getOrNull(0)?.let { restoreNode(cond.thenSlot, it) }
      dto.inputs.getOrNull(1)?.let { restoreNode(cond.elseSlot, it) }
      dto.tokens.forEach { td -> fillNode(cond.addToken(td.glyph).apply { stableId = td.id ?: UNSET_ID }, td) }
      return
    }
    fillNode(slot.drop(dto.glyph).apply { stableId = id }, dto)
  }

  /** Fill an already-created regular [node] from its [dto]: head inputs (an accessor's ENTITY among them). */
  private fun fillNode(node: Node, dto: NodeDto) {
    node.head?.let { fillInputs(it, dto.inputs) }
  }

  fun clear() {
    Files.deleteIfExists(path)
  }
}
