[silk-igui](../../../index.html)/[net.silkmc.silk.igui](../../index.html)/[GuiBuilder](../index.html)/[PageBuilder](index.html)/changePageByKey

# changePageByKey

fun [changePageByKey](change-page-by-key.html)(slots: [GuiSlotCompound](../../-gui-slot-compound/index.html), icon: [GuiIcon](../../-gui-icon/index.html), pageKey: [Any](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-any/index.html), shouldChange: suspend ([GuiClickEvent](../../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html) = { true }, onChange: suspend ([GuiClickEvent](../../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)? = null)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiBuilder.kt#L184))

Adds a page change button, which will open the specified page when clicked.