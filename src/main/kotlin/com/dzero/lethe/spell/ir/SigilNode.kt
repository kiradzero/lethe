package com.dzero.lethe.spell.ir

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import kotlinx.serialization.Serializable

/**
 * One circle in a sigil: a head glyph plus its argument circles in clockwise order. The recursive
 * structure is the IR — nesting encodes argument relationships, order within a list encodes
 * application order.
 *
 * [Serializable] (kotlinx) is for the editor commit packet wire form; the DFU [CODEC] below is for
 * DataComponents/SavedData. Independent — neither derives from the other.
 */
@Serializable
data class SigilNode(
    val glyph: String,
    val args: List<SigilNode> = emptyList(),
) {
  companion object {
    /**
     * Sentinel glyph id emitted by lenient lowering
     * ([com.dzero.lethe.spell.editor.toValidationNode]) for an empty slot/subject. The compiler
     * reports it as a typed "missing value"; it can never reach a real cast (strict lowering
     * rejects it).
     */
    const val HOLE = "lethe:__hole__"

    val CODEC: Codec<SigilNode> =
        Codec.recursive("SigilNode") { self ->
          RecordCodecBuilder.create { inst ->
            inst
                .group(
                    Codec.STRING.fieldOf("glyph").forGetter { it.glyph },
                    Codec.list(self).optionalFieldOf("args", emptyList()).forGetter { it.args },
                )
                .apply(inst, ::SigilNode)
          }
        }
  }
}
