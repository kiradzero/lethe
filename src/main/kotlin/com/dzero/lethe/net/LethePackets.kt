package com.dzero.lethe.net

import com.dzero.lethe.item.ModDataComponents
import com.dzero.lethe.item.SpellbookItem
import com.dzero.lethe.spell.ir.SigilNode
import com.dzero.lethe.spell.lexicon.Lexicon
import com.dzero.lethe.spell.glyph.GlyphForm
import com.dzero.lethe.spell.glyph.GlyphForms
import com.dzero.lethe.spell.glyph.ValueType
import com.dzero.lethe.spell.compiler.SigilCompiler
import com.dzero.lethe.spell.macro.MacroStore
import com.dzero.lethe.spell.macro.UserGlyph
import com.dzero.lethe.spell.metrics.SpellMetrics
import com.dzero.lethe.spell.library.SavedSpell
import com.dzero.lethe.spell.library.SpellbookContent
import com.dzero.lethe.spell.runtime.SpellSubmission
import com.dzero.lethe.spell.runtime.feedback
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.item.ItemStack
import net.silkmc.silk.network.packet.c2sPacket
import net.silkmc.silk.network.packet.s2cPacket

/**
 * Central registry for Lethe's packets (SilkMC, kotlinx-serialization / CBOR). Each definition is a
 * top-level `val`; constructing it self-registers, so referencing this object on either side wires
 * the encode/decode pair. [initialize] (called from common init) attaches the server-side receivers.
 *
 * Spell storage lives on the **held spellbook item** ([SpellbookItem]'s [ModDataComponents.SPELLBOOK]
 * component), owner-bound — not in world data — so it persists in inventory NBT and travels with the
 * book. All book operations target whichever spellbook the player is holding.
 */
object LethePackets {

  private fun id(path: String) = Identifier.fromNamespaceAndPath("lethe", path)

  /** C2S editor commit (M5.3.6): the client sends its strictly-lowered, locally-validated tree. */
  val submitSpell = c2sPacket<SigilNode>(id("submit_spell"))

  // ── Spellbook ────────────────────────────────────────────────────────────────
  val openBook = c2sPacket<OpenBookMsg>(id("open_book")) // open the held spellbook
  val saveSpell = c2sPacket<SaveSpellMsg>(id("save_spell"))
  val renameSpell = c2sPacket<RenameSpellMsg>(id("rename_spell"))
  val deleteSpell = c2sPacket<DeleteSpellMsg>(id("delete_spell"))
  val reorderSpells = c2sPacket<ReorderSpellsMsg>(id("reorder_spells"))
  val librarySync = s2cPacket<LibrarySync>(id("library_sync")) // S2C snapshot (open or refresh)

  // ── User glyphs / Runic Tablet ───────────────────────────────────────────────
  val openTablet = c2sPacket<OpenTabletMsg>(id("open_tablet"))
  val deleteMacro = c2sPacket<DeleteMacroMsg>(id("delete_macro"))
  val saveMacro = c2sPacket<SaveMacroMsg>(id("save_macro")) // C2S editor commit (new or edit)
  val tabletSync = s2cPacket<TabletSync>(id("tablet_sync")) // S2C macro snapshot (open or refresh)
  val macroRegistry = s2cPacket<MacroRegistrySync>(id("macro_registry")) // S2C recognition overlay for the editor

  /**
   * Push the caster's macro set for the spell editor's per-caster recognition overlay (no body/payload).
   * Return type + ξ footprint are DERIVED from each body here (the single source of truth) so they never
   * go stale; a body that fails to compile (legacy/broken) degrades to ANY/0 rather than blocking sync.
   */
  private fun syncMacroRegistry(player: ServerPlayer) {
    val defs =
        MacroStore.of(player.level().server).list(player.uuid).map { g ->
          val res = SigilCompiler.compileValue(g.body)
          if (res is SigilCompiler.ValueResult.Ok) {
            val s = SpellMetrics.bodyStructure(res.expr, res.bindings)
            MacroDef(g.id, g.name, g.form.code, res.expr.type.name, s.width, s.depthSum)
          } else {
            MacroDef(g.id, g.name, g.form.code, ValueType.ANY.name, 0, 0)
          }
        }
    macroRegistry.send(MacroRegistrySync(defs), player)
  }

  /** Send [player] their macro list: [open] opens the tablet screen, else refreshes an open one. */
  private fun syncTablet(player: ServerPlayer, open: Boolean) {
    val macros =
        MacroStore.of(player.level().server).list(player.uuid).map {
          MacroEntry(it.id, it.name, it.form.code, it.editorPayload)
        }
    tabletSync.send(TabletSync(macros, open), player)
  }

  /** Open the held Runic Tablet: push the player's current macros. */
  fun openTabletFor(player: ServerPlayer) = syncTablet(player, open = true)

  /** The spellbook in [player]'s hands (main first), or null. */
  private fun heldSpellbook(player: ServerPlayer): ItemStack? {
    for (hand in listOf(InteractionHand.MAIN_HAND, InteractionHand.OFF_HAND)) {
      val s = player.getItemInHand(hand)
      if (s.item is SpellbookItem) return s
    }
    return null
  }

  private fun ItemStack.content(): SpellbookContent = get(ModDataComponents.SPELLBOOK) ?: SpellbookContent.EMPTY

  private fun SavedSpell.toEntry() = SpellEntry(id, name, payload)

