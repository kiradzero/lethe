package com.dzero.lethe.spell.ir

import com.dzero.lethe.Lethe
import com.mojang.serialization.Codec

/**
 * When an embedded sigil fires once written onto a focus. Selected by an activation
 * glyph inside the [embed][com.dzero.lethe.spell.glyph.GlyphRegistry.EMBED] wrapper.
 * Only [USE] exists in v1; the item, not the glyph, decides what the verb means.
 */
enum class Activation(val id: String) {
    USE("use");

    companion object {
        // String-based so adding e.g. "attack" later does not invalidate stored data.
        val CODEC: Codec<Activation> =
            Codec.stringResolver({ it.id }, { id -> entries.find { it.id == id } })

        fun fromGlyphId(glyphId: String): Activation? = when (glyphId) {
            "${Lethe.MOD_ID}:on_use" -> USE
            else -> null
        }
    }
}
