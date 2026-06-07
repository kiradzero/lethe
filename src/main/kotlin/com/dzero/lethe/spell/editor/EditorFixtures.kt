package com.dzero.lethe.spell.editor

/**
 * The spec's worked examples, built by simulated glyph drops (so sprouting/nesting is exercised,
 * not hand-assembled). Shared by the `/lethe editortest` proof and the M5.3.2 render fixture.
 */
object EditorFixtures {

  /**
   * (embed (on_use) (spell (effect_heal (area (number val_1 val_0)) (minus (get_entity_max_health
   * self) (get_entity_health self))) (effect_ignite (area (number val_1 val_0)) (number val_5))))
   */
  fun exampleA(): RootNode {
    val root = RootNode()
    val heal = root.addEffect("effect_heal")
    heal.input(0).drop("area").input(0).dropNumber("val_1", "val_0") // target: area, radius 10
    val minus = heal.input(1).drop("minus")
    minus.input(0).drop("get_entity_max_health").setSubject("self")
    minus.input(1).drop("get_entity_health").setSubject("self")
    val ignite = root.addEffect("effect_ignite")
    ignite.input(0).drop("area").input(0).dropNumber("val_1", "val_0") // target: area, radius 10
    ignite.input(1).dropNumber("val_5")
    root.setEmbed("embed", "on_use")
    root.outerClosed = true
    return root
  }

  /** (spell (effect_teleport self (plus (get_entity_xyz self) (mul (number val_1 val_0) (get_entity_view_direction self))))) */
  fun exampleB(): RootNode {
    val root = RootNode()
    val teleport = root.addEffect("effect_teleport")
    teleport.input(0).drop("self") // target
    val plus = teleport.input(1).drop("plus")
    plus.input(0).drop("get_entity_xyz").setSubject("self")
    val mul = plus.input(1).drop("mul")
    mul.input(0).dropNumber("val_1", "val_0")
    mul.input(1).drop("get_entity_view_direction").setSubject("self")
    root.outerClosed = true
    return root
  }

  /**
   * (spell (effect_teleport self (if_else (lt (get_entity_health self) (get_entity_max_health self))
   * (get_entity_eyes self) (get_entity_xyz self)))) — exercises the ConditionNode token list
   * `[get_entity_health, lt, get_entity_max_health]` folding to `(lt A B)`.
   */
  fun exampleC(): RootNode {
    val root = RootNode()
    val teleport = root.addEffect("effect_teleport")
    teleport.input(0).drop("self") // target
    val ie = teleport.input(1).drop("if_else")
    val cond = ie.input(0).dropCondition()
    cond.addToken("get_entity_health").setSubject("self")
    cond.addToken("lt")
    cond.addToken("get_entity_max_health").setSubject("self")
    cond.thenSlot.drop("get_entity_eyes").setSubject("self")
    cond.elseSlot.drop("get_entity_xyz").setSubject("self")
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
    cond.addToken("get_entity_health").setSubject("self")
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
    val source = heal.input(1).drop("get_entity_health").setSubject("self") // the reused value node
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
    val source = anchor.input(0).drop("get_entity_health").setSubject("self")
    val heal = root.addEffect("effect_heal")
    heal.input(0).drop("self") // target
    heal.input(1).dropGambit(source)
    root.outerClosed = true
    return root
  }
}