  private fun sync(player: ServerPlayer, c: SpellbookContent, open: Boolean, savedId: String? = null) {
    val unlocked = Lexicon.of(player.level().server).snapshot()
    librarySync.send(LibrarySync(c.spells.map { it.toEntry() }, open, savedId, unlocked), player)
    // The spell editor opens from the book, so refresh its macro overlay whenever the book state syncs.
    syncMacroRegistry(player)
  }

  /** Open the held spellbook: bind it if unowned, refuse if someone else's, else send its spells. */
  fun openBookFor(player: ServerPlayer) {
    val stack = heldSpellbook(player) ?: return
    var c = stack.content()
    when (c.owner) {
      null -> {
        c = c.copy(owner = player.uuid, ownerName = player.gameProfile.name)
        stack.set(ModDataComponents.SPELLBOOK, c)
      }
      player.uuid -> {}
      else -> {
        player.sendSystemMessage(
            Component.literal("This spellbook belongs to ${c.ownerName}.").withStyle(ChatFormatting.RED)
        )
        return
      }
    }
    sync(player, c, open = true)
  }

  /** Apply [f] to the held spellbook (owner-gated) and reply with a refresh. */
  private inline fun mutate(player: ServerPlayer, open: Boolean, savedId: String? = null, f: (SpellbookContent) -> SpellbookContent) {
    val stack = heldSpellbook(player) ?: return
    val c = stack.content()
    if (c.owner != null && c.owner != player.uuid) return
    val next = f(c)
    stack.set(ModDataComponents.SPELLBOOK, next)
    sync(player, next, open, savedId)
  }

  fun initialize() {
    submitSpell.receiveOnServer { node, ctx ->
      val player = ctx.player
      // The receiver runs in a coroutine; hop to the server thread before touching world state.
      ctx.server.execute {
        val (msg, ok) = SpellSubmission.submit(player, player.level(), node).feedback()
        // A successful cast's readout is delivered asynchronously via the context sink (it may be a
        // delayed cast), so its synchronous message is empty — don't send a blank line for it.
        if (msg.isNotEmpty())
            player.sendSystemMessage(
                Component.literal(msg).withStyle(if (ok) ChatFormatting.GREEN else ChatFormatting.RED)
            )
      }
    }

    openBook.receiveOnServer { _, ctx -> val p = ctx.player; ctx.server.execute { openBookFor(p) } }

    saveSpell.receiveOnServer { msg, ctx ->
      val player = ctx.player
      ctx.server.execute {
        // Save reply is open = true (save happens only from the editor → reopen the book).
        val stack = heldSpellbook(player) ?: return@execute
        val c = stack.content()
        if (c.owner != null && c.owner != player.uuid) return@execute
        val (next, savedId) = c.upsert(msg.id, msg.name, msg.payload)
        stack.set(ModDataComponents.SPELLBOOK, next)
        sync(player, next, open = true, savedId = savedId)
      }
    }
    renameSpell.receiveOnServer { msg, ctx ->
      val p = ctx.player; ctx.server.execute { mutate(p, open = false) { it.rename(msg.id, msg.name) } }
    }
    deleteSpell.receiveOnServer { msg, ctx ->
      val p = ctx.player; ctx.server.execute { mutate(p, open = false) { it.delete(msg.id) } }
    }
    reorderSpells.receiveOnServer { msg, ctx ->
      val p = ctx.player; ctx.server.execute { mutate(p, open = false) { it.reorder(msg.ids) } }
    }

    openTablet.receiveOnServer { _, ctx -> val p = ctx.player; ctx.server.execute { openTabletFor(p) } }
    deleteMacro.receiveOnServer { msg, ctx ->
      val p = ctx.player
      ctx.server.execute {
        MacroStore.of(p.level().server).delete(p.uuid, msg.id)
        syncTablet(p, open = false) // refresh the open tablet
        syncMacroRegistry(p) // keep the editor overlay in step
      }
    }
    saveMacro.receiveOnServer { msg, ctx ->
      val p = ctx.player
      ctx.server.execute {
        val store = MacroStore.of(p.level().server)
        val id = msg.id.ifEmpty { store.newId(p.uuid) } // mint for a new macro, keep for an edit
        val form = GlyphForm.parse(msg.form)
        // Authority-side collision guard: the client's validator already refuses Save, but a stale or
        // crafted client could submit a form that matches a mod glyph or another of this player's macros.
        val taken = GlyphForms.match(form) ?: store.list(p.uuid).firstOrNull { it.id != id && it.form.matches(form) }?.id
        if (taken != null) {
          p.sendSystemMessage(Component.literal("That form is already taken.").withStyle(ChatFormatting.RED))
          syncTablet(p, open = true)
          return@execute
        }
        // Authoritative metrics: compile the body to read its return type and intrinsic ξ (wrapped as a
        // Hold step so the shared ξ_struct pipeline counts it). The client refuses Save on an invalid
        // body, so an Err here is a stale/crafted client → reject rather than store junk metrics.
        val compiled = SigilCompiler.compileValue(msg.body)
        if (compiled !is SigilCompiler.ValueResult.Ok) {
          p.sendSystemMessage(Component.literal("That macro body is invalid.").withStyle(ChatFormatting.RED))
          syncTablet(p, open = true)
          return@execute
        }
        store.upsert(p.uuid, UserGlyph(id, msg.name, form, msg.body, msg.payload))
        syncTablet(p, open = true) // reopen the tablet showing the saved macro (mirrors saveSpell)
        syncMacroRegistry(p) // keep the editor overlay in step
      }
    }
  }
}
