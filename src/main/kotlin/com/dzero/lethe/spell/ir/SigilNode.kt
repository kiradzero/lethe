package com.dzero.lethe.spell.ir

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder

/**
 * One circle in a sigil: a head glyph plus its argument circles in clockwise order.
 * The recursive structure is the IR — nesting encodes argument relationships,
 * order within a list encodes application order.
 */
data class SigilNode(
    val glyph: String,
    val args: List<SigilNode> = emptyList(),
) {
    companion object {
        val CODEC: Codec<SigilNode> = Codec.recursive("SigilNode") { self ->
            RecordCodecBuilder.create { inst ->
                inst.group(
                    Codec.STRING.fieldOf("glyph").forGetter { it.glyph },
                    Codec.list(self).optionalFieldOf("args", emptyList()).forGetter { it.args },
                ).apply(inst, ::SigilNode)
            }
        }
    }
}
