package com.dzero.lethe.spell.editor

/**
 * The spec's worked examples, built by simulated glyph drops (so sprouting/nesting is exercised,
 * not hand-assembled). Shared by the `/lethe editortest` proof and the M5.3.2 render fixture.
 */
object EditorFixtures {

  /**
   * (embed (on_use) (spell (effect_heal (area (number val_1 val_0) (get_entity_feet self)) (minus
   * (get_entity_max_health self) (get_entity_health self))) (effect_ignite (area (number val_1 val_0)
   * (get_entity_feet self)) (number val_5))))
   */
  fun exampleA(): RootNode {
    val root = RootNode()
    val heal = root.addEffect("effect_heal")
    val healArea = heal.input(0).drop("area") // target: area, radius 10, centered on the caster
    healArea.input(0).dropNumber("val_1", "val_0")
    healArea.input(1).drop("get_entity_feet").input(0).drop("self")
    val minus = heal.input(1).drop("minus")
    minus.input(0).drop("get_entity_max_health").input(0).drop("self")
    minus.input(1).drop("get_entity_health").input(0).drop("self")
    val ignite = root.addEffect("effect_ignite")
    val igniteArea = ignite.input(0).drop("area") // target: area, radius 10, centered on the caster
    igniteArea.input(0).dropNumber("val_1", "val_0")
    igniteArea.input(1).drop("get_entity_feet").input(0).drop("self")
    ignite.input(1).dropNumber("val_5")
    root.setEmbed("embed", "on_use")
    root.outerClosed = true
    return root
  }

  /** (spell (effect_teleport self (plus (get_entity_feet self) (mul (number val_1 val_0) (get_entity_view_direction self))))) */
  fun exampleB(): RootNode {
    val root = RootNode()
    val teleport = root.addEffect("effect_teleport")
    teleport.input(0).drop("self") // target
    val plus = teleport.input(1).drop("plus")
    plus.input(0).drop("get_entity_feet").input(0).drop("self")
    val mul = plus.input(1).drop("mul")
    mul.input(0).dropNumber("val_1", "val_0")
    mul.input(1).drop("get_entity_view_direction").input(0).drop("self")
    root.outerClosed = true
    return root
  }

  /**
   * (spell (effect_teleport self (if_else (lt (get_entity_health self) (get_entity_max_health self))
   * (get_entity_eyes self) (get_entity_feet self)))) — exercises the ConditionNode token list
   * `[get_entity_health, lt, get_entity_max_health]` folding to `(lt A B)`.
   */
  fun exampleC(): RootNode {
    val root = RootNode()
    val teleport = root.addEffect("effect_teleport")
    teleport.input(0).drop("self") // target
    val ie = teleport.input(1).drop("if_else")
    val cond = ie.input(0).dropCondition()
    cond.addToken("get_entity_health").input(0).drop("self")
    cond.addToken("lt")
    cond.addToken("get_entity_max_health").input(0).drop("self")
    cond.thenSlot.drop("get_entity_eyes").input(0).drop("self")
    cond.elseSlot.drop("get_entity_feet").input(0).drop("self")
    root.outerClosed = true
    return root
  }

  /**
   * (spell (effect_heal self (if_else (lt (get_entity_health self) (number val_6)) (number val_1 val_0)
   * continue))) — heal 10 when health < 6, else `continue` skips the effect. Exercises the ⊥ sentinel:
   * the if_else branches are `[NUMBER, NEVER]`, absorbed to NUMBER; at cast the else branch aborts heal.
   */
  fun exampleD(): RootNode {
    val root = RootNode()
    val heal = root.addEffect("effect_heal")
    heal.input(0).drop("self") // target
    val ie = heal.input(1).drop("if_else")
    val cond = ie.input(0).dropCondition()
    cond.addToken("get_entity_health").input(0).drop("self")
    cond.addToken("lt")
    cond.addToken("val_6")
    cond.thenSlot.dropNumber("val_1", "val_0") // heal 10
    cond.elseSlot.drop("continue") // ⊥: skip the heal when health ≥ 6
    root.outerClosed = true
    return root
  }

  /**
   * (spell (effect_heal self N) (effect_damage self (gambit→N))) where N = (get_entity_health self) —
   * the heal's magnitude node is reused by the damage effect via a Gambit (no subtree duplication).
   * Exercises model → serializer label round-trip (source stamped, reference leaf reads it).
   */
  fun exampleE(): RootNode {
    val root = RootNode()
    val heal = root.addEffect("effect_heal")
    heal.input(0).drop("self") // target
    val source =
        heal.input(1).drop("get_entity_health").also { it.input(0).drop("self") } // the reused value node
    val damage = root.addEffect("effect_damage")
    damage.input(0).drop("self") // target
    damage.input(1).dropGambit(source) // reuse the heal's magnitude
    root.outerClosed = true
    return root
  }

  /**
   * (spell (no_effect N) (effect_heal self (gambit→N))) where N = (get_entity_health self) — the
   * no_effect anchor puts the source on the unconditional main path so a gambit can reuse it.
   */
  fun exampleF(): RootNode {
    val root = RootNode()
    val anchor = root.addEffect("no_effect")
    val source = anchor.input(0).drop("get_entity_health").also { it.input(0).drop("self") }
    val heal = root.addEffect("effect_heal")
    heal.input(0).drop("self") // target
    heal.input(1).dropGambit(source)
    root.outerClosed = true
    return root
  }
}
