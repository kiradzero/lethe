package com.dzero.lethe.command

import com.dzero.lethe.config.LetheConfig
import com.dzero.lethe.config.LetheTunables
import net.minecraft.commands.CommandSourceStack
import net.silkmc.silk.commands.LiteralCommandBuilder
import net.silkmc.silk.core.text.literalText

/**
 * `/lethe config` — read the active server tunables, and `/lethe config reload` to re-read
 * `config/lethe.json` from disk and re-apply without a restart (gamemaster-gated, works in singleplayer
 * too, unlike MidnightLib's dedicated-server-only `/midnightconfig`). Editing stays file-based; this is
 * the in-world apply path. Attaches to the single `/lethe` root (see [LexiconCommands]).
 */
object ConfigCommands {
  fun attach(root: LiteralCommandBuilder<CommandSourceStack>) {
    root.apply {
      literal("config") {
        runs { print(source) }
        literal("reload") { runs { reload(source) } }
      }
    }
  }

  private fun reload(source: CommandSourceStack) {
    LetheConfig.reload()
    source.sendSuccess({ literalText("Reloaded lethe config from disk") }, true)
    print(source)
  }

  private fun print(source: CommandSourceStack) {
    val t = LetheTunables
    source.sendSuccess(
        {
          literalText(
              "Active server tunables:\n" +
                  "  limits: depth ${t.maxDepth}, nodes ${t.maxNodes}, args ${t.maxArgs}, glyphLen ${t.maxGlyphLen}\n" +
                  "  storage: name ${t.maxNameLen}, payload ${t.maxPayloadLen}, spells ${t.maxSpells}\n" +
                  "  costs: recordBase ${t.recordBase}, recordPerMana ${t.recordPerMana}")
        },
        false,
    )
  }
}
