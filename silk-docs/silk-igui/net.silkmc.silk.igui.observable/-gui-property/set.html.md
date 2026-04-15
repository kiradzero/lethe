[silk-igui](../../index.html)/[net.silkmc.silk.igui.observable](../index.html)/[GuiProperty](index.html)/set

# set

suspend fun [set](set.html)(value: [T](index.html)): <Error class: unknown class>([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/observable/GuiProperty.kt#L52))

Sets the value of this property, this will cause all guis which are currently displaying a [net.silkmc.silk.igui.GuiIcon](../../net.silkmc.silk.igui/-gui-icon/index.html) using this property to update. This function is thread-safe.

#### Return

the job updating the icons and guis