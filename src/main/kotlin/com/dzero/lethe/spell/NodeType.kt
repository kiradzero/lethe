package com.dzero.lethe.spell

import com.dzero.lethe.Lethe

/**
 * A node type defines what a spell node does. Each type belongs to a phase, enforcing structural
 * constraints on spell graphs.
 *
 * For Phase 1, node types are statically registered. Later phases will move them to a custom
 * registry for datapack support.
 */
class NodeType(
    val phase: NodePhase,
    val id: String,
    val description: String = "",
) {
  override fun toString() = id
}

/**
 * Registry of all known node types. Populate this with triggers, conditions, effects, targets, and
 * terminations.
 */
object ModNodeTypes {
  private val registry = mutableMapOf<String, NodeType>()

  // --- TRIGGERS ---
  val ATTACK = register("attack", NodePhase.TRIGGER, "When the wielder attacks an entity")
  val USE = register("use", NodePhase.TRIGGER, "When the item is used/activated")
  val KILL = register("kill", NodePhase.TRIGGER, "When the wielder kills an entity")
  val TICK = register("tick", NodePhase.TRIGGER, "Every game tick while active")

  // --- CONDITIONS ---
  val IF_NIGHT = register("if_night", NodePhase.CONDITION, "Only at night")
  val IF_ENEMY = register("if_enemy", NodePhase.CONDITION, "Only if target is hostile")
  val IF_LOW_HEALTH = register("if_low_health", NodePhase.CONDITION, "Only if wielder HP < 50%")
  val IF_UNDERWATER = register("if_underwater", NodePhase.CONDITION, "Only while submerged")

  // --- EFFECTS ---
  val FIRE_DAMAGE = register("fire_damage", NodePhase.EFFECT, "Deal fire damage to target")
  val SLOW = register("slow", NodePhase.EFFECT, "Apply slowness to target")
  val HEAL = register("heal", NodePhase.EFFECT, "Restore health to target")
  val IGNITE = register("ignite", NodePhase.EFFECT, "Set target on fire")
  val TELEPORT = register("teleport", NodePhase.EFFECT, "Teleport target")
  val MANA_RESTORE = register("mana_restore", NodePhase.EFFECT, "Restore mana to caster")

  // --- TARGETS ---
  val SELF = register("self", NodePhase.TARGET, "Apply to the caster")
  val HIT_ENTITY = register("hit_entity", NodePhase.TARGET, "Apply to the hit entity")
  val AREA = register("area", NodePhase.TARGET, "Apply to all entities in radius")

  // --- TERMINATIONS ---
  val ONCE = register("once", NodePhase.TERMINATION, "Effect resolves immediately")
  val WHILE_HOLDING = register("while_holding", NodePhase.TERMINATION, "While the item is held")
  val UNTIL_DEPLETED =
      register("until_depleted", NodePhase.TERMINATION, "Until mana/resource runs out")

  fun getById(id: String): NodeType? = registry[id]

  /** Returns all node types belonging to the given phase. */
  fun getByPhase(phase: NodePhase): List<NodeType> =
      registry.values.filter { it.phase == phase }.sortedBy { it.id }

  private fun register(id: String, phase: NodePhase, description: String): NodeType {
    val nodeType = NodeType(phase, "${Lethe.MOD_ID}:$id", description)
    val old = registry[nodeType.id]
    check(old == null) { "Duplicate node type: ${nodeType.id}" }
    registry[nodeType.id] = nodeType
    return nodeType
  }
}
