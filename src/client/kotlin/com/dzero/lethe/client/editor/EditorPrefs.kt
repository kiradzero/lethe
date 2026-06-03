package com.dzero.lethe.client.editor

import com.google.gson.GsonBuilder
import net.fabricmc.loader.api.FabricLoader
import java.nio.file.Files

/**
 * Lightweight, persistent client UI preferences for the editor (item 1.7) — kept separate from
 * [EditorDraft] so they survive across spells and commits (the draft is cleared on commit), not just
 * within one in-progress spell. Currently just the tree panel's folded state and width.
 */
object EditorPrefs {

  class Dto(val treeFolded: Boolean = true, val treeWidth: Float = 160f)

  private val gson = GsonBuilder().create()
  private val path get() = FabricLoader.getInstance().configDir.resolve("lethe_editor_prefs.json")

  fun load(): Dto =
      try {
        if (Files.exists(path)) gson.fromJson(Files.readString(path), Dto::class.java) ?: Dto() else Dto()
      } catch (e: Exception) {
        Dto()
      }

  fun save(treeFolded: Boolean, treeWidth: Float) {
    try {
      Files.writeString(path, gson.toJson(Dto(treeFolded, treeWidth)))
    } catch (e: Exception) {
      // best-effort; a missing/locked prefs file just means defaults next open
    }
  }
}
