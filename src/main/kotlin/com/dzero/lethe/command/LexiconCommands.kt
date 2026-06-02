package com.dzero.lethe.command

import com.dzero.lethe.Lethe
import com.dzero.lethe.spell.compiler.SigilCompiler
import com.dzero.lethe.spell.editor.EditorFixtures
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.SerializeResult
import com.dzero.lethe.spell.editor.toSigilNode
import com.dzero.lethe.spell.editor.validate
import com.dzero.lethe.spell.glyph.GlyphForm
import com.dzero.lethe.spell.glyph.GlyphForms
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.ir.SigilNode
import com.dzero.lethe.spell.lexicon.Lexicon
import com.mojang.brigadier.arguments.StringArgumentType
import net.minecraft.commands.CommandSourceStack
import net.silkmc.silk.commands.command
import net.silkmc.silk.core.text.literalText

// Per-world lexicon management: unlock one glyph, unlock everything, reset, list.
// Gamemaster-gated; the unlock mechanism here is the one all future unlock
// sources (deciphering, drops, advancements) will funnel into.
object LexiconCommands {
  // Legacy formatting colours, as RGB for literalText.
  private const val YELLOW = 0xFFFF55
  private const val RED = 0xFF5555
  private const val GREEN = 0x55FF55
  private const val GOLD = 0xFFAA00

  fun register() {
    command("lethe") {
      requiresPermissionLevel(2) // gamemasters
      literal("unlock") {
        literal("all") { runs { unlockAll(source) } }
        argument("glyph", StringArgumentType.string()) { glyph ->
          // Short form: ':' can't appear in an unquoted brigadier word, and unlock() re-adds
          // the namespace. Suggest "heal", not "lethe:heal".
          suggestList { GlyphRegistry.all().map { it.id.substringAfter(':') } }
          runs { unlock(source, glyph(this)) }
        }
      }
      literal("reset") { runs { reset(source) } }
      literal("lexicon") { runs { list(source) } }
      literal("editortest") { runs { editorTest(source) } }
      literal("formtest") { runs { formTest(source) } }
    }
  }

  // M5.3.1 proof: reproduce the spec's worked examples by simulated glyph drops (exercising
  // sprouting), lower each editor tree to SigilNode, then compile — confirming toSigilNode()
  // emits forms the compiler accepts. No UI involved.
  private fun editorTest(source: CommandSourceStack) {
    val cases =
        listOf(
            "Example A — AoE heal (embedded)" to EditorFixtures.exampleA(),
            "Example B — directional teleport" to EditorFixtures.exampleB(),
        )
    val msg =
        literalText("") {
          for ((label, tree) in cases) {
            text(label) { color = YELLOW }
            newLine()
            when (val serialized = tree.toSigilNode()) {
              is SerializeResult.Err -> {
                text("  serialize: ${serialized.reason}") { color = RED }
                newLine()
              }
              is SerializeResult.Ok -> {
                text("  " + sexpr(serialized.node))
                newLine()
                when (val compiled = SigilCompiler.compile(serialized.node)) {
                  is SigilCompiler.Result.Err -> {
                    text("  compile: ${compiled.errors.joinToString()}") { color = RED }
                    newLine()
                  }
                  is SigilCompiler.Result.Ok -> {
                    text("  [OK] ") { color = GREEN }
                    text(compiled.sigil.describe().replace("\n", "\n  "))
                    newLine()
                  }
                }
              }
            }
          }
          // M5.3.5 proof: live validation eats partial/ill-typed trees via lenient lowering +
          // reused
          // compiler, reporting empty-slot counts and typed errors (expected-vs-empty, type
          // mismatch).
          emptyLine()
          text("Validation (partial trees)") { color = GOLD }
          newLine()
          val diagCases =
              listOf(
                  "teleport, no destination" to
                      RootNode().apply { addEffect("effect_teleport").input(0).drop("self") },
                  "heal magnitude = coords (vec3)" to
                      RootNode().apply {
                        val heal = addEffect("effect_heal")
                        heal.input(0).drop("self")
                        heal.input(1).drop("get_entity_xyz").setSubject("self")
                      },
              )
          for ((label, tree) in diagCases) {
            val d = tree.validate()
            text(label) { color = YELLOW }
            newLine()
            text(
                "  ready=${d.ready} empties=${d.emptySlots.size} missingSubjects=${d.missingSubjects.size}"
            )
            newLine()
            if (d.errors.isNotEmpty()) {
              text("  errors: ${d.errors.joinToString("; ")}") { color = RED }
              newLine()
            }
          }
        }
    source.sendSuccess({ msg }, false)
  }

