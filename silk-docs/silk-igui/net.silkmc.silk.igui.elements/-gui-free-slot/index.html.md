[silk-igui](../../index.html)/[net.silkmc.silk.igui.elements](../index.html)/GuiFreeSlot

# GuiFreeSlot

class [GuiFreeSlot](index.html)(onClick: suspend ([GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)?) : [GuiElement](../../net.silkmc.silk.igui/-gui-element/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/elements/GuiFreeSlot.kt#L7))

Members

## Constructors

[GuiFreeSlot](-gui-free-slot.html)

Link copied to clipboard

constructor(onClick: suspend ([GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)?)

## Functions

[getItemStack](get-item-stack.html)

Link copied to clipboard

open suspend override fun [getItemStack](get-item-stack.html)(slotIndex: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): ItemStack

[onClick](on-click.html)

Link copied to clipboard

open suspend override fun [onClick](on-click.html)(clickEvent: [GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html))

[shouldCancel](should-cancel.html)

Link copied to clipboard

open override fun [shouldCancel](should-cancel.html)(clickEvent: [GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html)): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[startUsing](../../net.silkmc.silk.igui/-gui-element/start-using.html)

Link copied to clipboard

open fun [startUsing](../../net.silkmc.silk.igui/-gui-element/start-using.html)(gui: [Gui](../../net.silkmc.silk.igui/-gui/index.html))

[stopUsing](../../net.silkmc.silk.igui/-gui-element/stop-using.html)

Link copied to clipboard

open fun [stopUsing](../../net.silkmc.silk.igui/-gui-element/stop-using.html)(gui: [Gui](../../net.silkmc.silk.igui/-gui/index.html))