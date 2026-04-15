[silk-igui](../../../index.html)/[net.silkmc.silk.igui](../../index.html)/[GuiBuilder](../index.html)/[PageBuilder](index.html)/compound

# compound

fun <[E](compound.html)> [compound](compound.html)(slots: [GuiSlotCompound.SlotRange.Rectangle](../../-gui-slot-compound/-slot-range/-rectangle/index.html), content: [AbstractGuiList](../../../net.silkmc.silk.igui.observable/-abstract-gui-list/index.html)<[E](compound.html), [List](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.collections/-list/index.html)<[E](compound.html)>>, iconGenerator: suspend ([E](compound.html)) -> ItemStack, onClick: suspend (event: [GuiClickEvent](../../../net.silkmc.silk.igui.events/-gui-click-event/index.html), element: [E](compound.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)? = null): [GuiCompound](../../-gui-compound/index.html)<[E](compound.html)>([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiBuilder.kt#L204))

Creates a new rectangular compound (startSlot and endSlot define the corners of the compound).

#### Return

the compound, which is needed for other elements, like a compound scroll button