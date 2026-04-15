[silk-igui](../index.html)/[net.silkmc.silk.igui](index.html)/guiIcon

# guiIcon

fun <[E](gui-icon.html)> [GuiProperty](../net.silkmc.silk.igui.observable/-gui-property/index.html)<[E](gui-icon.html)>.[guiIcon](gui-icon.html)(iconGenerator: ([E](gui-icon.html)) -> ItemStack): [GuiIcon.VariableIcon](-gui-icon/-variable-icon/index.html)<[E](gui-icon.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiIcon.kt#L54))

Creates a gui icon which automatically updates itself if the value of the property changes.

---

val ItemStack.[guiIcon](gui-icon.html): [GuiIcon.StaticIcon](-gui-icon/-static-icon/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiIcon.kt#L40))

val Item.[guiIcon](gui-icon.html): [GuiIcon.StaticIcon](-gui-icon/-static-icon/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiIcon.kt#L48))

Creates a static gui icon.