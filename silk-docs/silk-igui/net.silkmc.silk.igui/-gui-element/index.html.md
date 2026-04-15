[silk-igui](../../index.html)/[net.silkmc.silk.igui](../index.html)/GuiElement

# GuiElement

interface [GuiElement](index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/GuiElement.kt#L6))

#### Inheritors

[GuiCompoundElement](../../net.silkmc.silk.igui.elements/-gui-compound-element/index.html)

[GuiFreeSlot](../../net.silkmc.silk.igui.elements/-gui-free-slot/index.html)

[GuiPlaceholder](../../net.silkmc.silk.igui.elements/-gui-placeholder/index.html)

Members

## Functions

[getItemStack](get-item-stack.html)

Link copied to clipboard

abstract suspend fun [getItemStack](get-item-stack.html)(slotIndex: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): ItemStack

[onClick](on-click.html)

Link copied to clipboard

abstract suspend fun [onClick](on-click.html)(clickEvent: [GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html))

[shouldCancel](should-cancel.html)

Link copied to clipboard

abstract fun [shouldCancel](should-cancel.html)(clickEvent: [GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html)): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[startUsing](start-using.html)

Link copied to clipboard

open fun [startUsing](start-using.html)(gui: [Gui](../-gui/index.html))

[stopUsing](stop-using.html)

Link copied to clipboard

open fun [stopUsing](stop-using.html)(gui: [Gui](../-gui/index.html))