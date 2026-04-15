[silk-igui](../../index.html)/[net.silkmc.silk.igui.elements](../index.html)/GuiButtonPageChange

# GuiButtonPageChange

class [GuiButtonPageChange](index.html)(val icon: [GuiIcon](../../net.silkmc.silk.igui/-gui-icon/index.html), calculator: [GuiButtonPageChange.Calculator](-calculator/index.html), shouldChange: suspend ([GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html), onChange: suspend ([GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)?) : [GuiButton](../-gui-button/index.html)([source](https://github.com/SilkMC/silk/tree/main/silk-igui/src/main/kotlin/net/silkmc/silk/igui/elements/GuiButtonPageChange.kt#L9))

Members

## Constructors

[GuiButtonPageChange](-gui-button-page-change.html)

Link copied to clipboard

constructor(icon: [GuiIcon](../../net.silkmc.silk.igui/-gui-icon/index.html), calculator: [GuiButtonPageChange.Calculator](-calculator/index.html), shouldChange: suspend ([GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html), onChange: suspend ([GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html)) -> [Unit](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-unit/index.html)?)

## Types

[Calculator](-calculator/index.html)

Link copied to clipboard

interface [Calculator](-calculator/index.html)

## Properties

[icon](../-gui-placeholder/icon.html)

Link copied to clipboard

val [icon](../-gui-placeholder/icon.html): [GuiIcon](../../net.silkmc.silk.igui/-gui-icon/index.html)

## Functions

[getItemStack](../-gui-placeholder/get-item-stack.html)

Link copied to clipboard

open suspend override fun [getItemStack](../-gui-placeholder/get-item-stack.html)(slotIndex: [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)): ItemStack

[onClick](../-gui-button/on-click.html)

Link copied to clipboard

open suspend override fun [onClick](../-gui-button/on-click.html)(clickEvent: [GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html))

[shouldCancel](../-gui-placeholder/should-cancel.html)

Link copied to clipboard

open override fun [shouldCancel](../-gui-placeholder/should-cancel.html)(clickEvent: [GuiClickEvent](../../net.silkmc.silk.igui.events/-gui-click-event/index.html)): [Boolean](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-boolean/index.html)

[startUsing](../-gui-placeholder/start-using.html)

Link copied to clipboard

open override fun [startUsing](../-gui-placeholder/start-using.html)(gui: [Gui](../../net.silkmc.silk.igui/-gui/index.html))

[stopUsing](../-gui-placeholder/stop-using.html)

Link copied to clipboard

open override fun [stopUsing](../-gui-placeholder/stop-using.html)(gui: [Gui](../../net.silkmc.silk.igui/-gui/index.html))