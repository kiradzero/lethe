package com.dzero.lethe.net

import com.dzero.lethe.item.ModDataComponents
import com.dzero.lethe.item.SpellbookItem
import com.dzero.lethe.spell.ir.SigilNode
import com.dzero.lethe.spell.lexicon.Lexicon
import com.dzero.lethe.spell.library.SavedSpell
import com.dzero.lethe.spell.library.SpellbookContent
import com.dzero.lethe.spell.runtime.SpellSubmission
import com.dzero.lethe.spell.runtime.feedback
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.server.MinecraftServer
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

  private val LOG = org.slf4j.LoggerFactory.getLogger("lethe-net")

  private fun id(path: String) = Identifier.fromNamespaceAndPath("lethe", path)

  /**
   * Run a server-side packet handler on the main thread, isolated: a crafted packet that throws is
   * logged and dropped, never propagated onto the server thread (M7 hardening).
   */
  private inline fun guard(server: MinecraftServer, crossinline body: () -> Unit) {
    server.execute {
      try {
        body()
      } catch (t: Throwable) {
        LOG.error("Lethe packet handler failed", t)
      }
    }
  }

  /** Send a red rejection notice to the player (storage caps, ownership, etc.). */
  private fun reject(player: ServerPlayer, reason: String) =
      player.sendSystemMessage(Component.literal(reason).withStyle(ChatFormatting.RED))

  /** C2S editor commit (M5.3.6): the client sends its strictly-lowered, locally-validated tree. */
  val submitSpell = c2sPacket<SigilNode>(id("submit_spell"))

  // ── Spellbook ────────────────────────────────────────────────────────────────
  val openBook = c2sPacket<OpenBookMsg>(id("open_book")) // open the held spellbook
  val saveSpell = c2sPacket<SaveSpellMsg>(id("save_spell"))
  val renameSpell = c2sPacket<RenameSpellMsg>(id("rename_spell"))
  val deleteSpell = c2sPacket<DeleteSpellMsg>(id("delete_spell"))
  val reorderSpells = c2sPacket<ReorderSpellsMsg>(id("reorder_spells"))
  val librarySync = s2cPacket<LibrarySync>(id("library_sync")) // S2C snapshot (open or refresh)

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
      guard(ctx.server) {
        val (msg, ok) = SpellSubmission.submit(player, player.level(), node).feedback()
        // A successful cast's readout is delivered asynchronously via the context sink (it may be a
        // delayed cast), so its synchronous message is empty — don't send a blank line for it.
        if (msg.isNotEmpty())
            player.sendSystemMessage(
                Component.literal(msg).withStyle(if (ok) ChatFormatting.GREEN else ChatFormatting.RED)
            )
      }
    }

    openBook.receiveOnServer { _, ctx -> val p = ctx.player; guard(ctx.server) { openBookFor(p) } }

    saveSpell.receiveOnServer { msg, ctx ->
      val player = ctx.player
      guard(ctx.server) {
        // Save reply is open = true (save happens only from the editor → reopen the book).
        val stack = heldSpellbook(player) ?: return@guard
        val c = stack.content()
        if (c.owner != null && c.owner != player.uuid) return@guard
        // Storage caps: reject an oversized payload or a book already full; names just truncate.
        if (msg.payload.length > SpellbookContent.MAX_PAYLOAD_LEN)
            return@guard reject(player, "Spell too large to save.")
        val isNew = msg.id == null || c.spells.none { it.id == msg.id }
        if (isNew && c.spells.size >= SpellbookContent.MAX_SPELLS)
            return@guard reject(player, "Spellbook is full (${SpellbookContent.MAX_SPELLS} spells).")
        val (next, savedId) = c.upsert(msg.id, SpellbookContent.clampName(msg.name), msg.payload)
        stack.set(ModDataComponents.SPELLBOOK, next)
        sync(player, next, open = true, savedId = savedId)
      }
    }
    renameSpell.receiveOnServer { msg, ctx ->
      val p = ctx.player
      guard(ctx.server) { mutate(p, open = false) { it.rename(msg.id, SpellbookContent.clampName(msg.name)) } }
    }
    deleteSpell.receiveOnServer { msg, ctx ->
      val p = ctx.player; guard(ctx.server) { mutate(p, open = false) { it.delete(msg.id) } }
    }
    reorderSpells.receiveOnServer { msg, ctx ->
      val p = ctx.player; guard(ctx.server) { mutate(p, open = false) { it.reorder(msg.ids) } }
    }
  }
}
