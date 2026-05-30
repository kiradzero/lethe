package com.dzero.lethe.spell.editor

/**
 * The spec's worked examples, built by simulated glyph drops (so sprouting/nesting is exercised,
 * not hand-assembled). Shared by the `/lethe editortest` proof and the M5.3.2 render fixture.
 */
object EditorFixtures {

    /** (embed (on_use) (area (val_10) (heal (minus (max_health self) (health self))) (ignite (val_5)))) */
    fun exampleA(): RootNode {
        val root = RootNode()
        val area = root.setTarget("area")
        area.input(0).drop("val_10")
        val heal = root.addEffect("heal")
        val minus = heal.input(0).drop("minus")
        minus.input(0).drop("max_health").setSubject("self")
        minus.input(1).drop("health").setSubject("self")
        root.addEffect("ignite").input(0).drop("val_5")
        root.setEmbed("embed", "on_use")
        root.outerClosed = true
        return root
    }

    /** (self (teleport (plus (coords self) (mul val_10 (view_direction self))))) */
    fun exampleB(): RootNode {
        val root = RootNode()
        root.setTarget("self")
        val plus = root.addEffect("teleport").input(0).drop("plus")
        plus.input(0).drop("coords").setSubject("self").addModifier("get")
        val mul = plus.input(1).drop("mul")
        mul.input(0).drop("val_10")
        mul.input(1).drop("view_direction").setSubject("self").addModifier("get")
        root.outerClosed = true
        return root
    }
}
