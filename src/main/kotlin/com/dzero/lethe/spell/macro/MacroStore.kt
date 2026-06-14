package com.dzero.lethe.spell.macro

import com.dzero.lethe.Lethe
import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import java.util.UUID
import net.minecraft.core.UUIDUtil
import net.minecraft.resources.Identifier
import net.minecraft.server.MinecraftServer
import net.minecraft.util.datafix.DataFixTypes
import net.minecraft.world.level.saveddata.SavedData
import net.minecraft.world.level.saveddata.SavedDataType

/**
 * Per-player set of user glyphs (macros), keyed by player UUID. Stored server-authoritatively in the
 * overworld save (like [com.dzero.lethe.spell.lexicon.Lexicon]) so it persists for offline players and
 * never crosses worlds. The Runic Tablet is only the editor UI — the macros themselves live here. See
 * docs/user-glyphs.md.
 */
class MacroStore(macros: Map<UUID, List<UserGlyph>> = emptyMap()) : SavedData() {
  private val byPlayer: MutableMap<UUID, MutableList<UserGlyph>> =
      macros.mapValuesTo(mutableMapOf()) { it.value.toMutableList() }

  fun list(player: UUID): List<UserGlyph> = byPlayer[player].orEmpty()

  fun get(player: UUID, id: String): UserGlyph? = byPlayer[player]?.firstOrNull { it.id == id }

  /** A fresh macro id unique among [player]'s macros — the per-player handle in `lethe:u/<id>`. */
  fun newId(player: UUID): String {
    val taken = byPlayer[player].orEmpty().mapTo(HashSet()) { it.id }
    var id: String
    do { id = UUID.randomUUID().toString().substring(0, 8) } while (id in taken)
    return id
  }

  /** Insert [glyph], or replace the player's existing macro with the same [UserGlyph.id]. */
  fun upsert(player: UUID, glyph: UserGlyph) {
    val list = byPlayer.getOrPut(player) { mutableListOf() }
    val i = list.indexOfFirst { it.id == glyph.id }
    if (i >= 0) list[i] = glyph else list += glyph
    setDirty()
  }

  /** Remove the player's macro with [id]; returns true iff one was removed. */
  fun delete(player: UUID, id: String): Boolean {
    val removed = byPlayer[player]?.removeIf { it.id == id } ?: false
    if (removed) setDirty()
    return removed
  }

  private fun snapshot(): Map<UUID, List<UserGlyph>> = byPlayer

  companion object {
    private val ID = Identifier.fromNamespaceAndPath(Lethe.MOD_ID, "user_glyphs")

    val CODEC: Codec<MacroStore> =
        RecordCodecBuilder.create { inst ->
          inst
              .group(
                  Codec.unboundedMap(UUIDUtil.STRING_CODEC, UserGlyph.CODEC.listOf())
                      .optionalFieldOf("macros", emptyMap())
                      .forGetter { it.snapshot() },
              )
              .apply(inst) { map -> MacroStore(map) }
        }

    // Lazy so the codec/CRUD stay usable headlessly (a `/lethe macrotest` proof never touches the
    // SavedDataType, which pulls DataFixTypes); only `of` needs it.
    private val TYPE by lazy { SavedDataType(ID, { MacroStore() }, CODEC, DataFixTypes.LEVEL) }

    /** The server's per-player macro store, created empty on first access. */
    fun of(server: MinecraftServer): MacroStore = server.overworld().dataStorage.computeIfAbsent(TYPE)
  }
}