  // T3.1 proof: glyph-form encoding + matcher. Self-match, reverse-match, exact strictness, and the
  // revisits-origin case all run headless before any drawing UI exists.
  private fun formTest(source: CommandSourceStack) {
    data class Check(val label: String, val ok: Boolean, val detail: String = "")
    val checks = mutableListOf<Check>()
    // Every authored form must self-match and (since recognition is direction-agnostic)
    // reverse-match.
    for ((id, f) in GlyphForms.all()) {
      checks += Check("$id (${f.code}) self-match", GlyphForms.match(f) == id)
      checks +=
          Check(
              "$id reverse-match",
              GlyphForms.match(f.reversed()) == id,
              "rev=${f.reversed().code}",
          )
    }
    // No two forms may collide (identical or reverse) — the GlyphForms init guard enforces this;
    // report it.
    val entries = GlyphForms.all().entries.toList()
    val collisions =
        entries.indices.flatMap { i ->
          (i + 1 until entries.size).mapNotNull { j ->
            if (entries[i].value.matches(entries[j].value)) "${entries[i].key}~${entries[j].key}"
            else null
          }
        }
    checks += Check("no form collisions", collisions.isEmpty(), collisions.joinToString())
    // Strictness: an unknown stroke and a superset of a known stroke both fail to match.
    checks += Check("unknown stroke → null", GlyphForms.match(GlyphForm.parse("11")) == null)
    checks += Check("exact: self+extra → null", GlyphForms.match(GlyphForm.parse("2745")) == null)

    val msg =
        literalText("") {
          text("Glyph form tests") { color = GOLD }
          newLine()
          checks.forEach { c ->
            text(if (c.ok) "  + " else "  x ") { color = if (c.ok) GREEN else RED }
            text(c.label + if (c.detail.isNotEmpty()) "  (${c.detail})" else "")
            newLine()
          }
          val passed = checks.count { it.ok }
          text("$passed/${checks.size} passed") {
            color = if (passed == checks.size) GREEN else RED
          }
        }
    source.sendSuccess({ msg }, false)
  }

  private fun sexpr(node: SigilNode): String =
      if (node.args.isEmpty()) node.glyph
      else "(${node.glyph}${node.args.joinToString("") { " " + sexpr(it) }})"

  private fun unlock(source: CommandSourceStack, raw: String) {
    val id = if (':' in raw) raw else "${Lethe.MOD_ID}:$raw"
    if (GlyphRegistry.getById(id) == null) {
      source.sendFailure(literalText("Unknown glyph: $raw"))
      return
    }
    val lexicon = Lexicon.of(source.server)
    if (lexicon.unlock(id)) source.sendSuccess({ literalText("Unlocked $id") }, true)
    else source.sendSuccess({ literalText("$id is already unlocked") }, false)
  }

  private fun unlockAll(source: CommandSourceStack) {
    val added = Lexicon.of(source.server).unlockAll()
    source.sendSuccess({ literalText("Unlocked all glyphs ($added newly added)") }, true)
  }

  private fun reset(source: CommandSourceStack) {
    Lexicon.of(source.server).reset()
    source.sendSuccess({ literalText("Lexicon reset; all glyphs locked") }, true)
  }

  private fun list(source: CommandSourceStack) {
    val unlocked = Lexicon.of(source.server).snapshot()
    val total = GlyphRegistry.all().size
    source.sendSuccess(
        {
          if (unlocked.isEmpty()) literalText("Lexicon empty (0/$total unlocked)")
          else
              literalText(
                  "Unlocked ${unlocked.size}/$total:\n" + unlocked.joinToString("\n") { "  $it" }
              )
        },
        false,
    )
  }
}
