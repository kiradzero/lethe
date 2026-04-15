package com.dzero.lethe.spell

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder

/**
 * A single node instance within a spell graph.
 * Identifiers are stable across serialization so edges can reference them.
 */
data class SpellNode(
    val id: String,           // Unique within this spell
    val type: String,         // NodeType id (e.g. "lethe:attack")
    val params: Map<String, Int> = emptyMap(), // Node-specific parameters (radius, damage scale, etc.)
    val inputs: List<String> = emptyList(),     // IDs of upstream nodes feeding into this node
)

/**
 * A spell is a layered DAG of nodes.
 * Execution flows from TRIGGER → CONDITION → EFFECT → TARGET → TERMINATION.
 * Branching/merging is allowed between layers, but edges must point forward in phase order.
 */
data class Spell(
    val name: String,
    val nodes: List<SpellNode>,
) {
    companion object {
        val NODE_CODEC: Codec<SpellNode> = RecordCodecBuilder.create { inst ->
            inst.group(
                Codec.STRING.fieldOf("id").forGetter { it.id },
                Codec.STRING.fieldOf("type").forGetter { it.type },
                Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("params", emptyMap()).forGetter { it.params },
                Codec.list(Codec.STRING).optionalFieldOf("inputs", emptyList()).forGetter { it.inputs },
            ).apply(inst, ::SpellNode)
        }

        val CODEC: Codec<Spell> = RecordCodecBuilder.create { inst ->
            inst.group(
                Codec.STRING.fieldOf("name").forGetter { it.name },
                Codec.list(NODE_CODEC).fieldOf("nodes").forGetter { it.nodes },
            ).apply(inst, ::Spell)
        }
    }
}
