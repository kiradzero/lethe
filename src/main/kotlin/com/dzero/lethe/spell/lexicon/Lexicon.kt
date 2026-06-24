package com.dzero.lethe.spell.lexicon

import com.dzero.lethe.Lethe
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.ir.SigilNode
import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.resources.Identifier
import net.minecraft.server.MinecraftServer
import net.minecraft.util.datafix.DataFixTypes
import net.minecraft.world.level.saveddata.SavedData
import net.minecraft.world.level.saveddata.SavedDataType

/**
 * Per-world set of unlocked glyph ids. Stored in the overworld's save data and thus shared,
 * server-authoritatively, by every player on the server. Nothing transfers between worlds: a fresh
 * world starts with an empty lexicon and every glyph locked. This is the entire v1 progression gate
 * (M3).
 */
class Lexicon(unlocked: Set<String> = emptySet()) : SavedData() {
  private val unlocked: MutableSet<String> = unlocked.toMutableSet()

  /**
   * Bumped on every mutation (unlock/reset). Lets a cast-time gate cache (a casting tablet re-gating
   * its spell each fire) detect a change with one int compare instead of re-walking the spell tree
   * every interval — see docs/cast-performance.md §L2. Transient: a reload starts at 0, which only
   * forces one re-gate (tablet gate caches are transient too).
   */
  var epoch: Int = 0
    private set

  fun isUnlocked(glyphId: String): Boolean = normalize(glyphId) in unlocked

  fun unlock(glyphId: String): Boolean {
    if (unlocked.add(normalize(glyphId))) {
      epoch++
      setDirty()
      return true
    }
    return false
  }

  /** Unlocks every registered glyph; returns how many were newly added. */
  fun unlockAll(): Int {
    val before = unlocked.size
    GlyphRegistry.all().forEach { unlocked.add(it.id) }
    if (unlocked.size != before) {
      epoch++
      setDirty()
    }
    return unlocked.size - before
  }

  fun reset() {
    if (unlocked.isNotEmpty()) {
      unlocked.clear()
      epoch++
      setDirty()
    }
  }

  fun snapshot(): List<String> = unlocked.sorted()

  /**
   * First glyph id in the tree (full namespaced form) that is not unlocked, or null if every glyph
   * — including technical ones — is unlocked. Walks the raw parsed tree so technical glyphs that
   * the compiler folds into scalars are still gated.
   */
  fun firstLocked(node: SigilNode): String? {
    val full = normalize(node.glyph)
    if (full !in unlocked) return full
    for (child in node.args) firstLocked(child)?.let {
      return it
    }
    return null
  }

  companion object {
    private val ID = Identifier.fromNamespaceAndPath(Lethe.MOD_ID, "lexicon")

    private val CODEC: Codec<Lexicon> =
        RecordCodecBuilder.create { inst ->
          inst
              .group(
                  Codec.STRING.listOf().optionalFieldOf("unlocked", emptyList()).forGetter {
                    it.unlocked.toList()
                  },
              )
              .apply(inst) { list -> Lexicon(list.toSet()) }
        }

    private val TYPE = SavedDataType(ID, { Lexicon() }, CODEC, DataFixTypes.LEVEL)

    /** The world's lexicon, created empty on first access. */
    fun of(server: MinecraftServer): Lexicon = server.overworld().dataStorage.computeIfAbsent(TYPE)

    private fun normalize(id: String): String = if (':' in id) id else "${Lethe.MOD_ID}:$id"
  }
}
